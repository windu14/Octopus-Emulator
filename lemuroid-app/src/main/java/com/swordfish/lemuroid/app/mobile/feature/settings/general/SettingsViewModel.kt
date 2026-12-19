package com.swordfish.lemuroid.app.mobile.feature.settings.general

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fredporciuncula.flow.preferences.FlowSharedPreferences
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.shared.audio.UiExperiencePreferences
import com.swordfish.lemuroid.app.shared.audio.UiSoundManager
import com.swordfish.lemuroid.app.shared.covers.ThrottleFailedThumbnailsInterceptor
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor
import com.swordfish.lemuroid.app.shared.settings.FloatingBarSkinPreset
import com.swordfish.lemuroid.app.shared.settings.SettingsInteractor
import com.swordfish.lemuroid.app.shared.settings.ThemeMode
import com.swordfish.lemuroid.app.shared.settings.ThemePreferencesManager
import com.swordfish.lemuroid.app.shared.settings.ThemeSettings
import com.swordfish.lemuroid.app.shared.shaders.CustomShaderFile
import com.swordfish.lemuroid.app.shared.shaders.CustomShaderManager
import com.swordfish.lemuroid.app.shared.shaders.ShaderImportResult
import com.swordfish.lemuroid.app.shared.skins.ControllerSkinProfile
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinConfig
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinManager
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinPresets
import com.swordfish.lemuroid.app.shared.skins.NormalizedRect
import com.swordfish.lemuroid.app.shared.skins.SkinButtonLayout
import com.swordfish.lemuroid.app.shared.skins.SkinImportResult
import com.swordfish.lemuroid.app.shared.skins.SkinScreenScaleMode
import com.swordfish.lemuroid.app.shared.skins.SystemSkinLibrary
import com.swordfish.lemuroid.app.shared.status.RuntimeStatusTracker
import com.swordfish.lemuroid.lib.library.LemuroidLibrary
import com.swordfish.lemuroid.lib.savesync.SaveSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val appContext: Context,
    private val settingsInteractor: SettingsInteractor,
    private val lemuroidLibrary: LemuroidLibrary,
    saveSyncManager: SaveSyncManager,
    sharedPreferences: FlowSharedPreferences,
    private val themePreferencesManager: ThemePreferencesManager,
    private val customShaderManager: CustomShaderManager,
    private val runtimeStatusTracker: RuntimeStatusTracker,
    private val gamepadSkinManager: GamepadSkinManager,
    private val uiSoundManager: UiSoundManager,
) : ViewModel() {
    class Factory(
        private val context: Context,
        private val settingsInteractor: SettingsInteractor,
        private val lemuroidLibrary: LemuroidLibrary,
        private val saveSyncManager: SaveSyncManager,
        private val sharedPreferences: FlowSharedPreferences,
        private val themePreferencesManager: ThemePreferencesManager,
        private val customShaderManager: CustomShaderManager,
        private val runtimeStatusTracker: RuntimeStatusTracker,
        private val gamepadSkinManager: GamepadSkinManager,
        private val uiSoundManager: UiSoundManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                context,
                settingsInteractor,
                lemuroidLibrary,
                saveSyncManager,
                sharedPreferences,
                themePreferencesManager,
                customShaderManager,
                runtimeStatusTracker,
                gamepadSkinManager,
                uiSoundManager,
            ) as T
        }
    }

    data class State(
        val currentDirectory: String = "",
        val isSaveSyncSupported: Boolean = false,
    )

    data class ShaderUiState(
        val activeFolderPath: String = "",
        val activeFolderShortName: String = "",
        val isUsingCustomFolder: Boolean = false,
        val selectedFilterValue: String = CustomShaderManager.DEFAULT_FILTER,
        val customShaders: List<CustomShaderFile> = emptyList(),
        val isScanningShaders: Boolean = false,
    )

    val indexingInProgress = PendingOperationsMonitor(appContext).anyLibraryOperationInProgress()

    val directoryScanInProgress = PendingOperationsMonitor(appContext).isDirectoryScanInProgress()

    val themeSettings: StateFlow<ThemeSettings> = themePreferencesManager.settings

    val uiExperiencePreferences: StateFlow<UiExperiencePreferences> = uiSoundManager.preferences

    val skinLibraries: StateFlow<Map<String, SystemSkinLibrary>> = gamepadSkinManager.libraries

    val isAnyCustomSkinActive: StateFlow<Boolean> =
        gamepadSkinManager.libraries
            .map {
                GamepadSkinPresets.supportedSystems().any { systemId ->
                    gamepadSkinManager.getActiveCustomSkinOrNull(systemId) != null
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue =
                    GamepadSkinPresets.supportedSystems().any { systemId ->
                        gamepadSkinManager.getActiveCustomSkinOrNull(systemId) != null
                    },
            )

    private val _selectedSkinSystemId = MutableStateFlow(GamepadSkinConfig.SYSTEM_GBA)
    val selectedSkinSystemId: StateFlow<String> = _selectedSkinSystemId.asStateFlow()

    private val _isImportingSkin = MutableStateFlow(false)
    val isImportingSkin: StateFlow<Boolean> = _isImportingSkin.asStateFlow()

    private val _isRefreshingCovers = MutableStateFlow(false)
    val isRefreshingCovers: StateFlow<Boolean> = _isRefreshingCovers.asStateFlow()

    private val _shaderUiState =
        MutableStateFlow(
            ShaderUiState(
                activeFolderPath = customShaderManager.getActiveFolderDisplayPath(),
                activeFolderShortName = customShaderManager.getActiveFolderShortName(),
                isUsingCustomFolder = customShaderManager.isUsingCustomFolder(),
                selectedFilterValue = customShaderManager.selectedFilter.value,
            ),
        )
    val shaderUiState: StateFlow<ShaderUiState> = _shaderUiState.asStateFlow()

    val uiState =
        sharedPreferences.getString(appContext.getString(com.swordfish.lemuroid.lib.R.string.pref_key_extenral_folder))
            .asFlow()
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.Lazily, "")
            .map { State(it, saveSyncManager.isSupported()) }

    init {
        viewModelScope.launch {
            customShaderManager.selectedFilter.collect { filterValue ->
                _shaderUiState.update { it.copy(selectedFilterValue = filterValue) }
            }
        }
        refreshShaders()
    }

    fun setThemeMode(mode: ThemeMode) {
        uiSoundManager.playTick()
        themePreferencesManager.setThemeMode(mode)
    }

    fun setDynamicColor(enabled: Boolean) {
        uiSoundManager.playTick()
        themePreferencesManager.setDynamicColor(enabled)
    }

    fun setFloatingBarSkin(skin: FloatingBarSkinPreset) {
        uiSoundManager.playTick()
        themePreferencesManager.setFloatingBarSkin(skin)
    }

    fun playUiTick() {
        uiSoundManager.playTick()
    }

    fun setCartridgeAnimationEnabled(enabled: Boolean) {
        uiSoundManager.playTick()
        uiSoundManager.setCartridgeAnimationEnabled(enabled)
    }

    fun setUiSoundsEnabled(enabled: Boolean) {
        uiSoundManager.setUiSoundsEnabled(enabled)
        if (enabled) {
            uiSoundManager.playTick()
        }
    }

    fun setUiSoundsVolume(volume: Float) {
        uiSoundManager.setUiSoundsVolume(volume)
    }

    fun setMechanicalClicksEnabled(enabled: Boolean) {
        uiSoundManager.setMechanicalClicksEnabled(enabled)
        if (enabled) {
            uiSoundManager.playMechFaceDown()
        }
    }

    fun setMechanicalClicksVolume(volume: Float) {
        uiSoundManager.setMechanicalClicksVolume(volume)
    }

    fun playMechClickPreview() {
        uiSoundManager.playMechFaceDown()
    }

    fun selectSkinSystem(systemId: String) {
        uiSoundManager.playTick()
        _selectedSkinSystemId.value = systemId
    }

    fun getSkinLibrary(systemId: String): SystemSkinLibrary = gamepadSkinManager.getLibrary(systemId)

    fun getSkinConfigForProfile(
        systemId: String,
        profileId: String?,
    ): GamepadSkinConfig {
        if (profileId != null) {
            gamepadSkinManager.getConfigForProfile(systemId, profileId)?.let { return it }
        }
        return gamepadSkinManager.getConfig(systemId)
    }

    fun selectControllerSkinProfile(profileId: String?) {
        uiSoundManager.playTick()
        gamepadSkinManager.selectActiveSkin(_selectedSkinSystemId.value, profileId)
    }

    fun setSkinTouchGlow(enabled: Boolean) {
        uiSoundManager.playTick()
        gamepadSkinManager.setTouchGlowEnabled(_selectedSkinSystemId.value, enabled)
    }

    fun setSkinHighlightOpacity(opacity: Float) {
        gamepadSkinManager.setHighlightOpacity(_selectedSkinSystemId.value, opacity)
    }

    fun onImportSkinImage(uri: Uri?) {
        if (uri == null || _isImportingSkin.value) return
        val systemId = _selectedSkinSystemId.value
        viewModelScope.launch {
            _isImportingSkin.value = true
            try {
                val result = gamepadSkinManager.importSkinImage(systemId, uri)
                val message =
                    when (result) {
                        is SkinImportResult.Success -> {
                            uiSoundManager.playChimeOn()
                            appContext.getString(R.string.skin_import_profile_success, result.profile.name)
                        }
                        is SkinImportResult.Failure ->
                            result.reason.ifBlank { appContext.getString(R.string.skin_import_failed) }
                    }
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
                }
            } finally {
                _isImportingSkin.value = false
            }
        }
    }

    fun deleteSkinProfile(profile: ControllerSkinProfile) {
        uiSoundManager.playTick()
        gamepadSkinManager.deleteProfile(_selectedSkinSystemId.value, profile.id)
        Toast.makeText(
            appContext,
            appContext.getString(R.string.skin_profile_deleted_toast, profile.name),
            Toast.LENGTH_SHORT,
        ).show()
    }

    fun saveSkinCalibration(
        profileId: String?,
        screenBox: NormalizedRect,
        buttons: List<SkinButtonLayout>,
        screenScaleMode: SkinScreenScaleMode,
    ) {
        gamepadSkinManager.updateCalibration(
            systemId = _selectedSkinSystemId.value,
            screenBox = screenBox,
            buttons = buttons,
            screenScaleMode = screenScaleMode,
            profileId = profileId,
        )
        uiSoundManager.playChimeOn()
        Toast.makeText(appContext, R.string.skin_saved_toast, Toast.LENGTH_SHORT).show()
    }

    fun refreshSettingsState() {
        runtimeStatusTracker.refresh()
        gamepadSkinManager.reload()
        uiSoundManager.reloadPreferences()
    }

    fun selectShaderFilter(filterValue: String) {
        customShaderManager.selectFilter(filterValue)
    }

    fun refreshShaders() {
        viewModelScope.launch {
            _shaderUiState.update {
                it.copy(
                    isScanningShaders = true,
                    activeFolderPath = customShaderManager.getActiveFolderDisplayPath(),
                    activeFolderShortName = customShaderManager.getActiveFolderShortName(),
                    isUsingCustomFolder = customShaderManager.isUsingCustomFolder(),
                )
            }
            val discovered = customShaderManager.scanShaders()
            _shaderUiState.update {
                it.copy(
                    activeFolderPath = customShaderManager.getActiveFolderDisplayPath(),
                    activeFolderShortName = customShaderManager.getActiveFolderShortName(),
                    isUsingCustomFolder = customShaderManager.isUsingCustomFolder(),
                    customShaders = discovered,
                    isScanningShaders = false,
                )
            }
        }
    }

    fun onShaderFolderSelected(uri: Uri?) {
        if (uri == null) return
        customShaderManager.setCustomFolderUri(uri)
        refreshShaders()
        Toast.makeText(appContext, R.string.shader_folder_updated, Toast.LENGTH_SHORT).show()
    }

    fun resetShaderFolderToDefault() {
        customShaderManager.setCustomFolderUri(null)
        refreshShaders()
        Toast.makeText(appContext, R.string.shader_folder_updated, Toast.LENGTH_SHORT).show()
    }

    fun onImportGlslFile(sourceUri: Uri?) {
        if (sourceUri == null) return
        viewModelScope.launch {
            _shaderUiState.update { it.copy(isScanningShaders = true) }
            val result = customShaderManager.importShaderFile(sourceUri)
            val discovered = customShaderManager.scanShaders()
            _shaderUiState.update {
                it.copy(
                    activeFolderPath = customShaderManager.getActiveFolderDisplayPath(),
                    activeFolderShortName = customShaderManager.getActiveFolderShortName(),
                    isUsingCustomFolder = customShaderManager.isUsingCustomFolder(),
                    customShaders = discovered,
                    isScanningShaders = false,
                )
            }
            val message =
                when (result) {
                    is ShaderImportResult.Success ->
                        appContext.getString(R.string.shader_import_success, result.fileName)
                    is ShaderImportResult.Failure ->
                        appContext.getString(R.string.shader_import_error)
                }
            withContext(Dispatchers.Main) {
                Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun resolveCustomShaderLabel(filterValue: String): String {
        val fromScanned = _shaderUiState.value.customShaders.firstOrNull { it.id == filterValue }?.displayName
        return fromScanned ?: customShaderManager.extractDisplayNameFromFilterValue(filterValue)
    }

    fun changeLocalStorageFolder() {
        settingsInteractor.changeLocalStorageFolder()
    }

    fun refreshCovers() {
        if (_isRefreshingCovers.value) return
        viewModelScope.launch {
            _isRefreshingCovers.value = true
            try {
                ThrottleFailedThumbnailsInterceptor.clear()
                val updatedCount = lemuroidLibrary.refreshMissingCovers(forceRefresh = true)
                val message =
                    if (updatedCount > 0) {
                        appContext.getString(R.string.covers_refresh_completed, updatedCount)
                    } else {
                        appContext.getString(R.string.covers_refresh_none)
                    }
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
                }
            } finally {
                _isRefreshingCovers.value = false
            }
        }
    }
}
