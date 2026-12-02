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
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class TalksViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val created = Instant.parse("2027-01-18T12:00:00Z")
    private val repository =
        FakeTalkPrepRepository(listOf(TalkPrep(1, "Les vacances", request = "Une semaine à nous", createdAt = created)))
    private val savedState = SavedStateHandle()
    private val clock = Clock.fixed(Instant.parse("2027-01-20T09:00:00Z"), ZoneOffset.UTC)

    // Créé au premier usage, donc après MainDispatcherRule : sinon viewModelScope part sur un autre Main.
    private val viewModel by lazy { TalksViewModel(repository, savedState, clock) }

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
    fun `an existing sheet whose topic was erased keeps its old topic and the rest of the edits`() =
        runTest {
            collectState()

            viewModel.onOpen(repository.state.value.single())
            viewModel.onAnswerChange(TalkField.TOPIC, "")
            viewModel.onAnswerChange(TalkField.NEED, "Du calme")
            viewModel.onClose()
            advanceUntilIdle()

            val saved = repository.state.value.single()
            assertThat(saved.topic).isEqualTo("Les vacances")
            assertThat(saved.need).isEqualTo("Du calme")
        }

    @Test
    fun `leaving the app saves the open sheet without closing it, once`() =
        runTest {
            collectState()

            viewModel.onNew()
            viewModel.onAnswerChange(TalkField.TOPIC, "Le budget")
            viewModel.onLeaveForeground()
            advanceUntilIdle()
            viewModel.onAnswerChange(TalkField.FEELING, "Ça me pèse")
            viewModel.onLeaveForeground()
            advanceUntilIdle()

            assertThat(viewModel.uiState.value.editor).isNotNull()
            val saved = repository.state.value.single { it.topic == "Le budget" }
            assertThat(saved.feeling).isEqualTo("Ça me pèse")
            assertThat(repository.state.value).hasSize(2)
        }

    @Test
    fun `after the death of the process, the open sheet comes back from the database, not from the saved state`() =
        runTest {
            collectState()
            viewModel.onOpen(repository.state.value.single())
            runCurrent()

            assertThat(savedState.keys().filter { it.startsWith("talk_editor") })
                .containsExactly("talk_editor_open", "talk_editor_id")
            val restored = TalksViewModel(repository, savedState, clock)
            backgroundScope.launch { restored.uiState.collect {} }
            advanceUntilIdle()

            val editor = restored.uiState.value.editor
            assertThat(editor?.id).isEqualTo(1)
            assertThat(editor?.answer(TalkField.REQUEST)).isEqualTo("Une semaine à nous")
            assertThat(editor?.createdAt).isEqualTo(created)
        }
}
