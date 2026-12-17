package com.swordfish.lemuroid.app.mobile.feature.settings.skins

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.dp
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinConfig
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinPresets
import com.swordfish.lemuroid.app.shared.skins.NormalizedRect
import com.swordfish.lemuroid.app.shared.skins.SkinButtonId
import com.swordfish.lemuroid.app.shared.skins.SkinButtonLayout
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SkinCalibrationOverlay(
    skinConfig: GamepadSkinConfig,
    onSave: (NormalizedRect, List<SkinButtonLayout>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismiss)

    var mode by remember { mutableStateOf(CalibrationMode.SCREEN_BOX) }
    var draftScreenBox by remember(skinConfig.systemId, skinConfig.imagePath) {
        mutableStateOf(skinConfig.screenBox)
    }
    var draftButtons by remember(skinConfig.systemId, skinConfig.imagePath) {
        mutableStateOf(skinConfig.buttons)
    }
    var selectedButtonId by remember(skinConfig.systemId) {
        mutableStateOf<SkinButtonId?>(SkinButtonId.DPAD)
    }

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
            // Preview canvas fallback when previewing in Android Studio without a file
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            )
        }

        // Interactive calibration canvas for screen area + buttons
        val primaryColor = MaterialTheme.colorScheme.primary
        val secondaryColor = MaterialTheme.colorScheme.secondary
        val screenScreenRect = draftScreenBox.toScreenRect(imageRect)

        // Draw non-active guide outlines subtly
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle skin boundary frame
            drawRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(imageRect.left, imageRect.top),
                size = Size(imageRect.width, imageRect.height),
                style = Stroke(width = 1.5.dp.toPx()),
            )
            // Screen box guide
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
            )
        }

        // Render button hitboxes (interactive only in BUTTONS mode to avoid drag conflict)
        draftButtons.forEach { button ->
            val rect = button.toScreenRect(imageRect)
            val isSelected = mode == CalibrationMode.BUTTONS && selectedButtonId == button.id
            val isEditingButtons = mode == CalibrationMode.BUTTONS
            ButtonHitboxHandle(
                button = button,
                rect = rect,
                imageRect = imageRect,
                interactive = isEditingButtons,
                selected = isSelected,
                accentColor = if (isSelected) primaryColor else secondaryColor,
                onSelect = { selectedButtonId = button.id },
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

        // Top mode toggle bar (Edit Layar | Edit Tombol)
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    val modes =
                        listOf(
                            Triple(
                                CalibrationMode.SCREEN_BOX,
                                R.string.skin_calibrate_mode_screen,
                                Icons.Rounded.CropFree,
                            ),
                            Triple(
                                CalibrationMode.BUTTONS,
                                R.string.skin_calibrate_mode_buttons,
                                Icons.Rounded.Gamepad,
                            ),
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
                            onCheckedChange = { mode = itemMode },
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
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Helpful hint or button size slider when editing a button
                val activeButton = draftButtons.firstOrNull { it.id == selectedButtonId }
                if (mode == CalibrationMode.BUTTONS && activeButton != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.skin_calibrate_button_size, activeButton.id.shortLabel),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Slider(
                            value = activeButton.width,
                            onValueChange = { newWidth ->
                                val ratio = (activeButton.height / activeButton.width).coerceIn(0.35f, 1.35f)
                                draftButtons =
                                    draftButtons.map { item ->
                                        if (item.id == activeButton.id) {
                                            item.copy(
                                                width = newWidth,
                                                height = newWidth * ratio,
                                            ).sanitized()
                                        } else {
                                            item
                                        }
                                    }
                            },
                            valueRange = 0.08f..0.40f,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .testTag("skin_calib_button_size_slider"),
                        )
                    }
                } else {
                    Text(
                        text =
                            stringResource(
                                R.string.skin_calibrate_screen_hint,
                                (draftScreenBox.width * 100f).roundToInt(),
                                (draftScreenBox.height * 100f).roundToInt(),
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Bottom Save / Cancel / Reset action bar
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .fillMaxWidth(),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        draftScreenBox = GamepadSkinPresets.defaultScreenBox(skinConfig.systemId)
                        draftButtons = GamepadSkinPresets.defaultButtons(skinConfig.systemId)
                    },
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
                            .testTag("skin_calib_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.skin_calibrate_reset),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                FilledTonalButton(
                    onClick = onDismiss,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("skin_calib_cancel_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.cancel),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = { onSave(draftScreenBox.sanitized(), draftButtons.map { it.sanitized() }) },
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("skin_calib_save_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.skin_calibrate_save),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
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
                    detectDragGestures { change, dragAmount ->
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
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }

    // 4 Corner resize handles (48dp touch target each!)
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
                        detectDragGestures { change, dragAmount ->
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
    onMove: (Float, Float) -> Unit,
) {
    val density = LocalDensity.current
    val widthDp = with(density) { rect.width.toDp() }.coerceAtLeast(48.dp)
    val heightDp = with(density) { rect.height.toDp() }.coerceAtLeast(48.dp)
    val leftPx = (rect.center.x - with(density) { widthDp.toPx() } / 2f).roundToInt()
    val topPx = (rect.center.y - with(density) { heightDp.toPx() } / 2f).roundToInt()

    val shape =
        when (button.id) {
            SkinButtonId.A, SkinButtonId.B, SkinButtonId.X, SkinButtonId.Y -> CircleShape
            SkinButtonId.DPAD -> RoundedCornerShape(18.dp)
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
                        onDragStart = { onSelect() },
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

@Preview(name = "Skin Calibration - Dark", widthDp = 360, heightDp = 760, showBackground = true)
@Composable
private fun SkinCalibrationDarkPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        SkinCalibrationOverlay(
            skinConfig = GamepadSkinConfig(systemId = GamepadSkinConfig.SYSTEM_GBA),
            onSave = { _, _ -> },
            onDismiss = {},
        )
    }
}
