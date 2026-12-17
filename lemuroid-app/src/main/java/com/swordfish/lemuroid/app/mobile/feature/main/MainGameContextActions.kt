package com.swordfish.lemuroid.app.mobile.feature.main

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AppShortcut
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidGameTexts
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidSmallGameImage
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.SystemBadge
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.patching.PatchedRomContract
import timber.log.Timber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainGameContextActions(
    selectedGameState: MutableState<Game?>,
    shortcutSupported: Boolean,
    onGamePlay: (Game) -> Unit,
    onGameRestart: (Game) -> Unit,
    onManageCheats: (Game) -> Unit,
    onApplyPatch: (Game) -> Unit,
    onRenamePatchedProfile: (Game, String) -> Unit,
    onExportPatchedRom: (Game, Uri) -> Unit,
    onDeletePatchedProfile: (Game) -> Unit,
    getSuggestedExportFileName: (Game) -> String,
    onFavoriteToggle: (Game, Boolean) -> Unit,
    onCreateShortcut: (Game) -> Unit,
    onSetCustomName: (Game, String) -> Unit,
    onClearCustomName: (Game) -> Unit,
    onSetCustomCoverUri: (Game, String) -> Unit,
    onClearCustomCoverUri: (Game) -> Unit,
) {
    val modalSheetState = rememberModalBottomSheetState(true)
    val selectedGame = selectedGameState.value

    LaunchedEffect(selectedGame) {
        if (selectedGame != null) {
            modalSheetState.show()
        } else {
            modalSheetState.hide()
        }
    }

    if (selectedGame != null) {
        ModalBottomSheet(
            sheetState = modalSheetState,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            onDismissRequest = { selectedGameState.value = null },
        ) {
            ContextActionContent(
                selectedGame = selectedGame,
                onGamePlay = onGamePlay,
                selectedGameState = selectedGameState,
                onGameRestart = onGameRestart,
                onManageCheats = onManageCheats,
                onApplyPatch = onApplyPatch,
                onRenamePatchedProfile = onRenamePatchedProfile,
                onExportPatchedRom = onExportPatchedRom,
                onDeletePatchedProfile = onDeletePatchedProfile,
                getSuggestedExportFileName = getSuggestedExportFileName,
                onFavoriteToggle = onFavoriteToggle,
                shortcutSupported = shortcutSupported,
                onCreateShortcut = onCreateShortcut,
                onSetCustomName = onSetCustomName,
                onClearCustomName = onClearCustomName,
                onSetCustomCoverUri = onSetCustomCoverUri,
                onClearCustomCoverUri = onClearCustomCoverUri,
            )
        }
    }
}

