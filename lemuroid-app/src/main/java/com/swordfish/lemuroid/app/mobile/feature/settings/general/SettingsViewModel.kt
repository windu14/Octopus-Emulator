package com.swordfish.lemuroid.app.mobile.feature.settings.general

import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fredporciuncula.flow.preferences.FlowSharedPreferences
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.shared.covers.ThrottleFailedThumbnailsInterceptor
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor
import com.swordfish.lemuroid.app.shared.settings.SettingsInteractor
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val appContext: Context,
    private val settingsInteractor: SettingsInteractor,
    private val lemuroidLibrary: LemuroidLibrary,
    saveSyncManager: SaveSyncManager,
    sharedPreferences: FlowSharedPreferences,
) : ViewModel() {
    class Factory(
        private val context: Context,
        private val settingsInteractor: SettingsInteractor,
        private val lemuroidLibrary: LemuroidLibrary,
        private val saveSyncManager: SaveSyncManager,
        private val sharedPreferences: FlowSharedPreferences,
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                context,
                settingsInteractor,
                lemuroidLibrary,
                saveSyncManager,
                sharedPreferences,
            ) as T
        }
    }

    data class State(
        val currentDirectory: String = "",
        val isSaveSyncSupported: Boolean = false,
    )

    val indexingInProgress = PendingOperationsMonitor(appContext).anyLibraryOperationInProgress()

    val directoryScanInProgress = PendingOperationsMonitor(appContext).isDirectoryScanInProgress()

    private val _isRefreshingCovers = MutableStateFlow(false)
    val isRefreshingCovers: StateFlow<Boolean> = _isRefreshingCovers.asStateFlow()

    val uiState =
        sharedPreferences.getString(appContext.getString(com.swordfish.lemuroid.lib.R.string.pref_key_extenral_folder))
            .asFlow()
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.Lazily, "")
            .map { State(it, saveSyncManager.isSupported()) }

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
