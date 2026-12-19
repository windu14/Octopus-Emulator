package com.swordfish.lemuroid.app.shared.game

import android.content.Context
import android.content.SharedPreferences
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.Density
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.feature.game.GameService
import com.swordfish.lemuroid.app.mobile.feature.settings.SettingsManager
import com.swordfish.lemuroid.app.shared.audio.UiSoundManager
import com.swordfish.lemuroid.app.shared.cheats.CheatApplyResult
import com.swordfish.lemuroid.app.shared.cheats.CheatEntry
import com.swordfish.lemuroid.app.shared.cheats.CheatRepository
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelInput
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelRetroGameView
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelSaves
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelSideEffects
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelTilt
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelTouchControls
import com.swordfish.lemuroid.app.shared.input.InputDeviceManager
import com.swordfish.lemuroid.app.shared.rumble.RumbleManager
import com.swordfish.lemuroid.app.shared.settings.ControllerConfigsManager
import com.swordfish.lemuroid.app.shared.settings.HapticFeedbackMode
import com.swordfish.lemuroid.app.shared.settings.ScreenDisplayPreferencesManager
import com.swordfish.lemuroid.app.shared.settings.ScreenDisplaySettings
import com.swordfish.lemuroid.app.shared.settings.ScreenFrameStyle
import com.swordfish.lemuroid.app.shared.settings.ScreenPositionPreset
import com.swordfish.lemuroid.app.shared.settings.ScreenSizePreset
import com.swordfish.lemuroid.app.shared.skins.GamepadControlStyle
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinConfig
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinManager
import com.swordfish.lemuroid.app.shared.skins.NormalizedRect
import com.swordfish.lemuroid.app.shared.skins.SkinButtonLayout
import com.swordfish.lemuroid.app.shared.skins.SkinScreenScaleMode
import com.swordfish.lemuroid.app.shared.status.CheatExecutionState
import com.swordfish.lemuroid.app.shared.status.PatchExecutionState
import com.swordfish.lemuroid.app.shared.status.RuntimeStatusTracker
import com.swordfish.lemuroid.common.longAnimationDuration
import com.swordfish.lemuroid.lib.controller.ControllerConfig
import com.swordfish.lemuroid.lib.core.CoreVariablesManager
import com.swordfish.lemuroid.lib.game.GameLoader
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemCoreConfig
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.patching.PatchedRomContract
import com.swordfish.lemuroid.lib.patching.PatchedRomManager
import com.swordfish.lemuroid.lib.saves.SavesManager
import com.swordfish.lemuroid.lib.saves.StatesManager
import com.swordfish.lemuroid.lib.saves.StatesPreviewManager
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.Variable
import com.swordfish.touchinput.radial.sensors.TiltConfiguration
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import gg.padkit.inputevents.InputEvent
import gg.padkit.inputstate.InputState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File

data class RuntimeBannerState(
    val id: Long,
    val coreLabel: String? = null,
    val patchLabel: String? = null,
    val cheatLabel: String? = null,
    val shaderLabel: String = "",
    val shaderStatus: ShaderApplyStatus = ShaderApplyStatus.DEFAULT_RESTORED,
    val alertMessage: String? = null,
    val isWarning: Boolean,
)

