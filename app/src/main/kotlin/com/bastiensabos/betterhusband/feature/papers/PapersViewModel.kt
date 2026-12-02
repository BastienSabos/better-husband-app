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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Un papier et le nombre de jours avant son échéance (négatif : en retard). */
data class PaperRow(
    val paper: Paper,
    val daysUntil: Long,
)

/** La fiche d'un papier en cours d'écriture ; [id] vaut 0 pour un nouveau. */
data class PaperEditorState(
    val id: Long = 0,
    val title: String = "",
    val dueOn: LocalDate? = null,
    val yearly: Boolean = false,
    val note: String = "",
) {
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
        // Seuls l'ouverture, l'identifiant, la date et le rythme de la fiche passent par l'état sauvegardé : le titre et
        // la note (parfois de santé) ne quittent pas la base chiffrée, comme pour les discussions préparées.
        private val open = savedState.getStateFlow(KEY_OPEN, false)
        private val openId = savedState.getStateFlow(KEY_ID, 0L)
        private val dueEpochDay = savedState.getStateFlow<Long?>(KEY_DUE, null)
        private val yearly = savedState.getStateFlow(KEY_YEARLY, false)
        private val texts = MutableStateFlow(EditorTexts())
        private val undo = MutableStateFlow<UndoNotice?>(null)
        private val ideas by lazy { suggestions.suggestions() }
        private var undoCount = 0L

        /** Le papier tel qu'il était avant la dernière action, tant que « Annuler » est proposé. */
        private var previous: Paper? = null

        private val editor =
            combine(open, openId, dueEpochDay, yearly, texts) { isOpen, id, due, everyYear, text ->
                if (isOpen) PaperEditorState(id, text.title, due?.let(LocalDate::ofEpochDay), everyYear, text.note) else null
            }

        val uiState: StateFlow<PapersUiState> =
            combine(repository.observeAll(), editor, undo) { papers, sheet, notice ->
                val today = LocalDate.now(clock)
                val taken = papers.mapTo(mutableSetOf()) { it.title.lowercase() }
                PapersUiState(
                    papers = PaperMath.sorted(papers).map { PaperRow(it, PaperMath.daysUntil(it, today)) },
                    suggestions = ideas.filterNot { it.lowercase() in taken },
                    editor = sheet,
                    undo = notice,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PapersUiState())

        init {
            // Après la mort du processus, une fiche existante relit son titre et sa note dans la base.
            if (open.value && openId.value != 0L) {
                viewModelScope.launch {
                    repository.observeAll().first().firstOrNull { it.id == openId.value }?.let {
                        texts.value = EditorTexts(it.title, it.note)
                    }
                }
            }
        }

        fun onNew(title: String = "") = openEditor(PaperEditorState(title = title))

        fun onEdit(paper: Paper) = openEditor(PaperEditorState(paper.id, paper.title, paper.dueOn, paper.yearly, paper.note))

        fun onEditorTitleChange(value: String) = texts.update { it.copy(title = value.take(Paper.MAX_TITLE_LENGTH)) }

        fun onEditorDateChange(value: LocalDate?) {
            savedState[KEY_DUE] = value?.toEpochDay()
        }

        fun onEditorYearlyChange(value: Boolean) {
            savedState[KEY_YEARLY] = value
        }

        fun onEditorNoteChange(value: String) = texts.update { it.copy(note = value.take(Paper.MAX_NOTE_LENGTH)) }

        fun onDismissEditor() {
            savedState[KEY_OPEN] = false
            texts.value = EditorTexts()
        }

        fun onSaveEditor() {
            val state = currentEditor() ?: return
            val dueOn = state.dueOn ?: return
            if (!state.canSave) return
            onDismissEditor()
            viewModelScope.launch { repository.save(Paper(state.id, state.title, dueOn, state.yearly, state.note)) }
        }

        fun onDeleteEditor() {
            val id = openId.value
            if (!open.value || id == 0L) return
            onDismissEditor()
            viewModelScope.launch {
                previous = repository.observeAll().first().firstOrNull { it.id == id }
                repository.delete(id)
                showUndo(R.string.papers_deleted)
            }
        }

        fun onMarkHandled(paper: Paper) {
            previous = paper
            viewModelScope.launch { repository.markHandled(paper, LocalDate.now(clock)) }
            showUndo(if (paper.yearly) R.string.papers_handled_yearly else R.string.papers_handled)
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

        private fun openEditor(state: PaperEditorState) {
            texts.value = EditorTexts(state.title, state.note)
            savedState[KEY_ID] = state.id
            savedState[KEY_DUE] = state.dueOn?.toEpochDay()
            savedState[KEY_YEARLY] = state.yearly
            savedState[KEY_OPEN] = true
        }

        private fun currentEditor(): PaperEditorState? {
            if (!open.value) return null
            val text = texts.value
            return PaperEditorState(openId.value, text.title, dueEpochDay.value?.let(LocalDate::ofEpochDay), yearly.value, text.note)
        }

        // Une clé neuve à chaque action : régler deux fois de suite le même papier relance bien le bandeau.
        private fun showUndo(message: Int) {
            undo.value = UndoNotice(message, ++undoCount)
        }

        private data class EditorTexts(
            val title: String = "",
            val note: String = "",
        )

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val KEY_OPEN = "paper_editor_open"
            const val KEY_ID = "paper_editor_id"
            const val KEY_DUE = "paper_editor_due"
            const val KEY_YEARLY = "paper_editor_yearly"
        }
    }
