package com.bastiensabos.betterhusband.feature.talks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.repository.TalkPrepRepository
import com.bastiensabos.betterhusband.domain.model.TalkPrep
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
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/** Les cinq questions de la fiche, dans l'ordre où l'écran les pose. */
enum class TalkField {
    TOPIC,
    FEELING,
    NEED,
    REQUEST,
    MOMENT,
}

/** Fiche en cours d'écriture. [id] = 0 : nouvelle fiche. */
data class TalkEditorState(
    val id: Long = 0,
    val answers: Map<TalkField, String> = emptyMap(),
    val done: Boolean = false,
    val createdAt: Instant = Instant.EPOCH,
) {
    fun answer(field: TalkField): String = answers[field].orEmpty()

    val isNew: Boolean get() = id == 0L

    /** Le sujet suffit : on peut revenir compléter le reste plus tard. */
    val canSave: Boolean get() = answer(TalkField.TOPIC).isNotBlank()
}

data class TalksUiState(
    /** `null` tant que la liste n'est pas lue. */
    val talks: List<TalkPrep>? = null,
    val editor: TalkEditorState? = null,
    val undo: UndoNotice? = null,
    /** Pour n'écrire l'année d'une fiche que si elle n'est pas celle d'aujourd'hui. */
    val currentYear: Int = 0,
)

/** « Préparer une discussion » : la liste des fiches, et la fiche ouverte quand on en écrit une. */
@HiltViewModel
class TalksViewModel
    @Inject
    constructor(
        private val repository: TalkPrepRepository,
        private val savedState: SavedStateHandle,
        private val clock: Clock,
    ) : ViewModel() {
        private val editor = MutableStateFlow<TalkEditorState?>(null)
        private val undo = MutableStateFlow<UndoNotice?>(null)

        /** La fiche telle qu'enregistrée à son ouverture : rendue par « Annuler », et gardée si le sujet est effacé. */
        private var original: TalkPrep? = null

        /** La dernière fiche supprimée, tant que « Annuler » est proposé. */
        private var deleted: TalkPrep? = null

        val uiState: StateFlow<TalksUiState> =
            combine(repository.observeAll(), editor, undo) { talks, open, notice ->
                TalksUiState(talks, open, notice, LocalDate.now(clock).year)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TalksUiState())

        init {
            // Seul l'identifiant de la fiche ouverte passe par l'état sauvegardé : le texte, intime, ne quitte pas la base
            // chiffrée. Ce qui était écrit y a été enregistré au passage en arrière-plan ([onLeaveForeground]).
            if (savedState.get<Boolean>(KEY_OPEN) == true) {
                val id = savedState.get<Long>(KEY_ID) ?: 0L
                if (id == 0L) {
                    onNew()
                } else {
                    viewModelScope.launch {
                        repository
                            .observeAll()
                            .first()
                            .firstOrNull { it.id == id }
                            ?.let(::onOpen)
                    }
                }
            }
        }

        fun onNew() {
            original = null
            setEditor(TalkEditorState())
        }

        fun onOpen(prep: TalkPrep) {
            original = prep
            setEditor(
                TalkEditorState(
                    id = prep.id,
                    answers =
                        mapOf(
                            TalkField.TOPIC to prep.topic,
                            TalkField.FEELING to prep.feeling,
                            TalkField.NEED to prep.need,
                            TalkField.REQUEST to prep.request,
                            TalkField.MOMENT to prep.moment,
                        ),
                    done = prep.done,
                    createdAt = prep.createdAt,
                ),
            )
        }

        fun onAnswerChange(
            field: TalkField,
            value: String,
        ) {
            val limit = if (field == TalkField.TOPIC) MAX_TOPIC_LENGTH else MAX_ANSWER_LENGTH
            editor.update { it?.copy(answers = it.answers + (field to value.take(limit))) }
        }

        fun onDoneChange(done: Boolean) = editor.update { it?.copy(done = done) }

        /**
         * Retour depuis la fiche : elle s'enregistre si elle a un sujet. Une fiche existante dont on a effacé le sujet garde
         * l'ancien plutôt que de perdre le reste ; une nouvelle fiche vide se referme sans rien créer.
         */
        fun onClose() {
            val current = editor.value ?: return
            val previous = original
            when {
                current.canSave -> onSave()
                previous != null -> save(current.withAnswer(TalkField.TOPIC, previous.topic))
                else -> setEditor(null)
            }
        }

        fun onSave() {
            val current = editor.value ?: return
            if (current.canSave) save(current)
        }

        /** L'appli passe en arrière-plan, fiche ouverte : on enregistre sans la fermer, pour ne rien perdre si Android ferme l'appli. */
        fun onLeaveForeground() {
            val current = editor.value ?: return
            if (!current.canSave) return
            viewModelScope.launch {
                val id = repository.save(current.toTalkPrep()) ?: return@launch
                if (current.isNew) {
                    original = current.toTalkPrep().copy(id = id, createdAt = Instant.now(clock))
                    editor.update { it?.copy(id = id, createdAt = original?.createdAt ?: it.createdAt) }
                    savedState[KEY_ID] = id
                }
            }
        }

        /** Supprime tout de suite la fiche enregistrée, et la garde le temps du bandeau « Annuler ». */
        fun onDelete() {
            val current = editor.value ?: return
            setEditor(null)
            if (current.isNew) return
            deleted = original
            original = null
            viewModelScope.launch { repository.delete(current.id) }
            undo.value = UndoNotice(R.string.talks_deleted, current.id)
        }

        fun onUndo() {
            val prep = deleted ?: return
            deleted = null
            undo.value = null
            viewModelScope.launch { repository.restore(prep) }
        }

        fun onUndoDismissed() {
            deleted = null
            undo.value = null
        }

        private fun save(state: TalkEditorState) {
            // La fiche se ferme tout de suite : un double appui n'en crée pas deux.
            setEditor(null)
            original = null
            viewModelScope.launch { repository.save(state.toTalkPrep()) }
        }

        private fun setEditor(value: TalkEditorState?) {
            editor.value = value
            savedState[KEY_OPEN] = value != null
            savedState[KEY_ID] = value?.id
        }

        private fun TalkEditorState.withAnswer(
            field: TalkField,
            value: String,
        ) = copy(answers = answers + (field to value))

        private fun TalkEditorState.toTalkPrep() =
            TalkPrep(
                id = id,
                topic = answer(TalkField.TOPIC),
                feeling = answer(TalkField.FEELING),
                need = answer(TalkField.NEED),
                request = answer(TalkField.REQUEST),
                moment = answer(TalkField.MOMENT),
                createdAt = createdAt,
                done = done,
            )

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val MAX_TOPIC_LENGTH = 120
            const val MAX_ANSWER_LENGTH = 1_000
            const val KEY_OPEN = "talk_editor_open"
            const val KEY_ID = "talk_editor_id"
        }
    }