class BaseGameScreenViewModel(
    private val appContext: Context,
    game: Game,
    settingsManager: SettingsManager,
    inputDeviceManager: InputDeviceManager,
    controllerConfigsManager: ControllerConfigsManager,
    system: GameSystem,
    private val systemCoreConfig: SystemCoreConfig,
    private val sharedPreferences: SharedPreferences,
    savesManager: SavesManager,
    statesManager: StatesManager,
    statesPreviewManager: StatesPreviewManager,
    coreVariablesManager: CoreVariablesManager,
    rumbleManager: RumbleManager,
    private val runtimeStatusTracker: RuntimeStatusTracker,
    private val screenDisplayPreferencesManager: ScreenDisplayPreferencesManager,
    private val patchedRomManager: PatchedRomManager,
    private val gamepadSkinManager: GamepadSkinManager,
    val uiSoundManager: UiSoundManager,
) : ViewModel(), DefaultLifecycleObserver {
    class Factory(
        private val appContext: Context,
        private val game: Game,
        private val settingsManager: SettingsManager,
        private val inputDeviceManager: InputDeviceManager,
        private val controllerConfigsManager: ControllerConfigsManager,
        private val system: GameSystem,
        private val systemCoreConfig: SystemCoreConfig,
        private val sharedPreferences: SharedPreferences,
        private val savesManager: SavesManager,
        private val statesManager: StatesManager,
        private val statesPreviewManager: StatesPreviewManager,
        private val coreVariablesManager: CoreVariablesManager,
        private val rumbleManager: RumbleManager,
        private val runtimeStatusTracker: RuntimeStatusTracker,
        private val screenDisplayPreferencesManager: ScreenDisplayPreferencesManager,
        private val patchedRomManager: PatchedRomManager,
        private val gamepadSkinManager: GamepadSkinManager,
        private val uiSoundManager: UiSoundManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BaseGameScreenViewModel(
                appContext,
                game,
                settingsManager,
                inputDeviceManager,
                controllerConfigsManager,
                system,
                systemCoreConfig,
                sharedPreferences,
                savesManager,
                statesManager,
                statesPreviewManager,
                coreVariablesManager,
                rumbleManager,
                runtimeStatusTracker,
                screenDisplayPreferencesManager,
                patchedRomManager,
                gamepadSkinManager,
                uiSoundManager,
            ) as T
        }
    }

    private val sideEffects = GameViewModelSideEffects(viewModelScope)
    val retroGameView =
        GameViewModelRetroGameView(
            appContext,
            system,
            systemCoreConfig,
            settingsManager,
            coreVariablesManager,
            sideEffects,
            rumbleManager,
            runtimeStatusTracker,
            viewModelScope,
        )
    private val tilt = GameViewModelTilt(appContext, settingsManager)
    private val inputs =
        GameViewModelInput(
            appContext,
            system,
            systemCoreConfig,
            inputDeviceManager,
            controllerConfigsManager,
            retroGameView,
            tilt,
            sideEffects,
            viewModelScope,
        )
    private val touchControls =
        GameViewModelTouchControls(
            settingsManager,
            TouchControllerSettingsManager(sharedPreferences),
            retroGameView,
            inputs,
            tilt,
            sideEffects,
            uiSoundManager,
            viewModelScope,
        )
    val currentGame: Game = game
    private val cheatRepository = CheatRepository(appContext)
    private val cheatsSheetVisible = MutableStateFlow(false)
    private val screenFrameSheetVisible = MutableStateFlow(false)
    private val skinCalibrationVisible = MutableStateFlow(false)
    private val _runtimeBannerState = MutableStateFlow<RuntimeBannerState?>(null)
    val runtimeBannerState: StateFlow<RuntimeBannerState?> = _runtimeBannerState.asStateFlow()
    private var bannerDismissJob: Job? = null
    private var lastCheatApplyResult: CheatApplyResult? = null

    init {
        viewModelScope.launch {
            retroGameView.shaderApplyResult
                .filterNotNull()
                .collect { verifiedShader ->
                    emitRuntimeBanner(
                        cheatResult = lastCheatApplyResult,
                        shaderResult = verifiedShader,
                    )
                }
        }
    }

    val screenDisplaySettings: StateFlow<ScreenDisplaySettings> = screenDisplayPreferencesManager.settings

    val currentSystemSkinConfig: StateFlow<GamepadSkinConfig> =
        gamepadSkinManager.libraries
            .map { gamepadSkinManager.getConfig(game.systemId) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = gamepadSkinManager.getConfig(game.systemId),
            )

    val activeCustomSkin: StateFlow<GamepadSkinConfig?> =
        currentSystemSkinConfig
            .map { cfg ->
                if (cfg.controlStyle == GamepadControlStyle.CUSTOM_SKIN &&
                    !cfg.imagePath.isNullOrBlank() &&
                    File(cfg.imagePath).exists()
                ) {
                    cfg
                } else {
                    null
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = gamepadSkinManager.getActiveCustomSkinOrNull(game.systemId),
            )

    private val saves =
        GameViewModelSaves(
            appContext,
            system,
            game,
            systemCoreConfig,
            retroGameView,
            settingsManager,
            savesManager,
            statesManager,
            statesPreviewManager,
            sideEffects,
            onStateLoaded = { applyActiveCheats() },
            onStateLoadWarning = { message ->
                showRuntimePillMessage(message = message, isWarning = true)
            },
        )

    val loadingState = MutableStateFlow(false)

    private inline fun withLoading(block: () -> Unit) {
        loadingState.value = true
        block()
        loadingState.value = false
    }

    fun getGameState(): Flow<GameViewModelRetroGameView.GameState> {
        return retroGameView.getGameState()
    }

    fun getSideEffects(): Flow<GameViewModelSideEffects.UiEffect> {
        return sideEffects.getUiEffects()
    }

    fun getTiltConfiguration(): Flow<TiltConfiguration> {
        return tilt.getTiltConfiguration()
    }

    fun getSimulatedTiltEvents(): Flow<InputState> {
        return tilt.getSimulatedTiltEvents()
    }

    fun getTouchControlsSettings(
        density: Density,
        insets: WindowInsets,
    ): Flow<TouchControllerSettingsManager.Settings?> {
        return touchControls.getTouchControlsSettings(density, insets)
    }

    fun getTouchHapticFeedbackMode(): Flow<HapticFeedbackMode> {
        return touchControls.getTouchHapticFeedbackMode()
    }

    fun createRetroView(
        context: Context,
        lifecycle: LifecycleOwner,
    ): GLRetroView {
        val (gameData, result) = retroGameView.createRetroView(context, lifecycle)
        viewModelScope.launch {
            val quickSaveData = gameData.quickSaveData
            if (quickSaveData != null) {
                saves.restoreAutoSaveAsync(quickSaveData)
            } else {
                retroGameView.waitGLEvent<GLRetroView.GLRetroEvents.FrameRendered>()
            }
            applyActiveCheats(showBanner = true)
        }
        return result
    }

    fun isCheatsSheetShown(): StateFlow<Boolean> = cheatsSheetVisible.asStateFlow()

    fun showCheatsSheet(show: Boolean) {
        cheatsSheetVisible.value = show
    }

    fun isScreenFrameSheetShown(): StateFlow<Boolean> = screenFrameSheetVisible.asStateFlow()

    fun showScreenFrameSheet(show: Boolean) {
        if (show && activeCustomSkin.value != null) {
            screenFrameSheetVisible.value = false
            return
        }
        if (show) {
            screenDisplayPreferencesManager.reload()
        }
        screenFrameSheetVisible.value = show
    }

    fun isSkinCalibrationShown(): StateFlow<Boolean> = skinCalibrationVisible.asStateFlow()

    fun showSkinCalibration(show: Boolean) {
        if (show) {
            gamepadSkinManager.reload()
        }
        skinCalibrationVisible.value = show
    }

    fun reloadGamepadSkin() {
        gamepadSkinManager.reload()
    }

    fun setControlStyleFromMenu(style: GamepadControlStyle): Boolean {
        gamepadSkinManager.reload()
        val updated =
            gamepadSkinManager.setControlStyle(
                systemId = currentGame.systemId,
                style = style,
                requireSkinForCustom = true,
            )
        if (updated && style == GamepadControlStyle.CUSTOM_SKIN) {
            screenFrameSheetVisible.value = false
        }
        return updated
    }

    fun selectControllerSkinFromMenu(profileId: String?): Boolean {
        gamepadSkinManager.reload()
        val updated =
            gamepadSkinManager.selectActiveSkin(
                systemId = currentGame.systemId,
                profileId = profileId,
            )
        if (updated && profileId != null) {
            screenFrameSheetVisible.value = false
        }
        return updated
    }

    fun saveSkinCalibration(
        screenBox: NormalizedRect,
        buttons: List<SkinButtonLayout>,
        screenScaleMode: SkinScreenScaleMode,
    ) {
        gamepadSkinManager.updateCalibration(currentGame.systemId, screenBox, buttons, screenScaleMode)
        skinCalibrationVisible.value = false
    }

    fun sendSkinKeyEvent(
        keyCode: Int,
        pressed: Boolean,
    ) {
        val action = if (pressed) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP
        retroGameView.retroGameView?.sendKeyEvent(action, keyCode)
    }

    fun sendSkinDpadMotion(
        xAxis: Float,
        yAxis: Float,
    ) {
        retroGameView.retroGameView?.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, xAxis, yAxis)
    }

    fun openInGameMenu() {
        touchControls.openMenuImmediately()
    }

    fun setScreenSizePreset(preset: ScreenSizePreset) = screenDisplayPreferencesManager.setSizePreset(preset)

    fun setScreenScalePercent(scalePercent: Int) = screenDisplayPreferencesManager.setScalePercent(scalePercent)

    fun setScreenPositionPreset(preset: ScreenPositionPreset) =
        screenDisplayPreferencesManager.setPositionPreset(
            preset,
        )

    fun setScreenOffsetX(offsetX: Float) = screenDisplayPreferencesManager.setOffsetX(offsetX)

    fun setScreenOffsetY(offsetY: Float) = screenDisplayPreferencesManager.setOffsetY(offsetY)

    fun resetScreenPosition() = screenDisplayPreferencesManager.resetPosition()

    fun setScreenFrameStyle(style: ScreenFrameStyle) = screenDisplayPreferencesManager.setFrameStyle(style)

    fun setScreenFrameThicknessDp(thicknessDp: Int) = screenDisplayPreferencesManager.setFrameThicknessDp(thicknessDp)

    fun setScreenFrameOpacity(opacity: Float) = screenDisplayPreferencesManager.setFrameOpacity(opacity)

    fun dismissRuntimeBanner() {
        bannerDismissJob?.cancel()
        _runtimeBannerState.value = null
    }

    fun applyActiveCheats(
        cheatsOverride: List<CheatEntry>? = null,
        showBanner: Boolean = false,
    ) {
        viewModelScope.launch {
            val retroView = retroGameView.retroGameView ?: return@launch
            val cheats = cheatsOverride ?: cheatRepository.loadCheats(currentGame)
            val result = CheatRepository.applyActiveCheats(retroView, cheats)
            lastCheatApplyResult = result
            runtimeStatusTracker.recordCheatStatus(
                gameName = currentGame.displayName(),
                appliedCount = result.appliedCount,
                failedCount = result.failedCount,
                state = result.state,
                message = result.message,
            )
            if (showBanner) {
                retroGameView.shaderApplyResult.value?.let { verifiedShader ->
                    emitRuntimeBanner(
                        cheatResult = result,
                        shaderResult = verifiedShader,
                    )
                }
            }
        }
    }

    private fun emitRuntimeBanner(
        cheatResult: CheatApplyResult?,
        shaderResult: ShaderApplyResult,
    ) {
        val activePatchProfile =
            if (PatchedRomContract.isPatchedGame(currentGame)) {
                patchedRomManager.getProfileForGame(currentGame)
            } else {
                null
            }
        val patchLabel =
            activePatchProfile?.let {
                appContext.getString(R.string.runtime_banner_patch_active, it.format.displayName)
            }
        val cheatLabel =
            cheatResult?.let { cheat ->
                when (cheat.state) {
                    CheatExecutionState.ACTIVE ->
                        appContext.getString(R.string.runtime_banner_cheats_active, cheat.appliedCount)
                    CheatExecutionState.FAILED, CheatExecutionState.UNSUPPORTED ->
                        appContext.getString(
                            R.string.runtime_banner_cheats_failed,
                            cheat.failedCount.coerceAtLeast(1),
                        )
                    CheatExecutionState.IDLE ->
                        appContext.getString(R.string.runtime_banner_cheats_off)
                }
            }

        val shaderLabel =
            when (shaderResult.status) {
                ShaderApplyStatus.APPLIED_SUCCESS ->
                    appContext.getString(
                        R.string.runtime_banner_shader_gpu_ok,
                        shaderResult.shaderName,
                    )
                ShaderApplyStatus.COMPILE_ERROR -> {
                    val shortCause =
                        shaderResult.detail
                            .trim()
                            .take(44)
                            .ifBlank { appContext.getString(R.string.runtime_banner_shader_compile_error_short) }
                    appContext.getString(
                        R.string.runtime_banner_shader_gpu_error,
                        shaderResult.shaderName,
                        shortCause,
                    )
                }
                ShaderApplyStatus.FILE_NOT_FOUND ->
                    appContext.getString(
                        R.string.runtime_banner_shader_file_missing,
                        shaderResult.shaderName,
                    )
                ShaderApplyStatus.DEFAULT_RESTORED ->
                    appContext.getString(R.string.runtime_banner_shader_default_restored)
            }

        val isShaderError =
            shaderResult.status == ShaderApplyStatus.COMPILE_ERROR ||
                shaderResult.status == ShaderApplyStatus.FILE_NOT_FOUND
        val isCheatError =
            cheatResult?.state == CheatExecutionState.FAILED ||
                cheatResult?.state == CheatExecutionState.UNSUPPORTED
        val isWarning = isShaderError || isCheatError

        val dismissDelayMillis =
            when {
                isWarning -> BANNER_ERROR_DISMISS_MILLIS
                shaderResult.status == ShaderApplyStatus.APPLIED_SUCCESS -> BANNER_SUCCESS_DISMISS_MILLIS
                else -> BANNER_INFO_DISMISS_MILLIS
            }

        _runtimeBannerState.value =
            RuntimeBannerState(
                id = System.currentTimeMillis(),
                coreLabel = systemCoreConfig.coreID.coreDisplayName,
                patchLabel = patchLabel,
                cheatLabel = cheatLabel,
                shaderLabel = shaderLabel,
                shaderStatus = shaderResult.status,
                isWarning = isWarning,
            )
        bannerDismissJob?.cancel()
        bannerDismissJob =
            viewModelScope.launch {
                delay(dismissDelayMillis)
                _runtimeBannerState.value = null
            }
    }

    fun showRuntimePillMessage(
        message: String,
        isWarning: Boolean,
    ) {
        val dismissDelayMillis =
            if (isWarning) BANNER_ERROR_DISMISS_MILLIS else BANNER_INFO_DISMISS_MILLIS
        _runtimeBannerState.value =
            RuntimeBannerState(
                id = System.currentTimeMillis(),
                coreLabel = systemCoreConfig.coreID.coreDisplayName,
                alertMessage = message,
                isWarning = isWarning,
            )
        bannerDismissJob?.cancel()
        bannerDismissJob =
            viewModelScope.launch {
                delay(dismissDelayMillis)
                _runtimeBannerState.value = null
            }
    }

    fun swapNdsScreens() {
        if (currentGame.systemId != SystemID.NDS.dbname) return

        val retroView = retroGameView.retroGameView
        val liveVariables = retroView?.getVariables().orEmpty()
        val liveLayout =
            liveVariables
                .firstOrNull {
                    it.key == CoreVariablesManager.KEY_MELONDS_SCREEN_LAYOUT_1 ||
                        it.key == CoreVariablesManager.KEY_MELONDS_SCREEN_LAYOUT
                }
                ?.value
                ?.takeIf { it.isNotBlank() }

        val prefKey1 =
            CoreVariablesManager.computeSharedPreferenceKey(
                CoreVariablesManager.KEY_MELONDS_SCREEN_LAYOUT_1,
                SystemID.NDS.dbname,
            )
        val prefKeyLegacy =
            CoreVariablesManager.computeSharedPreferenceKey(
                CoreVariablesManager.KEY_MELONDS_SCREEN_LAYOUT,
                SystemID.NDS.dbname,
            )
        val currentLayout =
            liveLayout
                ?: sharedPreferences.getString(prefKey1, null)?.takeIf { it.isNotBlank() }
                ?: sharedPreferences.getString(prefKeyLegacy, null)?.takeIf { it.isNotBlank() }
                ?: "top-bottom"

        val nextLayout =
            when (currentLayout) {
                "top-bottom" -> "bottom-top"
                "bottom-top" -> "top-bottom"
                "left-right" -> "right-left"
                "right-left" -> "left-right"
                "top" -> "bottom"
                "bottom" -> "top"
                "top-only" -> "bottom-only"
                "bottom-only" -> "top-only"
                "hybrid-top" -> "hybrid-bottom"
                "hybrid-bottom" -> "hybrid-top"
                else -> "bottom-top"
            }

        sharedPreferences
            .edit()
            .putString(prefKey1, nextLayout)
            .putString(prefKeyLegacy, nextLayout)
            .apply()

        retroView?.updateVariables(
            Variable(CoreVariablesManager.KEY_MELONDS_SCREEN_LAYOUT_1, nextLayout),
            Variable(CoreVariablesManager.KEY_MELONDS_SCREEN_LAYOUT, nextLayout),
        )

        showRuntimePillMessage(
            message = appContext.getString(R.string.game_pill_nds_layout_swapped, nextLayout),
            isWarning = false,
        )
    }

    companion object {
        private const val BANNER_SUCCESS_DISMISS_MILLIS = 2800L
        private const val BANNER_INFO_DISMISS_MILLIS = 2400L
        private const val BANNER_ERROR_DISMISS_MILLIS = 4500L
    }

    suspend fun loadGame(
        applicationContext: Context,
        game: Game,
        systemCoreConfig: SystemCoreConfig,
        gameLoader: GameLoader,
        requestLoadSave: Boolean,
    ) {
        Timber.i("Calling load game: $game")
        runtimeStatusTracker.recordCoreStatus(
            gameName = game.displayName(),
            systemId = game.systemId,
            coreDisplayName = systemCoreConfig.coreID.coreDisplayName,
            coreFileName = systemCoreConfig.coreID.libretroFileName,
        )
        recordPatchLaunchStatus(game)
        retroGameView.initialize(applicationContext, game, systemCoreConfig, gameLoader, requestLoadSave)
    }

    private fun recordPatchLaunchStatus(game: Game) {
        if (PatchedRomContract.isPatchedGame(game)) {
            val profile = patchedRomManager.getProfileForGame(game)
            if (profile != null) {
                runtimeStatusTracker.recordPatchStatus(
                    gameName = game.displayName(),
                    patchName = profile.patchFileName,
                    format = profile.format.displayName,
                    crcStatus = profile.crcStatus.label,
                    state = PatchExecutionState.ACTIVE,
                    message =
                        appContext.getString(
                            R.string.runtime_status_patch_active_detail,
                            profile.format.displayName,
                            profile.crcStatus.label,
                        ),
                )
            } else {
                runtimeStatusTracker.recordPatchStatus(
                    gameName = game.displayName(),
                    patchName = game.fileName,
                    format = "-",
                    crcStatus = "-",
                    state = PatchExecutionState.FAILED,
                    message = appContext.getString(R.string.runtime_status_patch_missing_detail),
                )
            }
        } else {
            runtimeStatusTracker.recordPatchStatus(
                gameName = game.displayName(),
                patchName = "",
                format = "",
                crcStatus = "",
                state = PatchExecutionState.IDLE,
                message = appContext.getString(R.string.runtime_status_patch_idle_detail),
            )
        }
    }

    fun showEditControls(show: Boolean) {
        touchControls.showEditControls(show)
    }

    fun isEditControlShown(): Flow<Boolean> {
        return touchControls.isEditControlsShown()
    }

    fun updateTouchControllerSettings(touchControllerSettings: TouchControllerSettingsManager.Settings) {
        touchControls.updateTouchControllerSettings(touchControllerSettings)
    }

    fun resetTouchControls() {
        touchControls.resetTouchControls()
    }

    fun onScreenOrientationChanged(orientation: TouchControllerSettingsManager.Orientation) {
        touchControls.updateScreenOrientation(orientation)
    }

    fun isTouchControllerVisible(): Flow<Boolean> {
        return touchControls.isTouchControllerVisible()
    }

    fun getTouchControllerConfig(): Flow<ControllerConfig> {
        return touchControls.getTouchControllerConfig()
    }

    fun changeTiltConfiguration(tiltConfig: TiltConfiguration) {
        tilt.changeTiltConfiguration(tiltConfig)
    }

    fun isMenuPressed(): Flow<Boolean> {
        return touchControls.isMenuPressed()
    }

    suspend fun saveSlot(index: Int) {
        if (loadingState.value) return
        withLoading {
            saves.saveSlot(index)
        }
    }

    suspend fun loadSlot(index: Int) {
        if (loadingState.value) return
        withLoading {
            saves.loadSlot(index)
        }
    }

    fun saveQuickSave() {
        Timber.d("Saving quick save")
        if (loadingState.value) return
        withLoading {
            saves.saveQuickSave()
        }
    }

    fun loadQuickSave() {
        Timber.d("Loading quick save")
        if (loadingState.value) return
        withLoading {
            saves.loadQuickSave()
        }
    }

    fun toggleFastForward() {
        Timber.d("Loading quick save")
        retroGameView.retroGameView?.apply {
            frameSpeed = if (frameSpeed == 1) 2 else 1
        }
    }

    suspend fun reset() =
        withLoading {
            try {
                delay(appContext.longAnimationDuration().toLong())
                retroGameView.retroGameViewFlow().reset()
                applyActiveCheats()
            } catch (e: Throwable) {
                Timber.e(e, "Error in reset")
            }
        }

    fun requestFinish() {
        if (loadingState.value) return
        viewModelScope.launch {
            withLoading {
                val snapshot = saves.captureSaveSnapshot(true) ?: return@launch
                saves.writeSaveSnapshot(snapshot)
                sideEffects.requestSuccessfulFinish()
            }
        }
    }

    fun requestBackgroundSave() {
        if (loadingState.value) return
        GameService.schedule {
            val snapshot = saves.captureSaveSnapshot(false)
            saves.writeSaveSnapshot(snapshot)
        }
    }

    fun handleVirtualInputEvent(events: List<InputEvent>) {
        touchControls.handleVirtualInputEvent(events)
    }

    override fun onCreate(owner: LifecycleOwner) {
        super.onCreate(owner)

        owner.lifecycle.addObserver(tilt)
        owner.lifecycle.addObserver(inputs)
        owner.lifecycle.addObserver(retroGameView)
        owner.lifecycle.addObserver(touchControls)
    }

    fun sendKeyEvent(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        return inputs.sendKeyEvent(keyCode, event)
    }

    fun sendMotionEvent(event: MotionEvent): Boolean {
        return inputs.sendMotionEvent(event)
    }
}
