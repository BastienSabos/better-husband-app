package com.bastiensabos.betterhusband.feature.papers

import androidx.lifecycle.SavedStateHandle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.repository.FakePaperRepository
import com.bastiensabos.betterhusband.data.repository.PaperSuggestions
import com.bastiensabos.betterhusband.domain.model.Paper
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

class PapersViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2027, 1, 20)
    private val clock = Clock.fixed(Instant.parse("2027-01-20T09:00:00Z"), ZoneOffset.UTC)
    private val savedState = SavedStateHandle()
    private val yearly = Paper(1, "Assurance habitation", today.plusDays(12), yearly = true)
    private val late = Paper(2, "Contrôle technique", today.minusDays(3))
    private val repository = FakePaperRepository(listOf(late, yearly))
    private val suggestions =
        object : PaperSuggestions {
            override fun suggestions(): List<String> = listOf("Assurance habitation", "Passeport")
        }

    // Créé au premier usage, donc après MainDispatcherRule : sinon viewModelScope part sur un autre Main.
    private val viewModel by lazy { PapersViewModel(repository, suggestions, clock, savedState) }

    private fun TestScope.collectState() {
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        advanceUntilIdle()
    }

    @Test
    fun `papers come with their days left, late first, and noted ones leave the ideas`() =
        runTest {
            collectState()

            val state = viewModel.uiState.value
            assertThat(state.papers?.map { it.paper.id to it.daysUntil }).containsExactly(2L to -3L, 1L to 12L).inOrder()
            assertThat(state.suggestions).containsExactly("Passeport")
        }

    @Test
    fun `an idea opens a new sheet with its title, saved only once it has a date`() =
        runTest {
            collectState()

            viewModel.onNew("Passeport")
            runCurrent()
            assertThat(
                viewModel.uiState.value.editor
                    ?.title,
            ).isEqualTo("Passeport")
            assertThat(
                viewModel.uiState.value.editor
                    ?.canSave,
            ).isFalse()
            viewModel.onEditorDateChange(LocalDate.of(2027, 6, 30))
            viewModel.onEditorNoteChange("Prendre rendez-vous en mairie")
            viewModel.onSaveEditor()
            advanceUntilIdle()

            val saved = repository.state.value.last()
            assertThat(saved.title).isEqualTo("Passeport")
            assertThat(saved.dueOn).isEqualTo(LocalDate.of(2027, 6, 30))
            assertThat(saved.note).isEqualTo("Prendre rendez-vous en mairie")
            assertThat(viewModel.uiState.value.editor).isNull()
        }

    @Test
    fun `an edited sheet survives the process being killed, its text read back from the database`() =
        runTest {
            collectState()
            viewModel.onEdit(late)
            viewModel.onEditorYearlyChange(true)

            val recreated = PapersViewModel(repository, suggestions, clock, savedState)
            backgroundScope.launch { recreated.uiState.collect {} }
            advanceUntilIdle()
            assertThat(
                recreated.uiState.value.editor
                    ?.title,
            ).isEqualTo(late.title)
            assertThat(
                recreated.uiState.value.editor
                    ?.yearly,
            ).isTrue()
            recreated.onSaveEditor()
            advanceUntilIdle()

            assertThat(
                repository.state.value
                    .first { it.id == late.id }
                    .yearly,
            ).isTrue()
            assertThat(repository.state.value).hasSize(2)
        }

    @Test
    fun `the title and note being typed never go into the saved state`() =
        runTest {
            collectState()

            viewModel.onNew("Passeport")
            viewModel.onEditorNoteChange("Une note")

            assertThat(savedState.keys().map { savedState.get<Any?>(it) }).containsNoneOf("Passeport", "Une note")
        }

    @Test
    fun `handling the same yearly paper twice shows the undo notice again`() =
        runTest {
            collectState()

            viewModel.onMarkHandled(yearly)
            val first = viewModel.uiState.value.undo
            advanceUntilIdle()
            viewModel.onMarkHandled(repository.state.value.first { it.id == yearly.id })
            runCurrent()

            assertThat(viewModel.uiState.value.undo).isNotEqualTo(first)
        }

    @Test
    fun `handling a yearly paper moves it to next year, and undo brings it back`() =
        runTest {
            collectState()

            viewModel.onMarkHandled(yearly)
            advanceUntilIdle()
            assertThat(
                repository.state.value
                    .first { it.id == yearly.id }
                    .dueOn,
            ).isEqualTo(yearly.dueOn.plusYears(1))
            assertThat(
                viewModel.uiState.value.undo
                    ?.message,
            ).isEqualTo(R.string.papers_handled_yearly)

            viewModel.onUndo()
            advanceUntilIdle()
            assertThat(repository.state.value.first { it.id == yearly.id }).isEqualTo(yearly)
        }

    @Test
    fun `handling a one-off paper removes it, and deleting from the sheet can be undone`() =
        runTest {
            collectState()

            viewModel.onMarkHandled(late)
            advanceUntilIdle()
            assertThat(repository.state.value.map { it.id }).containsExactly(1L)
            assertThat(
                viewModel.uiState.value.undo
                    ?.message,
            ).isEqualTo(R.string.papers_handled)

            viewModel.onEdit(yearly)
            runCurrent()
            viewModel.onDeleteEditor()
            advanceUntilIdle()
            assertThat(repository.state.value).isEmpty()
            viewModel.onUndo()
            advanceUntilIdle()
            assertThat(repository.state.value).containsExactly(yearly)
        }
}
