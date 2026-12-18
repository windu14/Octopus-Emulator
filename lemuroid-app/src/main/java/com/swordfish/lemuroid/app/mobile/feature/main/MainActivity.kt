package com.swordfish.lemuroid.app.mobile.feature.main

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fredporciuncula.flow.preferences.FlowSharedPreferences
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.feature.cheats.CheatManagerBottomSheet
import com.swordfish.lemuroid.app.mobile.feature.collection.CollectionScreen
import com.swordfish.lemuroid.app.mobile.feature.collection.CollectionViewModel
import com.swordfish.lemuroid.app.mobile.feature.favorites.FavoritesScreen
import com.swordfish.lemuroid.app.mobile.feature.favorites.FavoritesViewModel
import com.swordfish.lemuroid.app.mobile.feature.games.GamesScreen
import com.swordfish.lemuroid.app.mobile.feature.games.GamesViewModel
import com.swordfish.lemuroid.app.mobile.feature.home.HomeScreen
import com.swordfish.lemuroid.app.mobile.feature.home.HomeViewModel
import com.swordfish.lemuroid.app.mobile.feature.patching.ApplyPatchBottomSheet
import com.swordfish.lemuroid.app.mobile.feature.search.SearchScreen
import com.swordfish.lemuroid.app.mobile.feature.search.SearchViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.advanced.AdvancedSettingsScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.advanced.AdvancedSettingsViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.bios.BiosScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.bios.BiosSettingsViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.coreselection.CoresSelectionScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.coreselection.CoresSelectionViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.display.ScreenFrameEditorScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.general.SettingsScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.general.SettingsViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.inputdevices.InputDevicesSettingsScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.inputdevices.InputDevicesSettingsViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.savesync.SaveSyncSettingsScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.savesync.SaveSyncSettingsViewModel
import com.swordfish.lemuroid.app.mobile.feature.shortcuts.ShortcutsGenerator
import com.swordfish.lemuroid.app.mobile.feature.systems.MetaSystemsScreen
import com.swordfish.lemuroid.app.mobile.feature.systems.MetaSystemsViewModel
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.shared.GameInteractor
import com.swordfish.lemuroid.app.shared.audio.UiSoundManager
import com.swordfish.lemuroid.app.shared.game.BaseGameActivity
import com.swordfish.lemuroid.app.shared.game.GameLauncher
import com.swordfish.lemuroid.app.shared.input.InputDeviceManager
import com.swordfish.lemuroid.app.shared.library.LibraryIndexScheduler
import com.swordfish.lemuroid.app.shared.main.BusyActivity
import com.swordfish.lemuroid.app.shared.main.GameLaunchTaskHandler
import com.swordfish.lemuroid.app.shared.settings.FloatingBarSkin
import com.swordfish.lemuroid.app.shared.settings.ScreenDisplayPreferencesManager
import com.swordfish.lemuroid.app.shared.settings.SettingsInteractor
import com.swordfish.lemuroid.app.shared.settings.ThemePreferencesManager
import com.swordfish.lemuroid.app.shared.shaders.CustomShaderManager
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinManager
import com.swordfish.lemuroid.app.shared.status.RuntimeStatusTracker
import com.swordfish.lemuroid.common.coroutines.safeLaunch
import com.swordfish.lemuroid.common.displayToast
import com.swordfish.lemuroid.ext.feature.review.ReviewManager
import com.swordfish.lemuroid.lib.android.RetrogradeComponentActivity
import com.swordfish.lemuroid.lib.bios.BiosManager
import com.swordfish.lemuroid.lib.core.CoresSelection
import com.swordfish.lemuroid.lib.injection.PerActivity
import com.swordfish.lemuroid.lib.library.LemuroidLibrary
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.covers.CustomCoverManager
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.patching.PatchedRomManager
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import com.swordfish.lemuroid.lib.savesync.SaveSyncManager
import com.swordfish.lemuroid.lib.storage.DirectoriesManager
import dagger.Provides
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(DelicateCoroutinesApi::class)
class MainActivity : RetrogradeComponentActivity(), BusyActivity {
    @Inject
    lateinit var gameLaunchTaskHandler: GameLaunchTaskHandler

    @Inject
    lateinit var saveSyncManager: SaveSyncManager

    @Inject
    lateinit var retrogradeDb: RetrogradeDatabase

    @Inject
    lateinit var gameInteractor: GameInteractor

    @Inject
    lateinit var biosManager: BiosManager

    @Inject
    lateinit var coresSelection: CoresSelection

