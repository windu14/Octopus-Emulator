package com.swordfish.lemuroid.lib.core

import android.content.SharedPreferences
import com.swordfish.lemuroid.lib.library.SystemCoreConfig
import com.swordfish.lemuroid.lib.library.SystemID
import dagger.Lazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.InvalidParameterException

class CoreVariablesManager(private val sharedPreferences: Lazy<SharedPreferences>) {
    suspend fun getOptionsForCore(
        systemID: SystemID,
        systemCoreConfig: SystemCoreConfig,
    ): List<CoreVariable> {
        val defaultMap = convertCoreVariablesToMap(systemCoreConfig.defaultSettings)
        val customMap = convertCoreVariablesToMap(retrieveCustomCoreVariables(systemID, systemCoreConfig))
        val merged = (defaultMap + customMap).toMutableMap()

        if (systemID == SystemID.NDS) {
            val activeLayout =
                customMap[KEY_MELONDS_SCREEN_LAYOUT_1]
                    ?: customMap[KEY_MELONDS_SCREEN_LAYOUT]
            if (!activeLayout.isNullOrBlank()) {
                merged[KEY_MELONDS_SCREEN_LAYOUT_1] = activeLayout
                merged[KEY_MELONDS_SCREEN_LAYOUT] = activeLayout
            }
        }

        return convertMapToCoreVariables(merged)
    }

    private fun convertMapToCoreVariables(variablesMap: Map<String, String>): List<CoreVariable> {
        return variablesMap.entries.map { CoreVariable(it.key, it.value) }
    }

    private fun convertCoreVariablesToMap(coreVariables: List<CoreVariable>): Map<String, String> {
        return coreVariables.associate { it.key to it.value }
    }

    private suspend fun retrieveCustomCoreVariables(
        systemID: SystemID,
        systemCoreConfig: SystemCoreConfig,
    ): List<CoreVariable> =
        withContext(Dispatchers.IO) {
            val exposedKeys = systemCoreConfig.exposedSettings
            val exposedAdvancedKeys = systemCoreConfig.exposedAdvancedSettings

            val requestedKeys =
                (exposedKeys + exposedAdvancedKeys).map { it.key }
                    .map { computeSharedPreferenceKey(it, systemID.dbname) }

            sharedPreferences.get().all.filter { it.key in requestedKeys }
                .mapNotNull { (key, value) ->
                    val nonNullValue = value ?: return@mapNotNull null
                    val result =
                        when (nonNullValue) {
                            is Boolean -> if (nonNullValue) "enabled" else "disabled"
                            is String -> nonNullValue
                            else -> throw InvalidParameterException("Invalid setting in SharedPreferences")
                        }
                    CoreVariable(computeOriginalKey(key, systemID.dbname), result)
                }
        }

    companion object {
        private const val RETRO_OPTION_PREFIX = "cv"
        const val KEY_MELONDS_SCREEN_LAYOUT = "melonds_screen_layout"
        const val KEY_MELONDS_SCREEN_LAYOUT_1 = "melonds_screen_layout1"

        fun computeSharedPreferenceKey(
            retroVariableName: String,
            systemID: String,
        ): String {
            return "${computeSharedPreferencesPrefix(systemID)}$retroVariableName"
        }

        fun computeOriginalKey(
            sharedPreferencesKey: String,
            systemID: String,
        ): String {
            return sharedPreferencesKey.replace(computeSharedPreferencesPrefix(systemID), "")
        }

        private fun computeSharedPreferencesPrefix(systemID: String): String {
            return "${RETRO_OPTION_PREFIX}_${systemID}_"
        }
    }
}
