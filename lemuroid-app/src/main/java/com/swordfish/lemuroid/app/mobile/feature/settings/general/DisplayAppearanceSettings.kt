package com.swordfish.lemuroid.app.mobile.feature.settings.general

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.swordfish.lemuroid.app.shared.audio.UiExperiencePreferences
import com.swordfish.lemuroid.app.shared.settings.FloatingBarSkinPreset
import com.swordfish.lemuroid.app.shared.settings.ThemeMode
import com.swordfish.lemuroid.app.shared.settings.ThemeSettings
import com.swordfish.lemuroid.app.shared.shaders.CustomShaderFile
import com.swordfish.lemuroid.app.shared.shaders.CustomShaderManager
import com.swordfish.lemuroid.app.shared.skins.FloatingBarSkinFrame
import com.swordfish.lemuroid.app.shared.skins.FloatingBarSkinLoader
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidCardSettingsGroup
import com.swordfish.lemuroid.app.utils.android.stringListResource
import kotlin.math.roundToInt

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun AppearanceSettingsSection(
    themeSettings: ThemeSettings,
    uiExperiencePreferences: UiExperiencePreferences,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectFloatingBarSkin: (FloatingBarSkinPreset) -> Unit,
    onToggleCartridgeAnimation: (Boolean) -> Unit,
    onToggleUiSounds: (Boolean) -> Unit,
    onUiSoundsVolumeChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
    supportsDynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
) {
    var showFloatingBarSkinSheet by remember { mutableStateOf(false) }
    LemuroidCardSettingsGroup(
        modifier = modifier,
        title = { Text(text = stringResource(id = R.string.settings_category_appearance)) },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(id = R.string.settings_title_theme_mode),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(id = R.string.settings_description_theme_mode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                val options =
                    listOf(
                        Triple(ThemeMode.SYSTEM, R.string.theme_mode_system, Icons.Rounded.BrightnessAuto),
                        Triple(ThemeMode.LIGHT, R.string.theme_mode_light, Icons.Rounded.LightMode),
                        Triple(ThemeMode.DARK, R.string.theme_mode_dark, Icons.Rounded.DarkMode),
                    )
                options.forEachIndexed { index, (mode, labelRes, icon) ->
                    val shapes =
                        when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                    val isSelected = themeSettings.themeMode == mode
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = { onSelectThemeMode(mode) },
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
                                .testTag("theme_mode_${mode.prefValue}"),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (supportsDynamicColor) {
            ListItem(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .toggleable(
                            value = themeSettings.dynamicColor,
                            role = Role.Switch,
                            onValueChange = onToggleDynamicColor,
                        )
                        .testTag("settings_dynamic_color_switch"),
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                headlineContent = {
                    Text(
                        text = stringResource(id = R.string.settings_title_dynamic_color),
                        style = MaterialTheme.typography.titleSmall,
                    )
                },
                supportingContent = {
                    Text(
                        text = stringResource(id = R.string.settings_description_dynamic_color),
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                trailingContent = {
                    Switch(
                        checked = themeSettings.dynamicColor,
                        onCheckedChange = null,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
        }

        // Skin Floating Bar selector row -> opens Material 3 Expressive ModalBottomSheet
        ListItem(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable { showFloatingBarSkinSheet = true }
                    .testTag("settings_floating_bar_skin_row"),
            leadingContent = {
                Icon(
                    imageVector = Icons.Rounded.Pets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            headlineContent = {
                Text(
                    text = stringResource(id = R.string.settings_title_floating_bar_skin),
                    style = MaterialTheme.typography.titleSmall,
                )
            },
            supportingContent = {
                Text(
                    text = floatingBarSkinPresetLabel(themeSettings.floatingBarSkin),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )

        ListItem(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = uiExperiencePreferences.cartridgeAnimationEnabled,
                        role = Role.Switch,
                        onValueChange = onToggleCartridgeAnimation,
                    )
                    .testTag("settings_cartridge_animation_switch"),
            leadingContent = {
                Icon(
                    imageVector = Icons.Rounded.Animation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            headlineContent = {
                Text(
                    text = stringResource(id = R.string.settings_title_cartridge_animation),
                    style = MaterialTheme.typography.titleSmall,
                )
            },
            supportingContent = {
                Text(
                    text = stringResource(id = R.string.settings_description_cartridge_animation),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            trailingContent = {
                Switch(
                    checked = uiExperiencePreferences.cartridgeAnimationEnabled,
                    onCheckedChange = null,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )

        ListItem(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = uiExperiencePreferences.uiSoundsEnabled,
                        role = Role.Switch,
                        onValueChange = onToggleUiSounds,
                    )
                    .testTag("settings_ui_sounds_switch"),
            leadingContent = {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            headlineContent = {
                Text(
                    text = stringResource(id = R.string.settings_title_ui_sounds),
                    style = MaterialTheme.typography.titleSmall,
                )
            },
            supportingContent = {
                Text(
                    text = stringResource(id = R.string.settings_description_ui_sounds),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            trailingContent = {
                Switch(
                    checked = uiExperiencePreferences.uiSoundsEnabled,
                    onCheckedChange = null,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.settings_title_ui_sounds_volume),
                    style = MaterialTheme.typography.labelLarge,
                    color =
                        if (uiExperiencePreferences.uiSoundsEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                )
                Text(
                    text = "${(uiExperiencePreferences.clampedVolume * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color =
                        if (uiExperiencePreferences.uiSoundsEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                        },
                )
            }
            Slider(
                value = uiExperiencePreferences.clampedVolume,
                onValueChange = onUiSoundsVolumeChanged,
                enabled = uiExperiencePreferences.uiSoundsEnabled,
                valueRange = 0f..1f,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("settings_ui_sounds_volume_slider"),
            )
        }
    }

    if (showFloatingBarSkinSheet) {
        FloatingBarSkinPickerSheet(
            selectedPreset = themeSettings.floatingBarSkin,
            onSelectPreset = { preset ->
                onSelectFloatingBarSkin(preset)
                showFloatingBarSkinSheet = false
            },
            onDismiss = { showFloatingBarSkinSheet = false },
        )
    }
}

@Composable
private fun floatingBarSkinPresetLabel(preset: FloatingBarSkinPreset): String {
    return when (preset) {
        FloatingBarSkinPreset.DEFAULT -> stringResource(R.string.floating_bar_skin_default)
        FloatingBarSkinPreset.CAT -> stringResource(R.string.floating_bar_skin_cat)
        FloatingBarSkinPreset.OCTOPUS -> stringResource(R.string.floating_bar_skin_octopus)
    }
}

@Composable
private fun floatingBarSkinPresetDescription(preset: FloatingBarSkinPreset): String {
    return when (preset) {
        FloatingBarSkinPreset.DEFAULT -> stringResource(R.string.floating_bar_skin_default_desc)
        FloatingBarSkinPreset.CAT -> stringResource(R.string.floating_bar_skin_cat_desc)
        FloatingBarSkinPreset.OCTOPUS -> stringResource(R.string.floating_bar_skin_octopus_desc)
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun FloatingBarSkinPickerSheet(
    selectedPreset: FloatingBarSkinPreset,
    onSelectPreset: (FloatingBarSkinPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        FloatingBarSkinPickerSheetContent(
            selectedPreset = selectedPreset,
            onSelectPreset = onSelectPreset,
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingBarSkinPickerSheetContent(
    selectedPreset: FloatingBarSkinPreset,
    onSelectPreset: (FloatingBarSkinPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("floating_bar_skin_picker_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.settings_title_floating_bar_skin),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.settings_description_floating_bar_skin),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FloatingBarSkinPreset.entries.forEach { preset ->
            FloatingBarSkinOptionCard(
                preset = preset,
                isSelected = selectedPreset == preset,
                onClick = { onSelectPreset(preset) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingBarSkinOptionCard(
    preset: FloatingBarSkinPreset,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    var previewFrame by remember(preset) {
        mutableStateOf<FloatingBarSkinFrame?>(FloatingBarSkinLoader.getCached(preset))
    }
    LaunchedEffect(context, preset) {
        if (preset != FloatingBarSkinPreset.DEFAULT && previewFrame == null) {
            previewFrame = FloatingBarSkinLoader.loadFrame(context, preset)
        }
    }

    val containerColor by animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "floating_bar_option_bg_${preset.prefValue}",
    )
    val borderColor by animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "floating_bar_option_border_${preset.prefValue}",
    )

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .semantics { role = Role.RadioButton }
                .testTag("floating_bar_skin_option_${preset.prefValue}"),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Compact mini visual preview of the wrapper style
            Box(
                modifier = Modifier.size(width = 76.dp, height = 40.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border =
                        if (preset == FloatingBarSkinPreset.DEFAULT) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        } else {
                            null
                        },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .padding(horizontal = if (preset == FloatingBarSkinPreset.DEFAULT) 2.dp else 4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(width = 18.dp, height = 8.dp),
                        ) {}
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(6.dp),
                        ) {}
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(6.dp),
                        ) {}
                    }
                }
                previewFrame?.let { frame ->
                    Image(
                        bitmap = frame.frameBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = floatingBarSkinPresetLabel(preset),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = floatingBarSkinPresetDescription(preset),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.skin_status_ready_badge),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                RadioButton(
                    selected = false,
                    onClick = null,
                )
            }
        }
    }
}

@Composable
fun MechanicalClicksSettingsSection(
    uiExperiencePreferences: UiExperiencePreferences,
    onToggleMechanicalClicks: (Boolean) -> Unit,
    onMechanicalClicksVolumeChanged: (Float) -> Unit,
    onMechanicalClicksVolumeFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        ListItem(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = uiExperiencePreferences.mechanicalClicksEnabled,
                        role = Role.Switch,
                        onValueChange = onToggleMechanicalClicks,
                    )
                    .testTag("settings_mechanical_clicks_switch"),
            leadingContent = {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            headlineContent = {
                Text(
                    text = stringResource(id = R.string.settings_title_mechanical_clicks),
                    style = MaterialTheme.typography.titleSmall,
                )
            },
            supportingContent = {
                Text(
                    text = stringResource(id = R.string.settings_description_mechanical_clicks),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            trailingContent = {
                Switch(
                    checked = uiExperiencePreferences.mechanicalClicksEnabled,
                    onCheckedChange = null,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.settings_title_mechanical_clicks_volume),
                    style = MaterialTheme.typography.labelLarge,
                    color =
                        if (uiExperiencePreferences.mechanicalClicksEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                )
                Text(
                    text = "${(uiExperiencePreferences.clampedMechanicalVolume * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color =
                        if (uiExperiencePreferences.mechanicalClicksEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                        },
                )
            }
            Slider(
                value = uiExperiencePreferences.clampedMechanicalVolume,
                onValueChange = onMechanicalClicksVolumeChanged,
                onValueChangeFinished = onMechanicalClicksVolumeFinished,
                enabled = uiExperiencePreferences.mechanicalClicksEnabled,
                valueRange = 0f..1f,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("settings_mechanical_clicks_volume_slider"),
            )
        }
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun ShaderFilterSettingsSection(
    enabled: Boolean,
    shaderUiState: SettingsViewModel.ShaderUiState,
    customShaderDisplayName: (String) -> String,
    onSelectFilter: (String) -> Unit,
    onPickShaderFolder: () -> Unit,
    onImportGlslFile: () -> Unit,
    onResetShaderFolder: () -> Unit,
    onRefreshShaders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPickerDialog by remember { mutableStateOf(false) }
    var showManageShadersSheet by remember { mutableStateOf(false) }

    val builtInValues = stringListResource(R.array.pref_key_shader_filter_values)
    val builtInLabels = stringListResource(R.array.pref_key_shader_filter_display_names)

    val activeFilterLabel =
        remember(shaderUiState.selectedFilterValue, shaderUiState.customShaders, builtInValues, builtInLabels) {
            if (CustomShaderManager.isCustomShaderValue(shaderUiState.selectedFilterValue)) {
                customShaderDisplayName(shaderUiState.selectedFilterValue)
            } else {
                val idx = builtInValues.indexOf(shaderUiState.selectedFilterValue)
                if (idx in builtInLabels.indices) builtInLabels[idx] else builtInLabels.firstOrNull().orEmpty()
            }
        }
    val formattedSubtitle =
        if (CustomShaderManager.isCustomShaderValue(shaderUiState.selectedFilterValue)) {
            stringResource(R.string.shader_selected_custom_prefix, activeFilterLabel)
        } else {
            activeFilterLabel
        }
    val friendlyFolderName =
        shaderUiState.activeFolderShortName.ifBlank {
            stringResource(R.string.shader_folder_default_short_name)
        }
    val manageShadersSubtitle =
        stringResource(
            R.string.shader_manage_subtitle_format,
            friendlyFolderName,
            shaderUiState.customShaders.size,
        )

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        ListItem(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(enabled = enabled) {
                        onRefreshShaders()
                        showPickerDialog = true
                    }
                    .testTag("settings_shader_filter_row"),
            leadingContent = {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint =
                        if (enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                )
            },
            headlineContent = {
                Text(
                    text = stringResource(id = R.string.settings_title_shader_filter),
                    style = MaterialTheme.typography.titleSmall,
                )
            },
            supportingContent = {
                Text(
                    text = formattedSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint =
                        if (enabled) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                )
            },
            colors =
                if (enabled) {
                    ListItemDefaults.colors(containerColor = Color.Transparent)
                } else {
                    ListItemDefaults.colors(
                        containerColor = Color.Transparent,
                        headlineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        supportingColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                    )
                },
        )

        ListItem(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable {
                        onRefreshShaders()
                        showManageShadersSheet = true
                    }
                    .testTag("settings_manage_custom_shaders_row"),
            leadingContent = {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            headlineContent = {
                Text(
                    text = stringResource(id = R.string.shader_manage_title),
                    style = MaterialTheme.typography.titleSmall,
                )
            },
            supportingContent = {
                Text(
                    text = manageShadersSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("shader_active_folder_path"),
                )
            },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }

    if (showManageShadersSheet) {
        CustomShaderManagerSheet(
            shaderUiState = shaderUiState,
            onImportGlslFile = {
                showManageShadersSheet = false
                onImportGlslFile()
            },
            onPickShaderFolder = {
                showManageShadersSheet = false
                onPickShaderFolder()
            },
            onResetShaderFolder = {
                showManageShadersSheet = false
                onResetShaderFolder()
            },
            onDismiss = { showManageShadersSheet = false },
        )
    }

    if (showPickerDialog) {
        ShaderFilterPickerDialog(
            builtInFilters = builtInValues.zip(builtInLabels),
            shaderUiState = shaderUiState,
            onSelectFilter = { value ->
                onSelectFilter(value)
                showPickerDialog = false
            },
            onRefreshShaders = onRefreshShaders,
            onDismiss = { showPickerDialog = false },
        )
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun CustomShaderManagerSheet(
    shaderUiState: SettingsViewModel.ShaderUiState,
    onImportGlslFile: () -> Unit,
    onPickShaderFolder: () -> Unit,
    onResetShaderFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        CustomShaderManagerSheetContent(
            shaderUiState = shaderUiState,
            onImportGlslFile = onImportGlslFile,
            onPickShaderFolder = onPickShaderFolder,
            onResetShaderFolder = onResetShaderFolder,
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomShaderManagerSheetContent(
    shaderUiState: SettingsViewModel.ShaderUiState,
    onImportGlslFile: () -> Unit,
    onPickShaderFolder: () -> Unit,
    onResetShaderFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val friendlyFolderName =
        shaderUiState.activeFolderShortName.ifBlank {
            stringResource(R.string.shader_folder_default_short_name)
        }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("custom_shader_manager_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.shader_manage_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.shader_manage_sheet_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = friendlyFolderName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text =
                                stringResource(
                                    if (shaderUiState.isUsingCustomFolder) {
                                        R.string.shader_folder_custom_badge
                                    } else {
                                        R.string.shader_folder_default_badge
                                    },
                                ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.shader_detected_count_label, shaderUiState.customShaders.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )

                if (shaderUiState.activeFolderPath.isNotBlank()) {
                    Text(
                        text = shaderUiState.activeFolderPath,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onImportGlslFile,
                shape = MaterialTheme.shapes.large,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("shader_import_glsl_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileUpload,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.shader_import_glsl_full),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FilledTonalButton(
                onClick = onPickShaderFolder,
                shape = MaterialTheme.shapes.large,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("shader_pick_folder_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.shader_pick_folder_full),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (shaderUiState.isUsingCustomFolder) {
                OutlinedButton(
                    onClick = onResetShaderFolder,
                    shape = MaterialTheme.shapes.large,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("shader_reset_folder_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.shader_reset_folder_full),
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShaderFilterPickerDialog(
    builtInFilters: List<Pair<String, String>>,
    shaderUiState: SettingsViewModel.ShaderUiState,
    onSelectFilter: (String) -> Unit,
    onRefreshShaders: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = {
            Text(
                text = stringResource(R.string.settings_title_shader_filter),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.shader_section_builtin),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )

                builtInFilters.forEach { (value, label) ->
                    val isSelected = shaderUiState.selectedFilterValue == value
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { onSelectFilter(value) },
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("shader_builtin_$value"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.shader_section_custom),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (shaderUiState.isScanningShaders) {
                        ContainedLoadingIndicator(modifier = Modifier.size(28.dp))
                    } else {
                        IconButton(
                            onClick = onRefreshShaders,
                            modifier = Modifier.testTag("shader_refresh_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.shader_refresh_list),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                when {
                    shaderUiState.isScanningShaders && shaderUiState.customShaders.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.shader_scanning_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    shaderUiState.customShaders.isEmpty() -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.shader_empty_custom_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.shader_empty_custom_message),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    else -> {
                        shaderUiState.customShaders.forEach { shader ->
                            val isSelected = shaderUiState.selectedFilterValue == shader.id
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .selectable(
                                            selected = isSelected,
                                            role = Role.RadioButton,
                                            onClick = { onSelectFilter(shader.id) },
                                        )
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .testTag("shader_custom_${shader.fileName}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = shader.displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = shader.fileName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color =
                                        if (shader.isValidGlsl) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                    contentColor =
                                        if (shader.isValidGlsl) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                ) {
                                    Text(
                                        text =
                                            stringResource(
                                                if (shader.isValidGlsl) {
                                                    R.string.shader_valid_badge
                                                } else {
                                                    R.string.shader_invalid_badge
                                                },
                                            ),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.shader_custom_fallback_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.close))
            }
        },
    )
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AppearanceSettingsDarkPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            AppearanceSettingsSection(
                themeSettings =
                    ThemeSettings(
                        themeMode = ThemeMode.DARK,
                        dynamicColor = false,
                        floatingBarSkin = FloatingBarSkinPreset.CAT,
                    ),
                uiExperiencePreferences = UiExperiencePreferences(),
                onSelectThemeMode = {},
                onToggleDynamicColor = {},
                onSelectFloatingBarSkin = {},
                onToggleCartridgeAnimation = {},
                onToggleUiSounds = {},
                onUiSoundsVolumeChanged = {},
                supportsDynamicColor = true,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AppearanceSettingsLightPreview() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Surface {
            AppearanceSettingsSection(
                themeSettings =
                    ThemeSettings(
                        themeMode = ThemeMode.LIGHT,
                        dynamicColor = true,
                        floatingBarSkin = FloatingBarSkinPreset.OCTOPUS,
                    ),
                uiExperiencePreferences = UiExperiencePreferences(uiSoundsEnabled = false),
                onSelectThemeMode = {},
                onToggleDynamicColor = {},
                onSelectFloatingBarSkin = {},
                onToggleCartridgeAnimation = {},
                onToggleUiSounds = {},
                onUiSoundsVolumeChanged = {},
                supportsDynamicColor = true,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Preview(showBackground = true, widthDp = 360)
@Composable
private fun FloatingBarSkinPickerSheetContentPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            FloatingBarSkinPickerSheetContent(
                selectedPreset = FloatingBarSkinPreset.OCTOPUS,
                onSelectPreset = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ShaderFilterSettingsSectionPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            ShaderFilterSettingsSection(
                enabled = true,
                shaderUiState =
                    SettingsViewModel.ShaderUiState(
                        activeFolderPath = "/Android/data/com.octopus.emulator/files/shaders",
                        activeFolderShortName = "Folder Default",
                        isUsingCustomFolder = false,
                        selectedFilterValue = "lcd",
                        customShaders =
                            listOf(
                                CustomShaderFile(
                                    id = "custom:file:///shaders/gba_lcd3x.glsl",
                                    displayName = "gba_lcd3x",
                                    fileName = "gba_lcd3x.glsl",
                                    uriString = "file:///shaders/gba_lcd3x.glsl",
                                    isValidGlsl = true,
                                ),
                            ),
                    ),
                customShaderDisplayName = { "gba_lcd3x" },
                onSelectFilter = {},
                onPickShaderFolder = {},
                onImportGlslFile = {},
                onResetShaderFolder = {},
                onRefreshShaders = {},
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Preview(showBackground = true, widthDp = 360)
@Composable
private fun CustomShaderManagerSheetPreview() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Surface {
            CustomShaderManagerSheetContent(
                shaderUiState =
                    SettingsViewModel.ShaderUiState(
                        activeFolderPath = "Download/Shaders",
                        activeFolderShortName = "Shaders",
                        isUsingCustomFolder = true,
                        selectedFilterValue = "lcd",
                        customShaders =
                            listOf(
                                CustomShaderFile(
                                    id = "custom:file:///shaders/gba_lcd3x.glsl",
                                    displayName = "gba_lcd3x",
                                    fileName = "gba_lcd3x.glsl",
                                    uriString = "file:///shaders/gba_lcd3x.glsl",
                                    isValidGlsl = true,
                                ),
                            ),
                    ),
                onImportGlslFile = {},
                onPickShaderFolder = {},
                onResetShaderFolder = {},
            )
        }
    }
}
