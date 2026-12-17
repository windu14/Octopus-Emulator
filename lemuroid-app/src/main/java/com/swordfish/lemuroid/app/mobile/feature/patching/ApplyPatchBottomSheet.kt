package com.swordfish.lemuroid.app.mobile.feature.patching

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.SystemBadge
import com.swordfish.lemuroid.app.shared.status.PatchExecutionState
import com.swordfish.lemuroid.app.shared.status.RuntimeStatusTracker
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.patching.PatchException
import com.swordfish.lemuroid.lib.patching.PatchedRomManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ApplyPatchBottomSheet(
    initialBaseGame: Game?,
    patchedRomManager: PatchedRomManager,
    runtimeStatusTracker: RuntimeStatusTracker,
    onDismiss: () -> Unit,
    onPatchSuccess: (Game, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var baseGames by remember { mutableStateOf<List<Game>>(emptyList()) }
    var selectedBaseGame by remember(initialBaseGame) { mutableStateOf(initialBaseGame) }
    var selectedPatchUri by remember { mutableStateOf<Uri?>(null) }
    var selectedPatchFileName by remember { mutableStateOf("") }
    var customDisplayName by remember { mutableStateOf("") }
    var ignoreCrcMismatch by remember { mutableStateOf(false) }
    var isPatching by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialBaseGame) {
        val loaded = patchedRomManager.getBaseGames()
        baseGames = loaded
        if (selectedBaseGame == null && loaded.isNotEmpty()) {
            selectedBaseGame = loaded.first()
        }
    }

    val patchPickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                selectedPatchUri = uri
                val name = patchedRomManager.queryFileName(uri) ?: "patch"
                selectedPatchFileName = name
                if (customDisplayName.isBlank()) {
                    customDisplayName = name.substringBeforeLast('.').ifBlank { name }
                }
                errorMessage = null
            }
        }

    ModalBottomSheet(
        onDismissRequest = { if (!isPatching) onDismiss() },
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("apply_patch_bottom_sheet"),
    ) {
        ApplyPatchSheetContent(
            baseGames = baseGames,
            selectedBaseGame = selectedBaseGame,
            isBaseGameLocked = initialBaseGame != null,
            selectedPatchFileName = selectedPatchFileName,
            customDisplayName = customDisplayName,
            ignoreCrcMismatch = ignoreCrcMismatch,
            isPatching = isPatching,
            errorMessage = errorMessage,
            onSelectBaseGame = {
                selectedBaseGame = it
                errorMessage = null
            },
            onPickPatchFile = {
                patchPickerLauncher.launch(arrayOf("*/*"))
            },
            onDisplayNameChanged = {
                customDisplayName = it
                errorMessage = null
            },
            onToggleIgnoreCrc = { ignoreCrcMismatch = it },
            onDismiss = { if (!isPatching) onDismiss() },
            onApplyPatch = {
                val base = selectedBaseGame ?: return@ApplyPatchSheetContent
                val patchUri = selectedPatchUri ?: return@ApplyPatchSheetContent
                scope.launch {
                    isPatching = true
                    errorMessage = null
                    runCatching {
                        patchedRomManager.createPatchedGame(
                            baseGame = base,
                            patchUri = patchUri,
                            customDisplayName = customDisplayName,
                            ignoreCrcMismatch = ignoreCrcMismatch,
                        )
                    }.onSuccess { result ->
                        runtimeStatusTracker.recordPatchStatus(
                            gameName = result.game.displayName(),
                            patchName = result.profile.patchFileName,
                            format = result.profile.format.displayName,
                            crcStatus = result.profile.crcStatus.label,
                            state = PatchExecutionState.ACTIVE,
                            message =
                                "Profil patch ${result.profile.format.displayName} siap " +
                                    "(${result.profile.crcStatus.label}).",
                        )
                        isPatching = false
                        onPatchSuccess(
                            result.game,
                            "Patch ${result.profile.format.displayName} berhasil dibuat: ${result.game.displayName()}",
                        )
                    }.onFailure { error ->
                        val msg =
                            when (error) {
                                is PatchException -> error.message ?: "Gagal menerapkan patch."
                                else -> error.message ?: "Gagal menerapkan patch ROM."
                            }
                        runtimeStatusTracker.recordPatchStatus(
                            gameName = base.displayName(),
                            patchName = selectedPatchFileName,
                            format = "-",
                            crcStatus = "Gagal",
                            state = PatchExecutionState.FAILED,
                            message = msg,
                        )
                        isPatching = false
                        errorMessage = msg
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ApplyPatchSheetContent(
    baseGames: List<Game>,
    selectedBaseGame: Game?,
    isBaseGameLocked: Boolean,
    selectedPatchFileName: String,
    customDisplayName: String,
    ignoreCrcMismatch: Boolean,
    isPatching: Boolean,
    errorMessage: String?,
    onSelectBaseGame: (Game) -> Unit,
    onPickPatchFile: () -> Unit,
    onDisplayNameChanged: (String) -> Unit,
    onToggleIgnoreCrc: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onApplyPatch: () -> Unit,
) {
    var baseDropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Compact header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.patch_sheet_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.patch_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                enabled = !isPatching,
                modifier = Modifier.testTag("apply_patch_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close),
                )
            }
        }

        // Step 1: Base ROM Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.patch_base_rom_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable(
                                enabled = !isBaseGameLocked && !isPatching && baseGames.isNotEmpty(),
                                role = Role.DropdownList,
                                onClick = { baseDropdownExpanded = true },
                            )
                            .testTag("patch_base_rom_selector"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text =
                                    selectedBaseGame?.displayName()
                                        ?: stringResource(R.string.patch_no_base_rom),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            selectedBaseGame?.let { game ->
                                Text(
                                    text = game.fileName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        selectedBaseGame?.let { game ->
                            SystemBadge(systemId = game.systemId)
                        }
                        if (!isBaseGameLocked && baseGames.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = baseDropdownExpanded,
                    onDismissRequest = { baseDropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.85f),
                ) {
                    baseGames.forEach { candidate ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = candidate.displayName(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            trailingIcon = { SystemBadge(systemId = candidate.systemId) },
                            onClick = {
                                onSelectBaseGame(candidate)
                                baseDropdownExpanded = false
                            },
                        )
                    }
                }
            }
        }

        // Step 2: Patch file SAF picker
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.patch_file_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(
                onClick = onPickPatchFile,
                enabled = !isPatching,
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("patch_pick_file_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text =
                        selectedPatchFileName.ifBlank {
                            stringResource(R.string.patch_pick_file_action)
                        },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(R.string.patch_supported_formats_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Step 3: Display name
        OutlinedTextField(
            value = customDisplayName,
            onValueChange = onDisplayNameChanged,
            enabled = !isPatching,
            label = { Text(stringResource(R.string.patch_custom_name_label)) },
            placeholder = { Text(stringResource(R.string.patch_custom_name_placeholder)) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("patch_custom_name_input"),
        )

        // Step 4: Ignore CRC32 mismatch toggle (default off)
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        enabled = !isPatching,
                        role = Role.Switch,
                        onClick = { onToggleIgnoreCrc(!ignoreCrcMismatch) },
                    )
                    .testTag("patch_ignore_crc_row"),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.patch_ignore_crc_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.patch_ignore_crc_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = ignoreCrcMismatch,
                    onCheckedChange = onToggleIgnoreCrc,
                    enabled = !isPatching,
                )
            }
        }

        // Error card
        AnimatedVisibility(
            visible = !errorMessage.isNullOrBlank(),
            enter =
                fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit =
                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("patch_error_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        // Loading indicator / Apply action
        if (isPatching) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ContainedLoadingIndicator(modifier = Modifier.size(36.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.patch_applying_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.patch_applying_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        } else {
            val canSubmit = selectedBaseGame != null && selectedPatchFileName.isNotBlank()
            Button(
                onClick = onApplyPatch,
                enabled = canSubmit,
                shape = MaterialTheme.shapes.large,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("patch_apply_submit_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.patch_apply_action),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Preview(name = "Apply Patch Sheet - Dark", widthDp = 360, showBackground = true)
@Composable
private fun ApplyPatchSheetDarkPreview() {
    val sampleGame =
        Game(
            id = 1,
            fileName = "Pokemon FireRed (USA).gba",
            fileUri = "content://roms/firered.gba",
            title = "Pokemon FireRed",
            systemId = SystemID.GBA.dbname,
            developer = "Game Freak",
            coverFrontUrl = null,
            lastIndexedAt = 0L,
        )
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ApplyPatchSheetContent(
                baseGames = listOf(sampleGame),
                selectedBaseGame = sampleGame,
                isBaseGameLocked = false,
                selectedPatchFileName = "Pokemon_Unbound_v2.1.1.ups",
                customDisplayName = "Pokemon Unbound",
                ignoreCrcMismatch = false,
                isPatching = false,
                errorMessage = null,
                onSelectBaseGame = {},
                onPickPatchFile = {},
                onDisplayNameChanged = {},
                onToggleIgnoreCrc = {},
                onDismiss = {},
                onApplyPatch = {},
            )
        }
    }
}

@Preview(name = "Apply Patch Sheet - Light", widthDp = 360, showBackground = true)
@Composable
private fun ApplyPatchSheetLightPreview() {
    val sampleGame =
        Game(
            id = 2,
            fileName = "Pokemon Platinum (USA).nds",
            fileUri = "content://roms/platinum.nds",
            title = "Pokemon Platinum",
            systemId = SystemID.NDS.dbname,
            developer = "Game Freak",
            coverFrontUrl = null,
            lastIndexedAt = 0L,
        )
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ApplyPatchSheetContent(
                baseGames = listOf(sampleGame),
                selectedBaseGame = sampleGame,
                isBaseGameLocked = true,
                selectedPatchFileName = "RenegadePlatinum.xdelta",
                customDisplayName = "Renegade Platinum",
                ignoreCrcMismatch = false,
                isPatching = false,
                errorMessage = "CRC32 ROM tidak cocok. Aktifkan opsi abaikan CRC32 jika yakin.",
                onSelectBaseGame = {},
                onPickPatchFile = {},
                onDisplayNameChanged = {},
                onToggleIgnoreCrc = {},
                onDismiss = {},
                onApplyPatch = {},
            )
        }
    }
}
