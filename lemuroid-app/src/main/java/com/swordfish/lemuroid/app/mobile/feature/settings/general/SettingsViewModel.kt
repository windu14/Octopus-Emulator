package com.swordfish.lemuroid.app.mobile.feature.settings.general

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fredporciuncula.flow.preferences.FlowSharedPreferences
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.shared.covers.ThrottleFailedThumbnailsInterceptor
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor
import com.swordfish.lemuroid.app.shared.settings.SettingsInteractor
import com.swordfish.lemuroid.app.shared.settings.ThemeMode
import com.swordfish.lemuroid.app.shared.settings.ThemePreferencesManager
import com.swordfish.lemuroid.app.shared.settings.ThemeSettings
import com.swordfish.lemuroid.app.shared.shaders.CustomShaderFile
import com.swordfish.lemuroid.app.shared.shaders.CustomShaderManager
import com.swordfish.lemuroid.app.shared.shaders.ShaderImportResult
import com.swordfish.lemuroid.app.shared.status.RuntimeStatusSnapshot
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
            ) as T
        }
    }

    data class State(
        val currentDirectory: String = "",
        val isSaveSyncSupported: Boolean = false,
    )

    data class ShaderUiState(
        val activeFolderPath: String = "",
        val isUsingCustomFolder: Boolean = false,
        val selectedFilterValue: String = CustomShaderManager.DEFAULT_FILTER,
        val customShaders: List<CustomShaderFile> = emptyList(),
        val isScanningShaders: Boolean = false,
    )

    val indexingInProgress = PendingOperationsMonitor(appContext).anyLibraryOperationInProgress()

    val directoryScanInProgress = PendingOperationsMonitor(appContext).isDirectoryScanInProgress()

    val themeSettings: StateFlow<ThemeSettings> = themePreferencesManager.settings

    val runtimeStatus: StateFlow<RuntimeStatusSnapshot> = runtimeStatusTracker.snapshot

    private val _isRefreshingCovers = MutableStateFlow(false)
    val isRefreshingCovers: StateFlow<Boolean> = _isRefreshingCovers.asStateFlow()

    private val _shaderUiState =
        MutableStateFlow(
            ShaderUiState(
                activeFolderPath = customShaderManager.getActiveFolderDisplayPath(),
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
        themePreferencesManager.setThemeMode(mode)
    }

    fun setDynamicColor(enabled: Boolean) {
        themePreferencesManager.setDynamicColor(enabled)
    }

    fun refreshRuntimeStatus() {
        runtimeStatusTracker.refresh()
    }

    fun clearRuntimeStatus() {
        runtimeStatusTracker.clearLogs()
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
                    isUsingCustomFolder = customShaderManager.isUsingCustomFolder(),
                )
            }
            val discovered = customShaderManager.scanShaders()
            _shaderUiState.update {
                it.copy(
                    activeFolderPath = customShaderManager.getActiveFolderDisplayPath(),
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
