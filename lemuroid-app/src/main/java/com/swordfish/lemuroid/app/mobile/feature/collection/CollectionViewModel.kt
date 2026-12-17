package com.swordfish.lemuroid.app.mobile.feature.collection

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.filter
import com.swordfish.lemuroid.app.shared.library.LibraryIndexScheduler
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor
import com.swordfish.lemuroid.app.shared.settings.StorageFrameworkPickerLauncher
import com.swordfish.lemuroid.common.paging.buildFlowPaging
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.patching.PatchedRomContract
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration.Companion.milliseconds

enum class SystemFilter(val systemIds: List<String>) {
    ALL(listOf(SystemID.GBA.dbname, SystemID.NDS.dbname)),
    GBA(listOf(SystemID.GBA.dbname)),
    NDS(listOf(SystemID.NDS.dbname)),
    PATCH(listOf(SystemID.GBA.dbname, SystemID.NDS.dbname)),
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class CollectionViewModel(
    private val appContext: Context,
    private val retrogradeDb: RetrogradeDatabase,
) : ViewModel() {
    class Factory(
        private val appContext: Context,
        private val retrogradeDb: RetrogradeDatabase,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CollectionViewModel(appContext, retrogradeDb) as T
        }
    }

    data class UiState(
        val selectedFilter: SystemFilter = SystemFilter.ALL,
        val isGridView: Boolean = true,
        val isSearchExpanded: Boolean = false,
        val searchQuery: String = "",
        val isIndexing: Boolean = false,
        val gbaCount: Int = 0,
        val ndsCount: Int = 0,
        val patchedCount: Int = 0,
    ) {
        val totalCount: Int
            get() = gbaCount + ndsCount
    }

    private val selectedFilterFlow = MutableStateFlow(SystemFilter.ALL)
    private val isGridViewFlow = MutableStateFlow(true)
    private val isSearchExpandedFlow = MutableStateFlow(false)
    private val searchQueryFlow = MutableStateFlow("")
    private val isIndexingFlow = PendingOperationsMonitor(appContext).anyLibraryOperationInProgress()

    private val systemCountsFlow =
        combine(
            retrogradeDb.gameDao().selectSystemsWithCount(),
            retrogradeDb.gameDao().selectPatchedCount(),
        ) { systems, patchedCount ->
            val gba = systems.firstOrNull { it.systemId == SystemID.GBA.dbname }?.count ?: 0
            val nds = systems.firstOrNull { it.systemId == SystemID.NDS.dbname }?.count ?: 0
            Triple(gba, nds, patchedCount)
        }.distinctUntilChanged()

    val uiState: StateFlow<UiState> =
        combine(
            selectedFilterFlow,
            isGridViewFlow,
            isSearchExpandedFlow,
            searchQueryFlow,
            combine(isIndexingFlow, systemCountsFlow) { indexing, counts -> indexing to counts },
        ) { filter, isGrid, searchExpanded, query, (indexing, counts) ->
            UiState(
                selectedFilter = filter,
                isGridView = isGrid,
                isSearchExpanded = searchExpanded,
                searchQuery = query,
                isIndexing = indexing,
                gbaCount = counts.first,
                ndsCount = counts.second,
                patchedCount = counts.third,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState(),
        )

    val games: Flow<PagingData<Game>> =
        combine(
            selectedFilterFlow,
            searchQueryFlow.debounce(250.milliseconds).map { it.trim() }.distinctUntilChanged(),
        ) { filter, query ->
            filter to query
        }.flatMapLatest { (filter, query) ->
            if (query.isEmpty()) {
                buildFlowPaging(24, viewModelScope) {
                    if (filter == SystemFilter.PATCH) {
                        retrogradeDb.gameDao().selectPatchedGames()
                    } else {
                        retrogradeDb.gameDao().selectBySystems(filter.systemIds)
                    }
                }
            } else {
                buildFlowPaging(24, viewModelScope) {
                    retrogradeDb.gameSearchDao().search(query)
                }.map { pagingData ->
                    pagingData.filter { game ->
                        if (filter == SystemFilter.PATCH) {
                            PatchedRomContract.isPatchedGame(game)
                        } else {
                            game.systemId in filter.systemIds
                        }
                    }
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PagingData.empty(),
        )

    fun selectFilter(filter: SystemFilter) {
        selectedFilterFlow.value = filter
    }

    fun toggleViewMode() {
        isGridViewFlow.value = !isGridViewFlow.value
    }

    fun toggleSearch() {
        val next = !isSearchExpandedFlow.value
        isSearchExpandedFlow.value = next
        if (!next) {
            searchQueryFlow.value = ""
        }
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun clearSearch() {
        searchQueryFlow.value = ""
    }

    fun rescanLibrary() {
        LibraryIndexScheduler.scheduleLibrarySync(appContext)
    }

    fun selectRomFolder(context: Context) {
        StorageFrameworkPickerLauncher.pickFolder(context)
    }
}
