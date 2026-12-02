package com.bastiensabos.betterhusband.feature.talks

import androidx.lifecycle.SavedStateHandle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.data.repository.FakeTalkPrepRepository
import com.bastiensabos.betterhusband.domain.model.TalkPrep
import com.bastiensabos.betterhusband.testutil.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class TalksViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val created = Instant.parse("2027-01-18T12:00:00Z")
    private val repository =
        FakeTalkPrepRepository(listOf(TalkPrep(1, "Les vacances", request = "Une semaine à nous", createdAt = created)))
    private val savedState = SavedStateHandle()

    // Créé au premier usage, donc après MainDispatcherRule : sinon viewModelScope part sur un autre Main.
    private val viewModel by lazy { TalksViewModel(repository, savedState) }

    private fun TestScope.collectState() {
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        advanceUntilIdle()
    }

    @Test
    fun `lists the prepared talks with no sheet open`() =
        runTest {
            collectState()

            assertThat(
                viewModel.uiState.value.talks
                    ?.map { it.topic },
            ).containsExactly("Les vacances")
            assertThat(viewModel.uiState.value.editor).isNull()
        }

    @Test
    fun `a new sheet is saved once it has a topic`() =
        runTest {
            collectState()

            viewModel.onNew()
            runCurrent()
            assertThat(
                viewModel.uiState.value.editor
                    ?.canSave,
            ).isFalse()
            viewModel.onAnswerChange(TalkField.TOPIC, "Le partage des tâches")
            viewModel.onAnswerChange(TalkField.REQUEST, "Qu'on alterne le coucher")
            viewModel.onSave()
            advanceUntilIdle()

            assertThat(viewModel.uiState.value.editor).isNull()
            val saved = repository.state.value.single { it.topic == "Le partage des tâches" }
            assertThat(saved.request).isEqualTo("Qu'on alterne le coucher")
        }

    @Test
    fun `going back from a sheet with a topic saves it, from a blank one creates nothing`() =
        runTest {
            collectState()

            viewModel.onNew()
            viewModel.onClose()
            advanceUntilIdle()
            assertThat(repository.state.value).hasSize(1)

            viewModel.onOpen(repository.state.value.single())
            viewModel.onAnswerChange(TalkField.MOMENT, "Dimanche matin")
            viewModel.onClose()
            advanceUntilIdle()

            assertThat(viewModel.uiState.value.editor).isNull()
            assertThat(
                repository.state.value
                    .single()
                    .moment,
            ).isEqualTo("Dimanche matin")
        }

    @Test
    fun `an opened sheet keeps its date and can be marked as done`() =
        runTest {
            collectState()

            viewModel.onOpen(repository.state.value.single())
            runCurrent()
            assertThat(
                viewModel.uiState.value.editor
                    ?.answer(TalkField.REQUEST),
            ).isEqualTo("Une semaine à nous")
            viewModel.onDoneChange(true)
            viewModel.onSave()
            advanceUntilIdle()

            val saved = repository.state.value.single()
            assertThat(saved.done).isTrue()
            assertThat(saved.createdAt).isEqualTo(created)
        }

    @Test
    fun `deleting offers to undo and undo brings the saved sheet back`() =
        runTest {
            collectState()
            val original = repository.state.value.single()

            viewModel.onOpen(original)
            viewModel.onAnswerChange(TalkField.TOPIC, "Retouche abandonnée")
            viewModel.onDelete()
            advanceUntilIdle()

            assertThat(repository.state.value).isEmpty()
            assertThat(
                viewModel.uiState.value.undo
                    ?.message,
            ).isEqualTo(R.string.talks_deleted)

            viewModel.onUndo()
            advanceUntilIdle()

            assertThat(repository.state.value).containsExactly(original)
            assertThat(viewModel.uiState.value.undo).isNull()
        }

    @Test
    fun `an open sheet survives the death of the process`() =
        runTest {
            collectState()
            viewModel.onNew()
            viewModel.onAnswerChange(TalkField.TOPIC, "Le budget")
            viewModel.onAnswerChange(TalkField.FEELING, "Ça me pèse")

            val restored = TalksViewModel(repository, savedState).uiState.value.editor

            assertThat(restored?.isNew).isTrue()
            assertThat(restored?.answer(TalkField.TOPIC)).isEqualTo("Le budget")
            assertThat(restored?.answer(TalkField.FEELING)).isEqualTo("Ça me pèse")
        }
}
