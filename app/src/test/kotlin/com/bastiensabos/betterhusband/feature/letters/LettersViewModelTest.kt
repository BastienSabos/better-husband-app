package com.bastiensabos.betterhusband.feature.letters

import androidx.lifecycle.SavedStateHandle
import com.bastiensabos.betterhusband.data.repository.FakeLetterRepository
import com.bastiensabos.betterhusband.data.repository.LetterPrompts
import com.bastiensabos.betterhusband.domain.model.Letter
import com.bastiensabos.betterhusband.testutil.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class LettersViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2027, 1, 20)
    private val clock = Clock.fixed(Instant.parse("2027-01-20T09:00:00Z"), ZoneOffset.UTC)
    private val letters = FakeLetterRepository()
    private val prompts =
        object : LetterPrompts {
            override fun all() = listOf("Piste A", "Piste B")
        }

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) = LettersViewModel(letters, prompts, clock, savedState)

    private fun TestScope.collect(viewModel: LettersViewModel) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
    }

    @Test
    fun `a letter is written, sealed for a year by default, and only its date shows`() =
        runTest {
            val viewModel = viewModel()
            collect(viewModel)

            viewModel.onCompose()
            advanceUntilIdle()
            val draft = viewModel.uiState.value.draft
            assertThat(draft?.openOn).isEqualTo(today.plusYears(1))
            assertThat(draft?.prompt).isNotNull()
            assertThat(draft?.canSeal).isFalse()

            viewModel.onBodyChange("Pour nos dix ans")
            viewModel.onSeal()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertThat(state.draft).isNull()
            assertThat(state.letters?.single()?.status).isEqualTo(LetterStatus.SEALED)
            assertThat(
                letters.state.value
                    .single()
                    .openOn,
            ).isEqualTo(today.plusYears(1))
        }

    @Test
    fun `presets and the picker set the opening date, and today cannot be chosen`() =
        runTest {
            val viewModel = viewModel()
            collect(viewModel)
            viewModel.onCompose()
            viewModel.onBodyChange("Un mot")

            viewModel.onPreset(1)
            advanceUntilIdle()
            assertThat(
                viewModel.uiState.value.draft
                    ?.openOn,
            ).isEqualTo(today.plusMonths(1))

            viewModel.onOpenOnChange(today)
            advanceUntilIdle()
            assertThat(
                viewModel.uiState.value.draft
                    ?.canSeal,
            ).isFalse()
            viewModel.onSeal()
            advanceUntilIdle()
            assertThat(letters.state.value).isEmpty()
        }

    @Test
    fun `the text is never kept in the saved state, only the editor and its date`() =
        runTest {
            val savedState = SavedStateHandle()
            val viewModel = viewModel(savedState)
            collect(viewModel)
            viewModel.onCompose()
            viewModel.onBodyChange("Quelque chose de très intime")
            advanceUntilIdle()

            val saved = savedState.keys().map { savedState.get<Any?>(it).toString() }
            assertThat(saved.none { "intime" in it }).isTrue()
            val restored = viewModel(savedState)
            collect(restored)
            assertThat(
                restored.uiState.value.draft
                    ?.openOn,
            ).isEqualTo(today.plusYears(1))
        }

    @Test
    fun `a letter opens only on its day, and a deleted one can come back`() =
        runTest {
            val ready = Letter(1, "Pour aujourd'hui", today.minusYears(1), today)
            val sealed = Letter(2, "Pour plus tard", today, today.plusDays(3))
            letters.state.value = listOf(ready, sealed)
            val viewModel = viewModel()
            collect(viewModel)

            viewModel.onOpen(sealed)
            viewModel.onOpen(ready)
            advanceUntilIdle()
            assertThat(
                letters.state.value
                    .first { it.id == 2L }
                    .openedOn,
            ).isNull()
            assertThat(
                letters.state.value
                    .first { it.id == 1L }
                    .openedOn,
            ).isEqualTo(today)

            viewModel.onDelete(sealed)
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.undo).isNotNull()
            viewModel.onUndo()
            advanceUntilIdle()
            assertThat(letters.state.value.map { it.id }).contains(2L)
        }
}
