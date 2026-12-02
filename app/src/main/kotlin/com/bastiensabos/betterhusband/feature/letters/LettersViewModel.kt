package com.bastiensabos.betterhusband.feature.letters

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.repository.LetterPrompts
import com.bastiensabos.betterhusband.data.repository.LetterRepository
import com.bastiensabos.betterhusband.domain.LetterMath
import com.bastiensabos.betterhusband.domain.model.Letter
import com.bastiensabos.betterhusband.ui.component.UndoNotice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

enum class LetterStatus { SEALED, READY, OPENED }

data class LetterRow(
    val letter: Letter,
    val status: LetterStatus,
)

/** La lettre en cours d'écriture. */
data class LetterDraft(
    val body: String = "",
    val openOn: LocalDate? = null,
    /** Une piste pour commencer, `null` si la banque est vide. */
    val prompt: String? = null,
    /** Le jour d'écriture : une date d'ouverture doit venir après. */
    val today: LocalDate,
) {
    val canSeal: Boolean get() = body.isNotBlank() && openOn != null && LetterMath.isValidOpenOn(openOn, today)
}

data class LettersUiState(
    /** `null` tant que la liste n'est pas lue. */
    val letters: List<LetterRow>? = null,
    val draft: LetterDraft? = null,
    val undo: UndoNotice? = null,
)

/**
 * Lettres pour plus tard : on écrit aujourd'hui, la lettre reste scellée jusqu'à sa date, puis on l'ouvre. L'appli ne
 * l'envoie jamais à personne.
 */
@HiltViewModel
class LettersViewModel
    @Inject
    constructor(
        private val repository: LetterRepository,
        private val prompts: LetterPrompts,
        private val clock: Clock,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        // Seuls l'ouverture de l'éditeur, la date choisie et la piste passent par l'état sauvegardé : le texte de la
        // lettre, intime, reste en mémoire puis dans la base chiffrée.
        private val composing = savedState.getStateFlow(KEY_COMPOSING, false)
        private val openOnEpochDay = savedState.getStateFlow<Long?>(KEY_OPEN_ON, null)
        private val promptIndex = savedState.getStateFlow(KEY_PROMPT, 0)
        private val body = MutableStateFlow("")
        private val undo = MutableStateFlow<UndoNotice?>(null)
        private val promptBank by lazy { prompts.all() }
        private var undoCount = 0L

        /** La dernière lettre supprimée, tant que « Annuler » est proposé. */
        private var deleted: Letter? = null

        private val draft =
            combine(composing, openOnEpochDay, promptIndex, body) { isComposing, openOn, index, text ->
                if (!isComposing) {
                    null
                } else {
                    LetterDraft(
                        body = text,
                        openOn = openOn?.let(LocalDate::ofEpochDay),
                        prompt = promptBank.takeIf { it.isNotEmpty() }?.let { it[index.mod(it.size)] },
                        today = LocalDate.now(clock),
                    )
                }
            }

        val uiState: StateFlow<LettersUiState> =
            combine(repository.observeAll(), draft, undo) { letters, currentDraft, undoNotice ->
                val today = LocalDate.now(clock)
                LettersUiState(
                    letters = LetterMath.sorted(letters, today).map { LetterRow(it, statusOf(it, today)) },
                    draft = currentDraft,
                    undo = undoNotice,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LettersUiState())

        fun onCompose() {
            body.value = ""
            savedState[KEY_OPEN_ON] = LetterMath.defaultOpenOn(LocalDate.now(clock)).toEpochDay()
            savedState[KEY_PROMPT] = LocalDate.now(clock).toEpochDay().toInt()
            savedState[KEY_COMPOSING] = true
        }

        fun onCancelCompose() {
            body.value = ""
            savedState[KEY_COMPOSING] = false
        }

        fun onBodyChange(value: String) {
            body.value = value.take(Letter.MAX_BODY_LENGTH)
        }

        fun onOpenOnChange(date: LocalDate?) {
            savedState[KEY_OPEN_ON] = date?.toEpochDay()
        }

        /** Choix rapide : dans [months] mois. */
        fun onPreset(months: Long) = onOpenOnChange(LocalDate.now(clock).plusMonths(months))

        fun onOtherPrompt() {
            savedState[KEY_PROMPT] = promptIndex.value + 1
        }

        fun onSeal() {
            val openOn = openOnEpochDay.value?.let(LocalDate::ofEpochDay) ?: return
            val text = body.value
            val today = LocalDate.now(clock)
            if (text.isBlank() || !LetterMath.isValidOpenOn(openOn, today)) return
            // L'éditeur ne se ferme qu'une fois la lettre écrite en base : rien ne se perd si l'écriture échoue.
            viewModelScope.launch {
                if (repository.add(text, today, openOn) != null) {
                    body.value = ""
                    savedState[KEY_COMPOSING] = false
                }
            }
        }

        /** N'ouvre qu'une lettre arrivée à sa date. */
        fun onOpen(letter: Letter) {
            val today = LocalDate.now(clock)
            if (!LetterMath.isReady(letter, today)) return
            viewModelScope.launch { repository.markOpened(letter.id, today) }
        }

        fun onDelete(letter: Letter) {
            deleted = letter
            viewModelScope.launch { repository.delete(letter.id) }
            undo.value = UndoNotice(R.string.letters_deleted, ++undoCount)
        }

        fun onUndo() {
            val letter = deleted ?: return
            deleted = null
            undo.value = null
            viewModelScope.launch { repository.restore(letter) }
        }

        fun onUndoDismissed() {
            deleted = null
            undo.value = null
        }

        private fun statusOf(
            letter: Letter,
            today: LocalDate,
        ): LetterStatus =
            when {
                letter.openedOn != null -> LetterStatus.OPENED
                LetterMath.isReady(letter, today) -> LetterStatus.READY
                else -> LetterStatus.SEALED
            }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val KEY_COMPOSING = "letter_composing"
            const val KEY_OPEN_ON = "letter_open_on"
            const val KEY_PROMPT = "letter_prompt"
        }
    }
