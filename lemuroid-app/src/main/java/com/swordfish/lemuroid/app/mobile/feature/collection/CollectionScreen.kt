package com.swordfish.lemuroid.app.mobile.feature.collection

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.feature.main.LocalFloatingBarExtraBottomPadding
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidEmptyView
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidGameCard
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidGameListRow
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.lib.library.db.entity.Game

@Composable
fun CollectionScreen(
    modifier: Modifier = Modifier,
    viewModel: CollectionViewModel,
    onGameClick: (Game) -> Unit,
    onGameLongClick: (Game) -> Unit,
    onGameFavoriteToggle: (Game, Boolean) -> Unit,
    onOpenCoreSelection: () -> Unit,
    onOpenBiosInfo: () -> Unit,
    onOpenApplyPatch: () -> Unit,
    onUiTickSound: () -> Unit = {},
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val games = viewModel.games.collectAsLazyPagingItems()

    CollectionScreenContent(
        modifier = modifier,
        uiState = uiState,
        games = games,
        onSelectFilter = { filter ->
            onUiTickSound()
            viewModel.selectFilter(filter)
        },
        onToggleViewMode = {
            onUiTickSound()
            viewModel.toggleViewMode()
        },
        onToggleSearch = {
            onUiTickSound()
            viewModel.toggleSearch()
        },
        onUpdateSearchQuery = viewModel::updateSearchQuery,
        onClearSearch = viewModel::clearSearch,
        onRescanLibrary = viewModel::rescanLibrary,
        onSelectRomFolder = { viewModel.selectRomFolder(context) },
        onGameClick = onGameClick,
        onGameLongClick = onGameLongClick,
        onGameFavoriteToggle = onGameFavoriteToggle,
        onOpenCoreSelection = onOpenCoreSelection,
        onOpenBiosInfo = onOpenBiosInfo,
        onOpenApplyPatch = onOpenApplyPatch,
        onUiTickSound = onUiTickSound,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CollectionScreenContent(
    modifier: Modifier = Modifier,
    uiState: CollectionViewModel.UiState,
    games: LazyPagingItems<Game>?,
    onSelectFilter: (SystemFilter) -> Unit,
    onToggleViewMode: () -> Unit,
    onToggleSearch: () -> Unit,
    onUpdateSearchQuery: (String) -> Unit,
    onClearSearch: () -> Unit,
    onRescanLibrary: () -> Unit,
    onSelectRomFolder: () -> Unit,
    onGameClick: (Game) -> Unit,
    onGameLongClick: (Game) -> Unit,
    onGameFavoriteToggle: (Game, Boolean) -> Unit,
    onOpenCoreSelection: () -> Unit,
    onOpenBiosInfo: () -> Unit,
    onOpenApplyPatch: () -> Unit,
    onUiTickSound: () -> Unit,
) {
    val extraBottomPadding = LocalFloatingBarExtraBottomPadding.current
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    var isToolbarExpanded by remember { mutableStateOf(false) }

    val isScrolling = gridState.isScrollInProgress || listState.isScrollInProgress
    LaunchedEffect(isScrolling) {
        if (isScrolling && isToolbarExpanded) {
            isToolbarExpanded = false
        }
    }

    val toolbarBottomPadding by animateDpAsState(
        targetValue =
            if (isToolbarExpanded && extraBottomPadding > 0.dp) {
                88.dp + (extraBottomPadding * 0.72f)
            } else {
                88.dp
            },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "collection_toolbar_bottom_clearance",
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CollectionFilterHeader(
                selectedFilter = uiState.selectedFilter,
                totalCount = uiState.totalCount,
                gbaCount = uiState.gbaCount,
                ndsCount = uiState.ndsCount,
                patchedCount = uiState.patchedCount,
                isIndexing = uiState.isIndexing,
                onSelectFilter = onSelectFilter,
                onSelectRomFolder = onSelectRomFolder,
                onRescanLibrary = onRescanLibrary,
                onOpenCoreSelection = onOpenCoreSelection,
                onOpenBiosInfo = onOpenBiosInfo,
                onOpenApplyPatch = onOpenApplyPatch,
            )

            AnimatedVisibility(
                visible = uiState.isSearchExpanded,
                enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + expandVertically(),
                exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkVertically(),
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onUpdateSearchQuery,
                    placeholder = { Text(stringResource(R.string.game_page_search_suggestion)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = onClearSearch,
                                modifier = Modifier.testTag("collection_clear_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.close),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("collection_search_input"),
                )
            }

            AnimatedVisibility(
                visible = uiState.isIndexing,
                enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + expandVertically(),
                exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkVertically(),
            ) {
                IndexingStatusBanner(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            val itemCount = games?.itemCount ?: 0

            when {
                uiState.totalCount == 0 && !uiState.isIndexing -> {
                    LemuroidEmptyView(
                        modifier = Modifier.weight(1f),
                        title = stringResource(R.string.collection_empty_title),
                        text = stringResource(R.string.collection_empty_message),
                        actionLabel = stringResource(R.string.collection_select_folder),
                        onActionClick = onSelectRomFolder,
                    )
                }

                itemCount == 0 && !uiState.isIndexing -> {
                    LemuroidEmptyView(
                        modifier = Modifier.weight(1f),
                        title =
                            stringResource(
                                if (uiState.selectedFilter == SystemFilter.PATCH) {
                                    R.string.collection_empty_patch_title
                                } else {
                                    R.string.empty_view_default
                                },
                            ),
                        text =
                            stringResource(
                                if (uiState.selectedFilter == SystemFilter.PATCH) {
                                    R.string.collection_empty_patch_message
                                } else {
                                    R.string.collection_empty_filter_message
                                },
                            ),
                        actionLabel =
                            if (uiState.selectedFilter == SystemFilter.PATCH) {
                                stringResource(R.string.patch_apply_quick_action)
                            } else {
                                null
                            },
                        onActionClick =
                            if (uiState.selectedFilter == SystemFilter.PATCH) {
                                onOpenApplyPatch
                            } else {
                                null
                            },
                    )
                }

                games != null -> {
                    val enterSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                    val exitSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                    AnimatedContent(
                        targetState = uiState.isGridView,
                        modifier = Modifier.weight(1f),
                        transitionSpec = {
                            fadeIn(enterSpec) togetherWith fadeOut(exitSpec)
                        },
                        label = "collection_view_mode",
                    ) { isGrid ->
                        if (isGrid) {
                            LazyVerticalGrid(
                                state = gridState,
                                modifier = Modifier.fillMaxSize(),
                                columns = GridCells.Adaptive(148.dp),
                                contentPadding =
                                    PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 12.dp,
                                        bottom = 156.dp + extraBottomPadding,
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(games.itemCount, key = { games[it]?.id ?: it }) { index ->
                                    val game = games[index] ?: return@items
                                    LemuroidGameCard(
                                        modifier = Modifier.animateItem(),
                                        game = game,
                                        onClick = { onGameClick(game) },
                                        onLongClick = { onGameLongClick(game) },
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 8.dp, bottom = 156.dp + extraBottomPadding),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                items(games.itemCount, key = { games[it]?.id ?: it }) { index ->
                                    val game = games[index] ?: return@items
                                    LemuroidGameListRow(
                                        modifier = Modifier.animateItem(),
                                        game = game,
                                        onClick = { onGameClick(game) },
                                        onLongClick = { onGameLongClick(game) },
                                        onFavoriteToggle = { isFavorite ->
                                            onGameFavoriteToggle(game, isFavorite)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        CollectionFloatingToolbar(
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = toolbarBottomPadding),
            expanded = isToolbarExpanded,
            isGridView = uiState.isGridView,
            isSearchExpanded = uiState.isSearchExpanded,
            hasActiveFilter = uiState.selectedFilter != SystemFilter.ALL || uiState.searchQuery.isNotBlank(),
            isIndexing = uiState.isIndexing,
            onToggleExpanded = {
                onUiTickSound()
                isToolbarExpanded = !isToolbarExpanded
            },
            onRescanLibrary = {
                onUiTickSound()
                isToolbarExpanded = false
                onRescanLibrary()
            },
            onToggleSearch = {
                isToolbarExpanded = false
                onToggleSearch()
            },
            onToggleViewMode = {
                isToolbarExpanded = false
                onToggleViewMode()
            },
            onOpenApplyPatch = {
                onUiTickSound()
                isToolbarExpanded = false
                onOpenApplyPatch()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CollectionFilterHeader(
    selectedFilter: SystemFilter,
    totalCount: Int,
    gbaCount: Int,
    ndsCount: Int,
    patchedCount: Int,
    isIndexing: Boolean,
    onSelectFilter: (SystemFilter) -> Unit,
    onSelectRomFolder: () -> Unit,
    onRescanLibrary: () -> Unit,
    onOpenCoreSelection: () -> Unit,
    onOpenBiosInfo: () -> Unit,
    onOpenApplyPatch: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            val filters =
                listOf(
                    Triple(SystemFilter.ALL, stringResource(R.string.filter_all), totalCount),
                    Triple(SystemFilter.GBA, stringResource(R.string.filter_gba), gbaCount),
                    Triple(SystemFilter.NDS, stringResource(R.string.filter_nds), ndsCount),
                    Triple(SystemFilter.PATCH, stringResource(R.string.filter_patch), patchedCount),
                )

            filters.forEachIndexed { index, (filter, label, count) ->
                val shape =
                    when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        filters.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                val isSelected = selectedFilter == filter

                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = { onSelectFilter(filter) },
                    shapes = shape,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    colors =
                        ToggleButtonDefaults.tonalToggleButtonColors(
                            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    modifier =
                        Modifier
                            .weight(1f)
                            .semantics { role = Role.RadioButton }
                            .testTag("filter_button_${filter.name.lowercase()}"),
                ) {
                    Text(
                        text = if (count > 0) "$label $count" else label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            SplitButtonLayout(
                leadingButton = {
                    SplitButtonDefaults.TonalLeadingButton(
                        onClick = onSelectRomFolder,
                        modifier = Modifier.testTag("collection_select_folder_split_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.collection_select_folder),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                },
                trailingButton = {
                    SplitButtonDefaults.TonalTrailingButton(
                        checked = menuExpanded,
                        onCheckedChange = { menuExpanded = it },
                        modifier = Modifier.testTag("collection_quick_menu_button"),
                    ) {
                        val rotation by
                            animateFloatAsState(
                                targetValue = if (menuExpanded) 180f else 0f,
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                label = "split_chevron_rotation",
                            )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.collection_quick_actions),
                            modifier =
                                Modifier
                                    .size(SplitButtonDefaults.TrailingIconSize)
                                    .graphicsLayer { rotationZ = rotation },
                        )
                    }
                },
            )

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.patch_apply_quick_action)) },
                    leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onOpenApplyPatch()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.rescan)) },
                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                    enabled = !isIndexing,
                    onClick = {
                        menuExpanded = false
                        onRescanLibrary()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_title_open_cores_selection)) },
                    leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onOpenCoreSelection()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_title_display_bios_info)) },
                    leadingIcon = { Icon(Icons.Rounded.Memory, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onOpenBiosInfo()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun IndexingStatusBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ContainedLoadingIndicator(modifier = Modifier.size(36.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.collection_indexing_label),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.library_index_notification_message),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CollectionFloatingToolbar(
    modifier: Modifier = Modifier,
    expanded: Boolean,
    isGridView: Boolean,
    isSearchExpanded: Boolean,
    hasActiveFilter: Boolean,
    isIndexing: Boolean,
    onToggleExpanded: () -> Unit,
    onRescanLibrary: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenApplyPatch: () -> Unit,
) {
    val spatialSizeSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntSize>()
    val spatialFloatSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<androidx.compose.ui.graphics.Color>()

    val triggerInteractionSource = remember { MutableInteractionSource() }
    val isTriggerPressed by triggerInteractionSource.collectIsPressedAsState()
    val triggerScale by animateFloatAsState(
        targetValue = if (isTriggerPressed) 0.92f else 1f,
        animationSpec = spatialFloatSpec,
        label = "collection_toolbar_trigger_scale",
    )
    val triggerRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = spatialFloatSpec,
        label = "collection_toolbar_trigger_rotation",
    )
    val triggerContainerColor by animateColorAsState(
        targetValue =
            if (expanded) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
        animationSpec = colorSpec,
        label = "collection_toolbar_trigger_bg",
    )
    val triggerContentColor by animateColorAsState(
        targetValue =
            if (expanded) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
        animationSpec = colorSpec,
        label = "collection_toolbar_trigger_fg",
    )

    // Use tonalElevation + crisp hairline border (shadowElevation = 0.dp) so animated bounds
    // never clip a dark drop-shadow rectangle during expand/collapse.
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 4.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier.testTag("collection_floating_toolbar"),
    ) {
        Row(
            modifier =
                Modifier
                    .animateContentSize(
                        animationSpec = spatialSizeSpec,
                        alignment = Alignment.CenterEnd,
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = expanded,
                enter =
                    fadeIn(effectsSpec) +
                        expandHorizontally(
                            animationSpec = spatialSizeSpec,
                            expandFrom = Alignment.End,
                        ),
                exit =
                    fadeOut(effectsSpec) +
                        shrinkHorizontally(
                            animationSpec = spatialSizeSpec,
                            shrinkTowards = Alignment.End,
                        ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(end = 2.dp),
                ) {
                    TactileToolbarIconButton(
                        icon = Icons.Rounded.AutoFixHigh,
                        contentDescription = stringResource(R.string.patch_apply_quick_action),
                        onClick = onOpenApplyPatch,
                        testTag = "toolbar_apply_patch_button",
                    )
                    TactileToolbarIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.rescan),
                        enabled = !isIndexing,
                        onClick = onRescanLibrary,
                        testTag = "toolbar_rescan_button",
                    )
                    TactileToolbarIconButton(
                        icon = if (isSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.title_search),
                        onClick = onToggleSearch,
                        testTag = "toolbar_search_button",
                    )
                    TactileToolbarIconButton(
                        icon = if (isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        contentDescription =
                            stringResource(
                                if (isGridView) R.string.toggle_list_view else R.string.toggle_grid_view,
                            ),
                        onClick = onToggleViewMode,
                        testTag = "toolbar_view_mode_button",
                    )
                }
            }

            Box(contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = triggerContainerColor,
                    contentColor = triggerContentColor,
                    modifier =
                        Modifier.graphicsLayer {
                            scaleX = triggerScale
                            scaleY = triggerScale
                        },
                ) {
                    IconButton(
                        onClick = onToggleExpanded,
                        interactionSource = triggerInteractionSource,
                        modifier =
                            Modifier.testTag(
                                if (expanded) "toolbar_collapse_button" else "toolbar_expand_button",
                            ),
                    ) {
                        AnimatedContent(
                            targetState = expanded,
                            transitionSpec = {
                                (fadeIn(effectsSpec) + scaleIn(initialScale = 0.78f, animationSpec = spatialFloatSpec)) togetherWith
                                    (fadeOut(effectsSpec) + scaleOut(targetScale = 0.78f, animationSpec = spatialFloatSpec))
                            },
                            label = "collection_toolbar_trigger_icon",
                        ) { isExpanded ->
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.Close else Icons.Rounded.Tune,
                                contentDescription =
                                    stringResource(
                                        if (isExpanded) {
                                            R.string.collection_toolbar_close_cd
                                        } else {
                                            R.string.collection_toolbar_open_cd
                                        },
                                    ),
                                modifier =
                                    Modifier.graphicsLayer {
                                        rotationZ = triggerRotation
                                    },
                            )
                        }
                    }
                }

                if (!expanded && (isSearchExpanded || hasActiveFilter)) {
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                                .size(8.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TactileToolbarIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
) {
    val spatialFloatSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = spatialFloatSpec,
        label = "toolbar_action_scale_$testTag",
    )

    IconButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier =
            Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CollectionFilterHeaderPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            CollectionFilterHeader(
                selectedFilter = SystemFilter.ALL,
                totalCount = 12,
                gbaCount = 7,
                ndsCount = 5,
                patchedCount = 2,
                isIndexing = false,
                onSelectFilter = {},
                onSelectRomFolder = {},
                onRescanLibrary = {},
                onOpenCoreSelection = {},
                onOpenBiosInfo = {},
                onOpenApplyPatch = {},
            )
        }
    }
}

@Preview(name = "Collection Toolbar - Collapsed", showBackground = true)
@Composable
private fun CollectionFloatingToolbarCollapsedPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Box(modifier = Modifier.padding(16.dp)) {
            CollectionFloatingToolbar(
                expanded = false,
                isGridView = true,
                isSearchExpanded = false,
                hasActiveFilter = true,
                isIndexing = false,
                onToggleExpanded = {},
                onRescanLibrary = {},
                onToggleSearch = {},
                onToggleViewMode = {},
                onOpenApplyPatch = {},
            )
        }
    }
}

@Preview(name = "Collection Toolbar - Expanded", showBackground = true)
@Composable
private fun CollectionFloatingToolbarExpandedPreview() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Box(modifier = Modifier.padding(16.dp)) {
            CollectionFloatingToolbar(
                expanded = true,
                isGridView = true,
                isSearchExpanded = false,
                hasActiveFilter = false,
                isIndexing = false,
                onToggleExpanded = {},
                onRescanLibrary = {},
                onToggleSearch = {},
                onToggleViewMode = {},
                onOpenApplyPatch = {},
            )
        }
    }
}