@Composable
private fun ContextActionContent(
    selectedGame: Game,
    onGamePlay: (Game) -> Unit,
    selectedGameState: MutableState<Game?>,
    onGameRestart: (Game) -> Unit,
    onManageCheats: (Game) -> Unit,
    onApplyPatch: (Game) -> Unit,
    onRenamePatchedProfile: (Game, String) -> Unit,
    onExportPatchedRom: (Game, Uri) -> Unit,
    onDeletePatchedProfile: (Game) -> Unit,
    getSuggestedExportFileName: (Game) -> String,
    onFavoriteToggle: (Game, Boolean) -> Unit,
    shortcutSupported: Boolean,
    onCreateShortcut: (Game) -> Unit,
    onSetCustomName: (Game, String) -> Unit,
    onClearCustomName: (Game) -> Unit,
    onSetCustomCoverUri: (Game, String) -> Unit,
    onClearCustomCoverUri: (Game) -> Unit,
) {
    val context = LocalContext.current
    val isPatchedGame = PatchedRomContract.isPatchedGame(selectedGame)
    var showCustomNameDialog by remember { mutableStateOf(false) }
    var showDeletePatchDialog by remember { mutableStateOf(false) }

    val exportRomLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
        ) { destinationUri: Uri? ->
            if (destinationUri != null) {
                onExportPatchedRom(selectedGame, destinationUri)
                selectedGameState.value = null
            }
        }

    val imagePickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
        ) { uri: Uri? ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                } catch (e: SecurityException) {
                    Timber.e(e, "Failed to persist read URI permission for custom cover")
                }
                onSetCustomCoverUri(selectedGame, uri.toString())
                selectedGameState.value = null
            }
        }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeContent.only(WindowInsetsSides.Bottom))
                .padding(bottom = 12.dp),
    ) {
        ContextActionHeader(game = selectedGame)
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        ContextActionEntry(
            label = stringResource(id = R.string.game_context_menu_resume),
            icon = Icons.Rounded.PlayArrow,
            onClick = {
                onGamePlay(selectedGame)
                selectedGameState.value = null
            },
        )
        ContextActionEntry(
            label = stringResource(id = R.string.game_context_menu_restart),
            icon = Icons.Rounded.RestartAlt,
            onClick = {
                onGameRestart(selectedGame)
                selectedGameState.value = null
            },
        )
        ContextActionEntry(
            modifier = Modifier.testTag("game_context_menu_manage_cheats"),
            label = stringResource(id = R.string.game_context_menu_manage_cheats),
            icon = Icons.Rounded.Code,
            onClick = {
                selectedGameState.value = null
                onManageCheats(selectedGame)
            },
        )

        if (!isPatchedGame) {
            ContextActionEntry(
                modifier = Modifier.testTag("game_context_menu_apply_patch"),
                label = stringResource(id = R.string.game_context_menu_apply_patch),
                icon = Icons.Rounded.AutoFixHigh,
                onClick = {
                    selectedGameState.value = null
                    onApplyPatch(selectedGame)
                },
            )
        } else {
            ContextActionEntry(
                modifier = Modifier.testTag("game_context_menu_export_patched_rom"),
                label = stringResource(id = R.string.game_context_menu_export_patched_rom),
                icon = Icons.Rounded.FileDownload,
                onClick = {
                    exportRomLauncher.launch(getSuggestedExportFileName(selectedGame))
                },
            )
        }

        if (selectedGame.isFavorite) {
            ContextActionEntry(
                label = stringResource(id = R.string.game_context_menu_remove_from_favorites),
                icon = Icons.Rounded.FavoriteBorder,
                onClick = {
                    onFavoriteToggle(selectedGame, false)
                    selectedGameState.value = null
                },
            )
        } else {
            ContextActionEntry(
                label = stringResource(id = R.string.game_context_menu_add_to_favorites),
                icon = Icons.Rounded.Favorite,
                onClick = {
                    onFavoriteToggle(selectedGame, true)
                    selectedGameState.value = null
                },
            )
        }

        if (shortcutSupported) {
            ContextActionEntry(
                label = stringResource(id = R.string.game_context_menu_create_shortcut),
                icon = Icons.Rounded.AppShortcut,
                onClick = {
                    onCreateShortcut(selectedGame)
                    selectedGameState.value = null
                },
            )
        }

        if (isPatchedGame) {
            ContextActionEntry(
                modifier = Modifier.testTag("game_context_menu_rename_patch"),
                label = stringResource(id = R.string.game_context_menu_rename_patch),
                icon = Icons.Rounded.Edit,
                onClick = {
                    showCustomNameDialog = true
                },
            )
        } else if (selectedGame.customName != null) {
            ContextActionEntry(
                label = stringResource(id = R.string.game_context_menu_remove_custom_name),
                icon = Icons.Rounded.Clear,
                onClick = {
                    onClearCustomName(selectedGame)
                    selectedGameState.value = null
                },
            )
        } else {
            ContextActionEntry(
                label = stringResource(id = R.string.game_context_menu_add_custom_name),
                icon = Icons.Rounded.Edit,
                onClick = {
                    showCustomNameDialog = true
                },
            )
        }

        if (selectedGame.customCoverUri != null) {
            ContextActionEntry(
                label = stringResource(id = R.string.game_context_menu_remove_custom_artwork),
                icon = Icons.Rounded.Clear,
                onClick = {
                    onClearCustomCoverUri(selectedGame)
                    selectedGameState.value = null
                },
            )
        } else {
            ContextActionEntry(
                label = stringResource(id = R.string.game_context_menu_add_custom_artwork),
                icon = Icons.Rounded.Image,
                onClick = {
                    imagePickerLauncher.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                        ),
                    )
                },
            )
        }

        if (isPatchedGame) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            ContextActionEntry(
                modifier = Modifier.testTag("game_context_menu_delete_patch"),
                label = stringResource(id = R.string.game_context_menu_delete_patch),
                icon = Icons.Rounded.DeleteOutline,
                isDestructive = true,
                onClick = {
                    showDeletePatchDialog = true
                },
            )
        }
    }

    if (showCustomNameDialog) {
        CustomNameDialog(
            initialName = if (isPatchedGame) selectedGame.displayName() else selectedGame.fileName,
            onDismiss = { showCustomNameDialog = false },
            onConfirm = { newName ->
                showCustomNameDialog = false
                if (isPatchedGame) {
                    onRenamePatchedProfile(selectedGame, newName)
                } else {
                    onSetCustomName(selectedGame, newName)
                }
                selectedGameState.value = null
            },
        )
    }

    if (showDeletePatchDialog) {
        AlertDialog(
            shape = MaterialTheme.shapes.large,
            onDismissRequest = { showDeletePatchDialog = false },
            title = { Text(text = stringResource(R.string.patch_delete_confirm_title)) },
            text = {
                Text(
                    text = stringResource(R.string.patch_delete_confirm_message, selectedGame.displayName()),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeletePatchDialog = false
                        onDeletePatchedProfile(selectedGame)
                        selectedGameState.value = null
                    },
                ) {
                    Text(
                        text = stringResource(R.string.patch_delete_confirm_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePatchDialog = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun ContextActionHeader(game: Game) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LemuroidSmallGameImage(
            modifier = Modifier.size(48.dp),
            game = game,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LemuroidGameTexts(
                game = game,
                compact = true,
            )
            SystemBadge(
                systemId = game.systemId,
                isPatched = PatchedRomContract.isPatchedGame(game),
            )
        }
    }
}

@Composable
private fun ContextActionEntry(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    val iconTint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val textColor = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
        )
    }
}
