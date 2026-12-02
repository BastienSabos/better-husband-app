package com.bastiensabos.betterhusband.feature.questions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.bastiensabos.betterhusband.data.repository.QuestionBank
import com.bastiensabos.betterhusband.domain.QuestionDeck
import com.bastiensabos.betterhusband.domain.QuestionTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import kotlin.random.Random

data class QuestionsUiState(
    val theme: QuestionTheme = QuestionTheme.LIGHT,
    /** `null` si le thème n'a encore aucune question. */
    val question: String? = null,
    /** Rang de la question dans le paquet (1 pour la première), pour sentir qu'on avance sans compter de points. */
    val number: Int = 1,
    val total: Int = 0,
)

/**
 * Une question à la fois, tirée d'un paquet mélangé. Thème, position et mélange survivent à la mort du processus :
 * on retrouve la question qu'on était en train de poser.
 */
@HiltViewModel
class QuestionsViewModel
    @Inject
    constructor(
        private val bank: QuestionBank,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val seed: Long = savedState[KEY_SEED] ?: Random.nextLong().also { savedState[KEY_SEED] = it }

        private val state =
            MutableStateFlow(
                (
                    savedState.get<String>(KEY_THEME)?.let { name -> QuestionTheme.entries.firstOrNull { it.name == name } }
                        ?: QuestionTheme.LIGHT
                ).let { theme -> build(theme, positionOf(theme)) },
            )

        val uiState: StateFlow<QuestionsUiState> = state.asStateFlow()

        /** Revenir à un thème reprend là où on l'avait laissé : on ne revoit pas sa première question. */
        fun onThemeChange(theme: QuestionTheme) = show(theme, positionOf(theme))

        fun onNext() = show(state.value.theme, position = state.value.number)

        /** Sans effet sur la première question : rien ne précède. */
        fun onPrevious() {
            if (state.value.number > 1) show(state.value.theme, position = state.value.number - 2)
        }

        private fun positionOf(theme: QuestionTheme): Int = savedState[KEY_POSITION + theme.name] ?: 0

        private fun show(
            theme: QuestionTheme,
            position: Int,
        ) {
            savedState[KEY_THEME] = theme.name
            savedState[KEY_POSITION + theme.name] = position
            state.value = build(theme, position)
        }

        private fun build(
            theme: QuestionTheme,
            position: Int,
        ): QuestionsUiState {
            val questions = bank.questions(theme)
            if (questions.isEmpty()) return QuestionsUiState(theme = theme)
            val wrapped = position.mod(questions.size)
            // Chaque thème a son propre mélange, dérivé du même tirage.
            val index = QuestionDeck.indexAt(questions.size, seed + theme.ordinal, wrapped) ?: 0
            return QuestionsUiState(theme = theme, question = questions[index], number = wrapped + 1, total = questions.size)
        }

        private companion object {
            const val KEY_SEED = "questions_seed"
            const val KEY_THEME = "questions_theme"
            const val KEY_POSITION = "questions_position_"
        }
    }
