package com.swordfish.lemuroid.app.mobile.feature.settings.general

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.feature.main.MainRoute
import com.swordfish.lemuroid.app.mobile.feature.main.navigateToRoute
import com.swordfish.lemuroid.app.mobile.feature.settings.skins.GamepadSkinStudioSection
import com.swordfish.lemuroid.app.mobile.feature.settings.skins.SkinCalibrationOverlay
import com.swordfish.lemuroid.app.shared.audio.UiExperiencePreferences
import com.swordfish.lemuroid.app.shared.library.LibraryIndexScheduler
import com.swordfish.lemuroid.app.shared.skins.ControllerSkinProfile
import com.swordfish.lemuroid.app.shared.skins.SystemSkinLibrary
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidCardSettingsGroup
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsList
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsMenuLink
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsPage
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsSlider
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsSwitch
import com.swordfish.lemuroid.app.utils.android.settings.booleanPreferenceState
import com.swordfish.lemuroid.app.utils.android.settings.indexPreferenceState
import com.swordfish.lemuroid.app.utils.android.settings.intPreferenceState
import com.swordfish.lemuroid.app.utils.android.stringListResource
import timber.log.Timber

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel,
    navController: NavController,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle(SettingsViewModel.State())
    val scanInProgress by viewModel.directoryScanInProgress.collectAsStateWithLifecycle(false)
    val indexingInProgress by viewModel.indexingInProgress.collectAsStateWithLifecycle(false)
    val isRefreshingCovers by viewModel.isRefreshingCovers.collectAsStateWithLifecycle()
    val themeSettings by viewModel.themeSettings.collectAsStateWithLifecycle()
    val uiExperiencePrefs by viewModel.uiExperiencePreferences.collectAsStateWithLifecycle()
    val shaderUiState by viewModel.shaderUiState.collectAsStateWithLifecycle()
    val skinLibraries by viewModel.skinLibraries.collectAsStateWithLifecycle()
    val isAnyCustomSkinActive by viewModel.isAnyCustomSkinActive.collectAsStateWithLifecycle()
    val selectedSkinSystemId by viewModel.selectedSkinSystemId.collectAsStateWithLifecycle()
    val isImportingSkin by viewModel.isImportingSkin.collectAsStateWithLifecycle()
    val currentSkinLibrary =
        remember(skinLibraries, selectedSkinSystemId) {
            viewModel.getSkinLibrary(selectedSkinSystemId)
        }
    var calibratingProfileId by remember { mutableStateOf<String?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.refreshSettingsState()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val shaderFolderLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree(),
        ) { treeUri: Uri? ->
            if (treeUri != null) {
                runCatching {
                    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    context.contentResolver.takePersistableUriPermission(treeUri, flags)
                }.onFailure { error ->
                    Timber.w(error, "Unable to persist shader folder URI permission")
                }
                viewModel.onShaderFolderSelected(treeUri)
            }
        }

    val importGlslLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { documentUri: Uri? ->
            if (documentUri != null) {
                viewModel.onImportGlslFile(documentUri)
            }
        }

    val importSkinImageLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { imageUri: Uri? ->
            if (imageUri != null) {
                viewModel.onImportSkinImage(imageUri)
            }
        }

    LemuroidSettingsPage(modifier = modifier) {
        RomsSettings(
            state = state,
            onChangeFolder = { viewModel.changeLocalStorageFolder() },
            onRefreshCovers = { viewModel.refreshCovers() },
            indexingInProgress = indexingInProgress,
            scanInProgress = scanInProgress,
            isRefreshingCovers = isRefreshingCovers,
        )
        AppearanceSettingsSection(
            themeSettings = themeSettings,
            uiExperiencePreferences = uiExperiencePrefs,
            onSelectThemeMode = viewModel::setThemeMode,
            onToggleDynamicColor = viewModel::setDynamicColor,
            onSelectFloatingBarSkin = viewModel::setFloatingBarSkin,
            onToggleCartridgeAnimation = viewModel::setCartridgeAnimationEnabled,
            onToggleUiSounds = viewModel::setUiSoundsEnabled,
            onUiSoundsVolumeChanged = viewModel::setUiSoundsVolume,
        )
        GeneralSettings(
            shaderUiState = shaderUiState,
            customShaderDisplayName = viewModel::resolveCustomShaderLabel,
            isScreenFrameLocked = isAnyCustomSkinActive,
            onSelectShaderFilter = viewModel::selectShaderFilter,
            onPickShaderFolder = { shaderFolderLauncher.launch(null) },
            onImportGlslFile = { importGlslLauncher.launch(arrayOf("*/*")) },
            onResetShaderFolder = viewModel::resetShaderFolderToDefault,
            onRefreshShaders = viewModel::refreshShaders,
            onOpenScreenFrameEditor = { navController.navigateToRoute(MainRoute.SETTINGS_SCREEN_FRAME) },
        )
        InputSettings(
            navController = navController,
            uiExperiencePreferences = uiExperiencePrefs,
            selectedSkinSystemId = selectedSkinSystemId,
            skinLibrary = currentSkinLibrary,
            isImportingSkin = isImportingSkin,
            onToggleMechanicalClicks = viewModel::setMechanicalClicksEnabled,
            onMechanicalClicksVolumeChanged = viewModel::setMechanicalClicksVolume,
            onMechanicalClicksVolumeFinished = viewModel::playMechClickPreview,
            onSelectSkinSystem = viewModel::selectSkinSystem,
            onSelectSkinProfile = viewModel::selectControllerSkinProfile,
            onImportSkinClick = {
                importSkinImageLauncher.launch(arrayOf("image/*"))
            },
            onOpenCalibrationForProfile = { profileId -> calibratingProfileId = profileId },
            onDeleteSkinProfile = viewModel::deleteSkinProfile,
            onToggleSkinGlow = viewModel::setSkinTouchGlow,
            onSkinHighlightOpacityChanged = viewModel::setSkinHighlightOpacity,
        )
        MiscSettings(
            indexingInProgress = indexingInProgress,
            isSaveSyncSupported = state.isSaveSyncSupported,
            navController = navController,
        )
    }

    calibratingProfileId?.let { targetProfileId ->
        val calibrationConfig =
            remember(skinLibraries, selectedSkinSystemId, targetProfileId) {
                viewModel.getSkinConfigForProfile(selectedSkinSystemId, targetProfileId)
            }
        Dialog(
            onDismissRequest = { calibratingProfileId = null },
            properties =
                DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                ),
        ) {
            SkinCalibrationOverlay(
                skinConfig = calibrationConfig,
                onSave = { screenBox, buttons, scaleMode ->
                    viewModel.saveSkinCalibration(targetProfileId, screenBox, buttons, scaleMode)
                    calibratingProfileId = null
                },
                onDismiss = { calibratingProfileId = null },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun MiscSettings(
    indexingInProgress: Boolean,
    isSaveSyncSupported: Boolean,
    navController: NavController,
) {
    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_misc)) },
    ) {
        if (isSaveSyncSupported) {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_title_save_sync)) },
                subtitle = {
                    Text(text = stringResource(id = R.string.settings_description_save_sync))
                },
                onClick = { navController.navigateToRoute(MainRoute.SETTINGS_SAVE_SYNC) },
            )
        }
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_open_cores_selection)) },
            subtitle = {
                Text(text = stringResource(id = R.string.settings_description_open_cores_selection))
            },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_CORES_SELECTION) },
        )
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_display_bios_info)) },
            subtitle = {
                Text(text = stringResource(id = R.string.settings_description_display_bios_info))
            },
            enabled = !indexingInProgress,
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_BIOS) },
        )
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_advanced_settings)) },
            subtitle = {
                Text(text = stringResource(id = R.string.settings_description_advanced_settings))
            },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_ADVANCED) },
        )
    }
}

