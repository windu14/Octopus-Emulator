package com.swordfish.lemuroid.app.mobile.feature.cheats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.SystemBadge
import com.swordfish.lemuroid.app.shared.cheats.CheatEntry
import com.swordfish.lemuroid.app.shared.cheats.CheatRepository
import com.swordfish.lemuroid.lib.library.db.entity.Game

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CheatManagerBottomSheet(
    game: Game,
    onDismiss: () -> Unit,
    isLiveInGame: Boolean = false,
    onCheatsChanged: ((List<CheatEntry>) -> Unit)? = null,
    onCheatToggledSound: ((Boolean) -> Unit)? = null,
) {
    val context = LocalContext.current
    val repository = remember(context) { CheatRepository(context) }
    val vmKey = remember(game.id, game.fileName, isLiveInGame) { "cheats_${game.systemId}_${game.id}_$isLiveInGame" }
    val viewModel: CheatManagerViewModel =
        viewModel(
            key = vmKey,
            factory =
                CheatManagerViewModel.Factory(
                    repository = repository,
                    game = game,
                    onCheatsChanged = onCheatsChanged,
                ),
        )

    LaunchedEffect(game.id, game.fileName) {
        viewModel.refresh()
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("cheat_manager_bottom_sheet"),
    ) {
        CheatManagerSheetContent(
            gameTitle = game.displayName(),
            systemId = game.systemId,
            isLiveInGame = isLiveInGame,
            uiState = uiState,
            onSelectFilter = viewModel::selectFilter,
            onOpenAddForm = viewModel::openAddForm,
            onOpenEditForm = viewModel::openEditForm,
            onDismissForm = viewModel::dismissForm,
            onSlotIndexChanged = viewModel::updateFormSlotIndex,
            onFormNameChanged = viewModel::updateFormName,
            onFormCodeChanged = viewModel::updateFormCode,
            onSaveAndActivate = {
                viewModel.saveAndActivateForm()
                onCheatToggledSound?.invoke(true)
            },
            onToggleCheat = { id, enabled ->
                viewModel.toggleCheat(id, enabled)
                onCheatToggledSound?.invoke(enabled)
            },
            onDeleteCheat = viewModel::deleteCheat,
            onDisableAll = {
                viewModel.disableAllCheats()
                onCheatToggledSound?.invoke(false)
            },
            onCloseSheet = onDismiss,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CheatManagerSheetContent(
    gameTitle: String,
    systemId: String,
    isLiveInGame: Boolean,
    uiState: CheatManagerUiState,
    onSelectFilter: (CheatFilter) -> Unit,
    onOpenAddForm: () -> Unit,
    onOpenEditForm: (CheatEntry) -> Unit,
    onDismissForm: () -> Unit,
    onSlotIndexChanged: (Int) -> Unit,
    onFormNameChanged: (String) -> Unit,
    onFormCodeChanged: (String) -> Unit,
    onSaveAndActivate: () -> Unit,
    onToggleCheat: (String, Boolean) -> Unit,
    onDeleteCheat: (String) -> Unit,
    onDisableAll: () -> Unit,
    onCloseSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CheatSheetHeader(
            gameTitle = gameTitle,
            systemId = systemId,
            totalCount = uiState.cheats.size,
            activeCount = uiState.activeCount,
            isLiveInGame = isLiveInGame,
            onCloseSheet = onCloseSheet,
        )

        CheatFilterAndActionsBar(
            selectedFilter = uiState.filter,
            activeCount = uiState.activeCount,
            isFormVisible = uiState.isFormVisible,
            onSelectFilter = onSelectFilter,
            onOpenAddForm = onOpenAddForm,
            onDisableAll = onDisableAll,
        )

        AnimatedVisibility(
            visible = uiState.isFormVisible,
            enter =
                fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit =
                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
        ) {
            CheatEditorFormCard(
                isEditing = uiState.editingCheatId != null,
                slotIndex = uiState.formSlotIndex,
                name = uiState.formName,
                code = uiState.formCode,
                hasValidationError = uiState.formValidationError,
                onSlotIndexChanged = onSlotIndexChanged,
                onNameChanged = onFormNameChanged,
                onCodeChanged = onFormCodeChanged,
                onSaveAndActivate = onSaveAndActivate,
                onDismiss = onDismissForm,
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when {
            uiState.isLoading -> {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ContainedLoadingIndicator()
                }
            }

            uiState.filteredCheats.isEmpty() -> {
                CheatEmptyCard(
                    isFilteredActive = uiState.filter == CheatFilter.ACTIVE && uiState.cheats.isNotEmpty(),
                )
            }

            else -> {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                    contentPadding = PaddingValues(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = uiState.filteredCheats,
                        key = { it.id },
                    ) { cheat ->
                        CheatSlotCard(
                            cheat = cheat,
                            onToggle = { enabled -> onToggleCheat(cheat.id, enabled) },
                            onEdit = { onOpenEditForm(cheat) },
                            onDelete = { onDeleteCheat(cheat.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CheatSheetHeader(
    gameTitle: String,
    systemId: String,
    totalCount: Int,
    activeCount: Int,
    isLiveInGame: Boolean,
    onCloseSheet: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.cheats_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                SystemBadge(systemId = systemId)
                if (isLiveInGame) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.cheats_applied_live_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Text(
                text = gameTitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = stringResource(R.string.cheats_summary_single, activeCount, totalCount),
                style = MaterialTheme.typography.labelMedium,
                color =
                    if (activeCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(
            onClick = onCloseSheet,
            modifier = Modifier.testTag("cheats_close_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.close),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CheatFilterAndActionsBar(
    selectedFilter: CheatFilter,
    activeCount: Int,
    isFormVisible: Boolean,
    onSelectFilter: (CheatFilter) -> Unit,
    onOpenAddForm: () -> Unit,
    onDisableAll: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            val filters =
                listOf(
                    CheatFilter.ALL to R.string.cheats_filter_all,
                    CheatFilter.ACTIVE to R.string.cheats_filter_active,
                )
            filters.forEachIndexed { index, (filter, labelRes) ->
                val shapes =
                    if (index == 0) {
                        ButtonGroupDefaults.connectedLeadingButtonShapes()
                    } else {
                        ButtonGroupDefaults.connectedTrailingButtonShapes()
                    }
                ToggleButton(
                    checked = selectedFilter == filter,
                    onCheckedChange = { onSelectFilter(filter) },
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
                            .testTag("cheats_filter_${filter.name.lowercase()}"),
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onOpenAddForm,
                enabled = !isFormVisible,
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("cheats_add_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.cheats_add_button),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FilledTonalButton(
                onClick = onDisableAll,
                enabled = activeCount > 0,
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier =
                    Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cheats_disable_all_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.cheats_disable_all_short),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CheatEditorFormCard(
    isEditing: Boolean,
    slotIndex: Int,
    name: String,
    code: String,
    hasValidationError: Boolean,
    onSlotIndexChanged: (Int) -> Unit,
    onNameChanged: (String) -> Unit,
    onCodeChanged: (String) -> Unit,
    onSaveAndActivate: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("cheats_editor_form_card"),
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
                    text =
                        stringResource(
                            if (isEditing) R.string.cheats_form_edit_title else R.string.cheats_form_add_title,
                        ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("cheats_form_dismiss_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cancel),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.cheats_form_slot_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = { onSlotIndexChanged(slotIndex - 1) },
                        enabled = slotIndex > 0,
                        modifier = Modifier.testTag("cheats_form_slot_minus"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.cheats_form_slot_decrease),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.cheats_slot_label, slotIndex + 1),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { onSlotIndexChanged(slotIndex + 1) },
                        enabled = slotIndex < CheatManagerViewModel.MAX_SLOT_INDEX,
                        modifier = Modifier.testTag("cheats_form_slot_plus"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cheats_form_slot_increase),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = onNameChanged,
                label = { Text(stringResource(R.string.cheats_form_name_label)) },
                placeholder = { Text(stringResource(R.string.cheats_form_name_placeholder)) },
                singleLine = true,
                isError = hasValidationError && name.isBlank(),
                shape = MaterialTheme.shapes.medium,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("cheats_form_name_input"),
            )

            OutlinedTextField(
                value = code,
                onValueChange = onCodeChanged,
                label = { Text(stringResource(R.string.cheats_form_code_label)) },
                placeholder = { Text(stringResource(R.string.cheats_form_code_placeholder)) },
                supportingText = {
                    Text(
                        text =
                            if (hasValidationError) {
                                stringResource(R.string.cheats_form_validation_error)
                            } else {
                                stringResource(R.string.cheats_form_code_helper)
                            },
                    )
                },
                isError = hasValidationError,
                minLines = 2,
                maxLines = 4,
                textStyle =
                    MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                shape = MaterialTheme.shapes.medium,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("cheats_form_code_input"),
            )

            Button(
                onClick = onSaveAndActivate,
                shape = MaterialTheme.shapes.medium,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cheats_form_save_activate_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.cheats_form_save_and_activate),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CheatSlotCard(
    cheat: CheatEntry,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue =
            if (cheat.enabled) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "CheatCardContainerColor",
    )
    val borderColor by animateColorAsState(
        targetValue =
            if (cheat.enabled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "CheatCardBorderColor",
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("cheat_slot_card_${cheat.slotIndex}"),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color =
                        if (cheat.enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                ) {
                    Text(
                        text = stringResource(R.string.cheats_slot_label, cheat.slotIndex + 1),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color =
                            if (cheat.enabled) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }

                Text(
                    text = cheat.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                val toggleDesc = stringResource(R.string.cheats_toggle_action, cheat.name)
                Switch(
                    checked = cheat.enabled,
                    onCheckedChange = onToggle,
                    modifier =
                        Modifier
                            .padding(end = 6.dp)
                            .semantics { contentDescription = toggleDesc }
                            .testTag("cheat_slot_switch_${cheat.slotIndex}"),
                )
            }

            Text(
                text = cheat.code,
                style =
                    MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        stringResource(
                            if (cheat.enabled) R.string.cheats_status_active else R.string.cheats_status_inactive,
                        ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (cheat.enabled) FontWeight.SemiBold else FontWeight.Normal,
                    color =
                        if (cheat.enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("cheat_slot_edit_${cheat.slotIndex}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cheats_edit_action),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("cheat_slot_delete_${cheat.slotIndex}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cheats_delete_action),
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
private fun CheatEmptyCard(isFilteredActive: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Code,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text =
                    stringResource(
                        if (isFilteredActive) R.string.cheats_empty_active_title else R.string.cheats_empty_title,
                    ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text =
                    stringResource(
                        if (isFilteredActive) R.string.cheats_empty_active_message else R.string.cheats_empty_message,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "Cheat Manager Sheet - Dark", widthDp = 360, showBackground = true)
@Composable
private fun CheatManagerSheetDarkPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            CheatManagerSheetContent(
                gameTitle = "Pokemon Emerald (USA, Europe)",
                systemId = "gba",
                isLiveInGame = true,
                uiState =
                    CheatManagerUiState(
                        cheats =
                            listOf(
                                CheatEntry(
                                    id = "1",
                                    slotIndex = 0,
                                    name = "Master Ball Mart",
                                    code = "82005274 0001+82005276 0063",
                                    enabled = true,
                                ),
                                CheatEntry(
                                    id = "2",
                                    slotIndex = 1,
                                    name = "Walk Through Walls",
                                    code = "7881A409 E2026E0C+8E883EFF 92E9660D",
                                    enabled = false,
                                ),
                            ),
                        isLoading = false,
                    ),
                onSelectFilter = {},
                onOpenAddForm = {},
                onOpenEditForm = {},
                onDismissForm = {},
                onSlotIndexChanged = {},
                onFormNameChanged = {},
                onFormCodeChanged = {},
                onSaveAndActivate = {},
                onToggleCheat = { _, _ -> },
                onDeleteCheat = {},
                onDisableAll = {},
                onCloseSheet = {},
            )
        }
    }
}

@Preview(name = "Cheat Manager Editor Form - Light", widthDp = 360, showBackground = true)
@Composable
private fun CheatManagerEditorLightPreview() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            CheatManagerSheetContent(
                gameTitle = "New Super Mario Bros. (USA)",
                systemId = "nds",
                isLiveInGame = false,
                uiState =
                    CheatManagerUiState(
                        cheats = emptyList(),
                        isLoading = false,
                        isFormVisible = true,
                        formSlotIndex = 0,
                        formName = "Infinite Lives",
                        formCode = "2208B364 00000063",
                    ),
                onSelectFilter = {},
                onOpenAddForm = {},
                onOpenEditForm = {},
                onDismissForm = {},
                onSlotIndexChanged = {},
                onFormNameChanged = {},
                onFormCodeChanged = {},
                onSaveAndActivate = {},
                onToggleCheat = { _, _ -> },
                onDeleteCheat = {},
                onDisableAll = {},
                onCloseSheet = {},
            )
        }
    }
}
