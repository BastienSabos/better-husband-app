package com.bastiensabos.betterhusband.feature.rituals

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.repository.RitualRepository
import com.bastiensabos.betterhusband.data.repository.RitualSuggestions
import com.bastiensabos.betterhusband.domain.RitualMath
import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.domain.model.RitualRhythm
import com.bastiensabos.betterhusband.ui.component.UndoNotice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class RitualsUiState(
    /** `null` tant que la liste n'est pas lue. */
    val rituals: List<Ritual>? = null,
    val draft: String = "",
    val draftRhythm: RitualRhythm = RitualRhythm.DAILY,
    /** Idées du rythme choisi qui ne sont pas déjà des rituels. */
    val suggestions: List<String> = emptyList(),
    val undo: UndoNotice? = null,
) {
    val canAdd: Boolean get() = draft.isNotBlank()
}

/** Choisir ses rituels : en écrire un, ou en prendre un parmi les idées. */
@HiltViewModel
class RitualsViewModel
    @Inject
    constructor(
        private val repository: RitualRepository,
        private val suggestions: RitualSuggestions,
        private val clock: Clock,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val local = MutableStateFlow(RitualsUiState())

        // La saisie en cours survit à la mort du processus ; le reste se relit dans la base.
        private val draft = savedState.getStateFlow(KEY_DRAFT, "")
        private val draftRhythm = savedState.getStateFlow(KEY_RHYTHM, RitualRhythm.DAILY.name)

        /** Le dernier rituel supprimé, tant que « Annuler » est proposé. */
        private var deleted: Ritual? = null

        val uiState: StateFlow<RitualsUiState> =
            combine(repository.observeAll(), local, draft, draftRhythm) { rituals, state, text, rhythmName ->
                val rhythm = RitualRhythm.entries.firstOrNull { it.name == rhythmName } ?: RitualRhythm.DAILY
                val taken = rituals.mapTo(mutableSetOf()) { it.title.lowercase() }
                state.copy(
                    rituals = RitualMath.sorted(rituals),
                    draft = text,
                    draftRhythm = rhythm,
                    suggestions = suggestions.suggestions(rhythm).filterNot { it.lowercase() in taken },
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), RitualsUiState())

        fun onDraftChange(value: String) {
            savedState[KEY_DRAFT] = value.take(Ritual.MAX_TITLE_LENGTH)
        }

        fun onDraftRhythmChange(value: RitualRhythm) {
            savedState[KEY_RHYTHM] = value.name
        }

        fun onAdd() {
            val text = draft.value
            if (text.isBlank()) return
            // Le champ est vidé tout de suite ; le dépôt ignore de toute façon un titre déjà présent.
            savedState[KEY_DRAFT] = ""
            add(text, currentRhythm())
        }

        fun onAddSuggestion(title: String) = add(title, currentRhythm())

        private fun currentRhythm(): RitualRhythm = RitualRhythm.entries.firstOrNull { it.name == draftRhythm.value } ?: RitualRhythm.DAILY

        fun onDelete(ritual: Ritual) {
            deleted = ritual
            viewModelScope.launch { repository.delete(ritual.id) }
            local.update { it.copy(undo = UndoNotice(R.string.rituals_deleted, ritual.id)) }
        }

        fun onUndo() {
            val ritual = deleted ?: return
            deleted = null
            local.update { it.copy(undo = null) }
            viewModelScope.launch { repository.restore(ritual) }
        }

        fun onUndoDismissed() {
            deleted = null
            local.update { it.copy(undo = null) }
        }

        private fun add(
            title: String,
            rhythm: RitualRhythm,
        ) {
            viewModelScope.launch { repository.add(title, rhythm, LocalDate.now(clock)) }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val KEY_DRAFT = "ritual_draft"
            const val KEY_RHYTHM = "ritual_draft_rhythm"
        }
    }
