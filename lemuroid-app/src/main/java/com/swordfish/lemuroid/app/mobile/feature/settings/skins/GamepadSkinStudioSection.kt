package com.swordfish.lemuroid.app.mobile.feature.settings.skins

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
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
import com.swordfish.lemuroid.app.shared.skins.ControllerCalibration
import com.swordfish.lemuroid.app.shared.skins.ControllerSkinProfile
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinConfig
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinPresets
import com.swordfish.lemuroid.app.shared.skins.SystemSkinLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun GamepadSkinStudioSection(
    selectedSystemId: String,
    skinLibrary: SystemSkinLibrary,
    isImporting: Boolean,
    onSelectSystem: (String) -> Unit,
    onSelectSkinProfile: (String?) -> Unit,
    onImportSkinClick: () -> Unit,
    onOpenCalibrationForProfile: (String) -> Unit,
    onDeleteSkinProfile: (ControllerSkinProfile) -> Unit,
    onToggleTouchGlow: (Boolean) -> Unit,
    onHighlightOpacityChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSkinPickerSheet by remember { mutableStateOf(false) }
    val activeProfile = remember(skinLibrary) { skinLibrary.activeProfileOrNull() }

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

        // Compact active controller skin selector card -> opens M3 Expressive ModalBottomSheet
        ActiveControllerSkinSelectorCard(
            activeProfile = activeProfile,
            totalSavedProfiles = skinLibrary.profiles.size,
            onClick = { showSkinPickerSheet = true },
        )

        // Quick actions row: Calibrate active skin + Add new skin without replacing existing ones
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = { activeProfile?.let { onOpenCalibrationForProfile(it.id) } },
                enabled = activeProfile != null && !isImporting,
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("skin_calibrate_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.skin_calibrate_panel_title),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                onClick = onImportSkinClick,
                enabled = !isImporting,
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("skin_add_new_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text =
                        stringResource(
                            if (isImporting) R.string.skin_importing_label else R.string.skin_add_new_action,
                        ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        AnimatedVisibility(
            visible = activeProfile != null,
            enter =
                fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit =
                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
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
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ListItem(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .toggleable(
                                    value = skinLibrary.touchGlowEnabled,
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
                                checked = skinLibrary.touchGlowEnabled,
                                onCheckedChange = null,
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )

                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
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
                                text = "${(skinLibrary.clampedHighlightOpacity * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = skinLibrary.clampedHighlightOpacity,
                            onValueChange = onHighlightOpacityChanged,
                            enabled = skinLibrary.touchGlowEnabled,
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
    }

    if (showSkinPickerSheet) {
        ControllerSkinPickerSheet(
            systemId = selectedSystemId,
            skinLibrary = skinLibrary,
            isImporting = isImporting,
            onSelectDefault = {
                onSelectSkinProfile(null)
                showSkinPickerSheet = false
            },
            onSelectProfile = { profile ->
                onSelectSkinProfile(profile.id)
                showSkinPickerSheet = false
            },
            onCalibrateProfile = { profile ->
                onSelectSkinProfile(profile.id)
                showSkinPickerSheet = false
                onOpenCalibrationForProfile(profile.id)
            },
            onDeleteProfile = onDeleteSkinProfile,
            onImportSkinClick = {
                showSkinPickerSheet = false
                onImportSkinClick()
            },
            onDismiss = { showSkinPickerSheet = false },
        )
    }
}

@Composable
private fun ActiveControllerSkinSelectorCard(
    activeProfile: ControllerSkinProfile?,
    totalSavedProfiles: Int,
    onClick: () -> Unit,
) {
    val thumbBitmap = rememberProfileThumbnail(activeProfile?.imagePath)

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .testTag("skin_selector_card"),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(width = 48.dp, height = 56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (activeProfile != null) {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                        ),
                contentAlignment = Alignment.Center,
            ) {
                if (activeProfile != null && thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap,
                        contentDescription = stringResource(R.string.skin_preview_cd),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.matchParentSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = stringResource(R.string.skin_selector_row_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = activeProfile?.name ?: stringResource(R.string.skin_controller_default_name),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (activeProfile != null) {
                        ProfileCalibrationBadge(isCalibrated = activeProfile.isCalibrated)
                    }
                    Text(
                        text = stringResource(R.string.skin_selector_saved_count, totalSavedProfiles),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun ControllerSkinPickerSheet(
    systemId: String,
    skinLibrary: SystemSkinLibrary,
    isImporting: Boolean = false,
    onSelectDefault: () -> Unit,
    onSelectProfile: (ControllerSkinProfile) -> Unit,
    onCalibrateProfile: ((ControllerSkinProfile) -> Unit)? = null,
    onDeleteProfile: ((ControllerSkinProfile) -> Unit)? = null,
    onImportSkinClick: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingDeleteProfile by remember { mutableStateOf<ControllerSkinProfile?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        ControllerSkinPickerSheetContent(
            systemId = systemId,
            skinLibrary = skinLibrary,
            isImporting = isImporting,
            onSelectDefault = onSelectDefault,
            onSelectProfile = onSelectProfile,
            onCalibrateProfile = onCalibrateProfile,
            onRequestDeleteProfile =
                if (onDeleteProfile != null) {
                    { profile -> pendingDeleteProfile = profile }
                } else {
                    null
                },
            onImportSkinClick = onImportSkinClick,
            modifier = Modifier.navigationBarsPadding(),
        )
    }

    pendingDeleteProfile?.let { profileToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProfile = null },
            shape = MaterialTheme.shapes.extraLarge,
            title = {
                Text(
                    text = stringResource(R.string.skin_delete_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.skin_delete_confirm_message, profileToDelete.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile?.invoke(profileToDelete)
                        pendingDeleteProfile = null
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
                            .testTag("skin_delete_confirm_button"),
                ) {
                    Text(text = stringResource(R.string.skin_delete_confirm_action))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteProfile = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(text = stringResource(R.string.cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ControllerSkinPickerSheetContent(
    systemId: String,
    skinLibrary: SystemSkinLibrary,
    isImporting: Boolean = false,
    onSelectDefault: () -> Unit,
    onSelectProfile: (ControllerSkinProfile) -> Unit,
    onCalibrateProfile: ((ControllerSkinProfile) -> Unit)? = null,
    onRequestDeleteProfile: ((ControllerSkinProfile) -> Unit)? = null,
    onImportSkinClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isDefaultActive = skinLibrary.activeControllerSkinId == null

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("controller_skin_picker_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.skin_picker_sheet_title, systemId.uppercase()),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.skin_picker_sheet_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyColumn(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "controller_default") {
                DefaultControllerOptionCard(
                    isSelected = isDefaultActive,
                    onClick = onSelectDefault,
                )
            }

            if (skinLibrary.profiles.isEmpty() && onImportSkinClick == null) {
                item(key = "empty_profiles_hint") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.skin_game_menu_empty_hint, systemId.uppercase()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }

            items(
                items = skinLibrary.profiles,
                key = { it.id },
            ) { profile ->
                ControllerSkinProfileCard(
                    profile = profile,
                    isSelected = skinLibrary.activeControllerSkinId == profile.id,
                    onClick = { onSelectProfile(profile) },
                    onCalibrate = onCalibrateProfile?.let { callback -> { callback(profile) } },
                    onDelete = onRequestDeleteProfile?.let { callback -> { callback(profile) } },
                )
            }
        }

        if (onImportSkinClick != null) {
            Button(
                onClick = onImportSkinClick,
                enabled = !isImporting,
                shape = MaterialTheme.shapes.large,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("skin_picker_import_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text =
                        stringResource(
                            if (isImporting) R.string.skin_importing_label else R.string.skin_add_from_gallery_action,
                        ),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DefaultControllerOptionCard(
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "skin_default_card_bg",
    )
    val borderColor by animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "skin_default_card_border",
    )

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .semantics { role = Role.RadioButton }
                .testTag("skin_picker_option_default"),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(width = 48.dp, height = 56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.skin_controller_default_name),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.skin_controller_default_subtitle),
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ControllerSkinProfileCard(
    profile: ControllerSkinProfile,
    isSelected: Boolean,
    onClick: () -> Unit,
    onCalibrate: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val thumbnail = rememberProfileThumbnail(profile.imagePath)

    val containerColor by animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "skin_profile_card_bg_${profile.id}",
    )
    val borderColor by animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "skin_profile_card_border_${profile.id}",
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
                .testTag("skin_picker_option_${profile.id}"),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier.size(width = 50.dp, height = 60.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    contentAlignment = Alignment.Center,
                ) {
                    thumbnail?.let { bmp ->
                        Image(
                            bitmap = bmp,
                            contentDescription = stringResource(R.string.skin_preview_cd),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .size(20.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(R.string.skin_status_ready_badge),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(1.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ProfileCalibrationBadge(isCalibrated = profile.isCalibrated)
                if (profile.imageWidth > 0 && profile.imageHeight > 0) {
                    Text(
                        text = "${profile.imageWidth}×${profile.imageHeight} px",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                if (onCalibrate != null) {
                    IconButton(
                        onClick = onCalibrate,
                        modifier = Modifier.testTag("skin_profile_calibrate_${profile.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.skin_calibrate_profile_cd, profile.name),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("skin_profile_delete_${profile.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.skin_delete_profile_cd, profile.name),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileCalibrationBadge(isCalibrated: Boolean) {
    Surface(
        shape = CircleShape,
        color =
            if (isCalibrated) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
    ) {
        Text(
            text =
                stringResource(
                    if (isCalibrated) R.string.skin_calibrated_badge else R.string.skin_uncalibrated_badge,
                ),
            style = MaterialTheme.typography.labelSmall,
            color =
                if (isCalibrated) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun rememberProfileThumbnail(imagePath: String?): ImageBitmap? {
    var bitmap by remember(imagePath) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(imagePath) {
        bitmap =
            if (imagePath.isNullOrBlank()) {
                null
            } else {
                withContext(Dispatchers.IO) {
                    val file = File(imagePath)
                    if (!file.exists()) return@withContext null
                    runCatching {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeFile(imagePath, opts)?.asImageBitmap()
                    }.getOrNull()
                }
            }
    }
    return bitmap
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

@Preview(name = "Skin Studio Multi-Slot - Dark", widthDp = 360, showBackground = true)
@Composable
private fun GamepadSkinStudioDarkPreview() {
    val sampleProfile =
        ControllerSkinProfile(
            id = "skin-1",
            name = "GBA SP Cobalt",
            imagePath = "",
            imageWidth = 1080,
            imageHeight = 2340,
            calibration =
                ControllerCalibration(
                    screenBox = GamepadSkinPresets.defaultScreenBox(GamepadSkinConfig.SYSTEM_GBA),
                    buttons = GamepadSkinPresets.defaultButtons(GamepadSkinConfig.SYSTEM_GBA),
                ),
            isCalibrated = true,
        )
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            GamepadSkinStudioSection(
                selectedSystemId = GamepadSkinConfig.SYSTEM_GBA,
                skinLibrary =
                    SystemSkinLibrary(
                        systemId = GamepadSkinConfig.SYSTEM_GBA,
                        activeControllerSkinId = sampleProfile.id,
                        profiles = listOf(sampleProfile),
                    ),
                isImporting = false,
                onSelectSystem = {},
                onSelectSkinProfile = {},
                onImportSkinClick = {},
                onOpenCalibrationForProfile = {},
                onDeleteSkinProfile = {},
                onToggleTouchGlow = {},
                onHighlightOpacityChanged = {},
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Preview(name = "Skin Picker Sheet - Light", widthDp = 360, showBackground = true)
@Composable
private fun ControllerSkinPickerSheetPreview() {
    val profiles =
        listOf(
            ControllerSkinProfile(
                id = "skin-1",
                name = "GBA Classic Indigo",
                imagePath = "",
                imageWidth = 1080,
                imageHeight = 2400,
                calibration =
                    ControllerCalibration(
                        screenBox = GamepadSkinPresets.defaultScreenBox(GamepadSkinConfig.SYSTEM_GBA),
                        buttons = GamepadSkinPresets.defaultButtons(GamepadSkinConfig.SYSTEM_GBA),
                    ),
                isCalibrated = true,
            ),
            ControllerSkinProfile(
                id = "skin-2",
                name = "Retro Transparent Shell",
                imagePath = "",
                imageWidth = 1080,
                imageHeight = 2400,
                calibration =
                    ControllerCalibration(
                        screenBox = GamepadSkinPresets.defaultScreenBox(GamepadSkinConfig.SYSTEM_GBA),
                        buttons = GamepadSkinPresets.defaultButtons(GamepadSkinConfig.SYSTEM_GBA),
                    ),
                isCalibrated = false,
            ),
        )
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Surface {
            ControllerSkinPickerSheetContent(
                systemId = GamepadSkinConfig.SYSTEM_GBA,
                skinLibrary =
                    SystemSkinLibrary(
                        systemId = GamepadSkinConfig.SYSTEM_GBA,
                        activeControllerSkinId = "skin-1",
                        profiles = profiles,
                    ),
                onSelectDefault = {},
                onSelectProfile = {},
                onCalibrateProfile = {},
                onRequestDeleteProfile = {},
                onImportSkinClick = {},
            )
        }
    }
}
