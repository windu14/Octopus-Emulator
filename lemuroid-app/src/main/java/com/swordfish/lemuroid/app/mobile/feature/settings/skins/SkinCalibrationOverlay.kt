package com.swordfish.lemuroid.app.mobile.feature.settings.skins

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinConfig
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinPresets
import com.swordfish.lemuroid.app.shared.skins.NormalizedRect
import com.swordfish.lemuroid.app.shared.skins.SkinButtonId
import com.swordfish.lemuroid.app.shared.skins.SkinButtonLayout
import com.swordfish.lemuroid.app.shared.skins.SkinScreenScaleMode
import java.io.File
import kotlin.math.roundToInt

private enum class CalibrationMode {
    SCREEN_BOX,
    BUTTONS,
}

private enum class CornerHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SkinCalibrationOverlay(
    skinConfig: GamepadSkinConfig,
    onSave: (NormalizedRect, List<SkinButtonLayout>, SkinScreenScaleMode) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismiss)

    var mode by remember { mutableStateOf(CalibrationMode.SCREEN_BOX) }
    var draftScreenBox by remember(skinConfig.systemId, skinConfig.imagePath) {
        mutableStateOf(skinConfig.screenBox)
    }
    var draftScaleMode by remember(skinConfig.systemId, skinConfig.imagePath) {
        mutableStateOf(skinConfig.screenScaleMode)
    }
    var draftButtons by remember(skinConfig.systemId, skinConfig.imagePath) {
        mutableStateOf(skinConfig.buttons)
    }
    var selectedButtonId by remember(skinConfig.systemId) {
        mutableStateOf<SkinButtonId?>(SkinButtonId.DPAD)
    }
    var isPanelExpanded by remember { mutableStateOf(true) }
    var isPanelAtTop by remember { mutableStateOf(true) }
    var isDraggingAny by remember { mutableStateOf(false) }

    val skinBitmap =
        remember(skinConfig.imagePath) {
            val path = skinConfig.imagePath
            if (path.isNullOrBlank() || !File(path).exists()) {
                null
            } else {
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
        }

    val topFill = Color(skinConfig.topFillColorArgb.toInt())
    val bottomFill = Color(skinConfig.bottomFillColorArgb.toInt())
    val panelAlpha by animateFloatAsState(
        targetValue = if (isDraggingAny) 0.20f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "calibration_panel_drag_alpha",
    )

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(topFill, bottomFill)))
                .testTag("skin_calibration_overlay"),
    ) {
        val density = LocalDensity.current
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val imageRect =
            remember(containerWidthPx, containerHeightPx, skinConfig.imageWidth, skinConfig.imageHeight) {
                GamepadSkinPresets.computeFitImageRect(
                    containerWidth = containerWidthPx,
                    containerHeight = containerHeightPx,
                    imageWidth = skinConfig.imageWidth.takeIf { it > 0 } ?: 1080,
                    imageHeight = skinConfig.imageHeight.takeIf { it > 0 } ?: 1920,
                    alignBottom = true,
                )
            }

        // Skin preview layer (ContentScale.Fit anchored cleanly at bottom)
        if (skinBitmap != null) {
            Image(
                bitmap = skinBitmap,
                contentDescription = stringResource(R.string.skin_preview_cd),
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            )
        }

        val primaryColor = MaterialTheme.colorScheme.primary
        val secondaryColor = MaterialTheme.colorScheme.secondary
        val screenScreenRect = draftScreenBox.toScreenRect(imageRect)
        val systemAspect =
            if (skinConfig.systemId.equals(GamepadSkinConfig.SYSTEM_NDS, ignoreCase = true)) {
                256f / 384f
            } else {
                3f / 2f
            }

        // Calibration guides for skin bounds, screen box, and Fit aspect preview
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(imageRect.left, imageRect.top),
                size = Size(imageRect.width, imageRect.height),
                style = Stroke(width = 1.5.dp.toPx()),
            )

            val isEditingScreen = mode == CalibrationMode.SCREEN_BOX
            drawRect(
                color =
                    if (isEditingScreen) {
                        primaryColor.copy(alpha = 0.22f)
                    } else {
                        primaryColor.copy(alpha = 0.10f)
                    },
                topLeft = Offset(screenScreenRect.left, screenScreenRect.top),
                size = Size(screenScreenRect.width, screenScreenRect.height),
            )

            // When in Fit mode, display inner proportional console video guide inside the box
            if (draftScaleMode == SkinScreenScaleMode.FIT &&
                screenScreenRect.width > 4f &&
                screenScreenRect.height > 4f
            ) {
                val boxAspect = screenScreenRect.width / screenScreenRect.height
                val fitW: Float
                val fitH: Float
                if (systemAspect > boxAspect) {
                    fitW = screenScreenRect.width
                    fitH = screenScreenRect.width / systemAspect
                } else {
                    fitH = screenScreenRect.height
                    fitW = screenScreenRect.height * systemAspect
                }
                val fitLeft = screenScreenRect.left + (screenScreenRect.width - fitW) / 2f
                val fitTop = screenScreenRect.top + (screenScreenRect.height - fitH) / 2f
                drawRect(
                    color = Color.White.copy(alpha = if (isEditingScreen) 0.72f else 0.32f),
                    topLeft = Offset(fitLeft, fitTop),
                    size = Size(fitW, fitH),
                    style =
                        Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        ),
                )
            }

            drawRect(
                color =
                    if (isEditingScreen) {
                        primaryColor
                    } else {
                        primaryColor.copy(alpha = 0.48f)
                    },
                topLeft = Offset(screenScreenRect.left, screenScreenRect.top),
                size = Size(screenScreenRect.width, screenScreenRect.height),
                style = Stroke(width = if (isEditingScreen) 3.dp.toPx() else 1.5.dp.toPx()),
            )
        }

        if (mode == CalibrationMode.SCREEN_BOX) {
            ScreenBoxDragOverlay(
                imageRect = imageRect,
                screenBox = draftScreenBox,
                onScreenBoxChange = { draftScreenBox = it.sanitized() },
                onDragStateChange = { dragging -> isDraggingAny = dragging },
            )
        }

        // Render calibrated button hitboxes (interactive only in BUTTONS mode)
        draftButtons.forEach { button ->
            val rect = button.toScreenRect(imageRect)
            val isEditingButtons = mode == CalibrationMode.BUTTONS
            val isSelected = isEditingButtons && selectedButtonId == button.id
            ButtonHitboxHandle(
                button = button,
                rect = rect,
                imageRect = imageRect,
                interactive = isEditingButtons,
                selected = isSelected,
                accentColor = if (isSelected) primaryColor else secondaryColor,
                onSelect = { selectedButtonId = button.id },
                onDragStateChange = { dragging -> isDraggingAny = dragging },
                onMove = { dxNorm, dyNorm ->
                    selectedButtonId = button.id
                    draftButtons =
                        draftButtons.map { existing ->
                            if (existing.id == button.id) {
                                existing.copy(
                                    centerX = existing.centerX + dxNorm,
                                    centerY = existing.centerY + dyNorm,
                                ).sanitized()
                            } else {
                                existing
                            }
                        }
                },
            )
        }

        // Single Collapsible Floating Control Panel (Top or Bottom, auto-fades while dragging)
        val panelAlignment =
            when {
                isPanelExpanded && isPanelAtTop -> Alignment.TopCenter
                isPanelExpanded && !isPanelAtTop -> Alignment.BottomCenter
                !isPanelExpanded && isPanelAtTop -> Alignment.TopEnd
                else -> Alignment.BottomEnd
            }

        val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

        Box(
            modifier =
                Modifier
                    .align(panelAlignment)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .graphicsLayer { alpha = panelAlpha },
        ) {
            AnimatedContent(
                targetState = isPanelExpanded,
                transitionSpec = {
                    (fadeIn(effectsSpec) + scaleIn(initialScale = 0.92f, animationSpec = effectsSpec))
                        .togetherWith(
                            fadeOut(effectsSpec) + scaleOut(targetScale = 0.92f, animationSpec = effectsSpec),
                        )
                        .using(SizeTransform(clip = false) { _, _ -> spatialSizeSpec })
                },
                label = "calibration_panel_expand_transition",
            ) { expanded ->
                if (!expanded) {
                    CollapsedCalibrationPill(
                        mode = mode,
                        isAtTop = isPanelAtTop,
                        enabled = !isDraggingAny,
                        onExpand = { isPanelExpanded = true },
                    )
                } else {
                    ExpandedCalibrationPanel(
                        systemId = skinConfig.systemId,
                        mode = mode,
                        scaleMode = draftScaleMode,
                        screenBox = draftScreenBox,
                        buttons = draftButtons,
                        selectedButtonId = selectedButtonId,
                        isAtTop = isPanelAtTop,
                        enabled = !isDraggingAny,
                        onModeSelected = { mode = it },
                        onScaleModeSelected = { draftScaleMode = it },
                        onToggleMenuButton = { includeMenu ->
                            if (includeMenu) {
                                if (draftButtons.none { it.id == SkinButtonId.MENU }) {
                                    val menuButton = GamepadSkinPresets.defaultMenuButton(skinConfig.systemId)
                                    draftButtons = draftButtons + menuButton
                                    selectedButtonId = SkinButtonId.MENU
                                }
                            } else {
                                draftButtons = draftButtons.filterNot { it.id == SkinButtonId.MENU }
                                if (selectedButtonId == SkinButtonId.MENU) {
                                    selectedButtonId = SkinButtonId.DPAD
                                }
                            }
                        },
                        onSelectedButtonWidthChange = { targetId, newWidth ->
                            val currentButton =
                                draftButtons.firstOrNull { it.id == targetId }
                                    ?: return@ExpandedCalibrationPanel
                            val ratio = (currentButton.height / currentButton.width).coerceIn(0.35f, 1.35f)
                            draftButtons =
                                draftButtons.map { item ->
                                    if (item.id == targetId) {
                                        item.copy(
                                            width = newWidth,
                                            height = newWidth * ratio,
                                        ).sanitized()
                                    } else {
                                        item
                                    }
                                }
                        },
                        onSwapPosition = { isPanelAtTop = !isPanelAtTop },
                        onCollapse = { isPanelExpanded = false },
                        onReset = {
                            draftScreenBox = GamepadSkinPresets.defaultScreenBox(skinConfig.systemId)
                            draftScaleMode = SkinScreenScaleMode.FIT
                            draftButtons = GamepadSkinPresets.defaultButtons(skinConfig.systemId)
                            selectedButtonId = SkinButtonId.DPAD
                        },
                        onCancel = onDismiss,
                        onSave = {
                            onSave(
                                draftScreenBox.sanitized(),
                                draftButtons.map { it.sanitized() },
                                draftScaleMode,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsedCalibrationPill(
    mode: CalibrationMode,
    isAtTop: Boolean,
    enabled: Boolean,
    onExpand: () -> Unit,
) {
    Surface(
        onClick = onExpand,
        enabled = enabled,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier =
            Modifier
                .heightIn(min = 48.dp)
                .testTag("skin_calib_expand_pill"),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (mode == CalibrationMode.SCREEN_BOX) Icons.Rounded.CropFree else Icons.Rounded.Gamepad,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.skin_calibrate_panel_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
            Icon(
                imageVector = if (isAtTop) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                contentDescription = stringResource(R.string.skin_calibrate_expand_cd),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ExpandedCalibrationPanel(
    systemId: String,
    mode: CalibrationMode,
    scaleMode: SkinScreenScaleMode,
    screenBox: NormalizedRect,
    buttons: List<SkinButtonLayout>,
    selectedButtonId: SkinButtonId?,
    isAtTop: Boolean,
    enabled: Boolean,
    onModeSelected: (CalibrationMode) -> Unit,
    onScaleModeSelected: (SkinScreenScaleMode) -> Unit,
    onToggleMenuButton: (Boolean) -> Unit,
    onSelectedButtonWidthChange: (SkinButtonId, Float) -> Unit,
    onSwapPosition: () -> Unit,
    onCollapse: () -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier =
            Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .testTag("skin_calib_floating_panel"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Compact header: title + swap Top/Bottom + collapse
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${stringResource(R.string.skin_calibrate_panel_title)} • ${systemId.uppercase()}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val moveTooltip =
                        stringResource(
                            if (isAtTop) {
                                R.string.skin_calibrate_move_bottom_cd
                            } else {
                                R.string.skin_calibrate_move_top_cd
                            },
                        )
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(moveTooltip) } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(
                            onClick = onSwapPosition,
                            enabled = enabled,
                            modifier = Modifier.testTag("skin_calib_swap_position_button"),
                        ) {
                            Icon(
                                imageVector =
                                    if (isAtTop) {
                                        Icons.Rounded.VerticalAlignBottom
                                    } else {
                                        Icons.Rounded.VerticalAlignTop
                                    },
                                contentDescription = moveTooltip,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    val collapseTooltip = stringResource(R.string.skin_calibrate_collapse_cd)
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(collapseTooltip) } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(
                            onClick = onCollapse,
                            enabled = enabled,
                            modifier = Modifier.testTag("skin_calib_collapse_button"),
                        ) {
                            Icon(
                                imageVector =
                                    if (isAtTop) {
                                        Icons.Rounded.ExpandLess
                                    } else {
                                        Icons.Rounded.ExpandMore
                                    },
                                contentDescription = collapseTooltip,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Mode switch: Edit Layar | Edit Tombol
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                val modes =
                    listOf(
                        Triple(CalibrationMode.SCREEN_BOX, R.string.skin_calibrate_mode_screen, Icons.Rounded.CropFree),
                        Triple(CalibrationMode.BUTTONS, R.string.skin_calibrate_mode_buttons, Icons.Rounded.Gamepad),
                    )
                modes.forEachIndexed { index, (itemMode, labelRes, icon) ->
                    val shapes =
                        if (index == 0) {
                            ButtonGroupDefaults.connectedLeadingButtonShapes()
                        } else {
                            ButtonGroupDefaults.connectedTrailingButtonShapes()
                        }
                    ToggleButton(
                        checked = mode == itemMode,
                        onCheckedChange = { onModeSelected(itemMode) },
                        enabled = enabled,
                        shapes = shapes,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        colors =
                            ToggleButtonDefaults.tonalToggleButtonColors(
                                checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics { role = Role.RadioButton }
                                .testTag("skin_calib_mode_${itemMode.name.lowercase()}"),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // Context controls for selected mode
            if (mode == CalibrationMode.SCREEN_BOX) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    val scaleModes =
                        listOf(
                            Triple(
                                SkinScreenScaleMode.FIT,
                                R.string.skin_calibrate_scale_fit,
                                Icons.Rounded.AspectRatio,
                            ),
                            Triple(
                                SkinScreenScaleMode.STRETCH,
                                R.string.skin_calibrate_scale_stretch,
                                Icons.Rounded.FitScreen,
                            ),
                        )
                    scaleModes.forEachIndexed { index, (itemScale, labelRes, icon) ->
                        val shapes =
                            if (index == 0) {
                                ButtonGroupDefaults.connectedLeadingButtonShapes()
                            } else {
                                ButtonGroupDefaults.connectedTrailingButtonShapes()
                            }
                        ToggleButton(
                            checked = scaleMode == itemScale,
                            onCheckedChange = { onScaleModeSelected(itemScale) },
                            enabled = enabled,
                            shapes = shapes,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            colors =
                                ToggleButtonDefaults.tonalToggleButtonColors(
                                    checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ),
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics { role = Role.RadioButton }
                                    .testTag("skin_calib_scale_${itemScale.name.lowercase()}"),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                Text(
                    text =
                        stringResource(
                            R.string.skin_calibrate_screen_hint,
                            (screenBox.width * 100f).roundToInt(),
                            (screenBox.height * 100f).roundToInt(),
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            } else {
                val hasMenuButton = buttons.any { it.id == SkinButtonId.MENU }
                val activeButton = buttons.firstOrNull { it.id == selectedButtonId }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FilterChip(
                        selected = hasMenuButton,
                        onClick = { onToggleMenuButton(!hasMenuButton) },
                        enabled = enabled,
                        label = {
                            Text(
                                text = stringResource(R.string.skin_calibrate_menu_button_toggle),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        modifier = Modifier.testTag("skin_calib_menu_button_chip"),
                    )

                    if (activeButton != null) {
                        Text(
                            text = stringResource(R.string.skin_calibrate_button_size, activeButton.id.shortLabel),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                if (activeButton != null) {
                    Slider(
                        value = activeButton.width,
                        onValueChange = { newWidth -> onSelectedButtonWidthChange(activeButton.id, newWidth) },
                        enabled = enabled,
                        valueRange = 0.08f..0.40f,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .testTag("skin_calib_button_size_slider"),
                    )
                }
            }

            // Action row: IconButton Reset (tooltip) + Batal + spacious Simpan (zero ellipsis at 360dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val resetTooltip = stringResource(R.string.skin_calibrate_reset_cd)
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text(resetTooltip) } },
                    state = rememberTooltipState(),
                ) {
                    OutlinedIconButton(
                        onClick = onReset,
                        enabled = enabled,
                        modifier = Modifier.testTag("skin_calib_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = resetTooltip,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onCancel,
                    enabled = enabled,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier =
                        Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp)
                            .testTag("skin_calib_cancel_button"),
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                Button(
                    onClick = onSave,
                    enabled = enabled,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier =
                        Modifier
                            .weight(1.25f)
                            .heightIn(min = 48.dp)
                            .testTag("skin_calib_save_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.skin_calibrate_save),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenBoxDragOverlay(
    imageRect: Rect,
    screenBox: NormalizedRect,
    onScreenBoxChange: (NormalizedRect) -> Unit,
    onDragStateChange: (Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val rect = screenBox.toScreenRect(imageRect)
    val boxWidthDp = with(density) { rect.width.toDp() }
    val boxHeightDp = with(density) { rect.height.toDp() }
    val handleTouchPx = with(density) { 48.dp.toPx() }
    val halfHandlePx = handleTouchPx / 2f

    var latestBox by remember { mutableStateOf(screenBox) }
    latestBox = screenBox

    // Main draggable body
    Box(
        modifier =
            Modifier
                .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                .size(width = boxWidthDp, height = boxHeightDp)
                .pointerInput(imageRect) {
                    detectDragGestures(
                        onDragStart = { onDragStateChange(true) },
                        onDragEnd = { onDragStateChange(false) },
                        onDragCancel = { onDragStateChange(false) },
                    ) { change, dragAmount ->
                        change.consume()
                        if (imageRect.width <= 0f || imageRect.height <= 0f) return@detectDragGestures
                        val dx = dragAmount.x / imageRect.width
                        val dy = dragAmount.y / imageRect.height
                        val cur = latestBox
                        onScreenBoxChange(cur.copy(x = cur.x + dx, y = cur.y + dy))
                    }
                }
                .testTag("skin_calib_screen_box"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f),
        ) {
            Text(
                text = stringResource(R.string.skin_calibrate_screen_badge),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }

    // 4 Corner resize handles (48dp touch target each)
    val corners =
        listOf(
            CornerHandle.TOP_LEFT to Offset(rect.left, rect.top),
            CornerHandle.TOP_RIGHT to Offset(rect.right, rect.top),
            CornerHandle.BOTTOM_LEFT to Offset(rect.left, rect.bottom),
            CornerHandle.BOTTOM_RIGHT to Offset(rect.right, rect.bottom),
        )

    corners.forEach { (corner, anchor) ->
        Box(
            modifier =
                Modifier
                    .offset {
                        IntOffset(
                            (anchor.x - halfHandlePx).roundToInt(),
                            (anchor.y - halfHandlePx).roundToInt(),
                        )
                    }
                    .size(48.dp)
                    .pointerInput(imageRect, corner) {
                        detectDragGestures(
                            onDragStart = { onDragStateChange(true) },
                            onDragEnd = { onDragStateChange(false) },
                            onDragCancel = { onDragStateChange(false) },
                        ) { change, dragAmount ->
                            change.consume()
                            if (imageRect.width <= 0f || imageRect.height <= 0f) return@detectDragGestures
                            val dx = dragAmount.x / imageRect.width
                            val dy = dragAmount.y / imageRect.height
                            val cur = latestBox
                            val updated =
                                when (corner) {
                                    CornerHandle.TOP_LEFT -> {
                                        val newX = (cur.x + dx).coerceIn(0f, cur.right - NormalizedRect.MIN_SIZE)
                                        val newY = (cur.y + dy).coerceIn(0f, cur.bottom - NormalizedRect.MIN_SIZE)
                                        NormalizedRect(newX, newY, cur.right - newX, cur.bottom - newY)
                                    }
                                    CornerHandle.TOP_RIGHT -> {
                                        val newRight = (cur.right + dx).coerceIn(cur.x + NormalizedRect.MIN_SIZE, 1f)
                                        val newY = (cur.y + dy).coerceIn(0f, cur.bottom - NormalizedRect.MIN_SIZE)
                                        NormalizedRect(cur.x, newY, newRight - cur.x, cur.bottom - newY)
                                    }
                                    CornerHandle.BOTTOM_LEFT -> {
                                        val newX = (cur.x + dx).coerceIn(0f, cur.right - NormalizedRect.MIN_SIZE)
                                        val newBottom = (cur.bottom + dy).coerceIn(cur.y + NormalizedRect.MIN_SIZE, 1f)
                                        NormalizedRect(newX, cur.y, cur.right - newX, newBottom - cur.y)
                                    }
                                    CornerHandle.BOTTOM_RIGHT -> {
                                        val newRight = (cur.right + dx).coerceIn(cur.x + NormalizedRect.MIN_SIZE, 1f)
                                        val newBottom = (cur.bottom + dy).coerceIn(cur.y + NormalizedRect.MIN_SIZE, 1f)
                                        NormalizedRect(cur.x, cur.y, newRight - cur.x, newBottom - cur.y)
                                    }
                                }
                            onScreenBoxChange(updated)
                        }
                    }
                    .testTag("skin_calib_corner_${corner.name.lowercase()}"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.size(20.dp),
            ) {}
        }
    }
}

@Composable
private fun ButtonHitboxHandle(
    button: SkinButtonLayout,
    rect: Rect,
    imageRect: Rect,
    interactive: Boolean,
    selected: Boolean,
    accentColor: Color,
    onSelect: () -> Unit,
    onDragStateChange: (Boolean) -> Unit,
    onMove: (Float, Float) -> Unit,
) {
    val density = LocalDensity.current
    val widthDp = with(density) { rect.width.toDp() }.coerceAtLeast(48.dp)
    val heightDp = with(density) { rect.height.toDp() }.coerceAtLeast(48.dp)
    val leftPx = (rect.center.x - with(density) { widthDp.toPx() } / 2f).roundToInt()
    val topPx = (rect.center.y - with(density) { heightDp.toPx() } / 2f).roundToInt()

    val shape =
        when (button.id) {
            SkinButtonId.DPAD -> RoundedCornerShape(18.dp)
            SkinButtonId.L, SkinButtonId.R -> RoundedCornerShape(percent = 36)
            else -> CircleShape
        }

    val interactionModifier =
        if (interactive) {
            Modifier
                .pointerInput(button.id, imageRect) {
                    detectTapGestures(onTap = { onSelect() })
                }
                .pointerInput(button.id, imageRect) {
                    detectDragGestures(
                        onDragStart = {
                            onSelect()
                            onDragStateChange(true)
                        },
                        onDragEnd = { onDragStateChange(false) },
                        onDragCancel = { onDragStateChange(false) },
                    ) { change, dragAmount ->
                        change.consume()
                        if (imageRect.width <= 0f || imageRect.height <= 0f) return@detectDragGestures
                        onMove(dragAmount.x / imageRect.width, dragAmount.y / imageRect.height)
                    }
                }
        } else {
            Modifier
        }

    Surface(
        shape = shape,
        color =
            when {
                selected -> accentColor.copy(alpha = 0.42f)
                interactive -> accentColor.copy(alpha = 0.24f)
                else -> Color.White.copy(alpha = 0.10f)
            },
        border =
            BorderStroke(
                width = if (selected) 2.5.dp else 1.5.dp,
                color =
                    when {
                        selected -> accentColor
                        interactive -> Color.White.copy(alpha = 0.85f)
                        else -> Color.White.copy(alpha = 0.35f)
                    },
            ),
        modifier =
            Modifier
                .offset { IntOffset(leftPx, topPx) }
                .size(width = widthDp, height = heightDp)
                .then(interactionModifier)
                .testTag("skin_calib_btn_${button.id.name.lowercase()}"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = button.id.shortLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Preview(name = "Skin Calibration - GBA Dark 360dp", widthDp = 360, heightDp = 760, showBackground = true)
@Composable
private fun SkinCalibrationDarkPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        SkinCalibrationOverlay(
            skinConfig = GamepadSkinConfig(systemId = GamepadSkinConfig.SYSTEM_GBA),
            onSave = { _, _, _ -> },
            onDismiss = {},
        )
    }
}

@Preview(name = "Skin Calibration - NDS Light 360dp", widthDp = 360, heightDp = 760, showBackground = true)
@Composable
private fun SkinCalibrationNdsLightPreview() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        SkinCalibrationOverlay(
            skinConfig =
                GamepadSkinConfig(
                    systemId = GamepadSkinConfig.SYSTEM_NDS,
                    screenScaleMode = SkinScreenScaleMode.STRETCH,
                    buttons =
                        GamepadSkinPresets.defaultButtons(GamepadSkinConfig.SYSTEM_NDS) +
                            GamepadSkinPresets.defaultMenuButton(GamepadSkinConfig.SYSTEM_NDS),
                ),
            onSave = { _, _, _ -> },
            onDismiss = {},
        )
    }
}
