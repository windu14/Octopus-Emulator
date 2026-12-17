package com.swordfish.lemuroid.app.shared.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

@Serializable
data class UiExperiencePreferences(
    val cartridgeAnimationEnabled: Boolean = true,
    val uiSoundsEnabled: Boolean = true,
    val uiSoundsVolume: Float = DEFAULT_UI_SOUND_VOLUME,
) {
    val clampedVolume: Float
        get() = uiSoundsVolume.coerceIn(0f, 1f)

    companion object {
        const val DEFAULT_UI_SOUND_VOLUME = 0.35f
    }
}

enum class UiSoundEffect(val fileName: String) {
    UI_TICK("ui_tick.wav"),
    CARTRIDGE_SNAP("ui_cartridge_snap.wav"),
    CHIME_ON("ui_chime_on.wav"),
    CHIME_OFF("ui_chime_off.wav"),
    MENU_POP("ui_menu_pop.wav"),
}

class UiSoundManager(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    private val prefsFile: File
        get() = File(File(appContext.filesDir, PREFS_DIR), PREFS_FILE)

    private val sfxDir: File
        get() = File(appContext.cacheDir, SFX_CACHE_DIR)

    private val _preferences = MutableStateFlow(readPreferencesFromDisk())
    val preferences: StateFlow<UiExperiencePreferences> = _preferences.asStateFlow()

    private val gameplayFocusActive = AtomicBoolean(false)
    private val initialized = AtomicBoolean(false)
    private val released = AtomicBoolean(false)

    @Volatile
    private var soundPool: SoundPool? = null
    private val soundIds = ConcurrentHashMap<UiSoundEffect, Int>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    init {
        ensureInitializedAsync()
    }

    fun reloadPreferences(): UiExperiencePreferences {
        val fresh = readPreferencesFromDisk()
        _preferences.value = fresh
        return fresh
    }

    fun setCartridgeAnimationEnabled(enabled: Boolean) {
        updatePreferences { it.copy(cartridgeAnimationEnabled = enabled) }
    }

    fun setUiSoundsEnabled(enabled: Boolean) {
        updatePreferences { it.copy(uiSoundsEnabled = enabled) }
        if (enabled) {
            ensureInitializedAsync()
        }
    }

    fun setUiSoundsVolume(volume: Float) {
        updatePreferences { it.copy(uiSoundsVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setGameplayFocusActive(active: Boolean) {
        gameplayFocusActive.set(active)
    }

    fun playTick() {
        if (gameplayFocusActive.get()) return
        playInternal(UiSoundEffect.UI_TICK, volumeScale = 0.72f)
    }

    fun playCartridgeSnap() {
        playInternal(UiSoundEffect.CARTRIDGE_SNAP, volumeScale = 1.0f)
    }

    fun playChimeOn() {
        playInternal(UiSoundEffect.CHIME_ON, volumeScale = 0.88f)
    }

    fun playChimeOff() {
        playInternal(UiSoundEffect.CHIME_OFF, volumeScale = 0.84f)
    }

    fun playMenuPop() {
        playInternal(UiSoundEffect.MENU_POP, volumeScale = 0.82f)
    }

    fun release() {
        released.set(true)
        initialized.set(false)
        loadedSoundIds.clear()
        soundIds.clear()
        runCatching { soundPool?.release() }
        soundPool = null
    }

    private fun playInternal(
        effect: UiSoundEffect,
        volumeScale: Float,
    ) {
        val currentPrefs = _preferences.value
        if (!currentPrefs.uiSoundsEnabled) return
        val effectiveVolume = (currentPrefs.clampedVolume * volumeScale).coerceIn(0f, 1f)
        if (effectiveVolume <= 0.005f) return
        if (!isRingerAudible()) return

        ensureInitializedAsync()
        val pool = soundPool ?: return
        val soundId = soundIds[effect] ?: return
        if (!loadedSoundIds.contains(soundId)) return

        runCatching {
            pool.play(soundId, effectiveVolume, effectiveVolume, 1, 0, 1.0f)
        }.onFailure { error ->
            Timber.w(error, "Unable to play UI sound effect %s", effect.name)
        }
    }

    private fun isRingerAudible(): Boolean {
        val manager = audioManager ?: return true
        return manager.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    private fun ensureInitializedAsync() {
        if (initialized.compareAndSet(false, true)) {
            released.set(false)
            scope.launch {
                runCatching {
                    prepareSoundPool()
                }.onFailure { error ->
                    Timber.w(error, "Failed to initialize procedural UI SoundPool")
                    initialized.set(false)
                }
            }
        }
    }

    private fun prepareSoundPool() {
        val dir = sfxDir
        if (!dir.exists()) {
            dir.mkdirs()
        }

        UiSoundEffect.entries.forEach { effect ->
            val file = File(dir, effect.fileName)
            if (!file.exists() || file.length() < WAV_HEADER_BYTES) {
                val samples = synthesizeSamples(effect)
                writeWavFileAtomically(file, samples)
            }
        }

        if (released.get()) return

        val attrs =
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

        val pool =
            SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(attrs)
                .build()

        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSoundIds.add(sampleId)
            }
        }

        soundPool = pool
        UiSoundEffect.entries.forEach { effect ->
            val file = File(dir, effect.fileName)
            if (file.exists()) {
                val id = pool.load(file.absolutePath, 1)
                if (id > 0) {
                    soundIds[effect] = id
                }
            }
        }
    }

    private fun synthesizeSamples(effect: UiSoundEffect): ShortArray {
        return when (effect) {
            UiSoundEffect.UI_TICK -> generateTickSamples()
            UiSoundEffect.CARTRIDGE_SNAP -> generateCartridgeSnapSamples()
            UiSoundEffect.CHIME_ON -> generateChimeSamples(ascending = true)
            UiSoundEffect.CHIME_OFF -> generateChimeSamples(ascending = false)
            UiSoundEffect.MENU_POP -> generateMenuPopSamples()
        }
    }

    private fun generateTickSamples(): ShortArray {
        val durationSec = 0.045
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val fadeIn = smoothFadeIn(i, 40)
            val fadeOut = smoothFadeOut(i, count, 120)
            val decay = exp(-t * 95.0)
            val body = sin(2.0 * PI * 1480.0 * t) * 0.55 + sin(2.0 * PI * 2960.0 * t) * 0.25
            val softThump = sin(2.0 * PI * 420.0 * t) * exp(-t * 140.0) * 0.35
            val sample = (body * decay + softThump) * fadeIn * fadeOut * (1.0 - progress * 0.25)
            out[i] = floatToPcm16(sample * 0.65)
        }
        return out
    }

    private fun generateCartridgeSnapSamples(): ShortArray {
        val durationSec = 0.110
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        val latchOffset = (SAMPLE_RATE * 0.038).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val fadeIn = smoothFadeIn(i, 36)
            val fadeOut = smoothFadeOut(i, count, 180)

            // Stage 1: soft plastic slide & seat thump
            val thumpEnv = exp(-t * 48.0)
            val seatFreq = 190.0 + 110.0 * exp(-t * 60.0)
            val seatTone = sin(2.0 * PI * seatFreq * t) * thumpEnv * 0.52

            // Stage 2: crisp tactile latch click at ~38ms
            var latchTone = 0.0
            if (i >= latchOffset) {
                val lt = (i - latchOffset).toDouble() / SAMPLE_RATE
                val latchIn = smoothFadeIn(i - latchOffset, 22)
                val latchEnv = exp(-lt * 88.0) * latchIn
                latchTone =
                    (
                        sin(2.0 * PI * 1850.0 * lt) * 0.45 +
                            sin(2.0 * PI * 3100.0 * lt) * 0.22 +
                            sin(2.0 * PI * 640.0 * lt) * 0.33
                    ) * latchEnv
            }

            val sample = (seatTone + latchTone) * fadeIn * fadeOut
            out[i] = floatToPcm16(sample * 0.85)
        }
        return out
    }

    private fun generateChimeSamples(ascending: Boolean): ShortArray {
        val durationSec = if (ascending) 0.130 else 0.110
        val count = (SAMPLE_RATE * durationSec).toInt()
        val splitIndex = (count * 0.44).toInt()
        val f1 = if (ascending) 659.25 else 587.33 // E5 or D5
        val f2 = if (ascending) 987.77 else 440.00 // B5 or A4
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val fadeIn = smoothFadeIn(i, 65)
            val fadeOut = smoothFadeOut(i, count, 260)

            val env1 = exp(-t * 26.0)
            val note1 = (sin(2.0 * PI * f1 * t) * 0.72 + sin(2.0 * PI * f1 * 2.0 * t) * 0.12) * env1

            var note2 = 0.0
            if (i >= splitIndex) {
                val t2 = (i - splitIndex).toDouble() / SAMPLE_RATE
                val in2 = smoothFadeIn(i - splitIndex, 55)
                val env2 = exp(-t2 * 24.0) * in2
                note2 = (sin(2.0 * PI * f2 * t2) * 0.78 + sin(2.0 * PI * f2 * 2.0 * t2) * 0.10) * env2
            }

            val sample = (note1 * 0.58 + note2 * 0.65) * fadeIn * fadeOut
            out[i] = floatToPcm16(sample * 0.75)
        }
        return out
    }

    private fun generateMenuPopSamples(): ShortArray {
        val durationSec = 0.070
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val t = i.toDouble() / SAMPLE_RATE
            val fadeIn = smoothFadeIn(i, 50)
            val fadeOut = smoothFadeOut(i, count, 220)
            val freq = 340.0 + 440.0 * (1.0 - exp(-progress * 4.5))
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-t * 42.0) * fadeIn * fadeOut
            val sample = (sin(phase) * 0.75 + sin(phase * 1.5) * 0.14) * env
            out[i] = floatToPcm16(sample * 0.72)
        }
        return out
    }

    private fun smoothFadeIn(
        index: Int,
        rampSamples: Int,
    ): Double {
        if (index >= rampSamples || rampSamples <= 0) return 1.0
        val ratio = index.toDouble() / rampSamples
        return 0.5 - 0.5 * kotlin.math.cos(PI * ratio)
    }

    private fun smoothFadeOut(
        index: Int,
        totalSamples: Int,
        rampSamples: Int,
    ): Double {
        val remaining = totalSamples - 1 - index
        if (remaining >= rampSamples || rampSamples <= 0) return 1.0
        val ratio = remaining.coerceAtLeast(0).toDouble() / rampSamples
        return 0.5 - 0.5 * kotlin.math.cos(PI * ratio)
    }

    private fun floatToPcm16(value: Double): Short {
        return (value.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
    }

    private fun writeWavFileAtomically(
        target: File,
        samples: ShortArray,
    ) {
        val dataSize = samples.size * 2
        val totalDataLen = 36 + dataSize
        val byteRate = SAMPLE_RATE * 2
        val header =
            ByteBuffer.allocate(WAV_HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray(Charsets.US_ASCII))
                putInt(totalDataLen)
                put("WAVE".toByteArray(Charsets.US_ASCII))
                put("fmt ".toByteArray(Charsets.US_ASCII))
                putInt(16) // PCM chunk size
                putShort(1) // PCM format
                putShort(1) // Mono
                putInt(SAMPLE_RATE)
                putInt(byteRate)
                putShort(2) // Block align
                putShort(16) // Bits per sample
                put("data".toByteArray(Charsets.US_ASCII))
                putInt(dataSize)
            }

        val outStream = ByteArrayOutputStream(WAV_HEADER_BYTES + dataSize)
        outStream.write(header.array())
        val pcmBuffer = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { pcmBuffer.putShort(it) }
        outStream.write(pcmBuffer.array())

        val parent = target.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeBytes(outStream.toByteArray())
        if (!tmp.renameTo(target)) {
            target.writeBytes(outStream.toByteArray())
            tmp.delete()
        }
    }

    private fun updatePreferences(transform: (UiExperiencePreferences) -> UiExperiencePreferences) {
        val updated = transform(_preferences.value)
        _preferences.value = updated
        writePreferencesToDisk(updated)
    }

    private fun readPreferencesFromDisk(): UiExperiencePreferences {
        return runCatching {
            val file = prefsFile
            if (!file.exists()) return UiExperiencePreferences()
            val raw = file.readText()
            if (raw.isBlank()) return UiExperiencePreferences()
            json.decodeFromString<UiExperiencePreferences>(raw)
        }.getOrElse {
            UiExperiencePreferences()
        }
    }

    private fun writePreferencesToDisk(prefs: UiExperiencePreferences) {
        runCatching {
            val file = prefsFile
            file.parentFile?.mkdirs()
            val encoded = json.encodeToString(prefs)
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(encoded)
            if (!tmp.renameTo(file)) {
                file.writeText(encoded)
                tmp.delete()
            }
        }.onFailure { error ->
            Timber.w(error, "Unable to persist UI experience preferences")
        }
    }

    companion object {
        private const val PREFS_DIR = "ui_prefs"
        private const val PREFS_FILE = "ux_preferences.json"
        private const val SFX_CACHE_DIR = "ui_sfx"
        private const val SAMPLE_RATE = 22050
        private const val WAV_HEADER_BYTES = 44
    }
}
