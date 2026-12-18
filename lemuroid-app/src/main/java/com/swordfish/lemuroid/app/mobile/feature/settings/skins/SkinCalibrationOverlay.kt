package com.swordfish.lemuroid.app.mobile.feature.settings.skins

import android.graphics.Bitmap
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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.OpenInFull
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private enum class CalibrationEditMode {
    SCREEN,
    BUTTONS,
}

private enum class ScreenCorner {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
}

/**
 * Full-screen calibration overlay for Controller Skins.
 * Supports:
 * 1) Edit Layar: move game screen position, resize via 4 corner handles or sliders, and toggle Fit vs Stretch.
 * 2) Edit Tombol: align button crop regions & hitboxes over the transparent controller PNG.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SkinCalibrationOverlay(
    skinConfig: GamepadSkinConfig,
    onSave: (NormalizedRect, List<SkinButtonLayout>, SkinScreenScaleMode) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismiss)

    var editMode by remember(skinConfig.systemId) { mutableStateOf(CalibrationEditMode.SCREEN) }
    var draftScreenBox by remember(skinConfig.systemId, skinConfig.imagePath) {
        mutableStateOf(skinConfig.screenBox.sanitized())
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
    var isPanelAtTop by remember { mutableStateOf(false) }
    var isDraggingAny by remember { mutableStateOf(false) }

    var skinBitmap by remember(skinConfig.imagePath) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(skinConfig.imagePath) {
        val path = skinConfig.imagePath
        skinBitmap =
            if (path.isNullOrBlank()) {
                null
            } else {
                withContext(Dispatchers.IO) {
                    if (!File(path).exists()) return@withContext null
                    runCatching {
                        val opts =
                            BitmapFactory.Options().apply {
                                inPreferredConfig = Bitmap.Config.ARGB_8888
                            }
                        BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
                    }.getOrNull()
                }
            }
    }

    val panelAlpha by animateFloatAsState(
        targetValue = if (isDraggingAny) 0.18f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "calibration_panel_drag_alpha",
    )

    val canvasBackdrop = MaterialTheme.colorScheme.surfaceContainerLowest

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .background(canvasBackdrop)
                .testTag("skin_calibration_overlay"),
    ) {
        val density = LocalDensity.current
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val fullContainerRect =
            remember(containerWidthPx, containerHeightPx) {
                Rect(0f, 0f, containerWidthPx, containerHeightPx)
            }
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

        // Subtle dark transparency checker grid behind the imported controller PNG
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellSize = 18.dp.toPx()
            val cols = (size.width / cellSize).toInt() + 1
            val rows = (size.height / cellSize).toInt() + 1
            val checkerColor = Color.White.copy(alpha = 0.04f)
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if ((r + c) % 2 == 0) {
                        drawRect(
                            color = checkerColor,
                            topLeft = Offset(c * cellSize, r * cellSize),
                            size = Size(cellSize, cellSize),
                        )
                    }
                }
            }
        }

        // Transparent controller PNG preview anchored at bottom
        skinBitmap?.let { bitmap ->
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.skin_preview_cd),
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter,
                modifier = Modifier.fillMaxSize(),
            )
        }

        val primaryColor = MaterialTheme.colorScheme.primary
        val secondaryColor = MaterialTheme.colorScheme.secondary
        val tertiaryColor = MaterialTheme.colorScheme.tertiary

        // Subtle outer boundary guide for skin artwork
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                color = Color.White.copy(alpha = 0.20f),
                topLeft = Offset(imageRect.left, imageRect.top),
                size = Size(imageRect.width, imageRect.height),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        val screenRect = draftScreenBox.toScreenRect(fullContainerRect)

        // Interactive or reference Game Screen area box
        if (editMode == CalibrationEditMode.SCREEN) {
            ScreenBoxCalibrationHandle(
                screenBox = draftScreenBox,
                screenRect = screenRect,
                containerRect = fullContainerRect,
                scaleMode = draftScaleMode,
                accentColor = tertiaryColor,
                onDragStateChange = { dragging -> isDraggingAny = dragging },
                onMove = { dxNorm, dyNorm ->
                    draftScreenBox =
                        draftScreenBox.copy(
                            x = draftScreenBox.x + dxNorm,
                            y = draftScreenBox.y + dyNorm,
                        ).sanitized()
                },
                onResizeCorner = { corner, dxNorm, dyNorm ->
                    draftScreenBox =
                        resizeNormalizedRect(
                            rect = draftScreenBox,
                            corner = corner,
                            dx = dxNorm,
                            dy = dyNorm,
                        )
                },
            )
        } else {
            // Reference dashed outline of game screen while calibrating buttons
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    color = tertiaryColor.copy(alpha = 0.45f),
                    topLeft = Offset(screenRect.left, screenRect.top),
                    size = Size(screenRect.width, screenRect.height),
                    style =
                        Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                        ),
                )
            }
        }

        // Button hitboxes (draggable in BUTTONS mode, translucent visual reference in SCREEN mode)
        draftButtons.forEach { button ->
            val rect = button.toScreenRect(imageRect)
            val isSelected = editMode == CalibrationEditMode.BUTTONS && selectedButtonId == button.id
            ButtonHitboxHandle(
                button = button,
                rect = rect,
                imageRect = imageRect,
                interactive = editMode == CalibrationEditMode.BUTTONS,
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

        // Collapsible Floating Control Panel (Top or Bottom, auto-fades while dragging)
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
                        editMode = editMode,
                        isAtTop = isPanelAtTop,
                        enabled = !isDraggingAny,
                        onExpand = { isPanelExpanded = true },
                    )
                } else {
                    ExpandedCalibrationPanel(
                        systemId = skinConfig.systemId,
                        editMode = editMode,
                        screenBox = draftScreenBox,
                        scaleMode = draftScaleMode,
                        buttons = draftButtons,
                        selectedButtonId = selectedButtonId,
                        isAtTop = isPanelAtTop,
                        enabled = !isDraggingAny,
                        onSelectEditMode = { newMode ->
                            editMode = newMode
                            // Move panel out of the way automatically when switching modes
                            isPanelAtTop = newMode == CalibrationEditMode.BUTTONS
                        },
                        onSelectScaleMode = { draftScaleMode = it },
                        onScreenWidthChange = { newWidth ->
                            val centerX = draftScreenBox.x + draftScreenBox.width / 2f
                            draftScreenBox =
                                draftScreenBox.copy(
                                    x = centerX - newWidth / 2f,
                                    width = newWidth,
                                ).sanitized()
                        },
                        onScreenHeightChange = { newHeight ->
                            val centerY = draftScreenBox.y + draftScreenBox.height / 2f
                            draftScreenBox =
                                draftScreenBox.copy(
                                    y = centerY - newHeight / 2f,
                                    height = newHeight,
                                ).sanitized()
                        },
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
                            if (editMode == CalibrationEditMode.SCREEN) {
                                draftScreenBox = GamepadSkinPresets.defaultScreenBox(skinConfig.systemId)
                                draftScaleMode = SkinScreenScaleMode.FIT
                            } else {
                                draftButtons = GamepadSkinPresets.defaultButtons(skinConfig.systemId)
                                selectedButtonId = SkinButtonId.DPAD
                            }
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

private fun resizeNormalizedRect(
    rect: NormalizedRect,
    corner: ScreenCorner,
    dx: Float,
    dy: Float,
): NormalizedRect {
    var left = rect.x
    var top = rect.y
    var right = rect.x + rect.width
    var bottom = rect.y + rect.height
    val minSize = 0.14f

    when (corner) {
        ScreenCorner.TOP_LEFT -> {
            left = (left + dx).coerceIn(0f, right - minSize)
            top = (top + dy).coerceIn(0f, bottom - minSize)
        }
        ScreenCorner.TOP_RIGHT -> {
            right = (right + dx).coerceIn(left + minSize, 1f)
            top = (top + dy).coerceIn(0f, bottom - minSize)
        }
        ScreenCorner.BOTTOM_LEFT -> {
            left = (left + dx).coerceIn(0f, right - minSize)
            bottom = (bottom + dy).coerceIn(top + minSize, 1f)
        }
        ScreenCorner.BOTTOM_RIGHT -> {
            right = (right + dx).coerceIn(left + minSize, 1f)
            bottom = (bottom + dy).coerceIn(top + minSize, 1f)
        }
    }
    return NormalizedRect(
        x = left,
        y = top,
        width = (right - left).coerceAtLeast(minSize),
        height = (bottom - top).coerceAtLeast(minSize),
    ).sanitized()
}

@Composable
private fun ScreenBoxCalibrationHandle(
    screenBox: NormalizedRect,
    screenRect: Rect,
    containerRect: Rect,
    scaleMode: SkinScreenScaleMode,
    accentColor: Color,
    onDragStateChange: (Boolean) -> Unit,
    onMove: (Float, Float) -> Unit,
    onResizeCorner: (ScreenCorner, Float, Float) -> Unit,
) {
    val density = LocalDensity.current
    val widthDp = with(density) { screenRect.width.toDp() }.coerceAtLeast(64.dp)
    val heightDp = with(density) { screenRect.height.toDp() }.coerceAtLeast(64.dp)
    val leftPx = screenRect.left.roundToInt()
    val topPx = screenRect.top.roundToInt()

    // Draggable screen box body
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accentColor.copy(alpha = 0.22f),
        border = BorderStroke(2.5.dp, accentColor),
        modifier =
            Modifier
                .offset { IntOffset(leftPx, topPx) }
                .size(width = widthDp, height = heightDp)
                .pointerInput(containerRect) {
                    detectDragGestures(
                        onDragStart = { onDragStateChange(true) },
                        onDragEnd = { onDragStateChange(false) },
                        onDragCancel = { onDragStateChange(false) },
                    ) { change, dragAmount ->
                        change.consume()
                        if (containerRect.width <= 0f || containerRect.height <= 0f) return@detectDragGestures
                        onMove(dragAmount.x / containerRect.width, dragAmount.y / containerRect.height)
                    }
                }
                .testTag("skin_calib_screen_box"),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.72f),
            ) {
                val scaleLabel =
                    if (scaleMode == SkinScreenScaleMode.STRETCH) {
                        stringResource(R.string.skin_calibrate_scale_stretch)
                    } else {
                        stringResource(R.string.skin_calibrate_scale_fit)
                    }
                Text(
                    text =
                        "${stringResource(R.string.skin_calibrate_screen_badge)} • " +
                            "${(screenBox.width * 100).roundToInt()}%×${(screenBox.height * 100).roundToInt()}% • " +
                            scaleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }

    // 4 Corner resize handles (48dp touch target each)
    val corners =
        listOf(
            ScreenCorner.TOP_LEFT to Offset(screenRect.left, screenRect.top),
            ScreenCorner.TOP_RIGHT to Offset(screenRect.right, screenRect.top),
            ScreenCorner.BOTTOM_LEFT to Offset(screenRect.left, screenRect.bottom),
            ScreenCorner.BOTTOM_RIGHT to Offset(screenRect.right, screenRect.bottom),
        )
    val handleTouchPx = with(density) { 48.dp.toPx() }
    corners.forEach { (corner, anchor) ->
        Box(
            modifier =
                Modifier
                    .offset {
                        IntOffset(
                            (anchor.x - handleTouchPx / 2f).roundToInt(),
                            (anchor.y - handleTouchPx / 2f).roundToInt(),
                        )
                    }
                    .size(48.dp)
                    .pointerInput(corner, containerRect) {
                        detectDragGestures(
                            onDragStart = { onDragStateChange(true) },
                            onDragEnd = { onDragStateChange(false) },
                            onDragCancel = { onDragStateChange(false) },
                        ) { change, dragAmount ->
                            change.consume()
                            if (containerRect.width <= 0f || containerRect.height <= 0f) return@detectDragGestures
                            onResizeCorner(
                                corner,
                                dragAmount.x / containerRect.width,
                                dragAmount.y / containerRect.height,
                            )
                        }
                    }
                    .testTag("skin_calib_corner_${corner.name.lowercase()}"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor,
                border = BorderStroke(2.dp, Color.White),
                shadowElevation = 4.dp,
                modifier = Modifier.size(18.dp),
            ) {}
        }
    }
}

@Composable
private fun CollapsedCalibrationPill(
    editMode: CalibrationEditMode,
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
                imageVector =
                    if (editMode == CalibrationEditMode.SCREEN) {
                        Icons.Rounded.AspectRatio
                    } else {
                        Icons.Rounded.Gamepad
                    },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text =
                    stringResource(
                        if (editMode == CalibrationEditMode.SCREEN) {
                            R.string.skin_calibrate_mode_screen
                        } else {
                            R.string.skin_calibrate_mode_buttons
                        },
                    ),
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
    editMode: CalibrationEditMode,
    screenBox: NormalizedRect,
    scaleMode: SkinScreenScaleMode,
    buttons: List<SkinButtonLayout>,
    selectedButtonId: SkinButtonId?,
    isAtTop: Boolean,
    enabled: Boolean,
    onSelectEditMode: (CalibrationEditMode) -> Unit,
    onSelectScaleMode: (SkinScreenScaleMode) -> Unit,
    onScreenWidthChange: (Float) -> Unit,
    onScreenHeightChange: (Float) -> Unit,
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

            // Mode selector: Edit Layar vs Edit Tombol
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                val modes =
                    listOf(
                        Triple(
                            CalibrationEditMode.SCREEN,
                            R.string.skin_calibrate_mode_screen,
                            Icons.Rounded.AspectRatio,
                        ),
                        Triple(
                            CalibrationEditMode.BUTTONS,
                            R.string.skin_calibrate_mode_buttons,
                            Icons.Rounded.Gamepad,
                        ),
                    )
                modes.forEachIndexed { index, (mode, labelRes, icon) ->
                    val shapes =
                        if (index == 0) {
                            ButtonGroupDefaults.connectedLeadingButtonShapes()
                        } else {
                            ButtonGroupDefaults.connectedTrailingButtonShapes()
                        }
                    ToggleButton(
                        checked = editMode == mode,
                        onCheckedChange = { onSelectEditMode(mode) },
                        enabled = enabled,
                        shapes = shapes,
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
                                .testTag("skin_calib_mode_${mode.name.lowercase()}"),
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
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (editMode == CalibrationEditMode.SCREEN) {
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

                // Fit vs Stretch toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    val scaleModes =
                        listOf(
                            Triple(
                                SkinScreenScaleMode.FIT,
                                R.string.skin_calibrate_scale_fit,
                                Icons.Rounded.FitScreen,
                            ),
                            Triple(
                                SkinScreenScaleMode.STRETCH,
                                R.string.skin_calibrate_scale_stretch,
                                Icons.Rounded.OpenInFull,
                            ),
                        )
                    scaleModes.forEachIndexed { index, (mode, labelRes, icon) ->
                        val shapes =
                            if (index == 0) {
                                ButtonGroupDefaults.connectedLeadingButtonShapes()
                            } else {
                                ButtonGroupDefaults.connectedTrailingButtonShapes()
                            }
                        ToggleButton(
                            checked = scaleMode == mode,
                            onCheckedChange = { onSelectScaleMode(mode) },
                            enabled = enabled,
                            shapes = shapes,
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
                                    .testTag("skin_calib_scale_${mode.name.lowercase()}"),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Quick Width & Height sliders for precise screen sizing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stringResource(R.string.skin_calibrate_screen_width)} ${(screenBox.width * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Slider(
                            value = screenBox.width,
                            onValueChange = onScreenWidthChange,
                            enabled = enabled,
                            valueRange = 0.25f..1.0f,
                            modifier = Modifier.testTag("skin_calib_screen_width_slider"),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stringResource(R.string.skin_calibrate_screen_height)} ${(screenBox.height * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Slider(
                            value = screenBox.height,
                            onValueChange = onScreenHeightChange,
                            enabled = enabled,
                            valueRange = 0.16f..0.95f,
                            modifier = Modifier.testTag("skin_calib_screen_height_slider"),
                        )
                    }
                }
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

    val fillAlpha =
        when {
            !interactive -> 0.08f
            selected -> 0.34f
            else -> 0.16f
        }
    val borderAlpha =
        when {
            !interactive -> 0.30f
            selected -> 0.96f
            else -> 0.72f
        }

    Surface(
        shape = shape,
        color = accentColor.copy(alpha = fillAlpha),
        border =
            BorderStroke(
                width = if (selected) 2.5.dp else 1.5.dp,
                color = accentColor.copy(alpha = borderAlpha),
            ),
        modifier =
            Modifier
                .offset { IntOffset(leftPx, topPx) }
                .size(width = widthDp, height = heightDp)
                .then(interactionModifier)
                .testTag("skin_calib_button_${button.id.name.lowercase()}"),
    ) {
        if (interactive) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = if (selected) 0.78f else 0.56f),
                ) {
                    Text(
                        text = button.id.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "Skin Calibration Screen + Buttons - 360dp", widthDp = 360, heightDp = 740, showBackground = true)
@Composable
private fun SkinCalibrationOverlayPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        SkinCalibrationOverlay(
            skinConfig = GamepadSkinConfig(systemId = GamepadSkinConfig.SYSTEM_GBA),
            onSave = { _, _, _ -> },
            onDismiss = {},
        )
    }
}
