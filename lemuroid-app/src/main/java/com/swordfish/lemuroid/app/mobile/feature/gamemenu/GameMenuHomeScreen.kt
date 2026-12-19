package com.swordfish.lemuroid.app.mobile.feature.gamemenu

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.alorma.compose.settings.storage.memory.rememberMemoryBooleanSettingState
import com.alorma.compose.settings.storage.memory.rememberMemoryIntSettingState
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.tilt.TiltConfigurationMenuEntry
import com.swordfish.lemuroid.app.mobile.feature.settings.skins.ControllerSkinPickerSheet
import com.swordfish.lemuroid.app.shared.GameMenuContract
import com.swordfish.lemuroid.app.shared.audio.UiSoundManager
import com.swordfish.lemuroid.app.shared.cheats.CheatRepository
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinManager
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsList
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsMenuLink
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsSwitch
import com.swordfish.lemuroid.lib.library.SystemID
import kotlin.math.roundToInt
import kotlin.reflect.KFunction1

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun GameMenuHomeScreen(
    navController: NavController,
    gameMenuRequest: GameMenuActivity.GameMenuRequest,
    gamepadSkinManager: GamepadSkinManager,
    uiSoundManager: UiSoundManager,
    onResult: KFunction1<Intent.() -> Unit, Unit>,
) {
    val context = LocalContext.current
    val cheatRepository = remember(context) { CheatRepository(context) }
    var activeCheatsCount by remember(gameMenuRequest.game.id) { mutableIntStateOf(0) }
    var showControllerSkinSheet by remember { mutableStateOf(false) }

    val skinLibraries by gamepadSkinManager.libraries.collectAsStateWithLifecycle()
    val uiExperiencePrefs by uiSoundManager.preferences.collectAsStateWithLifecycle()
    val systemId = gameMenuRequest.game.systemId
    val skinLibrary = remember(skinLibraries, systemId) { gamepadSkinManager.getLibrary(systemId) }
    val activeProfile = remember(skinLibrary) { skinLibrary.activeProfileOrNull() }
    val isCustomSkinActive = activeProfile != null

    LaunchedEffect(gameMenuRequest.game.id, gameMenuRequest.game.fileName) {
        activeCheatsCount = cheatRepository.loadCheats(gameMenuRequest.game).count { it.enabled }
    }

    val compactActionPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)

    Column(
        modifier =
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (gameMenuRequest.coreConfig.statesSupported) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { navController.navigateToRoute(GameMenuRoute.SAVE) },
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = compactActionPadding,
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("game_menu_save_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_menu_save),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(id = R.string.game_menu_save),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FilledTonalButton(
                    onClick = { navController.navigateToRoute(GameMenuRoute.LOAD) },
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = compactActionPadding,
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("game_menu_load_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_menu_load),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(id = R.string.game_menu_load),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }

        Box(
            modifier = Modifier.testTag("game_menu_cheats_button"),
        ) {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.game_menu_cheats)) },
                subtitle =
                    if (activeCheatsCount > 0) {
                        {
                            Text(
                                text = stringResource(id = R.string.game_menu_cheats_active_count, activeCheatsCount),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        null
                    },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = stringResource(id = R.string.game_menu_cheats),
                    )
                },
                onClick = {
                    onResult { putExtra(GameMenuContract.RESULT_OPEN_CHEATS, true) }
                },
            )
        }

        LemuroidSettingsSwitch(
            title = { Text(text = stringResource(id = R.string.game_menu_mute_audio)) },
            icon = {
                Icon(
                    painterResource(R.drawable.ic_menu_mute),
                    contentDescription = stringResource(id = R.string.game_menu_mute_audio),
                )
            },
            state = rememberMemoryBooleanSettingState(!gameMenuRequest.audioEnabled),
            onCheckedChange = {
                onResult { putExtra(GameMenuContract.RESULT_ENABLE_AUDIO, !it) }
            },
        )

        if (gameMenuRequest.fastForwardSupported) {
            LemuroidSettingsSwitch(
                title = { Text(text = stringResource(id = R.string.game_menu_fast_forward)) },
                icon = {
                    Icon(
                        painterResource(R.drawable.ic_menu_fast_forward),
                        contentDescription = stringResource(id = R.string.game_menu_fast_forward),
                    )
                },
                state = rememberMemoryBooleanSettingState(gameMenuRequest.fastForwardEnabled),
                onCheckedChange = {
                    onResult { putExtra(GameMenuContract.RESULT_ENABLE_FAST_FORWARD, it) }
                },
            )
        }

        if (gameMenuRequest.numDisks > 1) {
            LemuroidSettingsList(
                title = { Text(text = stringResource(id = R.string.game_menu_change_disk_button)) },
                items = (1..gameMenuRequest.numDisks).map { stringResource(R.string.game_menu_change_disk_disk, it) },
                useSelectedValueAsSubtitle = false,
                icon = {
                    Icon(
                        painterResource(R.drawable.ic_menu_disk),
                        contentDescription = stringResource(id = R.string.game_menu_change_disk_button),
                    )
                },
                state = rememberMemoryIntSettingState(gameMenuRequest.currentDisk),
                onItemSelected = { index, _ ->
                    onResult { putExtra(GameMenuContract.RESULT_CHANGE_DISK, index) }
                },
            )
        }

        // Multi-Slot Controller Skin selector row -> opens Material 3 Expressive ModalBottomSheet
        Box(modifier = Modifier.testTag("game_menu_select_controller_skin_button")) {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.skin_game_menu_picker_title)) },
                subtitle = {
                    Text(
                        text =
                            activeProfile?.name
                                ?: stringResource(id = R.string.skin_controller_default_name),
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = stringResource(id = R.string.skin_game_menu_picker_title),
                    )
                },
                onClick = {
                    uiSoundManager.playTick()
                    showControllerSkinSheet = true
                },
            )
        }

        if (isCustomSkinActive) {
            Box(modifier = Modifier.testTag("game_menu_calibrate_skin_button")) {
                LemuroidSettingsMenuLink(
                    title = { Text(text = stringResource(id = R.string.game_menu_calibrate_skin)) },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(id = R.string.game_menu_calibrate_skin),
                        )
                    },
                    onClick = {
                        onResult { putExtra(GameMenuContract.RESULT_OPEN_SKIN_CALIBRATION, true) }
                    },
                )
            }
        } else {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.game_menu_edit_touch_controls)) },
                icon = {
                    Icon(
                        painterResource(R.drawable.ic_menu_controls),
                        contentDescription = stringResource(id = R.string.game_menu_edit_touch_controls),
                    )
                },
                onClick = {
                    onResult { putExtra(GameMenuContract.RESULT_EDIT_TOUCH_CONTROLS, true) }
                },
            )
        }

        // Quick controller click SFX toggle + volume slider in-game
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.settings_title_mechanical_clicks),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = uiExperiencePrefs.mechanicalClicksEnabled,
                    onCheckedChange = { enabled ->
                        uiSoundManager.setMechanicalClicksEnabled(enabled)
                        if (enabled) {
                            uiSoundManager.playMechFaceDown()
                        }
                    },
                    modifier = Modifier.testTag("game_menu_mech_clicks_switch"),
                )
            }
            if (uiExperiencePrefs.mechanicalClicksEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_title_mechanical_clicks_volume),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${(uiExperiencePrefs.clampedMechanicalVolume * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = uiExperiencePrefs.clampedMechanicalVolume,
                    onValueChange = { uiSoundManager.setMechanicalClicksVolume(it) },
                    onValueChangeFinished = { uiSoundManager.playMechFaceDown() },
                    valueRange = 0f..1f,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .testTag("game_menu_mech_clicks_volume_slider"),
                )
            }
        }

        Box(
            modifier = Modifier.testTag("game_menu_screen_frame_button"),
        ) {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.game_menu_screen_frame)) },
                subtitle =
                    if (isCustomSkinActive) {
                        {
                            Text(
                                text = stringResource(id = R.string.settings_screen_frame_locked_by_skin),
                            )
                        }
                    } else {
                        null
                    },
                enabled = !isCustomSkinActive,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.AspectRatio,
                        contentDescription = stringResource(id = R.string.game_menu_screen_frame),
                    )
                },
                onClick = {
                    onResult { putExtra(GameMenuContract.RESULT_OPEN_SCREEN_FRAME, true) }
                },
            )
        }

        if (gameMenuRequest.game.systemId == SystemID.NDS.dbname) {
            Box(modifier = Modifier.testTag("game_menu_swap_nds_screens_button")) {
                LemuroidSettingsMenuLink(
                    title = { Text(text = stringResource(id = R.string.game_menu_swap_nds_screens)) },
                    subtitle = { Text(text = stringResource(id = R.string.game_menu_swap_nds_screens_desc)) },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = stringResource(id = R.string.game_menu_swap_nds_screens),
                        )
                    },
                    onClick = {
                        onResult { putExtra(GameMenuContract.RESULT_SWAP_NDS_SCREENS, true) }
                    },
                )
            }
        }

        if (gameMenuRequest.advancedCoreOptions.isNotEmpty() || gameMenuRequest.coreOptions.isNotEmpty()) {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.game_menu_settings)) },
                icon = {
                    Icon(
                        painterResource(R.drawable.ic_menu_settings),
                        contentDescription = stringResource(id = R.string.game_menu_settings),
                    )
                },
                onClick = { navController.navigateToRoute(GameMenuRoute.OPTIONS) },
            )
        }

        if (gameMenuRequest.allTiltConfigurations.isNotEmpty()) {
            val tiltConfigurationEntries =
                gameMenuRequest.allTiltConfigurations
                    .map { TiltConfigurationMenuEntry.fromTiltConfiguration(it) }

            val selectedIndex =
                gameMenuRequest.allTiltConfigurations
                    .indexOf(gameMenuRequest.currentTiltConfiguration)

            LemuroidSettingsList(
                title = { Text(text = stringResource(id = R.string.game_menu_tilt_sensor)) },
                items = tiltConfigurationEntries.map { stringResource(it.descriptionId) },
                useSelectedValueAsSubtitle = false,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Sensors,
                        contentDescription = stringResource(id = R.string.game_menu_tilt_sensor),
                    )
                },
                state = rememberMemoryIntSettingState(selectedIndex),
                onItemSelected = { index, _ ->
                    onResult {
                        putExtra(
                            GameMenuContract.RESULT_CHANGE_TILT_CONFIG,
                            tiltConfigurationEntries[index].configuration,
                        )
                    }
                },
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledTonalButton(
                onClick = { onResult { putExtra(GameMenuContract.RESULT_RESET, true) } },
                shape = MaterialTheme.shapes.medium,
                contentPadding = compactActionPadding,
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("game_menu_restart_button"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_menu_restart),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.game_menu_restart),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                onClick = { onResult { putExtra(GameMenuContract.RESULT_QUIT, true) } },
                shape = MaterialTheme.shapes.medium,
                contentPadding = compactActionPadding,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("game_menu_quit_button"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_menu_quit),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.game_menu_quit),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    if (showControllerSkinSheet) {
        ControllerSkinPickerSheet(
            systemId = systemId,
            skinLibrary = skinLibrary,
            onSelectDefault = {
                uiSoundManager.playTick()
                showControllerSkinSheet = false
                onResult {
                    putExtra(
                        GameMenuContract.RESULT_SELECT_CONTROLLER_SKIN_ID,
                        GameMenuContract.SKIN_ID_DEFAULT,
                    )
                }
            },
            onSelectProfile = { profile ->
                uiSoundManager.playTick()
                showControllerSkinSheet = false
                onResult {
                    putExtra(GameMenuContract.RESULT_SELECT_CONTROLLER_SKIN_ID, profile.id)
                }
            },
            onCalibrateProfile = { profile ->
                uiSoundManager.playTick()
                showControllerSkinSheet = false
                onResult {
                    putExtra(GameMenuContract.RESULT_SELECT_CONTROLLER_SKIN_ID, profile.id)
                    putExtra(GameMenuContract.RESULT_OPEN_SKIN_CALIBRATION, true)
                }
            },
            onDismiss = { showControllerSkinSheet = false },
        )
    }
}
