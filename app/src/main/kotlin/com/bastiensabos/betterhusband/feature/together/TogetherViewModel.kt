package com.bastiensabos.betterhusband.feature.together

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.repository.TogetherRepository
import com.bastiensabos.betterhusband.data.repository.TogetherSuggestions
import com.bastiensabos.betterhusband.domain.model.TogetherItem
import com.bastiensabos.betterhusband.ui.component.UndoNotice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** La fenêtre « C'est fait » ouverte sur [item]. */
data class DoneDialogState(
    val item: TogetherItem,
    val memory: String = "",
)

data class TogetherUiState(
    /** À faire, dans l'ordre d'ajout ; `null` tant que la liste n'est pas lue. */
    val toDo: List<TogetherItem>? = null,
    /** Déjà faites, les plus récentes d'abord. */
    val done: List<TogetherItem> = emptyList(),
    val draft: String = "",
    /** Idées qui ne sont pas déjà dans la liste. */
    val suggestions: List<String> = emptyList(),
    val doneDialog: DoneDialogState? = null,
    val undo: UndoNotice? = null,
) {
    val canAdd: Boolean get() = draft.isNotBlank()
}

/** Les choses à faire ensemble : les noter, puis les cocher avec un mot pour s'en souvenir. */
@HiltViewModel
class TogetherViewModel
    @Inject
    constructor(
        private val repository: TogetherRepository,
        private val suggestions: TogetherSuggestions,
        private val clock: Clock,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val local = MutableStateFlow(LocalState())

        // Survivent à la mort du processus : le texte en cours et la chose dont on note le souvenir. Le souvenir lui-même
        // reste en mémoire seulement, comme les discussions préparées : c'est le plus personnel.
        private val draft = savedState.getStateFlow(KEY_DRAFT, "")
        private val dialogId = savedState.getStateFlow<Long?>(KEY_DIALOG_ID, null)

        // Lue une fois : la banque ne change pas pendant la vie de l'écran.
        private val ideas by lazy { suggestions.suggestions() }

        /** La chose telle qu'elle était avant la dernière action, tant que « Annuler » est proposé. */
        private var previous: TogetherItem? = null

        val uiState: StateFlow<TogetherUiState> =
            combine(repository.observeAll(), local, draft, dialogId) { items, state, text, openId ->
                val taken = items.mapTo(mutableSetOf()) { it.text.lowercase() }
                TogetherUiState(
                    toDo = items.filter { it.doneOn == null },
                    done =
                        items.filter { it.doneOn != null }.sortedWith(
                            compareByDescending<TogetherItem> { it.doneOn }.thenByDescending { it.id },
                        ),
                    draft = text,
                    suggestions = ideas.filterNot { it.lowercase() in taken },
                    doneDialog = items.firstOrNull { it.id == openId && it.doneOn == null }?.let { DoneDialogState(it, state.memory) },
                    undo = state.undo,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TogetherUiState())

        fun onDraftChange(value: String) {
            savedState[KEY_DRAFT] = value.take(TogetherItem.MAX_TEXT_LENGTH)
        }

        fun onAdd() {
            val text = draft.value
            if (text.isBlank()) return
            savedState[KEY_DRAFT] = ""
            add(text)
        }

        fun onAddSuggestion(text: String) = add(text)

        fun onOpenDone(item: TogetherItem) {
            local.update { it.copy(memory = "") }
            savedState[KEY_DIALOG_ID] = item.id
        }

        fun onMemoryChange(value: String) = local.update { it.copy(memory = value.take(TogetherItem.MAX_MEMORY_LENGTH)) }

        fun onDismissDone() {
            savedState[KEY_DIALOG_ID] = null
            local.update { it.copy(memory = "") }
        }

        fun onConfirmDone() {
            val id = dialogId.value ?: return
            val memory = local.value.memory
            onDismissDone()
            viewModelScope.launch {
                val item = repository.observeAll().first().firstOrNull { it.id == id && it.doneOn == null } ?: return@launch
                previous = item
                repository.markDone(id, LocalDate.now(clock), memory)
                local.update { it.copy(undo = UndoNotice(R.string.together_marked_done, id)) }
            }
        }

        fun onDelete(item: TogetherItem) {
            previous = item
            viewModelScope.launch { repository.delete(item.id) }
            local.update { it.copy(undo = UndoNotice(R.string.together_deleted, item.id)) }
        }

        fun onUndo() {
            val item = previous ?: return
            previous = null
            local.update { it.copy(undo = null) }
            viewModelScope.launch { repository.restore(item) }
        }

        fun onUndoDismissed() {
            previous = null
            local.update { it.copy(undo = null) }
        }

        private fun add(text: String) {
            viewModelScope.launch { repository.add(text, LocalDate.now(clock)) }
        }

        private data class LocalState(
            val memory: String = "",
            val undo: UndoNotice? = null,
        )

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val KEY_DRAFT = "together_draft"
            const val KEY_DIALOG_ID = "together_dialog_id"
        }
    }
