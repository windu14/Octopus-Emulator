package com.swordfish.lemuroid.app.shared.game.viewmodel

import android.content.Context
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.feature.settings.SettingsManager
import com.swordfish.lemuroid.common.graphics.GraphicsUtils
import com.swordfish.lemuroid.common.graphics.takeScreenshot
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemCoreConfig
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.saves.IncompatibleStateException
import com.swordfish.lemuroid.lib.saves.SaveState
import com.swordfish.lemuroid.lib.saves.SavesManager
import com.swordfish.lemuroid.lib.saves.StatesManager
import com.swordfish.lemuroid.lib.saves.StatesPreviewManager
import com.swordfish.libretrodroid.GLRetroView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.math.roundToInt

class GameViewModelSaves(
    private val appContext: Context,
    private val system: GameSystem,
    private val game: Game,
    private val systemCoreConfig: SystemCoreConfig,
    private val retroGameView: GameViewModelRetroGameView,
    private val settingsManager: SettingsManager,
    private val savesManager: SavesManager,
    private val statesManager: StatesManager,
    private val statesPreviewManager: StatesPreviewManager,
    private val sideEffects: GameViewModelSideEffects,
    private val onStateLoaded: () -> Unit = {},
    private val onStateLoadWarning: (String) -> Unit = {},
) {
    private var currentQuickSave: SaveState? = null

    data class SaveSnapshot(
        val sram: ByteArray,
        val autoSave: SaveState?,
    )

    suspend fun saveSlot(index: Int) {
        getCurrentSaveState()?.let {
            statesManager.setSlotSave(game, it, systemCoreConfig.coreID, index)
            runCatching {
                takeScreenshotPreview(index)
            }
        }
    }

    suspend fun loadSlot(index: Int) {
        try {
            statesManager.getSlotSave(game, systemCoreConfig.coreID, index)?.let {
                val loaded =
                    withContext(Dispatchers.IO) {
                        loadSaveState(it)
                    }

                if (!loaded) {
                    notifyIncompatibleStateWarning()
                } else {
                    onStateLoaded()
                }
            }
        } catch (e: IncompatibleStateException) {
            Timber.w(e, "Incompatible save state for core %s", systemCoreConfig.coreID.coreDisplayName)
            notifyIncompatibleStateWarning()
        } catch (e: Throwable) {
            Timber.e(e, "Failed to load save state slot %d for core %s", index, systemCoreConfig.coreID.coreDisplayName)
            notifyIncompatibleStateWarning()
        }
    }

    suspend fun captureSaveSnapshot(useEmulationThread: Boolean): SaveSnapshot? {
        val retroGameView = retroGameView.retroGameView ?: return null
        val sramState = retroGameView.serializeSRAM(useEmulationThread)
        val autoSaveState = if (isAutoSaveEnabled()) getCurrentSaveState(useEmulationThread) else null
        return SaveSnapshot(sramState, autoSaveState)
    }

    suspend fun writeSaveSnapshot(snapshot: SaveSnapshot?) {
        if (snapshot == null) return
        Timber.i(
            "GameViewModelSaves.write game=%s core=%s writingSram=%s writingAutoSave=%s",
            game.id,
            systemCoreConfig.coreID,
            true,
            snapshot.autoSave != null,
        )
        savesManager.setSaveRAM(game, snapshot.sram)
        snapshot.autoSave?.let { statesManager.setAutoSave(game, systemCoreConfig.coreID, it) }
    }

    // On some cores unserialize fails with no reason. So we need to try multiple times.
    suspend fun restoreAutoSaveAsync(saveState: SaveState) {
        // Some cores initialize state while rendering the first frame, so wait before restoring autosave.
        if (!isAutoSaveEnabled()) return

        try {
            retroGameView.waitGLEvent<GLRetroView.GLRetroEvents.FrameRendered>()
            val restored = restoreQuickSave(saveState)
            if (!restored) {
                notifyIncompatibleStateWarning()
            }
        } catch (e: IncompatibleStateException) {
            Timber.w(e, "Incompatible auto-save state for core %s", systemCoreConfig.coreID.coreDisplayName)
            notifyIncompatibleStateWarning()
        } catch (e: Throwable) {
            Timber.e(e, "Error while loading auto-save for core %s", systemCoreConfig.coreID.coreDisplayName)
            notifyIncompatibleStateWarning()
        }
    }

    private fun getCurrentSaveState(useEmulationThread: Boolean = true): SaveState? {
        val retroGameView = retroGameView.retroGameView ?: return null
        val currentDisk =
            if (system.hasMultiDiskSupport) {
                retroGameView.getCurrentDisk(useEmulationThread)
            } else {
                0
            }
        return SaveState(
            retroGameView.serializeState(useEmulationThread),
            SaveState.Metadata(currentDisk, systemCoreConfig.statesVersion),
        )
    }

    private suspend fun isAutoSaveEnabled(): Boolean {
        return systemCoreConfig.statesSupported && settingsManager.autoSave()
    }

    private suspend fun takeScreenshotPreview(index: Int) {
        val sizeInDp = StatesPreviewManager.PREVIEW_SIZE_DP
        val previewSize = GraphicsUtils.convertDpToPixel(sizeInDp, appContext).roundToInt()
        val preview = retroGameView.retroGameView?.takeScreenshot(previewSize, 3)
        if (preview != null) {
            statesPreviewManager.setPreviewForSlot(game, preview, systemCoreConfig.coreID, index)
        }
    }

    // Now that we wait for the first rendered frame this is probably no longer needed, but we'll keep it just to be sure
    private suspend fun restoreQuickSave(saveState: SaveState): Boolean {
        var times = 10

        while (times > 0) {
            if (loadSaveState(saveState)) {
                return true
            }
            delay(200)
            times--
        }
        return false
    }

    private fun loadSaveState(saveState: SaveState): Boolean {
        val retroGameView = retroGameView.retroGameView ?: return false

        if (saveState.state.isEmpty() || systemCoreConfig.statesVersion != saveState.metadata.version) {
            throw IncompatibleStateException()
        }

        if (system.hasMultiDiskSupport &&
            retroGameView.getAvailableDisks() > 1 &&
            retroGameView.getCurrentDisk() != saveState.metadata.diskIndex
        ) {
            retroGameView.changeDisk(saveState.metadata.diskIndex)
        }

        return retroGameView.unserializeState(saveState.state)
    }

    fun saveQuickSave() {
        currentQuickSave = getCurrentSaveState()
        sideEffects.showToast(appContext.getString(R.string.game_toast_quick_save_saved))
    }

    fun loadQuickSave() {
        val state = currentQuickSave ?: return
        try {
            val loaded = loadSaveState(state)
            if (loaded) {
                onStateLoaded()
                sideEffects.showToast(appContext.getString(R.string.game_toast_quick_save_loaded))
            } else {
                notifyIncompatibleStateWarning()
            }
        } catch (e: Throwable) {
            Timber.w(e, "Failed to load quick save for core %s", systemCoreConfig.coreID.coreDisplayName)
            notifyIncompatibleStateWarning()
        }
    }

    private fun notifyIncompatibleStateWarning() {
        val message =
            if (systemCoreConfig.coreID == CoreID.MELONDS_DS) {
                appContext.getString(R.string.game_pill_incompatible_state_melonds_ds)
            } else {
                appContext.getString(
                    R.string.game_pill_incompatible_state_generic,
                    systemCoreConfig.coreID.coreDisplayName,
                )
            }
        onStateLoadWarning(message)
    }
}
