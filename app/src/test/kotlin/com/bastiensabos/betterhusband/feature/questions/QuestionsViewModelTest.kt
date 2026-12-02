package com.bastiensabos.betterhusband.feature.questions

import androidx.lifecycle.SavedStateHandle
import com.bastiensabos.betterhusband.data.repository.QuestionBank
import com.bastiensabos.betterhusband.domain.QuestionTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class QuestionsViewModelTest {
    private val bank =
        object : QuestionBank {
            override fun questions(theme: QuestionTheme): List<String> =
                when (theme) {
                    QuestionTheme.FUTURE -> emptyList()
                    else -> (1..3).map { "${theme.name} $it" }
                }
        }

    private val savedState = SavedStateHandle(mapOf("questions_seed" to 1L))

    @Test
    fun `starts with a light question`() {
        val state = QuestionsViewModel(bank, savedState).uiState.value

        assertThat(state.theme).isEqualTo(QuestionTheme.LIGHT)
        assertThat(state.question).startsWith("LIGHT")
        assertThat(state.number).isEqualTo(1)
        assertThat(state.total).isEqualTo(3)
    }

    @Test
    fun `next goes through every question before starting over`() {
        val viewModel = QuestionsViewModel(bank, savedState)
        val seen = mutableListOf(viewModel.uiState.value.question)

        repeat(2) {
            viewModel.onNext()
            seen += viewModel.uiState.value.question
        }
        viewModel.onNext()

        assertThat(seen).containsExactly("LIGHT 1", "LIGHT 2", "LIGHT 3")
        assertThat(viewModel.uiState.value.number).isEqualTo(1)
        assertThat(viewModel.uiState.value.question).isEqualTo(seen.first())
    }

    @Test
    fun `previous comes back to the question before`() {
        val viewModel = QuestionsViewModel(bank, savedState)
        val first = viewModel.uiState.value.question

        viewModel.onNext()
        viewModel.onPrevious()

        assertThat(viewModel.uiState.value.question).isEqualTo(first)
    }

    @Test
    fun `a new theme starts at its first question, a known one where it was left`() {
        val viewModel = QuestionsViewModel(bank, savedState)
        viewModel.onNext()

        viewModel.onThemeChange(QuestionTheme.US)
        assertThat(viewModel.uiState.value.question).startsWith("US")
        assertThat(viewModel.uiState.value.number).isEqualTo(1)

        viewModel.onThemeChange(QuestionTheme.LIGHT)
        assertThat(viewModel.uiState.value.number).isEqualTo(2)
    }

    @Test
    fun `previous does nothing on the first question`() {
        val viewModel = QuestionsViewModel(bank, savedState)
        val first = viewModel.uiState.value

        viewModel.onPrevious()

        assertThat(viewModel.uiState.value).isEqualTo(first)
    }

    @Test
    fun `a theme without questions shows none`() {
        val viewModel = QuestionsViewModel(bank, savedState)

        viewModel.onThemeChange(QuestionTheme.FUTURE)

        assertThat(viewModel.uiState.value.question).isNull()
    }

    @Test
    fun `the same question comes back after the process dies`() {
        val viewModel = QuestionsViewModel(bank, savedState)
        viewModel.onThemeChange(QuestionTheme.DEEP)
        viewModel.onNext()
        val shown = viewModel.uiState.value

        val restored = QuestionsViewModel(bank, savedState).uiState.value

        assertThat(restored).isEqualTo(shown)
    }
}
