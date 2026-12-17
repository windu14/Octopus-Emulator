package com.swordfish.lemuroid.app.mobile.feature.settings.skins

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.shared.skins.GamepadControlStyle
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinConfig
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GamepadSkinStudioSection(
    selectedSystemId: String,
    skinConfig: GamepadSkinConfig,
    isImporting: Boolean,
    onSelectSystem: (String) -> Unit,
    onSelectControlStyle: (GamepadControlStyle) -> Unit,
    onImportSkinClick: () -> Unit,
    onOpenCalibration: () -> Unit,
    onDeleteSkinClick: () -> Unit,
    onToggleTouchGlow: (Boolean) -> Unit,
    onHighlightOpacityChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("gamepad_skin_studio_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.skin_studio_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.skin_studio_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            SystemSelectorPills(
                selectedSystemId = selectedSystemId,
                onSelectSystem = onSelectSystem,
            )
        }

        // Default vs Custom Skin segmented ButtonGroup
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            val styles =
                listOf(
                    Triple(
                        GamepadControlStyle.DEFAULT,
                        R.string.skin_mode_default,
                        Icons.Rounded.SportsEsports,
                    ),
                    Triple(
                        GamepadControlStyle.CUSTOM_SKIN,
                        R.string.skin_mode_custom,
                        Icons.Rounded.Image,
                    ),
                )
            styles.forEachIndexed { index, (style, labelRes, icon) ->
                val shapes =
                    if (index == 0) {
                        ButtonGroupDefaults.connectedLeadingButtonShapes()
                    } else {
                        ButtonGroupDefaults.connectedTrailingButtonShapes()
                    }
                val isSelected = skinConfig.controlStyle == style
                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = { onSelectControlStyle(style) },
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
                            .testTag("skin_mode_${style.name.lowercase()}"),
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

        AnimatedVisibility(
            visible = skinConfig.controlStyle == GamepadControlStyle.CUSTOM_SKIN,
            enter =
                fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit =
                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
        ) {
            CustomSkinControlsCard(
                skinConfig = skinConfig,
                isImporting = isImporting,
                onImportSkinClick = onImportSkinClick,
                onOpenCalibration = onOpenCalibration,
                onDeleteSkinClick = onDeleteSkinClick,
                onToggleTouchGlow = onToggleTouchGlow,
                onHighlightOpacityChanged = onHighlightOpacityChanged,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SystemSelectorPills(
    selectedSystemId: String,
    onSelectSystem: (String) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val systems =
            listOf(
                GamepadSkinConfig.SYSTEM_GBA to "GBA",
                GamepadSkinConfig.SYSTEM_NDS to "NDS",
            )
        systems.forEachIndexed { index, (id, label) ->
            val shapes =
                if (index == 0) {
                    ButtonGroupDefaults.connectedLeadingButtonShapes()
                } else {
                    ButtonGroupDefaults.connectedTrailingButtonShapes()
                }
            ToggleButton(
                checked = selectedSystemId == id,
                onCheckedChange = { onSelectSystem(id) },
                shapes = shapes,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors =
                    ToggleButtonDefaults.tonalToggleButtonColors(
                        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                modifier =
                    Modifier
                        .heightIn(min = 48.dp)
                        .semantics { role = Role.RadioButton }
                        .testTag("skin_system_$id"),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun CustomSkinControlsCard(
    skinConfig: GamepadSkinConfig,
    isImporting: Boolean,
    onImportSkinClick: () -> Unit,
    onOpenCalibration: () -> Unit,
    onDeleteSkinClick: () -> Unit,
    onToggleTouchGlow: (Boolean) -> Unit,
    onHighlightOpacityChanged: (Float) -> Unit,
) {
    val hasImage =
        remember(skinConfig.imagePath) {
            val path = skinConfig.imagePath
            !path.isNullOrBlank() && File(path).exists()
        }
    val previewBitmap =
        remember(skinConfig.imagePath) {
            val path = skinConfig.imagePath
            if (path.isNullOrBlank() || !File(path).exists()) {
                null
            } else {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
                }.getOrNull()
            }
        }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (hasImage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(width = 64.dp, height = 92.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(skinConfig.topFillColorArgb.toInt()),
                                            Color(skinConfig.bottomFillColorArgb.toInt()),
                                        ),
                                    ),
                                ),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = stringResource(R.string.skin_preview_cd),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.skin_status_ready_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            if (skinConfig.isTransparentCutout) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = stringResource(R.string.skin_status_cutout_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text =
                                stringResource(
                                    R.string.skin_resolution_info,
                                    skinConfig.imageWidth,
                                    skinConfig.imageHeight,
                                ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.skin_ready_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Button(
                    onClick = onOpenCalibration,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("skin_calibrate_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.skin_calibrate_action),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onImportSkinClick,
                        enabled = !isImporting,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("skin_replace_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Upload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.skin_replace_action),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    OutlinedButton(
                        onClick = onDeleteSkinClick,
                        enabled = !isImporting,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("skin_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.skin_delete_action),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.skin_empty_prompt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onImportSkinClick,
                        enabled = !isImporting,
                        shape = MaterialTheme.shapes.medium,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("skin_import_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Upload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text =
                                stringResource(
                                    if (isImporting) R.string.skin_importing_label else R.string.skin_import_action,
                                ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Touch glow feedback switch
            ListItem(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .toggleable(
                            value = skinConfig.touchGlowEnabled,
                            role = Role.Switch,
                            onValueChange = onToggleTouchGlow,
                        )
                        .testTag("skin_touch_glow_switch"),
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                },
                headlineContent = {
                    Text(
                        text = stringResource(R.string.skin_touch_glow_title),
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                supportingContent = {
                    Text(
                        text = stringResource(R.string.skin_touch_glow_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                trailingContent = {
                    Switch(
                        checked = skinConfig.touchGlowEnabled,
                        onCheckedChange = null,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )

            // Button highlight opacity slider
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.skin_highlight_opacity_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${(skinConfig.clampedHighlightOpacity * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = skinConfig.clampedHighlightOpacity,
                    onValueChange = onHighlightOpacityChanged,
                    enabled = skinConfig.touchGlowEnabled,
                    valueRange = 0.08f..0.65f,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .testTag("skin_highlight_opacity_slider"),
                )
            }
        }
    }
}

@Preview(name = "Skin Studio - Dark", widthDp = 360, showBackground = true)
@Composable
private fun GamepadSkinStudioDarkPreview() {
    var style by remember { mutableStateOf(GamepadControlStyle.CUSTOM_SKIN) }
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            GamepadSkinStudioSection(
                selectedSystemId = GamepadSkinConfig.SYSTEM_GBA,
                skinConfig =
                    GamepadSkinConfig(
                        systemId = GamepadSkinConfig.SYSTEM_GBA,
                        controlStyle = style,
                        touchGlowEnabled = true,
                        highlightOpacity = 0.30f,
                    ),
                isImporting = false,
                onSelectSystem = {},
                onSelectControlStyle = { style = it },
                onImportSkinClick = {},
                onOpenCalibration = {},
                onDeleteSkinClick = {},
                onToggleTouchGlow = {},
                onHighlightOpacityChanged = {},
            )
        }
    }
}

@Preview(name = "Skin Studio - Light", widthDp = 360, showBackground = true)
@Composable
private fun GamepadSkinStudioLightPreview() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Surface {
            GamepadSkinStudioSection(
                selectedSystemId = GamepadSkinConfig.SYSTEM_NDS,
                skinConfig =
                    GamepadSkinConfig(
                        systemId = GamepadSkinConfig.SYSTEM_NDS,
                        controlStyle = GamepadControlStyle.DEFAULT,
                    ),
                isImporting = false,
                onSelectSystem = {},
                onSelectControlStyle = {},
                onImportSkinClick = {},
                onOpenCalibration = {},
                onDeleteSkinClick = {},
                onToggleTouchGlow = {},
                onHighlightOpacityChanged = {},
            )
        }
    }
}
