package com.swordfish.lemuroid.app.mobile.feature.settings.display

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.shared.settings.ScreenDisplayPreferencesManager
import com.swordfish.lemuroid.app.shared.settings.ScreenDisplaySettings
import com.swordfish.lemuroid.app.shared.settings.ScreenFrameStyle
import com.swordfish.lemuroid.app.shared.settings.ScreenPositionPreset
import com.swordfish.lemuroid.app.shared.settings.ScreenSizePreset
import kotlin.math.roundToInt

@Composable
fun ScreenFrameEditorScreen(
    modifier: Modifier = Modifier,
    preferencesManager: ScreenDisplayPreferencesManager,
) {
    val settings by preferencesManager.settings.collectAsStateWithLifecycle()

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 124.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ScreenFrameEditorContent(
            settings = settings,
            onSelectSizePreset = preferencesManager::setSizePreset,
            onScalePercentChanged = preferencesManager::setScalePercent,
            onSelectPositionPreset = preferencesManager::setPositionPreset,
            onOffsetXChanged = preferencesManager::setOffsetX,
            onOffsetYChanged = preferencesManager::setOffsetY,
            onResetPosition = preferencesManager::resetPosition,
            onSelectFrameStyle = preferencesManager::setFrameStyle,
            onFrameThicknessChanged = preferencesManager::setFrameThicknessDp,
            onFrameOpacityChanged = preferencesManager::setFrameOpacity,
            modifier = Modifier.widthIn(max = 600.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScreenFrameEditorBottomSheet(
    settings: ScreenDisplaySettings,
    onSelectSizePreset: (ScreenSizePreset) -> Unit,
    onScalePercentChanged: (Int) -> Unit,
    onSelectPositionPreset: (ScreenPositionPreset) -> Unit,
    onOffsetXChanged: (Float) -> Unit,
    onOffsetYChanged: (Float) -> Unit,
    onResetPosition: () -> Unit,
    onSelectFrameStyle: (ScreenFrameStyle) -> Unit,
    onFrameThicknessChanged: (Int) -> Unit,
    onFrameOpacityChanged: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("screen_frame_bottom_sheet"),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AspectRatio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_title_screen_frame),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("screen_frame_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                    )
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
            ) {
                ScreenFrameEditorContent(
                    settings = settings,
                    onSelectSizePreset = onSelectSizePreset,
                    onScalePercentChanged = onScalePercentChanged,
                    onSelectPositionPreset = onSelectPositionPreset,
                    onOffsetXChanged = onOffsetXChanged,
                    onOffsetYChanged = onOffsetYChanged,
                    onResetPosition = onResetPosition,
                    onSelectFrameStyle = onSelectFrameStyle,
                    onFrameThicknessChanged = onFrameThicknessChanged,
                    onFrameOpacityChanged = onFrameOpacityChanged,
                    compactPreview = true,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScreenFrameEditorContent(
    settings: ScreenDisplaySettings,
    onSelectSizePreset: (ScreenSizePreset) -> Unit,
    onScalePercentChanged: (Int) -> Unit,
    onSelectPositionPreset: (ScreenPositionPreset) -> Unit,
    onOffsetXChanged: (Float) -> Unit,
    onOffsetYChanged: (Float) -> Unit,
    onResetPosition: () -> Unit,
    onSelectFrameStyle: (ScreenFrameStyle) -> Unit,
    onFrameThicknessChanged: (Int) -> Unit,
    onFrameOpacityChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
    compactPreview: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenFrameLivePreviewCard(
            settings = settings,
            compact = compactPreview,
        )

        // Section 1: Size & Scale
        EditorSectionCard(title = stringResource(R.string.screen_frame_size_section)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                val sizeOptions =
                    listOf(
                        ScreenSizePreset.FIT to R.string.screen_frame_preset_fit,
                        ScreenSizePreset.FULL_WIDTH to R.string.screen_frame_preset_full,
                        ScreenSizePreset.CUSTOM to R.string.screen_frame_preset_custom,
                    )
                sizeOptions.forEachIndexed { index, (preset, labelRes) ->
                    val shapes =
                        when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            sizeOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                    ToggleButton(
                        checked = settings.sizePreset == preset,
                        onCheckedChange = { onSelectSizePreset(preset) },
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
                                .testTag("screen_size_preset_${preset.prefValue}"),
                    ) {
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

            val minScale = ScreenDisplaySettings.MIN_SCALE_PERCENT.toFloat()
            val maxScale = ScreenDisplaySettings.MAX_SCALE_PERCENT.toFloat()
            LabeledSliderRow(
                label = stringResource(R.string.screen_frame_scale_label),
                valueLabel = "${(settings.effectiveScaleFraction * 100f).roundToInt()}%",
                value = (settings.effectiveScaleFraction * 100f),
                valueRange = minScale..maxScale,
                onValueChange = { onScalePercentChanged(it.roundToInt()) },
                testTag = "screen_scale_slider",
            )
        }

        // Section 2: Position (Top / Center / Bottom + Y/X sliders + Reset)
        EditorSectionCard(
            title = stringResource(R.string.screen_frame_position_section),
            trailingAction = {
                TextButton(
                    onClick = onResetPosition,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
                            .testTag("screen_position_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.screen_frame_reset_position),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                val positionOptions =
                    listOf(
                        ScreenPositionPreset.TOP to R.string.screen_frame_pos_top,
                        ScreenPositionPreset.CENTER to R.string.screen_frame_pos_center,
                        ScreenPositionPreset.BOTTOM to R.string.screen_frame_pos_bottom,
                    )
                val currentPos =
                    when {
                        settings.clampedOffsetY <= -0.45f -> ScreenPositionPreset.TOP
                        settings.clampedOffsetY >= 0.45f -> ScreenPositionPreset.BOTTOM
                        else -> ScreenPositionPreset.CENTER
                    }
                positionOptions.forEachIndexed { index, (preset, labelRes) ->
                    val shapes =
                        when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            positionOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                    ToggleButton(
                        checked = currentPos == preset,
                        onCheckedChange = { onSelectPositionPreset(preset) },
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
                                .testTag("screen_pos_preset_${preset.name.lowercase()}"),
                    ) {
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

            LabeledSliderRow(
                label = stringResource(R.string.screen_frame_offset_y_label),
                valueLabel = "${(settings.clampedOffsetY * 100f).roundToInt()}%",
                value = settings.clampedOffsetY,
                valueRange = -1f..1f,
                onValueChange = onOffsetYChanged,
                testTag = "screen_offset_y_slider",
            )

            LabeledSliderRow(
                label = stringResource(R.string.screen_frame_offset_x_label),
                valueLabel = "${(settings.clampedOffsetX * 100f).roundToInt()}%",
                value = settings.clampedOffsetX,
                valueRange = -1f..1f,
                onValueChange = onOffsetXChanged,
                testTag = "screen_offset_x_slider",
            )
        }

        // Section 3: Frame / Bezel Style (2x2 connected rows so all 4 labels fit without truncation)
        EditorSectionCard(title = stringResource(R.string.screen_frame_style_section)) {
            val frameOptionRows =
                listOf(
                    listOf(
                        ScreenFrameStyle.NONE to R.string.screen_frame_style_none,
                        ScreenFrameStyle.MINIMAL to R.string.screen_frame_style_minimal,
                    ),
                    listOf(
                        ScreenFrameStyle.RETRO_HANDHELD to R.string.screen_frame_style_retro,
                        ScreenFrameStyle.ARCADE_CURVED to R.string.screen_frame_style_arcade_curved,
                    ),
                )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                frameOptionRows.forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    ) {
                        rowOptions.forEachIndexed { index, (style, labelRes) ->
                            val shapes =
                                if (index == 0) {
                                    ButtonGroupDefaults.connectedLeadingButtonShapes()
                                } else {
                                    ButtonGroupDefaults.connectedTrailingButtonShapes()
                                }
                            ToggleButton(
                                checked = settings.frameStyle == style,
                                onCheckedChange = { onSelectFrameStyle(style) },
                                shapes = shapes,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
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
                                        .testTag("screen_frame_style_${style.prefValue}"),
                            ) {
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
                }
            }

            AnimatedVisibility(
                visible = settings.frameStyle != ScreenFrameStyle.NONE,
                enter =
                    fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                        expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
                exit =
                    fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                        shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val minThickness = ScreenDisplaySettings.MIN_FRAME_THICKNESS_DP.toFloat()
                    val maxThickness = ScreenDisplaySettings.MAX_FRAME_THICKNESS_DP.toFloat()
                    LabeledSliderRow(
                        label = stringResource(R.string.screen_frame_thickness_label),
                        valueLabel = "${settings.clampedFrameThicknessDp} dp",
                        value = settings.clampedFrameThicknessDp.toFloat(),
                        valueRange = minThickness..maxThickness,
                        onValueChange = { onFrameThicknessChanged(it.roundToInt()) },
                        testTag = "screen_frame_thickness_slider",
                    )
                    LabeledSliderRow(
                        label = stringResource(R.string.screen_frame_opacity_label),
                        valueLabel = "${(settings.clampedFrameOpacity * 100f).roundToInt()}%",
                        value = settings.clampedFrameOpacity,
                        valueRange =
                            ScreenDisplaySettings.MIN_FRAME_OPACITY..ScreenDisplaySettings.MAX_FRAME_OPACITY,
                        onValueChange = onFrameOpacityChanged,
                        testTag = "screen_frame_opacity_slider",
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                trailingAction?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
        )
    }
}

@Composable
private fun ScreenFrameLivePreviewCard(
    settings: ScreenDisplaySettings,
    compact: Boolean,
) {
    val previewHeight = if (compact) 186.dp else 224.dp
    val accentColor = MaterialTheme.colorScheme.primary
    val bezelOuterColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val padOutlineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("screen_frame_live_preview"),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.screen_frame_preview_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.screen_frame_preview_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Portrait phone mockup
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0E1117),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                modifier =
                    Modifier
                        .height(previewHeight)
                        .aspectRatio(9f / 16f),
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    // Upper game viewport region (58% height)
                    BoxWithConstraints(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(0.58f),
                        contentAlignment = Alignment.Center,
                    ) {
                        val scale = settings.effectiveScaleFraction
                        val targetW = maxWidth * scale
                        val targetH = maxHeight * scale
                        val spareX = (maxWidth - targetW) / 2f
                        val spareY = (maxHeight - targetH) / 2f
                        val shiftX = spareX * settings.clampedOffsetX
                        val shiftY = spareY * settings.clampedOffsetY

                        Box(
                            modifier =
                                Modifier
                                    .offset {
                                        IntOffset(
                                            x = shiftX.roundToPx(),
                                            y = shiftY.roundToPx(),
                                        )
                                    }
                                    .size(width = targetW, height = targetH)
                                    .background(
                                        color = accentColor.copy(alpha = 0.24f),
                                        shape = RoundedCornerShape(4.dp),
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "GBA / NDS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.88f),
                            )
                            ScreenFrameOverlayCanvas(
                                settings = settings,
                                frameAccentColor = accentColor,
                                frameOuterColor = bezelOuterColor,
                                previewScale = 0.45f,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    // Lower subtle virtual gamepad silhouette (42% height)
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(0.42f)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val padRadius = size.minDimension * 0.24f
                            // D-pad circle on left
                            drawCircle(
                                color = padOutlineColor,
                                radius = padRadius,
                                center = Offset(size.width * 0.24f, size.height * 0.52f),
                                style = Stroke(width = 2.dp.toPx()),
                            )
                            // A/B button circles on right
                            drawCircle(
                                color = padOutlineColor,
                                radius = padRadius * 0.45f,
                                center = Offset(size.width * 0.72f, size.height * 0.62f),
                                style = Stroke(width = 2.dp.toPx()),
                            )
                            drawCircle(
                                color = padOutlineColor,
                                radius = padRadius * 0.45f,
                                center = Offset(size.width * 0.84f, size.height * 0.40f),
                                style = Stroke(width = 2.dp.toPx()),
                            )
                            // Start/Select pills at bottom center
                            val pillW = size.width * 0.14f
                            val pillH = 4.dp.toPx()
                            drawRoundRect(
                                color = padOutlineColor,
                                topLeft = Offset(size.width * 0.34f, size.height * 0.85f),
                                size = Size(pillW, pillH),
                                cornerRadius = CornerRadius(pillH, pillH),
                            )
                            drawRoundRect(
                                color = padOutlineColor,
                                topLeft = Offset(size.width * 0.52f, size.height * 0.85f),
                                size = Size(pillW, pillH),
                                cornerRadius = CornerRadius(pillH, pillH),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure non-interactive Compose Canvas overlay drawn cleanly around the GL viewport
 * without clipping the underlying GLSurfaceView.
 */
@Composable
fun ScreenFrameOverlayCanvas(
    settings: ScreenDisplaySettings,
    frameAccentColor: Color = MaterialTheme.colorScheme.primary,
    frameOuterColor: Color = Color(0xFF1C2026),
    previewScale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    if (settings.frameStyle == ScreenFrameStyle.NONE) return

    val thicknessDp = (settings.clampedFrameThicknessDp * previewScale).coerceAtLeast(1.5f).dp
    val opacity = settings.clampedFrameOpacity

    Canvas(modifier = modifier) {
        val strokePx = thicknessDp.toPx().coerceAtMost(size.minDimension * 0.16f)
        val half = strokePx / 2f

        when (settings.frameStyle) {
            ScreenFrameStyle.NONE -> Unit

            ScreenFrameStyle.MINIMAL -> {
                val radius = (6.dp.toPx() * previewScale).coerceAtLeast(2f)
                drawRoundRect(
                    color = frameOuterColor.copy(alpha = opacity),
                    topLeft = Offset(half, half),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = strokePx),
                )
                drawRoundRect(
                    color = frameAccentColor.copy(alpha = (opacity * 0.55f).coerceIn(0f, 1f)),
                    topLeft = Offset(strokePx, strokePx),
                    size =
                        Size(
                            (size.width - strokePx * 2f).coerceAtLeast(1f),
                            (size.height - strokePx * 2f).coerceAtLeast(1f),
                        ),
                    cornerRadius =
                        CornerRadius(
                            (radius * 0.6f).coerceAtLeast(1f),
                            (radius * 0.6f).coerceAtLeast(1f),
                        ),
                    style = Stroke(width = (1.5f.dp.toPx() * previewScale).coerceAtLeast(1f)),
                )
            }

            ScreenFrameStyle.RETRO_HANDHELD -> {
                val outerRadius = (10.dp.toPx() * previewScale).coerceAtLeast(3f)
                val bevelColor = Color(0xFF232730).copy(alpha = opacity)
                val innerTrimColor = Color(0xFF424A59).copy(alpha = opacity)
                // Thick handheld bezel shell
                drawRoundRect(
                    color = bevelColor,
                    topLeft = Offset(half, half),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(outerRadius, outerRadius),
                    style = Stroke(width = strokePx),
                )
                // Inner metallic trim line
                drawRoundRect(
                    color = innerTrimColor,
                    topLeft = Offset(strokePx, strokePx),
                    size =
                        Size(
                            (size.width - strokePx * 2f).coerceAtLeast(1f),
                            (size.height - strokePx * 2f).coerceAtLeast(1f),
                        ),
                    cornerRadius =
                        CornerRadius(
                            (outerRadius * 0.5f).coerceAtLeast(1f),
                            (outerRadius * 0.5f).coerceAtLeast(1f),
                        ),
                    style = Stroke(width = (2.dp.toPx() * previewScale).coerceAtLeast(1f)),
                )
                // Power LED dot on top-right corner of the handheld bezel
                val ledRadius = (strokePx * 0.24f).coerceAtLeast(2f)
                drawCircle(
                    color = Color(0xFF4ADE80).copy(alpha = opacity),
                    radius = ledRadius,
                    center = Offset(size.width - strokePx * 1.1f, strokePx * 0.55f),
                )
            }

            ScreenFrameStyle.ARCADE_CURVED -> {
                val w = size.width
                val h = size.height
                if (w <= 4f || h <= 4f) return@Canvas

                // Curved CRT barrel inner cutout (respects thickness & opacity sliders)
                val insetX = (strokePx * 1.05f).coerceAtMost(w * 0.14f)
                val insetY = (strokePx * 1.05f).coerceAtMost(h * 0.14f)
                val cornerInsetX = (w * 0.045f + strokePx * 0.35f).coerceAtMost(w * 0.12f)
                val cornerInsetY = (h * 0.045f + strokePx * 0.35f).coerceAtMost(h * 0.12f)
                val bulgeX = (w * 0.022f).coerceAtMost(insetX * 0.85f)
                val bulgeY = (h * 0.024f).coerceAtMost(insetY * 0.85f)

                val left = insetX
                val right = w - insetX
                val top = insetY
                val bottom = h - insetY

                val curvedScreenPath =
                    Path().apply {
                        moveTo(left + cornerInsetX, top)
                        // Top convex CRT curve
                        quadraticTo(w * 0.5f, (top - bulgeY).coerceAtLeast(0f), right - cornerInsetX, top)
                        // Top-right soft rounded corner
                        quadraticTo(right, top, right, top + cornerInsetY)
                        // Right convex CRT curve
                        quadraticTo((right + bulgeX).coerceAtMost(w), h * 0.5f, right, bottom - cornerInsetY)
                        // Bottom-right soft rounded corner
                        quadraticTo(right, bottom, right - cornerInsetX, bottom)
                        // Bottom convex CRT curve
                        quadraticTo(w * 0.5f, (bottom + bulgeY).coerceAtMost(h), left + cornerInsetX, bottom)
                        // Bottom-left soft rounded corner
                        quadraticTo(left, bottom, left, bottom - cornerInsetY)
                        // Left convex CRT curve
                        quadraticTo((left - bulgeX).coerceAtLeast(0f), h * 0.5f, left, top + cornerInsetY)
                        // Top-left soft rounded corner
                        quadraticTo(left, top, left + cornerInsetX, top)
                        close()
                    }

                // Matte dark arcade bezel surrounding the curved CRT aperture (EvenOdd cutout)
                val bezelPath =
                    Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(0f, 0f, w, h))
                        addPath(curvedScreenPath)
                    }

                val matteArcadeColor = Color(0xFF14171E).copy(alpha = opacity)
                drawPath(path = bezelPath, color = matteArcadeColor)

                // Outer cabinet subtle edge highlight
                val outerRimStroke = (1.5f.dp.toPx() * previewScale).coerceAtLeast(1f)
                drawRect(
                    color = Color(0xFF2E3543).copy(alpha = (opacity * 0.7f).coerceIn(0f, 1f)),
                    topLeft = Offset(outerRimStroke / 2f, outerRimStroke / 2f),
                    size = Size((w - outerRimStroke).coerceAtLeast(1f), (h - outerRimStroke).coerceAtLeast(1f)),
                    style = Stroke(width = outerRimStroke),
                )

                // Subtle CRT corner vignette + translucent top-left glass specular sheen inside curved aperture
                clipPath(curvedScreenPath) {
                    val center = Offset(w * 0.5f, h * 0.5f)
                    val radius = (maxOf(w, h) * 0.72f).coerceAtLeast(1f)
                    drawRect(
                        brush =
                            Brush.radialGradient(
                                colorStops =
                                    arrayOf(
                                        0.0f to Color.Transparent,
                                        0.68f to Color.Transparent,
                                        0.88f to Color.Black.copy(alpha = (opacity * 0.16f).coerceIn(0f, 0.24f)),
                                        1.0f to Color.Black.copy(alpha = (opacity * 0.34f).coerceIn(0f, 0.42f)),
                                    ),
                                center = center,
                                radius = radius,
                            ),
                    )

                    // Thin curved specular glass sheen at top-left (never obscures center gameplay)
                    val sheenPath =
                        Path().apply {
                            moveTo(left + cornerInsetX * 0.85f, top + (h * 0.032f))
                            quadraticTo(
                                w * 0.28f,
                                top + (h * 0.008f),
                                w * 0.46f,
                                top + (h * 0.022f),
                            )
                        }
                    drawPath(
                        path = sheenPath,
                        color = Color.White.copy(alpha = (opacity * 0.16f).coerceIn(0f, 0.22f)),
                        style =
                            Stroke(
                                width = (2.2f.dp.toPx() * previewScale).coerceAtLeast(1.2f),
                                cap = StrokeCap.Round,
                            ),
                    )
                }

                // Recessed inner tube shadow stroke along curved cutout
                drawPath(
                    path = curvedScreenPath,
                    color = Color.Black.copy(alpha = (opacity * 0.75f).coerceIn(0f, 0.88f)),
                    style = Stroke(width = (3.5f.dp.toPx() * previewScale).coerceAtLeast(1.5f)),
                )
                // Crisp subtle inner CRT rim bevel
                drawPath(
                    path = curvedScreenPath,
                    color = Color(0xFF475063).copy(alpha = (opacity * 0.42f).coerceIn(0f, 0.55f)),
                    style = Stroke(width = (1.dp.toPx() * previewScale).coerceAtLeast(0.8f)),
                )
            }
        }
    }
}

@Preview(name = "Screen & Frame Editor - Dark", widthDp = 360, showBackground = true)
@Composable
private fun ScreenFrameEditorDarkPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ScreenFrameEditorContent(
                settings =
                    ScreenDisplaySettings(
                        sizePreset = ScreenSizePreset.CUSTOM,
                        scalePercent = 88,
                        offsetX = 0f,
                        offsetY = -0.35f,
                        frameStyle = ScreenFrameStyle.RETRO_HANDHELD,
                        frameThicknessDp = 8,
                        frameOpacity = 0.9f,
                    ),
                onSelectSizePreset = {},
                onScalePercentChanged = {},
                onSelectPositionPreset = {},
                onOffsetXChanged = {},
                onOffsetYChanged = {},
                onResetPosition = {},
                onSelectFrameStyle = {},
                onFrameThicknessChanged = {},
                onFrameOpacityChanged = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Screen & Frame Editor - Light", widthDp = 360, showBackground = true)
@Composable
private fun ScreenFrameEditorLightPreview() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ScreenFrameEditorContent(
                settings =
                    ScreenDisplaySettings(
                        sizePreset = ScreenSizePreset.FIT,
                        scalePercent = 94,
                        offsetX = 0f,
                        offsetY = 0f,
                        frameStyle = ScreenFrameStyle.MINIMAL,
                        frameThicknessDp = 6,
                        frameOpacity = 0.85f,
                    ),
                onSelectSizePreset = {},
                onScalePercentChanged = {},
                onSelectPositionPreset = {},
                onOffsetXChanged = {},
                onOffsetYChanged = {},
                onResetPosition = {},
                onSelectFrameStyle = {},
                onFrameThicknessChanged = {},
                onFrameOpacityChanged = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
