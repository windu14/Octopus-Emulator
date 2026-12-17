package com.swordfish.lemuroid.app.mobile.feature.settings.general

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.swordfish.lemuroid.app.shared.settings.ThemeMode
import com.swordfish.lemuroid.app.shared.settings.ThemeSettings
import com.swordfish.lemuroid.app.shared.shaders.CustomShaderFile
import com.swordfish.lemuroid.app.shared.shaders.CustomShaderManager
import com.swordfish.lemuroid.app.shared.status.CheatExecutionState
import com.swordfish.lemuroid.app.shared.status.CheatRuntimeStatus
import com.swordfish.lemuroid.app.shared.status.PatchExecutionState
import com.swordfish.lemuroid.app.shared.status.PatchRuntimeStatus
import com.swordfish.lemuroid.app.shared.status.RuntimeStatusSnapshot
import com.swordfish.lemuroid.app.shared.status.ShaderExecutionState
import com.swordfish.lemuroid.app.shared.status.ShaderRuntimeStatus
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidCardSettingsGroup
import com.swordfish.lemuroid.app.utils.android.stringListResource
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppearanceSettingsSection(
    themeSettings: ThemeSettings,
    uiExperiencePreferences: UiExperiencePreferences,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleCartridgeAnimation: (Boolean) -> Unit,
    onToggleUiSounds: (Boolean) -> Unit,
    onUiSoundsVolumeChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
    supportsDynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
) {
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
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

        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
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
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.shader_folder_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                Text(
                    text = shaderUiState.activeFolderPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("shader_active_folder_path"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onPickShaderFolder,
                        shape = MaterialTheme.shapes.medium,
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("shader_pick_folder_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.shader_pick_folder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    FilledTonalButton(
                        onClick = onImportGlslFile,
                        shape = MaterialTheme.shapes.medium,
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("shader_import_glsl_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.shader_import_glsl),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (shaderUiState.isUsingCustomFolder) {
                    OutlinedButton(
                        onClick = onResetShaderFolder,
                        shape = MaterialTheme.shapes.medium,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("shader_reset_folder_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.shader_reset_folder))
                    }
                }
            }
        }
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

@Composable
fun RuntimeStatusTrackingCard(
    snapshot: RuntimeStatusSnapshot,
    onRefresh: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LemuroidCardSettingsGroup(
        modifier = modifier.testTag("settings_runtime_status_card"),
        title = { Text(text = stringResource(id = R.string.runtime_status_section_title)) },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(id = R.string.runtime_status_section_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val cheatBadgeLabel =
                when (snapshot.cheat.state) {
                    CheatExecutionState.IDLE -> stringResource(R.string.runtime_status_state_idle)
                    CheatExecutionState.ACTIVE -> stringResource(R.string.runtime_status_state_active)
                    CheatExecutionState.FAILED -> stringResource(R.string.runtime_status_state_failed)
                    CheatExecutionState.UNSUPPORTED -> stringResource(R.string.runtime_status_state_unsupported)
                }
            val cheatIsError =
                snapshot.cheat.state == CheatExecutionState.FAILED ||
                    snapshot.cheat.state == CheatExecutionState.UNSUPPORTED
            val cheatDetail =
                if (snapshot.cheat.updatedAtMillis == 0L) {
                    stringResource(R.string.runtime_status_empty_cheat)
                } else {
                    buildString {
                        if (snapshot.cheat.gameName.isNotBlank()) {
                            append(snapshot.cheat.gameName)
                            append(" • ")
                        }
                        append(snapshot.cheat.message)
                    }
                }

            RuntimeTrackingStatusRow(
                label = stringResource(R.string.runtime_status_cheat_label),
                badgeText = cheatBadgeLabel,
                detailText = cheatDetail,
                isActive = snapshot.cheat.state == CheatExecutionState.ACTIVE,
                isWarning = cheatIsError,
            )

            val shaderBadgeLabel =
                when (snapshot.shader.state) {
                    ShaderExecutionState.IDLE -> stringResource(R.string.runtime_status_state_idle)
                    ShaderExecutionState.ACTIVE -> stringResource(R.string.runtime_status_state_active)
                    ShaderExecutionState.FALLBACK_DEFAULT -> stringResource(R.string.runtime_status_state_fallback)
                    ShaderExecutionState.FAILED -> stringResource(R.string.runtime_status_state_failed)
                }
            val shaderIsWarning =
                snapshot.shader.state == ShaderExecutionState.FALLBACK_DEFAULT ||
                    snapshot.shader.state == ShaderExecutionState.FAILED
            val shaderDetail =
                if (snapshot.shader.updatedAtMillis == 0L) {
                    stringResource(R.string.runtime_status_empty_shader)
                } else {
                    buildString {
                        if (snapshot.shader.shaderName.isNotBlank()) {
                            append(snapshot.shader.shaderName)
                            append(" — ")
                        }
                        append(snapshot.shader.message)
                    }
                }

            RuntimeTrackingStatusRow(
                label = stringResource(R.string.runtime_status_shader_label),
                badgeText = shaderBadgeLabel,
                detailText = shaderDetail,
                isActive = snapshot.shader.state == ShaderExecutionState.ACTIVE,
                isWarning = shaderIsWarning,
            )

            val patchBadgeLabel =
                when (snapshot.patch.state) {
                    PatchExecutionState.IDLE -> stringResource(R.string.runtime_status_state_idle)
                    PatchExecutionState.ACTIVE -> stringResource(R.string.runtime_status_state_active)
                    PatchExecutionState.FAILED -> stringResource(R.string.runtime_status_state_failed)
                }
            val patchDetail =
                if (snapshot.patch.updatedAtMillis == 0L) {
                    stringResource(R.string.runtime_status_empty_patch)
                } else {
                    buildString {
                        if (snapshot.patch.gameName.isNotBlank()) {
                            append(snapshot.patch.gameName)
                            append(" • ")
                        }
                        append(snapshot.patch.message)
                    }
                }

            RuntimeTrackingStatusRow(
                label = stringResource(R.string.runtime_status_patch_label),
                badgeText = patchBadgeLabel,
                detailText = patchDetail,
                isActive = snapshot.patch.state == PatchExecutionState.ACTIVE,
                isWarning = snapshot.patch.state == PatchExecutionState.FAILED,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = onRefresh,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("runtime_status_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.runtime_status_refresh_action),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onClear,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("runtime_status_clear_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.runtime_status_clear_action),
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
private fun RuntimeTrackingStatusRow(
    label: String,
    badgeText: String,
    detailText: String,
    isActive: Boolean,
    isWarning: Boolean,
) {
    val badgeBg =
        when {
            isWarning -> MaterialTheme.colorScheme.errorContainer
            isActive -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        }
    val badgeFg =
        when {
            isWarning -> MaterialTheme.colorScheme.onErrorContainer
            isActive -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = detailText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AppearanceSettingsDarkPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            AppearanceSettingsSection(
                themeSettings = ThemeSettings(themeMode = ThemeMode.DARK, dynamicColor = false),
                uiExperiencePreferences = UiExperiencePreferences(),
                onSelectThemeMode = {},
                onToggleDynamicColor = {},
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
                themeSettings = ThemeSettings(themeMode = ThemeMode.LIGHT, dynamicColor = true),
                uiExperiencePreferences = UiExperiencePreferences(uiSoundsEnabled = false),
                onSelectThemeMode = {},
                onToggleDynamicColor = {},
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
private fun RuntimeStatusTrackingCardPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            RuntimeStatusTrackingCard(
                snapshot =
                    RuntimeStatusSnapshot(
                        cheat =
                            CheatRuntimeStatus(
                                gameName = "Pokemon Emerald",
                                appliedCount = 2,
                                failedCount = 0,
                                state = CheatExecutionState.ACTIVE,
                                message = "2 slot cheat aktif di core Libretro.",
                                updatedAtMillis = 1L,
                            ),
                        shader =
                            ShaderRuntimeStatus(
                                gameName = "Pokemon Emerald",
                                shaderName = "gba_lcd3x.glsl -> Default",
                                isCustom = true,
                                state = ShaderExecutionState.FALLBACK_DEFAULT,
                                message = "Format single-pass tidak cocok; fallback aman ke Default.",
                                updatedAtMillis = 1L,
                            ),
                        patch =
                            PatchRuntimeStatus(
                                gameName = "Pokemon Unbound",
                                patchName = "unbound_v2.ups",
                                format = "UPS",
                                crcStatus = "CRC32 terverifikasi",
                                state = PatchExecutionState.ACTIVE,
                                message = "Soft-patch UPS aktif (CRC32 terverifikasi).",
                                updatedAtMillis = 1L,
                            ),
                    ),
                onRefresh = {},
                onClear = {},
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