@Composable
private fun InputSettings(
    navController: NavController,
    uiExperiencePreferences: UiExperiencePreferences,
    selectedSkinSystemId: String,
    skinLibrary: SystemSkinLibrary,
    isImportingSkin: Boolean,
    onToggleMechanicalClicks: (Boolean) -> Unit,
    onMechanicalClicksVolumeChanged: (Float) -> Unit,
    onMechanicalClicksVolumeFinished: () -> Unit,
    onSelectSkinSystem: (String) -> Unit,
    onSelectSkinProfile: (String?) -> Unit,
    onImportSkinClick: () -> Unit,
    onOpenCalibrationForProfile: (String) -> Unit,
    onDeleteSkinProfile: (ControllerSkinProfile) -> Unit,
    onToggleSkinGlow: (Boolean) -> Unit,
    onSkinHighlightOpacityChanged: (Float) -> Unit,
) {
    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_input)) },
    ) {
        GamepadSkinStudioSection(
            selectedSystemId = selectedSkinSystemId,
            skinLibrary = skinLibrary,
            isImporting = isImportingSkin,
            onSelectSystem = onSelectSkinSystem,
            onSelectSkinProfile = onSelectSkinProfile,
            onImportSkinClick = onImportSkinClick,
            onOpenCalibrationForProfile = onOpenCalibrationForProfile,
            onDeleteSkinProfile = onDeleteSkinProfile,
            onToggleTouchGlow = onToggleSkinGlow,
            onHighlightOpacityChanged = onSkinHighlightOpacityChanged,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        MechanicalClicksSettingsSection(
            uiExperiencePreferences = uiExperiencePreferences,
            onToggleMechanicalClicks = onToggleMechanicalClicks,
            onMechanicalClicksVolumeChanged = onMechanicalClicksVolumeChanged,
            onMechanicalClicksVolumeFinished = onMechanicalClicksVolumeFinished,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        LemuroidSettingsList(
            state =
                indexPreferenceState(
                    R.string.pref_key_haptic_feedback_mode,
                    "none",
                    stringListResource(R.array.pref_key_haptic_feedback_mode_values),
                ),
            title = {
                Text(text = stringResource(id = R.string.settings_title_enable_touch_feedback))
            },
            items = stringListResource(R.array.pref_key_haptic_feedback_mode_display_names),
        )
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_gamepad_settings)) },
            subtitle = {
                Text(text = stringResource(id = R.string.settings_description_gamepad_settings))
            },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_INPUT_DEVICES) },
        )
    }
}

