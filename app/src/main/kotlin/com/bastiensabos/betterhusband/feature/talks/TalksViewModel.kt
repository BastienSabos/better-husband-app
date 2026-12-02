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
import java.time.Instant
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
)

/** « Préparer une discussion » : la liste des fiches, et la fiche ouverte quand on en écrit une. */
@HiltViewModel
class TalksViewModel
    @Inject
    constructor(
        private val repository: TalkPrepRepository,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        // La fiche ouverte survit à la mort du processus : on ne perd pas ce qu'on a mis du temps à formuler.
        private val editor = MutableStateFlow(restoreEditor())
        private val undo = MutableStateFlow<UndoNotice?>(null)

        /** La dernière fiche supprimée, tant que « Annuler » est proposé. */
        private var deleted: TalkPrep? = null

        val uiState: StateFlow<TalksUiState> =
            combine(repository.observeAll(), editor, undo) { talks, open, notice -> TalksUiState(talks, open, notice) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TalksUiState(editor = editor.value))

        fun onNew() = setEditor(TalkEditorState())

        fun onOpen(prep: TalkPrep) =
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

        fun onAnswerChange(
            field: TalkField,
            value: String,
        ) {
            val current = editor.value ?: return
            val limit = if (field == TalkField.TOPIC) MAX_TOPIC_LENGTH else MAX_ANSWER_LENGTH
            setEditor(current.copy(answers = current.answers + (field to value.take(limit))))
        }

        fun onDoneChange(done: Boolean) {
            val current = editor.value ?: return
            setEditor(current.copy(done = done))
        }

        /** Retour depuis la fiche : elle s'enregistre si elle a un sujet, sinon elle se referme sans rien créer. */
        fun onClose() {
            val current = editor.value ?: return
            if (current.canSave) onSave() else setEditor(null)
        }

        fun onSave() {
            val current = editor.value ?: return
            if (!current.canSave) return
            // La fiche se ferme tout de suite : un double appui n'en crée pas deux.
            setEditor(null)
            viewModelScope.launch { repository.save(current.toTalkPrep()) }
        }

        /** Supprime tout de suite, et garde la fiche le temps du bandeau « Annuler ». */
        fun onDelete() {
            val current = editor.value ?: return
            setEditor(null)
            if (current.isNew) return
            viewModelScope.launch {
                // On rendra la fiche telle qu'enregistrée, pas les retouches abandonnées avec la suppression.
                deleted = repository.observeAll().first().firstOrNull { it.id == current.id }
                repository.delete(current.id)
                undo.value = UndoNotice(R.string.talks_deleted, current.id)
            }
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

        private fun setEditor(value: TalkEditorState?) {
            editor.update { value }
            savedState[KEY_OPEN] = value != null
            savedState[KEY_ID] = value?.id
            savedState[KEY_DONE] = value?.done
            savedState[KEY_CREATED] = value?.createdAt?.toEpochMilli()
            TalkField.entries.forEach { savedState[KEY_ANSWER + it.name] = value?.answer(it) }
        }

        private fun restoreEditor(): TalkEditorState? {
            if (savedState.get<Boolean>(KEY_OPEN) != true) return null
            return TalkEditorState(
                id = savedState.get<Long>(KEY_ID) ?: 0,
                answers = TalkField.entries.associateWith { savedState.get<String>(KEY_ANSWER + it.name).orEmpty() },
                done = savedState.get<Boolean>(KEY_DONE) ?: false,
                createdAt = Instant.ofEpochMilli(savedState.get<Long>(KEY_CREATED) ?: 0),
            )
        }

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
            const val KEY_DONE = "talk_editor_done"
            const val KEY_CREATED = "talk_editor_created"
            const val KEY_ANSWER = "talk_editor_"
        }
    }
