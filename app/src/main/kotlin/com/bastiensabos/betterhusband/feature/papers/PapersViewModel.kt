package com.bastiensabos.betterhusband.feature.papers

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.repository.PaperRepository
import com.bastiensabos.betterhusband.data.repository.PaperSuggestions
import com.bastiensabos.betterhusband.domain.PaperMath
import com.bastiensabos.betterhusband.domain.model.Paper
import com.bastiensabos.betterhusband.ui.component.UndoNotice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.Serializable
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Un papier et le nombre de jours avant son échéance (négatif : en retard). */
data class PaperRow(
    val paper: Paper,
    val daysUntil: Long,
)

/** La fiche d'un papier en cours d'écriture ; [id] vaut 0 pour un nouveau. Sérialisable pour [SavedStateHandle]. */
data class PaperEditorState(
    val id: Long = 0,
    val title: String = "",
    val dueOn: LocalDate? = null,
    val yearly: Boolean = false,
    val note: String = "",
) : Serializable {
    val canSave: Boolean get() = title.isNotBlank() && dueOn != null
    val isNew: Boolean get() = id == 0L
}

data class PapersUiState(
    /** `null` tant que la liste n'est pas lue. */
    val papers: List<PaperRow>? = null,
    /** Idées de papiers qui ne sont pas déjà notés. */
    val suggestions: List<String> = emptyList(),
    val editor: PaperEditorState? = null,
    val undo: UndoNotice? = null,
)

/** Papiers et échéances : noter la date limite, être prévenu, marquer réglé. */
@HiltViewModel
class PapersViewModel
    @Inject
    constructor(
        private val repository: PaperRepository,
        private val suggestions: PaperSuggestions,
        private val clock: Clock,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        // La fiche ouverte survit à la mort du processus : on ne perd pas une échéance à moitié saisie.
        private val editor = savedState.getStateFlow<PaperEditorState?>(KEY_EDITOR, null)
        private val undo = MutableStateFlow<UndoNotice?>(null)
        private val ideas by lazy { suggestions.suggestions() }

        /** Le papier tel qu'il était avant la dernière action, tant que « Annuler » est proposé. */
        private var previous: Paper? = null

        val uiState: StateFlow<PapersUiState> =
            combine(repository.observeAll(), editor, undo) { papers, open, notice ->
                val today = LocalDate.now(clock)
                val taken = papers.mapTo(mutableSetOf()) { it.title.lowercase() }
                PapersUiState(
                    papers = PaperMath.sorted(papers).map { PaperRow(it, PaperMath.daysUntil(it, today)) },
                    suggestions = ideas.filterNot { it.lowercase() in taken },
                    editor = open,
                    undo = notice,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PapersUiState())

        fun onNew(title: String = "") {
            savedState[KEY_EDITOR] = PaperEditorState(title = title)
        }

        fun onEdit(paper: Paper) {
            savedState[KEY_EDITOR] = PaperEditorState(paper.id, paper.title, paper.dueOn, paper.yearly, paper.note)
        }

        fun onEditorTitleChange(value: String) = updateEditor { it.copy(title = value.take(Paper.MAX_TITLE_LENGTH)) }

        fun onEditorDateChange(value: LocalDate?) = updateEditor { it.copy(dueOn = value) }

        fun onEditorYearlyChange(value: Boolean) = updateEditor { it.copy(yearly = value) }

        fun onEditorNoteChange(value: String) = updateEditor { it.copy(note = value.take(Paper.MAX_NOTE_LENGTH)) }

        fun onDismissEditor() {
            savedState[KEY_EDITOR] = null
        }

        fun onSaveEditor() {
            val state = editor.value ?: return
            val dueOn = state.dueOn ?: return
            if (!state.canSave) return
            onDismissEditor()
            viewModelScope.launch { repository.save(Paper(state.id, state.title, dueOn, state.yearly, state.note)) }
        }

        fun onDeleteEditor() {
            val state = editor.value ?: return
            onDismissEditor()
            val paper =
                uiState.value.papers
                    ?.firstOrNull { it.paper.id == state.id }
                    ?.paper ?: return
            previous = paper
            viewModelScope.launch { repository.delete(paper.id) }
            undo.value = UndoNotice(R.string.papers_deleted, paper.id)
        }

        fun onMarkHandled(paper: Paper) {
            previous = paper
            viewModelScope.launch { repository.markHandled(paper) }
            val message = if (paper.yearly) R.string.papers_handled_yearly else R.string.papers_handled
            undo.value = UndoNotice(message, paper.id)
        }

        fun onUndo() {
            val paper = previous ?: return
            previous = null
            undo.value = null
            viewModelScope.launch { repository.restore(paper) }
        }

        fun onUndoDismissed() {
            previous = null
            undo.value = null
        }

        private fun updateEditor(change: (PaperEditorState) -> PaperEditorState) {
            editor.value?.let { savedState[KEY_EDITOR] = change(it) }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val KEY_EDITOR = "paper_editor"
        }
    }
