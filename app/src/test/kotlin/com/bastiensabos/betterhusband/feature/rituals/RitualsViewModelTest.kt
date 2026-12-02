package com.bastiensabos.betterhusband.feature.rituals

import androidx.lifecycle.SavedStateHandle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.repository.FakeRitualRepository
import com.bastiensabos.betterhusband.data.repository.RitualSuggestions
import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.domain.model.RitualRhythm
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

class RitualsViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2027, 1, 20)
    private val savedState = SavedStateHandle()
    private val clock = Clock.fixed(Instant.parse("2027-01-20T09:00:00Z"), ZoneOffset.UTC)
    private val repository = FakeRitualRepository(listOf(Ritual(1, "Un café ensemble", RitualRhythm.DAILY, today)))
    private val suggestions =
        object : RitualSuggestions {
            override fun suggestions(rhythm: RitualRhythm): List<String> =
                if (rhythm == RitualRhythm.DAILY) listOf("Un café ensemble", "Un câlin au retour") else listOf("Une balade")
        }

    // Créé au premier usage, donc après MainDispatcherRule : sinon viewModelScope part sur un autre Main.
    private val viewModel by lazy { RitualsViewModel(repository, suggestions, clock, savedState) }

    private fun TestScope.collectState() {
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        advanceUntilIdle()
    }

    @Test
    fun `ideas already chosen are not suggested again`() =
        runTest {
            collectState()

            assertThat(viewModel.uiState.value.suggestions).containsExactly("Un câlin au retour")
        }

    @Test
    fun `ideas follow the chosen rhythm, and so does a written ritual`() =
        runTest {
            collectState()

            viewModel.onDraftRhythmChange(RitualRhythm.WEEKLY)
            runCurrent()
            assertThat(viewModel.uiState.value.suggestions).containsExactly("Une balade")
            viewModel.onDraftChange("Un resto par mois")
            viewModel.onAdd()
            advanceUntilIdle()

            val added = repository.state.value.last()
            assertThat(added.title).isEqualTo("Un resto par mois")
            assertThat(added.rhythm).isEqualTo(RitualRhythm.WEEKLY)
            assertThat(added.createdOn).isEqualTo(today)
            assertThat(viewModel.uiState.value.draft).isEmpty()
        }

    @Test
    fun `a suggestion is added in one tap`() =
        runTest {
            collectState()

            viewModel.onAddSuggestion("Un câlin au retour")
            advanceUntilIdle()

            assertThat(repository.state.value.map { it.title }).containsExactly("Un café ensemble", "Un câlin au retour")
        }

    @Test
    fun `a removed ritual comes back with undo`() =
        runTest {
            collectState()
            val ritual = repository.state.value.single()

            viewModel.onDelete(ritual)
            advanceUntilIdle()
            assertThat(repository.state.value).isEmpty()
            assertThat(
                viewModel.uiState.value.undo
                    ?.message,
            ).isEqualTo(R.string.rituals_deleted)

            viewModel.onUndo()
            advanceUntilIdle()

            assertThat(repository.state.value).containsExactly(ritual)
        }

    @Test
    fun `a double tap on an idea adds it once`() =
        runTest {
            collectState()

            viewModel.onAddSuggestion("Un câlin au retour")
            viewModel.onAddSuggestion("Un câlin au retour")
            advanceUntilIdle()

            assertThat(repository.state.value.map { it.title }).containsExactly("Un café ensemble", "Un câlin au retour")
        }

    @Test
    fun `the text being typed and its rhythm survive the process being killed`() =
        runTest {
            collectState()
            viewModel.onDraftRhythmChange(RitualRhythm.WEEKLY)
            viewModel.onDraftChange("Un resto par mois")

            val recreated = RitualsViewModel(repository, suggestions, clock, savedState)
            backgroundScope.launch { recreated.uiState.collect {} }
            advanceUntilIdle()

            assertThat(recreated.uiState.value.draft).isEqualTo("Un resto par mois")
            assertThat(recreated.uiState.value.draftRhythm).isEqualTo(RitualRhythm.WEEKLY)
        }

    @Test
    fun `undo after two removals only brings back the last one`() =
        runTest {
            repository.state.value += Ritual(2, "Une balade", RitualRhythm.WEEKLY, today)
            collectState()
            val (first, second) = repository.state.value

            viewModel.onDelete(first)
            viewModel.onDelete(second)
            viewModel.onUndo()
            advanceUntilIdle()

            assertThat(repository.state.value).containsExactly(second)
        }
}