@Composable
private fun GeneralSettings(
    shaderUiState: SettingsViewModel.ShaderUiState,
    customShaderDisplayName: (String) -> String,
    isScreenFrameLocked: Boolean,
    onSelectShaderFilter: (String) -> Unit,
    onPickShaderFolder: () -> Unit,
    onImportGlslFile: () -> Unit,
    onResetShaderFolder: () -> Unit,
    onRefreshShaders: () -> Unit,
    onOpenScreenFrameEditor: () -> Unit,
) {
    val hdMode = booleanPreferenceState(R.string.pref_key_hd_mode, false)
    val immersiveMode = booleanPreferenceState(R.string.pref_key_enable_immersive_mode, false)

    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_general)) },
    ) {
        LemuroidSettingsSwitch(
            state = booleanPreferenceState(R.string.pref_key_autosave, true),
            title = { Text(text = stringResource(id = R.string.settings_title_enable_autosave)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_enable_autosave)) },
        )
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_screen_frame)) },
            subtitle = {
                Text(
                    text =
                        stringResource(
                            id =
                                if (isScreenFrameLocked) {
                                    R.string.settings_screen_frame_locked_by_skin
                                } else {
                                    R.string.settings_description_screen_frame
                                },
                        ),
                )
            },
            enabled = !isScreenFrameLocked,
            onClick = onOpenScreenFrameEditor,
        )
        LemuroidSettingsSwitch(
            state = immersiveMode,
            title = { Text(text = stringResource(id = R.string.settings_title_immersive_mode)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_immersive_mode)) },
        )
        LemuroidSettingsSwitch(
            state = hdMode,
            title = { Text(text = stringResource(id = R.string.settings_title_hd_mode)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_hd_mode)) },
        )
        LemuroidSettingsSlider(
            enabled = hdMode.value,
            state =
                intPreferenceState(
                    key = stringResource(id = R.string.pref_key_hd_mode_quality),
                    default = 2,
                ),
            steps = 1,
            valueRange = 0f..2f,
            title = { Text(text = stringResource(R.string.settings_title_hd_quality)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_hd_quality)) },
        )
        ShaderFilterSettingsSection(
            enabled = !hdMode.value,
            shaderUiState = shaderUiState,
            customShaderDisplayName = customShaderDisplayName,
            onSelectFilter = onSelectShaderFilter,
            onPickShaderFolder = onPickShaderFolder,
            onImportGlslFile = onImportGlslFile,
            onResetShaderFolder = onResetShaderFolder,
            onRefreshShaders = onRefreshShaders,
        )
        LemuroidSettingsList(
            state =
                indexPreferenceState(
                    R.string.pref_key_viewport_alignment,
                    "center",
                    stringListResource(R.array.pref_key_viewport_alignment_values).toList(),
                ),
            title = { Text(text = stringResource(id = R.string.settings_title_viewport_alignment)) },
            items = stringListResource(R.array.pref_key_viewport_alignment_display_names),
        )
    }
}

@Composable
private fun RomsSettings(
    state: SettingsViewModel.State,
    onChangeFolder: () -> Unit,
    onRefreshCovers: () -> Unit,
    indexingInProgress: Boolean,
    scanInProgress: Boolean,
    isRefreshingCovers: Boolean,
) {
    val context = LocalContext.current

    val currentDirectory = state.currentDirectory
    val emptyDirectory = stringResource(R.string.none)

    val currentDirectoryName =
        remember(state.currentDirectory) {
            runCatching {
                DocumentFile.fromTreeUri(context, Uri.parse(currentDirectory))?.name
            }.getOrNull() ?: emptyDirectory
        }

    LemuroidCardSettingsGroup(title = { Text(text = stringResource(id = R.string.roms)) }) {
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.directory)) },
            subtitle = { Text(text = currentDirectoryName) },
            onClick = { onChangeFolder() },
            enabled = !indexingInProgress,
        )
        if (scanInProgress) {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.stop)) },
                onClick = { LibraryIndexScheduler.cancelLibrarySync(context) },
            )
        } else {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.rescan)) },
                onClick = { LibraryIndexScheduler.scheduleLibrarySync(context) },
                enabled = !indexingInProgress,
            )
        }
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_download_covers)) },
            subtitle = {
                Text(
                    text =
                        stringResource(
                            id =
                                if (isRefreshingCovers) {
                                    R.string.settings_description_downloading_covers
                                } else {
                                    R.string.settings_description_download_covers
                                },
                        ),
                )
            },
            onClick = onRefreshCovers,
            enabled = !indexingInProgress && !isRefreshingCovers,
        )
    }
}
