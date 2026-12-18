package com.swordfish.lemuroid.app.shared.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.view.KeyEvent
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
import kotlin.math.tanh
import kotlin.random.Random

@Serializable
data class UiExperiencePreferences(
    val cartridgeAnimationEnabled: Boolean = true,
    val uiSoundsEnabled: Boolean = true,
    val uiSoundsVolume: Float = DEFAULT_UI_SOUND_VOLUME,
    val mechanicalClicksEnabled: Boolean = true,
    val mechanicalClicksVolume: Float = DEFAULT_MECH_CLICK_VOLUME,
) {
    val clampedVolume: Float
        get() = uiSoundsVolume.coerceIn(0f, 1f)

    val clampedMechanicalVolume: Float
        get() = mechanicalClicksVolume.coerceIn(0f, 1f)

    companion object {
        const val DEFAULT_UI_SOUND_VOLUME = 0.35f
        const val DEFAULT_MECH_CLICK_VOLUME = 0.58f
    }
}

enum class UiSoundEffect(
    val fileName: String,
    val isMechanical: Boolean = false,
) {
    UI_TICK("ui_tick.wav"),
    CARTRIDGE_SNAP("ui_cartridge_snap.wav"),
    CHIME_ON("ui_chime_on.wav"),
    CHIME_OFF("ui_chime_off.wav"),
    MENU_POP("ui_menu_pop.wav"),
    MECH_FACE_DOWN("mech_face_down_v2.wav", isMechanical = true),
    MECH_DPAD_TICK("mech_dpad_tick_v2.wav", isMechanical = true),
    MECH_SHOULDER_CLICK("mech_shoulder_click_v2.wav", isMechanical = true),
    MECH_KEY_UP("mech_key_up_v2.wav", isMechanical = true),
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
    private var uiSoundPool: SoundPool? = null

    @Volatile
    private var mechSoundPool: SoundPool? = null
    private val soundIds = ConcurrentHashMap<UiSoundEffect, Int>()
    private val loadedUiSoundIds = ConcurrentHashMap.newKeySet<Int>()
    private val loadedMechSoundIds = ConcurrentHashMap.newKeySet<Int>()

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

    fun setMechanicalClicksEnabled(enabled: Boolean) {
        updatePreferences { it.copy(mechanicalClicksEnabled = enabled) }
        if (enabled) {
            ensureInitializedAsync()
        }
    }

    fun setMechanicalClicksVolume(volume: Float) {
        updatePreferences { it.copy(mechanicalClicksVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setGameplayFocusActive(active: Boolean) {
        gameplayFocusActive.set(active)
    }

    fun playTick() {
        if (gameplayFocusActive.get()) return
        playUiInternal(UiSoundEffect.UI_TICK, volumeScale = 0.72f)
    }

    fun playCartridgeSnap() {
        playUiInternal(UiSoundEffect.CARTRIDGE_SNAP, volumeScale = 1.0f)
    }

    fun playChimeOn() {
        playUiInternal(UiSoundEffect.CHIME_ON, volumeScale = 0.88f)
    }

    fun playChimeOff() {
        playUiInternal(UiSoundEffect.CHIME_OFF, volumeScale = 0.84f)
    }

    fun playMenuPop() {
        playUiInternal(UiSoundEffect.MENU_POP, volumeScale = 0.82f)
    }

    fun playMechFaceDown() {
        playMechanicalInternal(UiSoundEffect.MECH_FACE_DOWN, volumeScale = 0.92f)
    }

    fun playMechDpadTick() {
        playMechanicalInternal(UiSoundEffect.MECH_DPAD_TICK, volumeScale = 0.80f)
    }

    fun playMechShoulderClick() {
        playMechanicalInternal(UiSoundEffect.MECH_SHOULDER_CLICK, volumeScale = 0.95f)
    }

    fun playMechKeyUp() {
        playMechanicalInternal(UiSoundEffect.MECH_KEY_UP, volumeScale = 0.30f)
    }

    fun playMechButtonDown(keyCode: Int) {
        when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_L1,
            KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_BUTTON_L2,
            KeyEvent.KEYCODE_BUTTON_R2,
            -> playMechShoulderClick()

            else -> playMechFaceDown()
        }
    }

    fun release() {
        released.set(true)
        initialized.set(false)
        loadedUiSoundIds.clear()
        loadedMechSoundIds.clear()
        soundIds.clear()
        runCatching { uiSoundPool?.release() }
        runCatching { mechSoundPool?.release() }
        uiSoundPool = null
        mechSoundPool = null
    }

    private fun playUiInternal(
        effect: UiSoundEffect,
        volumeScale: Float,
    ) {
        val currentPrefs = _preferences.value
        if (!currentPrefs.uiSoundsEnabled) return
        if (!isRingerAudible()) return
        val effectiveVolume = (currentPrefs.clampedVolume * volumeScale).coerceIn(0f, 1f)
        if (effectiveVolume <= 0.005f) return
        playSoundPoolSample(effect, effectiveVolume, rate = 1.0f)
    }

    private fun playMechanicalInternal(
        effect: UiSoundEffect,
        volumeScale: Float,
    ) {
        val currentPrefs = _preferences.value
        if (!currentPrefs.mechanicalClicksEnabled) return
        val effectiveVolume = (currentPrefs.clampedMechanicalVolume * volumeScale).coerceIn(0f, 1f)
        if (effectiveVolume <= 0.005f) return
        val pitchVariation = MECH_PITCH_MIN + Random.nextFloat() * (MECH_PITCH_MAX - MECH_PITCH_MIN)
        playSoundPoolSample(effect, effectiveVolume, rate = pitchVariation)
    }

    private fun playSoundPoolSample(
        effect: UiSoundEffect,
        volume: Float,
        rate: Float,
    ) {
        ensureInitializedAsync()
        val pool = if (effect.isMechanical) mechSoundPool else uiSoundPool
        val loadedSet = if (effect.isMechanical) loadedMechSoundIds else loadedUiSoundIds
        if (pool == null) return
        val soundId = soundIds[effect] ?: return
        if (!loadedSet.contains(soundId)) return

        runCatching {
            pool.play(soundId, volume, volume, 1, 0, rate)
        }.onFailure { error ->
            Timber.w(error, "Unable to play sound effect %s", effect.name)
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
                    Timber.w(error, "Failed to initialize procedural SoundPool")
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

        val uiAttrs =
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

        val uiPool =
            SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(uiAttrs)
                .build()
        uiPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedUiSoundIds.add(sampleId)
            }
        }

        val mechAttrs =
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

        val mechPool =
            SoundPool.Builder()
                .setMaxStreams(SOUND_POOL_MAX_STREAMS)
                .setAudioAttributes(mechAttrs)
                .build()
        mechPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedMechSoundIds.add(sampleId)
            }
        }

        uiSoundPool = uiPool
        mechSoundPool = mechPool
        UiSoundEffect.entries.forEach { effect ->
            val file = File(dir, effect.fileName)
            if (file.exists()) {
                val targetPool = if (effect.isMechanical) mechPool else uiPool
                val id = targetPool.load(file.absolutePath, 1)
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
            UiSoundEffect.MECH_FACE_DOWN -> generateMechFaceDownSamples()
            UiSoundEffect.MECH_DPAD_TICK -> generateMechDpadTickSamples()
            UiSoundEffect.MECH_SHOULDER_CLICK -> generateMechShoulderClickSamples()
            UiSoundEffect.MECH_KEY_UP -> generateMechKeyUpSamples()
        }
    }

    /**
     * Face / system tactile switch press (~22 ms):
     * crisp ~2.4 kHz micro-switch impulse (3 ms) + warm damped ~320 Hz housing thock (18 ms).
     */
    private fun generateMechFaceDownSamples(): ShortArray {
        val durationSec = 0.022
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val fadeIn = smoothFadeIn(i, 12)
            val fadeOut = smoothFadeOut(i, count, 80)

            val clickEnv = exp(-t * 780.0)
            val clickTransient =
                (sin(2.0 * PI * 2400.0 * t) * 0.62 + sin(2.0 * PI * 4250.0 * t) * 0.24) * clickEnv

            val thockEnv = exp(-t * 175.0)
            val thockFreq = 320.0 + 75.0 * exp(-t * 280.0)
            val housingThock =
                (sin(2.0 * PI * thockFreq * t) * 0.68 + sin(2.0 * PI * 640.0 * t) * 0.16) * thockEnv

            val sample = tanh((clickTransient + housingThock) * 1.35) * fadeIn * fadeOut
            out[i] = floatToPcm16(sample * 0.94)
        }
        return out
    }

    /**
     * D-Pad crisp directional rocker tick (~14 ms):
     * lighter drier micro-click (~1.9 kHz) + compact ~420 Hz tactile snap.
     */
    private fun generateMechDpadTickSamples(): ShortArray {
        val durationSec = 0.014
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val fadeIn = smoothFadeIn(i, 10)
            val fadeOut = smoothFadeOut(i, count, 58)

            val snapEnv = exp(-t * 920.0)
            val snapTransient =
                (sin(2.0 * PI * 1900.0 * t) * 0.62 + sin(2.0 * PI * 3600.0 * t) * 0.25) * snapEnv

            val bodyEnv = exp(-t * 240.0)
            val bodyThock = sin(2.0 * PI * 420.0 * t) * 0.56 * bodyEnv

            val sample = tanh((snapTransient + bodyThock) * 1.25) * fadeIn * fadeOut
            out[i] = floatToPcm16(sample * 0.90)
        }
        return out
    }

    /**
     * Shoulder bumper L1/R1 tactile click (~24 ms):
     * deeper ~1.6 kHz actuator snap + warmer ~260 Hz chassis resonance.
     */
    private fun generateMechShoulderClickSamples(): ShortArray {
        val durationSec = 0.024
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val fadeIn = smoothFadeIn(i, 14)
            val fadeOut = smoothFadeOut(i, count, 88)

            val snapEnv = exp(-t * 680.0)
            val actuatorClick =
                (sin(2.0 * PI * 1600.0 * t) * 0.62 + sin(2.0 * PI * 3100.0 * t) * 0.25) * snapEnv

            val bodyEnv = exp(-t * 145.0)
            val bodyFreq = 260.0 + 55.0 * exp(-t * 220.0)
            val deepThock =
                (sin(2.0 * PI * bodyFreq * t) * 0.78 + sin(2.0 * PI * 520.0 * t) * 0.18) * bodyEnv

            val sample = tanh((actuatorClick + deepThock) * 1.35) * fadeIn * fadeOut
            out[i] = floatToPcm16(sample * 0.95)
        }
        return out
    }

    /**
     * Subtle mechanical key-up release (~10 ms):
     * soft high-frequency top-out return click so fast combos feel tactile without fatigue.
     */
    private fun generateMechKeyUpSamples(): ShortArray {
        val durationSec = 0.010
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val fadeIn = smoothFadeIn(i, 8)
            val fadeOut = smoothFadeOut(i, count, 48)

            val upEnv = exp(-t * 1100.0)
            val topOut =
                (sin(2.0 * PI * 2750.0 * t) * 0.54 + sin(2.0 * PI * 540.0 * t) * 0.38) * upEnv

            val sample = tanh(topOut * 1.15) * fadeIn * fadeOut
            out[i] = floatToPcm16(sample * 0.80)
        }
        return out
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
        private const val SOUND_POOL_MAX_STREAMS = 8
        private const val MECH_PITCH_MIN = 0.97f
        private const val MECH_PITCH_MAX = 1.03f
    }
}