    @Inject
    lateinit var settingsInteractor: SettingsInteractor

    @Inject
    lateinit var inputDeviceManager: InputDeviceManager

    @Inject
    lateinit var lemuroidLibrary: LemuroidLibrary

    @Inject
    lateinit var themePreferencesManager: ThemePreferencesManager

    @Inject
    lateinit var customShaderManager: CustomShaderManager

    @Inject
    lateinit var runtimeStatusTracker: RuntimeStatusTracker

    @Inject
    lateinit var screenDisplayPreferencesManager: ScreenDisplayPreferencesManager

    @Inject
    lateinit var patchedRomManager: PatchedRomManager

    @Inject
    lateinit var gamepadSkinManager: GamepadSkinManager

    @Inject
    lateinit var uiSoundManager: UiSoundManager

    private val reviewManager = ReviewManager()
    private val pendingCartridgeLaunchState = mutableStateOf<Game?>(null)

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModel.Factory(applicationContext, saveSyncManager)
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        GlobalScope.safeLaunch {
            reviewManager.initialize(applicationContext)
        }

        LibraryIndexScheduler.scheduleCoverDownload(applicationContext)

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val navController = rememberNavController()
            MainScreen(
                navController = navController,
                widthSizeClass = windowSizeClass.widthSizeClass,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        uiSoundManager.setGameplayFocusActive(false)
        uiSoundManager.reloadPreferences()
        gamepadSkinManager.reload()
        pendingCartridgeLaunchState.value = null
    }

