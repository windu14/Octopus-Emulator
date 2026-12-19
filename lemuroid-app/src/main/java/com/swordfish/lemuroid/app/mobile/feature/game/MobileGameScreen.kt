package com.swordfish.lemuroid.app.mobile.feature.game

import android.graphics.RectF
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.swordfish.lemuroid.app.mobile.feature.cheats.CheatManagerBottomSheet
import com.swordfish.lemuroid.app.mobile.feature.settings.display.ScreenFrameEditorBottomSheet
import com.swordfish.lemuroid.app.mobile.feature.settings.display.ScreenFrameOverlayCanvas
import com.swordfish.lemuroid.app.mobile.feature.settings.skins.SkinCalibrationOverlay
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.shared.game.BaseGameScreenViewModel
import com.swordfish.lemuroid.app.shared.game.RuntimeBannerState
import com.swordfish.lemuroid.app.shared.game.ShaderApplyStatus
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelTouchControls.Companion.MENU_LOADING_ANIMATION_MILLIS
import com.swordfish.lemuroid.app.shared.settings.HapticFeedbackMode
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinPresets
import com.swordfish.lemuroid.app.shared.skins.SkinButtonId
import com.swordfish.lemuroid.app.shared.skins.SkinScreenScaleMode
import com.swordfish.libretrodroid.ViewportAlignment
import com.swordfish.lemuroid.lib.controller.ControllerConfig
import com.swordfish.touchinput.controller.R
import com.swordfish.touchinput.radial.LemuroidPadTheme
import com.swordfish.touchinput.radial.LocalLemuroidPadTheme
import com.swordfish.touchinput.radial.sensors.TiltConfiguration
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import com.swordfish.touchinput.radial.ui.GlassSurface
import com.swordfish.touchinput.radial.ui.LemuroidButtonPressFeedback
import gg.padkit.PadKit
import gg.padkit.config.HapticFeedbackType
import gg.padkit.inputstate.InputState

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MobileGameScreen(viewModel: BaseGameScreenViewModel) {
    val colorScheme = MaterialTheme.colorScheme
    val octopusPadTheme =
        remember(colorScheme) {
            LemuroidPadTheme(
                primaryAccent = colorScheme.primary,
                onPrimaryAccent = colorScheme.onPrimary,
                secondaryAccent = colorScheme.secondary,
                onSecondaryAccent = colorScheme.onSecondary,
                tertiaryAccent = colorScheme.tertiary,
                onTertiaryAccent = colorScheme.onTertiary,
                surfaceBase = colorScheme.surfaceContainerLow,
                onSurfaceBase = colorScheme.onSurface,
                outlineBase = colorScheme.outline,
            )
        }

    val screenDisplaySettings by viewModel.screenDisplaySettings.collectAsStateWithLifecycle()
    val runtimeBanner by viewModel.runtimeBannerState.collectAsStateWithLifecycle()
    val activeCustomSkin by viewModel.activeCustomSkin.collectAsStateWithLifecycle()
    val currentSystemSkinConfig by viewModel.currentSystemSkinConfig.collectAsStateWithLifecycle()
    val showSkinCalibration by viewModel.isSkinCalibrationShown().collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val containerWidthPx = constraints.maxWidth.toFloat()
        val containerHeightPx = constraints.maxHeight.toFloat()
        val isLandscape = constraints.maxWidth > constraints.maxHeight

        LaunchedEffect(isLandscape) {
            val orientation =
                if (isLandscape) {
                    TouchControllerSettingsManager.Orientation.LANDSCAPE
                } else {
                    TouchControllerSettingsManager.Orientation.PORTRAIT
                }
            viewModel.onScreenOrientationChanged(orientation)
        }

        val controllerConfigState = viewModel.getTouchControllerConfig().collectAsStateWithLifecycle(null)
        val touchControlsVisibleState = viewModel.isTouchControllerVisible().collectAsStateWithLifecycle(false)
        val touchControllerSettingsState =
            viewModel
                .getTouchControlsSettings(density, WindowInsets.displayCutout)
                .collectAsStateWithLifecycle(null)

        val touchControllerSettings = touchControllerSettingsState.value
        val currentControllerConfig = controllerConfigState.value

        val tiltConfiguration =
            viewModel.getTiltConfiguration().collectAsStateWithLifecycle(TiltConfiguration.Disabled)
        val tiltSimulatedStates = viewModel.getSimulatedTiltEvents().collectAsStateWithLifecycle(InputState())
        val tiltSimulatedControls = remember { derivedStateOf { tiltConfiguration.value.controlIds() } }

        val touchGamePads = currentControllerConfig?.getTouchControllerConfig()
        val leftGamePad = touchGamePads?.leftComposable
        val rightGamePad = touchGamePads?.rightComposable

        val hapticFeedbackMode =
            viewModel
                .getTouchHapticFeedbackMode()
                .collectAsStateWithLifecycle(HapticFeedbackMode.NONE)

        val padHapticFeedback =
            when (hapticFeedbackMode.value) {
                HapticFeedbackMode.NONE -> HapticFeedbackType.NONE
                HapticFeedbackMode.PRESS -> HapticFeedbackType.PRESS
                HapticFeedbackMode.PRESS_RELEASE -> HapticFeedbackType.PRESS_RELEASE
            }

        val customSkin = activeCustomSkin
        val skinAssets = rememberSkinRenderAssets(customSkin?.imagePath, customSkin?.buttons.orEmpty())
        val skinImageRect =
            remember(
                containerWidthPx,
                containerHeightPx,
                customSkin?.imageWidth,
                customSkin?.imageHeight,
            ) {
                if (customSkin == null) {
                    Rect.Zero
                } else {
                    GamepadSkinPresets.computeFitImageRect(
                        containerWidth = containerWidthPx,
                        containerHeight = containerHeightPx,
                        imageWidth = customSkin.imageWidth,
                        imageHeight = customSkin.imageHeight,
                        alignBottom = true,
                    )
                }
            }

        PadKit(
            modifier = Modifier.fillMaxSize(),
            onInputEvents = { viewModel.handleVirtualInputEvent(it) },
            hapticFeedbackType = padHapticFeedback,
            simulatedState = tiltSimulatedStates,
            simulatedControlIds = tiltSimulatedControls,
        ) {
            val localContext = LocalContext.current
            val lifecycle = LocalLifecycleOwner.current

            val fullScreenPosition = remember { mutableStateOf<Rect?>(null) }
            val viewportPosition = remember { mutableStateOf<Rect?>(null) }

            // Never apply Modifier.clip to GLSurfaceView / GLRetroView.
            AndroidView(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { fullScreenPosition.value = it.boundsInRoot() },
                factory = {
                    viewModel.createRetroView(localContext, lifecycle)
                },
            )

            val fullPos = fullScreenPosition.value
            val viewPos = viewportPosition.value

            LaunchedEffect(fullPos, viewPos, customSkin) {
                val gameView = viewModel.retroGameView.retroGameViewFlow()
                if (customSkin != null) {
                    val box = customSkin.screenBox.sanitized()
                    gameView.stretchToViewport =
                        customSkin.screenScaleMode == SkinScreenScaleMode.STRETCH
                    gameView.viewportAlignment = ViewportAlignment.CENTER
                    gameView.viewport = RectF(box.x, box.y, box.right, box.bottom)
                    return@LaunchedEffect
                }
                gameView.stretchToViewport = false
                gameView.viewportAlignment = viewModel.retroGameView.defaultViewportAlignment
                if (fullPos == null || viewPos == null) return@LaunchedEffect
                if (fullPos.width <= 0f || fullPos.height <= 0f) return@LaunchedEffect
                val viewport =
                    RectF(
                        ((viewPos.left - fullPos.left) / fullPos.width).coerceIn(0f, 1f),
                        ((viewPos.top - fullPos.top) / fullPos.height).coerceIn(0f, 1f),
                        ((viewPos.right - fullPos.left) / fullPos.width).coerceIn(0f, 1f),
                        ((viewPos.bottom - fullPos.top) / fullPos.height).coerceIn(0f, 1f),
                    )
                gameView.viewport = viewport
            }

            // Screen & Frame viewport container (active when Default Controller is used; locked/hidden under Skin)
            ConstraintLayout(
                modifier = Modifier.fillMaxSize(),
                constraintSet =
                    GameScreenLayout.buildConstraintSet(
                        isLandscape,
                        currentControllerConfig?.allowTouchOverlay ?: true,
                    ),
            ) {
                if (customSkin == null) {
                    BoxWithConstraints(
                        modifier =
                            Modifier
                                .layoutId(GameScreenLayout.CONSTRAINTS_GAME_VIEW)
                                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val scale = screenDisplaySettings.effectiveScaleFraction
                        val targetWidth = maxWidth * scale
                        val targetHeight = maxHeight * scale
                        val spareX = (maxWidth - targetWidth) / 2f
                        val spareY = (maxHeight - targetHeight) / 2f
                        val shiftX = spareX * screenDisplaySettings.clampedOffsetX
                        val shiftY = spareY * screenDisplaySettings.clampedOffsetY

                        Box(
                            modifier =
                                Modifier
                                    .offset {
                                        IntOffset(
                                            x = shiftX.roundToPx(),
                                            y = shiftY.roundToPx(),
                                        )
                                    }
                                    .size(width = targetWidth, height = targetHeight)
                                    .onGloballyPositioned { viewportPosition.value = it.boundsInRoot() },
                        ) {
                            ScreenFrameOverlayCanvas(
                                settings = screenDisplaySettings,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                val isDefaultControlsVisible =
                    customSkin == null &&
                        touchControllerSettings != null &&
                        currentControllerConfig != null &&
                        touchControlsVisibleState.value

                if (isDefaultControlsVisible) {
                    CompositionLocalProvider(LocalLemuroidPadTheme provides octopusPadTheme) {
                        if (!isLandscape) {
                            PadContainer(
                                modifier = Modifier.layoutId(GameScreenLayout.CONSTRAINTS_BOTTOM_CONTAINER),
                            )
                        } else if (!currentControllerConfig.allowTouchOverlay) {
                            PadContainer(
                                modifier = Modifier.layoutId(GameScreenLayout.CONSTRAINTS_LEFT_CONTAINER),
                            )
                            PadContainer(
                                modifier = Modifier.layoutId(GameScreenLayout.CONSTRAINTS_RIGHT_CONTAINER),
                            )
                        }

                        leftGamePad?.invoke(
                            this,
                            Modifier.layoutId(GameScreenLayout.CONSTRAINTS_LEFT_PAD),
                            touchControllerSettings,
                        )
                        rightGamePad?.invoke(
                            this,
                            Modifier.layoutId(GameScreenLayout.CONSTRAINTS_RIGHT_PAD),
                            touchControllerSettings,
                        )

                        GameScreenRunningCentralMenu(
                            modifier = Modifier.layoutId(GameScreenLayout.CONSTRAINTS_GAME_CONTAINER),
                            controllerConfig = currentControllerConfig,
                            touchControllerSettings = touchControllerSettings,
                            viewModel = viewModel,
                        )
                    }
                }
            }

            // Transparent per-button Controller Skin overlay on top of the game viewport (zero ghosting)
            if (customSkin != null && !showSkinCalibration) {
                CustomSkinTouchLayer(
                    skinConfig = customSkin,
                    skinAssets = skinAssets,
                    imageRect = skinImageRect,
                    hapticFeedbackMode = hapticFeedbackMode.value,
                    onButtonStateChanged = viewModel::sendSkinKeyEvent,
                    onDpadDirectionChanged = viewModel::sendSkinDpadMotion,
                    onOpenMenu = viewModel::openInGameMenu,
                    onMechButtonDown = { id ->
                        if (id == SkinButtonId.L || id == SkinButtonId.R) {
                            viewModel.uiSoundManager.playMechShoulderClick()
                        } else {
                            viewModel.uiSoundManager.playMechFaceDown()
                        }
                    },
                    onMechButtonUp = { viewModel.uiSoundManager.playMechKeyUp() },
                    onMechDpadTick = { viewModel.uiSoundManager.playMechDpadTick() },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Non-blocking floating top status capsule (Cheat JNI + Shader)
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            RuntimeStatusFloatingBanner(
                banner = runtimeBanner,
                onDismiss = viewModel::dismissRuntimeBanner,
            )
        }

        val isLoading by viewModel.loadingState.collectAsStateWithLifecycle(true)

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ContainedLoadingIndicator()
            }
        }

        val showCheatsSheet by viewModel.isCheatsSheetShown().collectAsStateWithLifecycle()
        if (showCheatsSheet) {
            CheatManagerBottomSheet(
                game = viewModel.currentGame,
                isLiveInGame = true,
                onDismiss = { viewModel.showCheatsSheet(false) },
                onCheatsChanged = { updatedCheats ->
                    viewModel.applyActiveCheats(updatedCheats, showBanner = true)
                },
                onCheatToggledSound = { enabled ->
                    if (enabled) {
                        viewModel.uiSoundManager.playChimeOn()
                    } else {
                        viewModel.uiSoundManager.playChimeOff()
                    }
                },
            )
        }

        val showScreenFrameSheet by viewModel.isScreenFrameSheetShown().collectAsStateWithLifecycle()
        if (showScreenFrameSheet && customSkin == null) {
            ScreenFrameEditorBottomSheet(
                settings = screenDisplaySettings,
                onSelectSizePreset = viewModel::setScreenSizePreset,
                onScalePercentChanged = viewModel::setScreenScalePercent,
                onSelectPositionPreset = viewModel::setScreenPositionPreset,
                onOffsetXChanged = viewModel::setScreenOffsetX,
                onOffsetYChanged = viewModel::setScreenOffsetY,
                onResetPosition = viewModel::resetScreenPosition,
                onSelectFrameStyle = viewModel::setScreenFrameStyle,
                onFrameThicknessChanged = viewModel::setScreenFrameThicknessDp,
                onFrameOpacityChanged = viewModel::setScreenFrameOpacity,
                onDismiss = { viewModel.showScreenFrameSheet(false) },
            )
        }

        if (showSkinCalibration) {
            SkinCalibrationOverlay(
                skinConfig = currentSystemSkinConfig,
                onSave = { screenBox, buttons, scaleMode ->
                    viewModel.saveSkinCalibration(screenBox, buttons, scaleMode)
                },
                onDismiss = { viewModel.showSkinCalibration(false) },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RuntimeStatusFloatingBanner(
    banner: RuntimeBannerState?,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val spatialOffsetSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val spatialFloatSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val spatialSizeSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntSize>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()

    // Retain the last non-null banner so the spring Tuck-Out exit animates smoothly instead of
    // vanishing abruptly when the state resets to null.
    var lastBanner by remember { mutableStateOf(banner) }
    if (banner != null) {
        lastBanner = banner
    }

    AnimatedVisibility(
        visible = banner != null,
        enter =
            slideInVertically(spatialOffsetSpec) { -it } +
                scaleIn(
                    initialScale = 0.85f,
                    transformOrigin = TransformOrigin(0.5f, 0f),
                    animationSpec = spatialFloatSpec,
                ) +
                fadeIn(effectsSpec),
        exit =
            scaleOut(
                targetScale = 0.78f,
                transformOrigin = TransformOrigin(0.5f, 0f),
                animationSpec = spatialFloatSpec,
            ) +
                slideOutVertically(spatialOffsetSpec) { -it / 2 } +
                fadeOut(effectsSpec),
        modifier = modifier,
    ) {
        val displayBanner = lastBanner ?: return@AnimatedVisibility
        val targetContainerColor =
            if (displayBanner.isWarning) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.96f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
            }
        val targetContentColor =
            if (displayBanner.isWarning) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        val targetBorderColor =
            if (displayBanner.isWarning) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }

        val containerColor by animateColorAsState(
            targetValue = targetContainerColor,
            animationSpec = colorSpec,
            label = "runtime_banner_container_color",
        )
        val contentColor by animateColorAsState(
            targetValue = targetContentColor,
            animationSpec = colorSpec,
            label = "runtime_banner_content_color",
        )
        val borderColor by animateColorAsState(
            targetValue = targetBorderColor,
            animationSpec = colorSpec,
            label = "runtime_banner_border_color",
        )

        val isShaderError =
            displayBanner.shaderStatus == ShaderApplyStatus.COMPILE_ERROR ||
                displayBanner.shaderStatus == ShaderApplyStatus.FILE_NOT_FOUND
        val hasAlertMessage = !displayBanner.alertMessage.isNullOrBlank()
        val useExpandedShape = isShaderError || (hasAlertMessage && displayBanner.isWarning)

        Surface(
            shape = if (useExpandedShape) MaterialTheme.shapes.extraLarge else CircleShape,
            color = containerColor,
            contentColor = contentColor,
            tonalElevation = 4.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, borderColor),
            modifier =
                Modifier
                    .widthIn(max = 360.dp)
                    .heightIn(min = 48.dp)
                    .pointerInput(displayBanner.id) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount < -12f) {
                                onDismiss()
                            }
                        }
                    }
                    .clickable(onClick = onDismiss)
                    .testTag("in_game_runtime_status_banner"),
        ) {
            AnimatedContent(
                targetState = displayBanner,
                contentKey = { it.id },
                transitionSpec = {
                    (fadeIn(effectsSpec) + scaleIn(initialScale = 0.94f, animationSpec = spatialFloatSpec)) togetherWith
                        (fadeOut(effectsSpec) + scaleOut(targetScale = 0.94f, animationSpec = spatialFloatSpec))
                },
                modifier =
                    Modifier.animateContentSize(
                        animationSpec = spatialSizeSpec,
                        alignment = Alignment.Center,
                    ),
                label = "runtime_banner_content_morph",
            ) { current ->
                val shaderIcon =
                    when (current.shaderStatus) {
                        ShaderApplyStatus.APPLIED_SUCCESS -> Icons.Rounded.CheckCircle
                        ShaderApplyStatus.COMPILE_ERROR,
                        ShaderApplyStatus.FILE_NOT_FOUND,
                        -> Icons.Rounded.ErrorOutline
                        ShaderApplyStatus.DEFAULT_RESTORED -> Icons.Rounded.Tune
                    }
                val shaderIconTint =
                    when {
                        current.isWarning -> contentColor
                        current.shaderStatus == ShaderApplyStatus.APPLIED_SUCCESS -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.secondary
                    }
                val currentIsShaderError =
                    current.shaderStatus == ShaderApplyStatus.COMPILE_ERROR ||
                        current.shaderStatus == ShaderApplyStatus.FILE_NOT_FOUND
                val currentHasAlertMessage = !current.alertMessage.isNullOrBlank()

                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (currentHasAlertMessage) {
                        Icon(
                            imageVector = if (current.isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (current.isWarning) contentColor else MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = current.alertMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    } else {
                        if (!current.coreLabel.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (current.isWarning) contentColor else MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = current.coreLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.labelMedium,
                                color = contentColor.copy(alpha = 0.6f),
                            )
                        }
                        if (!current.patchLabel.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (current.isWarning) contentColor else MaterialTheme.colorScheme.tertiary,
                            )
                            Text(
                                text = current.patchLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.labelMedium,
                                color = contentColor.copy(alpha = 0.6f),
                            )
                        }
                        if (!current.cheatLabel.isNullOrBlank()) {
                            Icon(
                                imageVector = if (current.isWarning && !currentIsShaderError) Icons.Rounded.WarningAmber else Icons.Rounded.Code,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (current.isWarning) contentColor else MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = current.cheatLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.labelMedium,
                                color = contentColor.copy(alpha = 0.6f),
                            )
                        }
                        Icon(
                            imageVector = shaderIcon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = shaderIconTint,
                        )
                        Text(
                            text = current.shaderLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (currentIsShaderError) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = if (currentIsShaderError) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PadContainer(modifier: Modifier = Modifier) {
    val theme = LocalLemuroidPadTheme.current
    GlassSurface(
        modifier = modifier,
        cornerRadius = theme.level0CornerRadius,
        fillColor = theme.level0Fill,
        borderColor = theme.level0Border,
        shadowColor = theme.level0Shadow,
        shadowWidth = theme.level0ShadowWidth,
    )
}

@Composable
private fun GameScreenRunningCentralMenu(
    modifier: Modifier = Modifier,
    viewModel: BaseGameScreenViewModel,
    touchControllerSettings: TouchControllerSettingsManager.Settings,
    controllerConfig: ControllerConfig,
) {
    val menuPressed by viewModel.isMenuPressed().collectAsStateWithLifecycle(false)
    Box(
        modifier = modifier.wrapContentSize(),
        contentAlignment = Alignment.Center,
    ) {
        LemuroidButtonPressFeedback(
            pressed = menuPressed,
            animationDurationMillis = MENU_LOADING_ANIMATION_MILLIS,
            icon = R.drawable.button_menu,
        )
        MenuEditTouchControls(viewModel, controllerConfig, touchControllerSettings)
    }
}

@Composable
private fun MenuEditTouchControls(
    viewModel: BaseGameScreenViewModel,
    controllerConfig: ControllerConfig,
    touchControllerSettings: TouchControllerSettingsManager.Settings,
) {
    val showEditControls by viewModel.isEditControlShown().collectAsStateWithLifecycle(false)
    if (!showEditControls) return

    Dialog(onDismissRequest = { viewModel.showEditControls(false) }) {
        ElevatedCard(
            shape = MaterialTheme.shapes.extraLarge,
            colors =
                CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MenuEditTouchControlRow(Icons.Rounded.OpenInFull, "Scale", 0f) {
                    Slider(
                        value = touchControllerSettings.scale,
                        onValueChange = {
                            viewModel.updateTouchControllerSettings(
                                touchControllerSettings.copy(scale = it),
                            )
                        },
                    )
                }
                MenuEditTouchControlRow(Icons.Rounded.Height, "Horizontal Margin", 90f) {
                    Slider(
                        value = touchControllerSettings.marginX,
                        onValueChange = {
                            viewModel.updateTouchControllerSettings(
                                touchControllerSettings.copy(marginX = it),
                            )
                        },
                    )
                }
                MenuEditTouchControlRow(Icons.Rounded.Height, "Vertical Margin", 0f) {
                    Slider(
                        value = touchControllerSettings.marginY,
                        onValueChange = {
                            viewModel.updateTouchControllerSettings(
                                touchControllerSettings.copy(marginY = it),
                            )
                        },
                    )
                }
                if (controllerConfig.allowTouchRotation) {
                    MenuEditTouchControlRow(Icons.Rounded.RotateLeft, "Rotate", 0f) {
                        Slider(
                            value = touchControllerSettings.rotation,
                            onValueChange = {
                                viewModel.updateTouchControllerSettings(
                                    touchControllerSettings.copy(rotation = it),
                                )
                            },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FilledTonalButton(
                        onClick = { viewModel.resetTouchControls() },
                        shape = MaterialTheme.shapes.medium,
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                    ) {
                        Text(text = stringResource(R.string.touch_customize_button_reset))
                    }
                    Button(
                        onClick = { viewModel.showEditControls(false) },
                        shape = MaterialTheme.shapes.medium,
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                    ) {
                        Text(text = stringResource(R.string.touch_customize_button_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuEditTouchControlRow(
    icon: ImageVector,
    label: String,
    rotation: Float,
    slider: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            modifier = Modifier.rotate(rotation),
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
        )
        slider()
    }
}

@Preview(name = "In-Game Runtime Banner - GPU OK", widthDp = 360, showBackground = true)
@Composable
private fun RuntimeStatusFloatingBannerPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Box(modifier = Modifier.padding(16.dp)) {
            RuntimeStatusFloatingBanner(
                banner =
                    RuntimeBannerState(
                        id = 1L,
                        coreLabel = "melonDS DS",
                        cheatLabel = "2 Cheat aktif",
                        shaderLabel = "Shader aktif: LCD (Auto) • GPU OK",
                        shaderStatus = ShaderApplyStatus.APPLIED_SUCCESS,
                        isWarning = false,
                    ),
            )
        }
    }
}

@Preview(name = "In-Game Runtime Banner - Incompatible State", widthDp = 360, showBackground = true)
@Composable
private fun RuntimeStatusFloatingBannerWarningPreview() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Box(modifier = Modifier.padding(16.dp)) {
            RuntimeStatusFloatingBanner(
                banner =
                    RuntimeBannerState(
                        id = 2L,
                        coreLabel = "melonDS DS",
                        alertMessage = "Save state tidak kompatibel dengan core melonDS DS",
                        isWarning = true,
                    ),
            )
        }
    }
}
