package com.swordfish.lemuroid.app.shared.settings

import android.content.Context
import android.content.SharedPreferences
import com.octopus.emulator.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val prefValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    ;

    companion object {
        fun fromPrefValue(value: String?): ThemeMode {
            return entries.firstOrNull { it.prefValue == value } ?: SYSTEM
        }
    }
}

data class ThemeSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
) {
    fun resolveDarkTheme(isSystemDark: Boolean): Boolean {
        return when (themeMode) {
            ThemeMode.SYSTEM -> isSystemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    }
}

class ThemePreferencesManager(
    context: Context,
    private val sharedPreferences: SharedPreferences,
) {
    private val themeModeKey = context.getString(R.string.pref_key_theme_mode)
    private val dynamicColorKey = context.getString(R.string.pref_key_dynamic_color)

    private val _settings = MutableStateFlow(readCurrentSettings())
    val settings: StateFlow<ThemeSettings> = _settings.asStateFlow()

    private val preferenceChangeListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == themeModeKey || key == dynamicColorKey) {
                _settings.value = readCurrentSettings()
            }
        }

    init {
        sharedPreferences.registerOnSharedPreferenceChangeListener(preferenceChangeListener)
    }

    private fun readCurrentSettings(): ThemeSettings {
        val mode = ThemeMode.fromPrefValue(sharedPreferences.getString(themeModeKey, ThemeMode.SYSTEM.prefValue))
        val dynamic = sharedPreferences.getBoolean(dynamicColorKey, true)
        return ThemeSettings(themeMode = mode, dynamicColor = dynamic)
    }

    fun setThemeMode(mode: ThemeMode) {
        sharedPreferences.edit()
            .putString(themeModeKey, mode.prefValue)
            .apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setDarkModeQuickToggle(darkEnabled: Boolean) {
        setThemeMode(if (darkEnabled) ThemeMode.DARK else ThemeMode.LIGHT)
    }

    fun setDynamicColor(enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean(dynamicColorKey, enabled)
            .apply()
        _settings.value = _settings.value.copy(dynamicColor = enabled)
    }
}
