package com.bastiensabos.betterhusband.feature.together

import androidx.lifecycle.SavedStateHandle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.repository.FakeTogetherRepository
import com.bastiensabos.betterhusband.data.repository.TogetherSuggestions
import com.bastiensabos.betterhusband.domain.model.TogetherItem
import com.bastiensabos.betterhusband.testutil.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class TogetherViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2027, 1, 20)
    private val clock = Clock.fixed(Instant.parse("2027-01-20T09:00:00Z"), ZoneOffset.UTC)
    private val savedState = SavedStateHandle()
    private val repository =
        FakeTogetherRepository(
            listOf(
                TogetherItem(1, "Voir la mer en hiver", today.minusDays(30)),
                TogetherItem(2, "Faire du kayak", today.minusDays(30), doneOn = today.minusDays(10), memory = "On a chaviré."),
                TogetherItem(3, "Danser à une guinguette", today.minusDays(30), doneOn = today.minusDays(2)),
            ),
        )
    private val suggestions =
        object : TogetherSuggestions {
            override fun suggestions(): List<String> = listOf("Voir la mer en hiver", "Dormir sous la tente")
        }

    // Créé au premier usage, donc après MainDispatcherRule : sinon viewModelScope part sur un autre Main.
    private val viewModel by lazy { TogetherViewModel(repository, suggestions, clock, savedState) }

    private fun TestScope.collectState() {
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        advanceUntilIdle()
    }

    @Test
    fun `to do and done are split, the latest done first, and ideas already listed are not suggested`() =
        runTest {
            collectState()

            val state = viewModel.uiState.value
            assertThat(state.toDo?.map { it.id }).containsExactly(1L)
            assertThat(state.done.map { it.id }).containsExactly(3L, 2L).inOrder()
            assertThat(state.suggestions).containsExactly("Dormir sous la tente")
        }

    @Test
    fun `a written thing is added today and the field empties`() =
        runTest {
            collectState()

            viewModel.onDraftChange("Faire un road trip")
            viewModel.onAdd()
            advanceUntilIdle()

            assertThat(
                repository.state.value
                    .last()
                    .text,
            ).isEqualTo("Faire un road trip")
            assertThat(
                repository.state.value
                    .last()
                    .createdOn,
            ).isEqualTo(today)
            assertThat(viewModel.uiState.value.draft).isEmpty()
        }

    @Test
    fun `a double tap on an idea adds it once`() =
        runTest {
            collectState()

            viewModel.onAddSuggestion("Dormir sous la tente")
            viewModel.onAddSuggestion("Dormir sous la tente")
            advanceUntilIdle()

            assertThat(repository.state.value.count { it.text == "Dormir sous la tente" }).isEqualTo(1)
        }

    @Test
    fun `marking done saves today and the memory, and undo puts it back to do`() =
        runTest {
            collectState()
            val item =
                viewModel.uiState.value.toDo
                    .orEmpty()
                    .single()

            viewModel.onOpenDone(item)
            runCurrent()
            viewModel.onMemoryChange("Il faisait un froid de canard.")
            runCurrent()
            assertThat(
                viewModel.uiState.value.doneDialog
                    ?.memory,
            ).isEqualTo("Il faisait un froid de canard.")
            viewModel.onConfirmDone()
            advanceUntilIdle()

            val done = repository.state.value.first { it.id == item.id }
            assertThat(done.doneOn).isEqualTo(today)
            assertThat(done.memory).isEqualTo("Il faisait un froid de canard.")
            assertThat(viewModel.uiState.value.doneDialog).isNull()
            assertThat(
                viewModel.uiState.value.undo
                    ?.message,
            ).isEqualTo(R.string.together_marked_done)

            viewModel.onUndo()
            advanceUntilIdle()
            assertThat(repository.state.value.first { it.id == item.id }).isEqualTo(item)
        }

    @Test
    fun `cancelling the dialog changes nothing and forgets the memory`() =
        runTest {
            collectState()
            val item =
                viewModel.uiState.value.toDo
                    .orEmpty()
                    .single()

            viewModel.onOpenDone(item)
            viewModel.onMemoryChange("Brouillon")
            viewModel.onDismissDone()
            viewModel.onOpenDone(item)
            runCurrent()

            assertThat(
                viewModel.uiState.value.doneDialog
                    ?.memory,
            ).isEmpty()
            assertThat(
                repository.state.value
                    .first { it.id == item.id }
                    .doneOn,
            ).isNull()
        }

    @Test
    fun `the open dialog and the text being typed survive the process being killed`() =
        runTest {
            collectState()
            viewModel.onDraftChange("Faire un road trip")
            viewModel.onOpenDone(
                viewModel.uiState.value.toDo
                    .orEmpty()
                    .single(),
            )

            val recreated = TogetherViewModel(repository, suggestions, clock, savedState)
            backgroundScope.launch { recreated.uiState.collect {} }
            advanceUntilIdle()

            assertThat(recreated.uiState.value.draft).isEqualTo("Faire un road trip")
            assertThat(
                recreated.uiState.value.doneDialog
                    ?.item
                    ?.id,
            ).isEqualTo(1L)
        }

    @Test
    fun `a removed thing comes back with undo, only the last one`() =
        runTest {
            collectState()
            val (first, second) = repository.state.value

            viewModel.onDelete(first)
            viewModel.onDelete(second)
            runCurrent()
            assertThat(
                viewModel.uiState.value.undo
                    ?.message,
            ).isEqualTo(R.string.together_deleted)
            viewModel.onUndo()
            advanceUntilIdle()

            assertThat(repository.state.value.map { it.id }).containsExactly(2L, 3L)
        }
}
