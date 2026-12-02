package com.bastiensabos.betterhusband.feature.rituals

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
    ) : ViewModel() {
        private val local = MutableStateFlow(RitualsUiState())

        /** Le dernier rituel supprimé, tant que « Annuler » est proposé. */
        private var deleted: Ritual? = null

        val uiState: StateFlow<RitualsUiState> =
            combine(repository.observeAll(), local) { rituals, state ->
                val taken = rituals.mapTo(mutableSetOf()) { it.title.lowercase() }
                state.copy(
                    rituals = RitualMath.sorted(rituals),
                    suggestions = suggestions.suggestions(state.draftRhythm).filterNot { it.lowercase() in taken },
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), RitualsUiState())

        fun onDraftChange(value: String) = local.update { it.copy(draft = value.take(MAX_TITLE_LENGTH)) }

        fun onDraftRhythmChange(value: RitualRhythm) = local.update { it.copy(draftRhythm = value) }

        fun onAdd() {
            val state = local.value
            if (!state.canAdd) return
            // Le champ est vidé tout de suite : un double appui n'ajoute pas deux fois le même rituel.
            local.update { it.copy(draft = "") }
            add(state.draft, state.draftRhythm)
        }

        fun onAddSuggestion(title: String) = add(title, local.value.draftRhythm)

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
            const val MAX_TITLE_LENGTH = 120
        }
    }
