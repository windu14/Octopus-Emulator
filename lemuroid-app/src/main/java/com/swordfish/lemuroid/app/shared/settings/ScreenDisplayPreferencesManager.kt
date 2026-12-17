package com.swordfish.lemuroid.app.shared.settings

import android.content.Context
import android.content.SharedPreferences
import com.octopus.emulator.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ScreenSizePreset(val prefValue: String) {
    FIT("fit"),
    FULL_WIDTH("full_width"),
    CUSTOM("custom"),
    ;

    companion object {
        fun fromPrefValue(value: String?): ScreenSizePreset {
            return entries.firstOrNull { it.prefValue == value } ?: FIT
        }
    }
}

enum class ScreenPositionPreset {
    TOP,
    CENTER,
    BOTTOM,
}

enum class ScreenFrameStyle(val prefValue: String) {
    NONE("none"),
    MINIMAL("minimal"),
    RETRO_HANDHELD("retro_handheld"),
    ARCADE_CURVED("arcade_curved"),
    ;

    companion object {
        fun fromPrefValue(value: String?): ScreenFrameStyle {
            return entries.firstOrNull { it.prefValue == value } ?: NONE
        }
    }
}

data class ScreenDisplaySettings(
    val sizePreset: ScreenSizePreset = ScreenSizePreset.FIT,
    val scalePercent: Int = DEFAULT_SCALE_PERCENT,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val frameStyle: ScreenFrameStyle = ScreenFrameStyle.NONE,
    val frameThicknessDp: Int = DEFAULT_FRAME_THICKNESS_DP,
    val frameOpacity: Float = DEFAULT_FRAME_OPACITY,
) {
    val effectiveScaleFraction: Float
        get() =
            when (sizePreset) {
                ScreenSizePreset.FIT -> 0.94f
                ScreenSizePreset.FULL_WIDTH -> 1.0f
                ScreenSizePreset.CUSTOM -> (scalePercent.coerceIn(MIN_SCALE_PERCENT, MAX_SCALE_PERCENT)) / 100f
            }

    val clampedOffsetX: Float
        get() = offsetX.coerceIn(-1f, 1f)

    val clampedOffsetY: Float
        get() = offsetY.coerceIn(-1f, 1f)

    val clampedFrameThicknessDp: Int
        get() = frameThicknessDp.coerceIn(MIN_FRAME_THICKNESS_DP, MAX_FRAME_THICKNESS_DP)

    val clampedFrameOpacity: Float
        get() = frameOpacity.coerceIn(MIN_FRAME_OPACITY, MAX_FRAME_OPACITY)

    companion object {
        const val MIN_SCALE_PERCENT = 60
        const val MAX_SCALE_PERCENT = 100
        const val DEFAULT_SCALE_PERCENT = 94
        const val MIN_FRAME_THICKNESS_DP = 2
        const val MAX_FRAME_THICKNESS_DP = 14
        const val DEFAULT_FRAME_THICKNESS_DP = 6
        const val MIN_FRAME_OPACITY = 0.2f
        const val MAX_FRAME_OPACITY = 1.0f
        const val DEFAULT_FRAME_OPACITY = 0.85f
    }
}