    override fun onStop() {
        pendingCartridgeLaunchState.value = null
        super.onStop()
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun MainScreen(
        navController: NavHostController,
        widthSizeClass: WindowWidthSizeClass,
    ) {
        val themeSettings by themePreferencesManager.settings.collectAsStateWithLifecycle()
        val isDarkTheme = themeSettings.resolveDarkTheme(isSystemInDarkTheme())

        LaunchedEffect(isDarkTheme) {
            val barStyle =
                if (isDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
            enableEdgeToEdge(
                statusBarStyle = barStyle,
                navigationBarStyle = barStyle,
            )
        }

        OctopusTheme(
            darkTheme = isDarkTheme,
            dynamicColor = themeSettings.dynamicColor,
        ) {
            val useNavigationRail = widthSizeClass != WindowWidthSizeClass.Compact
            val navBackStackEntry = navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry.value?.destination
            val currentRoute =
                currentDestination?.route
                    ?.let { MainRoute.findByRoute(it) }
                    ?: MainRoute.HOME

            val infoDialogDisplayed = remember { mutableStateOf(false) }

            LaunchedEffect(currentRoute) {
                mainViewModel.changeRoute(currentRoute)
            }

            val uiExperiencePrefs by uiSoundManager.preferences.collectAsStateWithLifecycle()
            val selectedGameState = remember { mutableStateOf<Game?>(null) }
            val cheatManagerGameState = remember { mutableStateOf<Game?>(null) }
            val applyPatchSheetVisible = remember { mutableStateOf(false) }
            val applyPatchBaseGameState = remember { mutableStateOf<Game?>(null) }

            val onGameLongClick = { game: Game ->
                selectedGameState.value = game
            }

            val onGameClick = { game: Game ->
                if (uiExperiencePrefs.cartridgeAnimationEnabled) {
                    if (pendingCartridgeLaunchState.value == null) {
                        pendingCartridgeLaunchState.value = game
                    }
                } else {
                    gameInteractor.onGamePlay(game)
                }
            }

            val onGameFavoriteToggle = { game: Game, isFavorite: Boolean ->
                uiSoundManager.playTick()
                gameInteractor.onFavoriteToggle(game, isFavorite)
            }

            val onHelpPressed = {
                uiSoundManager.playTick()
                infoDialogDisplayed.value = true
            }

            val mainUIState by mainViewModel.state.collectAsStateWithLifecycle()
            val bottomBarScrollBehavior =
                FloatingToolbarDefaults.exitAlwaysScrollBehavior(
                    exitDirection = FloatingToolbarExitDirection.Bottom,
                )

            val extraBottomNavPadding =
                if (!useNavigationRail && themeSettings.floatingBarSkin == FloatingBarSkin.CAT) {
                    28.dp
                } else {
                    0.dp
                }
            val useDefaultScrollBehavior =
                !useNavigationRail && themeSettings.floatingBarSkin == FloatingBarSkin.DEFAULT

            CompositionLocalProvider(LocalFloatingBarExtraBottomPadding provides extraBottomNavPadding) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavigationRail) {
                        OctopusNavigationRail(
                            currentRoute = currentRoute,
                            navController = navController,
                            onNavigateSound = uiSoundManager::playTick,
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        Scaffold(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (useDefaultScrollBehavior) {
                                            Modifier.nestedScroll(bottomBarScrollBehavior)
                                        } else {
                                            Modifier
                                        },
                                    ),
                            topBar = {
                                MainTopBar(
                                    currentRoute = currentRoute,
                                    navController = navController,
                                    onHelpPressed = onHelpPressed,
                                    mainUIState = mainUIState,
                                    onUpdateQueryString = { mainViewModel.changeQueryString(it) },
                                )
                            },
                        ) { padding ->
                            NavHost(
                                modifier = Modifier.fillMaxSize(),
                                navController = navController,
                                startDestination = MainRoute.HOME.route,
                            ) {
                                composable(MainRoute.HOME) {
                                    HomeScreen(
                                        modifier = Modifier.padding(padding),
                                        viewModel =
                                            viewModel(
                                                factory =
                                                    HomeViewModel.Factory(
                                                        applicationContext,
                                                        retrogradeDb,
                                                        coresSelection,
                                                    ),
                                            ),
                                        onGameClick = onGameClick,
                                        onGameLongClick = onGameLongClick,
                                        onOpenCoreSelection = {
                                            navController.navigateToRoute(MainRoute.SETTINGS_CORES_SELECTION)
                                        },
                                    )
                                }
                                composable(MainRoute.COLLECTION) {
                                    CollectionScreen(
                                        modifier = Modifier.padding(padding),
                                        viewModel =
                                            viewModel(
                                                factory =
                                                    CollectionViewModel.Factory(
                                                        applicationContext,
                                                        retrogradeDb,
                                                    ),
                                            ),
                                        onGameClick = onGameClick,
                                        onGameLongClick = onGameLongClick,
                                        onGameFavoriteToggle = onGameFavoriteToggle,
                                        onOpenCoreSelection = {
                                            navController.navigateToRoute(MainRoute.SETTINGS_CORES_SELECTION)
                                        },
                                        onOpenBiosInfo = {
                                            navController.navigateToRoute(MainRoute.SETTINGS_BIOS)
                                        },
                                        onOpenApplyPatch = {
                                            uiSoundManager.playTick()
                                            applyPatchBaseGameState.value = null
                                            applyPatchSheetVisible.value = true
                                        },
                                        onUiTickSound = uiSoundManager::playTick,
                                    )
                                }
                                composable(MainRoute.FAVORITES) {
                                    FavoritesScreen(
                                        modifier = Modifier.padding(padding),
                                        viewModel =
                                            viewModel(
                                                factory = FavoritesViewModel.Factory(retrogradeDb),
                                            ),
                                        onGameClick = onGameClick,
                                        onGameLongClick = onGameLongClick,
                                    )
                                }
                                composable(MainRoute.SEARCH) {
                                    SearchScreen(
                                        modifier = Modifier.padding(padding),
                                        viewModel =
                                            viewModel(
                                                factory = SearchViewModel.Factory(retrogradeDb),
                                            ),
                                        searchQuery = mainUIState.searchQuery,
                                        onGameClick = onGameClick,
                                        onGameLongClick = onGameLongClick,
                                        onGameFavoriteToggle = onGameFavoriteToggle,
                                        onResetSearchQuery = { mainViewModel.changeQueryString("") },
                                    )
                                }
                                composable(MainRoute.SYSTEMS) {
                                    MetaSystemsScreen(
                                        modifier = Modifier.padding(padding),
                                        navController = navController,
                                        viewModel =
                                            viewModel(
                                                factory =
                                                    MetaSystemsViewModel.Factory(
                                                        retrogradeDb,
                                                        applicationContext,
                                                    ),
                                            ),
                                    )
                                }
                                composable(MainRoute.SYSTEM_GAMES) { entry ->
                                    val metaSystemId = entry.arguments?.getString("metaSystemId")
                                    GamesScreen(
                                        modifier = Modifier.padding(padding),
                                        viewModel =
                                            viewModel(
                                                factory =
                                                    GamesViewModel.Factory(
                                                        retrogradeDb,
                                                        MetaSystemID.valueOf(metaSystemId!!),
                                                    ),
                                            ),
                                        onGameClick = onGameClick,
                                        onGameLongClick = onGameLongClick,
                                        onGameFavoriteToggle = onGameFavoriteToggle,
                                    )
                                }
                                composable(MainRoute.SETTINGS) {
                                    SettingsScreen(
                                        modifier = Modifier.padding(padding),
                                        viewModel =
                                            viewModel(
                                                factory =
                                                    SettingsViewModel.Factory(
                                                        applicationContext,
                                                        settingsInteractor,
                                                        lemuroidLibrary,
                                                        saveSyncManager,
                                                        FlowSharedPreferences(
                                                            SharedPreferencesHelper.getLegacySharedPreferences(
                                                                applicationContext,
                                                            ),
                                                        ),
                                                        themePreferencesManager,
                                                        customShaderManager,
                                                        runtimeStatusTracker,
                                                        gamepadSkinManager,
                                                        uiSoundManager,
                                                    ),
                                            ),
                                        navController = navController,
                                    )
                                }
                                composable(MainRoute.SETTINGS_ADVANCED) {
                                    AdvancedSettingsScreen(
                                        modifier = Modifier.padding(padding),
                                        viewModel =
                                            viewModel(
                                                factory =
                                                    AdvancedSettingsViewModel.Factory(
                                                        applicationContext,
                                                        settingsInteractor,
                                                    ),
                                            ),
                                        navController = navController,
                                    )
                                }
                                composable(MainRoute.SETTINGS_BIOS) {
                                    BiosScreen(
                                        modifier = Modifier.padding(padding),
                                        viewModel =
                                            viewModel(
                                                factory = BiosSettingsViewModel.Factory(biosManager),
                                            ),
                                    )
                                }
                                composable(MainRoute.SETTINGS_CORES_SELECTION) {
                                    CoresSelectionScreen(
                                        modifier = Modifier.padding(padding),
                                        viewModel =
                                            viewModel(
                                                factory =
                                                    CoresSelectionViewModel.Factory(
                                                        applicationContext,
                                                        coresSelection,
                                                    ),
                                            ),
                                    )
                                }
                                composable(MainRoute.SETTINGS_INPUT_DEVICES) {
                                    InputDevicesSettingsScreen(
                                        modifier = Modifier.padding(padding),
                                        viewModel =
                                            viewModel(
                                                factory =
                                                    InputDevicesSettingsViewModel.Factory(
                                                        applicationContext,
                                                        inputDeviceManager,
                                                    ),
                                            ),
                                    )
                                }
                                composable(MainRoute.SETTINGS_SAVE_SYNC) {
                                    SaveSyncSettingsScreen(
                                        modifier = Modifier.padding(padding),
                                        viewModel =
                                            viewModel(
                                                factory =
                                                    SaveSyncSettingsViewModel.Factory(
                                                        application,
                                                        saveSyncManager,
                                                    ),
                                            ),
                                    )
                                }
                                composable(MainRoute.SETTINGS_SCREEN_FRAME) {
                                    ScreenFrameEditorScreen(
                                        modifier = Modifier.padding(padding),
                                        preferencesManager = screenDisplayPreferencesManager,
                                    )
                                }
                            }
                        }

                        if (!useNavigationRail) {
                            MainNavigationBar(
                                currentRoute = currentRoute,
                                navController = navController,
                                floatingBarSkin = themeSettings.floatingBarSkin,
                                scrollBehavior = bottomBarScrollBehavior,
                                onNavigateSound = uiSoundManager::playTick,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }

            MainGameContextActions(
                selectedGameState = selectedGameState,
                shortcutSupported = gameInteractor.supportShortcuts(),
                onGamePlay = onGameClick,
                onGameRestart = { gameInteractor.onGameRestart(it) },
                onManageCheats = { cheatManagerGameState.value = it },
                onApplyPatch = { baseGame ->
                    applyPatchBaseGameState.value = baseGame
                    applyPatchSheetVisible.value = true
                },
                onRenamePatchedProfile = { game, newName ->
                    lifecycleScope.launch {
                        runCatching { patchedRomManager.renamePatchedProfile(game, newName) }
                            .onSuccess { displayToast(getString(R.string.patch_rename_success)) }
                            .onFailure { displayToast(it.message ?: getString(R.string.patch_action_failed)) }
                    }
                },
                onExportPatchedRom = { game, destinationUri ->
                    lifecycleScope.launch {
                        runCatching { patchedRomManager.exportPatchedRom(game, destinationUri) }
                            .onSuccess { displayToast(getString(R.string.patch_export_success)) }
                            .onFailure { displayToast(it.message ?: getString(R.string.patch_export_failed)) }
                    }
                },
                onDeletePatchedProfile = { game ->
                    lifecycleScope.launch {
                        runCatching { patchedRomManager.deletePatchedProfile(game) }
                            .onSuccess { displayToast(getString(R.string.patch_delete_success)) }
                            .onFailure { displayToast(it.message ?: getString(R.string.patch_action_failed)) }
                    }
                },
                getSuggestedExportFileName = { game ->
                    patchedRomManager.getSuggestedExportFileName(game)
                },
                onFavoriteToggle = { game: Game, isFavorite: Boolean ->
                    uiSoundManager.playTick()
                    gameInteractor.onFavoriteToggle(game, isFavorite)
                },
                onCreateShortcut = { gameInteractor.onCreateShortcut(it) },
                onSetCustomName = { game, name -> gameInteractor.onSetCustomName(game, name) },
                onClearCustomName = { game -> gameInteractor.onClearCustomName(game) },
                onSetCustomCoverUri = { game, uri -> gameInteractor.onSetCustomCoverUri(game, uri) },
                onClearCustomCoverUri = { game -> gameInteractor.onClearCustomCoverUri(game) },
            )

            cheatManagerGameState.value?.let { cheatGame ->
                CheatManagerBottomSheet(
                    game = cheatGame,
                    isLiveInGame = false,
                    onDismiss = { cheatManagerGameState.value = null },
                    onCheatToggledSound = { enabled ->
                        if (enabled) {
                            uiSoundManager.playChimeOn()
                        } else {
                            uiSoundManager.playChimeOff()
                        }
                    },
                )
            }

            if (applyPatchSheetVisible.value) {
                ApplyPatchBottomSheet(
                    initialBaseGame = applyPatchBaseGameState.value,
                    patchedRomManager = patchedRomManager,
                    runtimeStatusTracker = runtimeStatusTracker,
                    onDismiss = {
                        applyPatchSheetVisible.value = false
                        applyPatchBaseGameState.value = null
                    },
                    onPatchSuccess = { _, message ->
                        applyPatchSheetVisible.value = false
                        applyPatchBaseGameState.value = null
                        uiSoundManager.playChimeOn()
                        displayToast(message)
                    },
                )
            }

            pendingCartridgeLaunchState.value?.let { launchingGame ->
                CartridgeLaunchOverlay(
                    game = launchingGame,
                    onCartridgeSnap = { uiSoundManager.playCartridgeSnap() },
                    onLaunchReady = {
                        gameInteractor.onGamePlay(launchingGame)
                        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                    },
                    onCancel = { pendingCartridgeLaunchState.value = null },
                )
            }

            if (infoDialogDisplayed.value) {
                val message =
                    remember {
                        val systemFolders =
                            SystemID.entries
                                .joinToString(", ") { "<i>${it.dbname}</i>" }

                        getString(R.string.lemuroid_help_content)
                            .replace("\$SYSTEMS", systemFolders)
                    }

                AlertDialog(
                    shape = MaterialTheme.shapes.large,
                    title = { Text(text = stringResource(R.string.mobile_settings_help)) },
                    text = {
                        Text(
                            text = AnnotatedString.fromHtml(message),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    onDismissRequest = { infoDialogDisplayed.value = false },
                    confirmButton = {
                        TextButton(onClick = { infoDialogDisplayed.value = false }) {
                            Text(text = stringResource(R.string.ok))
                        }
                    },
                )
            }
        }
    }

    override fun activity(): Activity = this

    override fun isBusy(): Boolean = mainViewModel.state.value.operationInProgress

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        when (requestCode) {
            BaseGameActivity.REQUEST_PLAY_GAME -> {
                GlobalScope.safeLaunch {
                    gameLaunchTaskHandler.handleGameFinish(
                        true,
                        this@MainActivity,
                        resultCode,
                        data,
                    )
                }
            }
        }
    }

    @dagger.Module
    abstract class Module {
        @dagger.Module
        companion object {
            @Provides
            @PerActivity
            @JvmStatic
            fun settingsInteractor(
                activity: MainActivity,
                directoriesManager: DirectoriesManager,
            ) = SettingsInteractor(activity, directoriesManager)

            @Provides
            @PerActivity
            @JvmStatic
            fun gameInteractor(
                activity: MainActivity,
                retrogradeDb: RetrogradeDatabase,
                shortcutsGenerator: ShortcutsGenerator,
                gameLauncher: GameLauncher,
                customCoverManager: CustomCoverManager,
            ) = GameInteractor(activity, retrogradeDb, shortcutsGenerator, gameLauncher, customCoverManager)
        }
    }
}
