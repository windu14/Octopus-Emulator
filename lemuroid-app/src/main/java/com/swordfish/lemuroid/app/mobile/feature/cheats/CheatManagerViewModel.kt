package com.swordfish.lemuroid.app.mobile.feature.cheats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swordfish.lemuroid.app.shared.cheats.CheatCodeNormalizer
import com.swordfish.lemuroid.app.shared.cheats.CheatEntry
import com.swordfish.lemuroid.app.shared.cheats.CheatRepository
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class CheatFilter {
    ALL,
    ACTIVE,
}

data class CheatManagerUiState(
    val cheats: List<CheatEntry> = emptyList(),
    val filter: CheatFilter = CheatFilter.ALL,
    val isLoading: Boolean = true,
    val isFormVisible: Boolean = false,
    val editingCheatId: String? = null,
    val formSlotIndex: Int = 0,
    val formName: String = "",
    val formCode: String = "",
    val formValidationError: Boolean = false,
) {
    val activeCount: Int
        get() = cheats.count { it.enabled }

    val filteredCheats: List<CheatEntry>
        get() =
            when (filter) {
                CheatFilter.ALL -> cheats
                CheatFilter.ACTIVE -> cheats.filter { it.enabled }
            }
}

class CheatManagerViewModel(
    private val repository: CheatRepository,
    private val game: Game,
    private val onCheatsChanged: ((List<CheatEntry>) -> Unit)? = null,
) : ViewModel() {
    class Factory(
        private val repository: CheatRepository,
        private val game: Game,
        private val onCheatsChanged: ((List<CheatEntry>) -> Unit)? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CheatManagerViewModel(
                repository = repository,
                game = game,
                onCheatsChanged = onCheatsChanged,
            ) as T
        }
    }

    private val _uiState = MutableStateFlow(CheatManagerUiState())
    val uiState: StateFlow<CheatManagerUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val loaded = repository.loadCheats(game)
            _uiState.update {
                it.copy(
                    cheats = loaded,
                    isLoading = false,
                )
            }
        }
    }

    fun selectFilter(filter: CheatFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun openAddForm() {
        val nextSlot = repository.nextAvailableSlotIndex(_uiState.value.cheats)
        _uiState.update {
            it.copy(
                isFormVisible = true,
                editingCheatId = null,
                formSlotIndex = nextSlot,
                formName = "",
                formCode = "",
                formValidationError = false,
            )
        }
    }

    fun openEditForm(entry: CheatEntry) {
        _uiState.update {
            it.copy(
                isFormVisible = true,
                editingCheatId = entry.id,
                formSlotIndex = entry.slotIndex,
                formName = entry.name,
                formCode = entry.code.replace("+", "\n"),
                formValidationError = false,
            )
        }
    }

    fun dismissForm() {
        _uiState.update {
            it.copy(
                isFormVisible = false,
                editingCheatId = null,
                formValidationError = false,
            )
        }
    }

    fun updateFormSlotIndex(slotIndex: Int) {
        _uiState.update {
            it.copy(formSlotIndex = slotIndex.coerceIn(0, MAX_SLOT_INDEX))
        }
    }

    fun updateFormName(name: String) {
        _uiState.update {
            it.copy(
                formName = name,
                formValidationError = false,
            )
        }
    }

    fun updateFormCode(code: String) {
        _uiState.update {
            it.copy(
                formCode = code,
                formValidationError = false,
            )
        }
    }

    fun saveAndActivateForm() {
        val current = _uiState.value
        val trimmedName = current.formName.trim()
        val normalizedCode = CheatCodeNormalizer.normalize(current.formCode)
        if (trimmedName.isBlank() || normalizedCode.isBlank()) {
            _uiState.update { it.copy(formValidationError = true) }
            return
        }

        val entry =
            CheatEntry(
                id = current.editingCheatId ?: UUID.randomUUID().toString(),
                slotIndex = current.formSlotIndex,
                name = trimmedName,
                code = normalizedCode,
                enabled = true,
            )

        viewModelScope.launch {
            val updated = repository.upsertCheat(game, entry)
            _uiState.update {
                it.copy(
                    cheats = updated,
                    isFormVisible = false,
                    editingCheatId = null,
                    formValidationError = false,
                )
            }
            onCheatsChanged?.invoke(updated)
        }
    }

    fun toggleCheat(
        cheatId: String,
        enabled: Boolean,
    ) {
        viewModelScope.launch {
            val updated = repository.toggleCheat(game, cheatId, enabled)
            _uiState.update { it.copy(cheats = updated) }
            onCheatsChanged?.invoke(updated)
        }
    }

    fun deleteCheat(cheatId: String) {
        viewModelScope.launch {
            val updated = repository.deleteCheat(game, cheatId)
            _uiState.update { state ->
                val closeForm = state.editingCheatId == cheatId
                state.copy(
                    cheats = updated,
                    isFormVisible = if (closeForm) false else state.isFormVisible,
                    editingCheatId = if (closeForm) null else state.editingCheatId,
                )
            }
            onCheatsChanged?.invoke(updated)
        }
    }

    fun disableAllCheats() {
        viewModelScope.launch {
            val updated = repository.disableAllCheats(game)
            _uiState.update { it.copy(cheats = updated) }
            onCheatsChanged?.invoke(updated)
        }
    }

    companion object {
        const val MAX_SLOT_INDEX = 999
    }
}