class ScreenDisplayPreferencesManager(
    context: Context,
    private val sharedPreferences: SharedPreferences,
) {
    private val sizePresetKey = context.getString(R.string.pref_key_screen_size_preset)
    private val scalePercentKey = context.getString(R.string.pref_key_screen_scale_percent)
    private val offsetXKey = context.getString(R.string.pref_key_screen_offset_x)
    private val offsetYKey = context.getString(R.string.pref_key_screen_offset_y)
    private val frameStyleKey = context.getString(R.string.pref_key_screen_frame_style)
    private val frameThicknessKey = context.getString(R.string.pref_key_screen_frame_thickness)
    private val frameOpacityKey = context.getString(R.string.pref_key_screen_frame_opacity)

    private val managedKeys =
        setOf(
            sizePresetKey,
            scalePercentKey,
            offsetXKey,
            offsetYKey,
            frameStyleKey,
            frameThicknessKey,
            frameOpacityKey,
        )

    private val _settings = MutableStateFlow(readCurrentSettings())
    val settings: StateFlow<ScreenDisplaySettings> = _settings.asStateFlow()

    private val preferenceChangeListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key in managedKeys) {
                _settings.value = readCurrentSettings()
            }
        }

    init {
        sharedPreferences.registerOnSharedPreferenceChangeListener(preferenceChangeListener)
    }

    fun reload(): ScreenDisplaySettings {
        val loaded = readCurrentSettings()
        _settings.value = loaded
        return loaded
    }

    private fun readCurrentSettings(): ScreenDisplaySettings {
        val preset =
            ScreenSizePreset.fromPrefValue(
                sharedPreferences.getString(sizePresetKey, ScreenSizePreset.FIT.prefValue),
            )
        val scalePercent =
            sharedPreferences
                .getInt(scalePercentKey, ScreenDisplaySettings.DEFAULT_SCALE_PERCENT)
                .coerceIn(ScreenDisplaySettings.MIN_SCALE_PERCENT, ScreenDisplaySettings.MAX_SCALE_PERCENT)
        val offsetX = sharedPreferences.getFloat(offsetXKey, 0f).coerceIn(-1f, 1f)
        val offsetY = sharedPreferences.getFloat(offsetYKey, 0f).coerceIn(-1f, 1f)
        val frameStyle =
            ScreenFrameStyle.fromPrefValue(
                sharedPreferences.getString(frameStyleKey, ScreenFrameStyle.NONE.prefValue),
            )
        val frameThickness =
            sharedPreferences
                .getInt(frameThicknessKey, ScreenDisplaySettings.DEFAULT_FRAME_THICKNESS_DP)
                .coerceIn(
                    ScreenDisplaySettings.MIN_FRAME_THICKNESS_DP,
                    ScreenDisplaySettings.MAX_FRAME_THICKNESS_DP,
                )
        val frameOpacity =
            sharedPreferences
                .getFloat(frameOpacityKey, ScreenDisplaySettings.DEFAULT_FRAME_OPACITY)
                .coerceIn(
                    ScreenDisplaySettings.MIN_FRAME_OPACITY,
                    ScreenDisplaySettings.MAX_FRAME_OPACITY,
                )

        return ScreenDisplaySettings(
            sizePreset = preset,
            scalePercent = scalePercent,
            offsetX = offsetX,
            offsetY = offsetY,
            frameStyle = frameStyle,
            frameThicknessDp = frameThickness,
            frameOpacity = frameOpacity,
        )
    }

    fun setSizePreset(preset: ScreenSizePreset) {
        val targetScale =
            when (preset) {
                ScreenSizePreset.FIT -> 94
                ScreenSizePreset.FULL_WIDTH -> 100
                ScreenSizePreset.CUSTOM -> _settings.value.scalePercent
            }
        sharedPreferences.edit()
            .putString(sizePresetKey, preset.prefValue)
            .putInt(scalePercentKey, targetScale)
            .apply()
        _settings.value =
            _settings.value.copy(
                sizePreset = preset,
                scalePercent = targetScale,
            )
    }

    fun setScalePercent(scalePercent: Int) {
        val clamped =
            scalePercent.coerceIn(
                ScreenDisplaySettings.MIN_SCALE_PERCENT,
                ScreenDisplaySettings.MAX_SCALE_PERCENT,
            )
        sharedPreferences.edit()
            .putString(sizePresetKey, ScreenSizePreset.CUSTOM.prefValue)
            .putInt(scalePercentKey, clamped)
            .apply()
        _settings.value =
            _settings.value.copy(
                sizePreset = ScreenSizePreset.CUSTOM,
                scalePercent = clamped,
            )
    }

    fun setPositionPreset(preset: ScreenPositionPreset) {
        val targetY =
            when (preset) {
                ScreenPositionPreset.TOP -> -0.85f
                ScreenPositionPreset.CENTER -> 0f
                ScreenPositionPreset.BOTTOM -> 0.85f
            }
        sharedPreferences.edit()
            .putFloat(offsetXKey, 0f)
            .putFloat(offsetYKey, targetY)
            .apply()
        _settings.value = _settings.value.copy(offsetX = 0f, offsetY = targetY)
    }

    fun setOffsetX(offsetX: Float) {
        val clamped = offsetX.coerceIn(-1f, 1f)
        sharedPreferences.edit()
            .putFloat(offsetXKey, clamped)
            .apply()
        _settings.value = _settings.value.copy(offsetX = clamped)
    }

    fun setOffsetY(offsetY: Float) {
        val clamped = offsetY.coerceIn(-1f, 1f)
        sharedPreferences.edit()
            .putFloat(offsetYKey, clamped)
            .apply()
        _settings.value = _settings.value.copy(offsetY = clamped)
    }

    fun resetPosition() {
        sharedPreferences.edit()
            .putFloat(offsetXKey, 0f)
            .putFloat(offsetYKey, 0f)
            .apply()
        _settings.value = _settings.value.copy(offsetX = 0f, offsetY = 0f)
    }

    fun setFrameStyle(style: ScreenFrameStyle) {
        sharedPreferences.edit()
            .putString(frameStyleKey, style.prefValue)
            .apply()
        _settings.value = _settings.value.copy(frameStyle = style)
    }

    fun setFrameThicknessDp(thicknessDp: Int) {
        val clamped =
            thicknessDp.coerceIn(
                ScreenDisplaySettings.MIN_FRAME_THICKNESS_DP,
                ScreenDisplaySettings.MAX_FRAME_THICKNESS_DP,
            )
        sharedPreferences.edit()
            .putInt(frameThicknessKey, clamped)
            .apply()
        _settings.value = _settings.value.copy(frameThicknessDp = clamped)
    }

    fun setFrameOpacity(opacity: Float) {
        val clamped =
            opacity.coerceIn(
                ScreenDisplaySettings.MIN_FRAME_OPACITY,
                ScreenDisplaySettings.MAX_FRAME_OPACITY,
            )
        sharedPreferences.edit()
            .putFloat(frameOpacityKey, clamped)
            .apply()
        _settings.value = _settings.value.copy(frameOpacity = clamped)
    }
}
