package com.bastiensabos.betterhusband.feature.repair

import androidx.lifecycle.SavedStateHandle
import com.bastiensabos.betterhusband.data.repository.RepairGestureBank
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RepairViewModelTest {
    private val bank =
        object : RepairGestureBank {
            override fun gestures(): List<String> = listOf("Geste 1", "Geste 2", "Geste 3")
        }

    private val savedState = SavedStateHandle(mapOf("repair_seed" to 1L))

    @Test
    fun `starts with the pause and walks through the steps`() {
        val viewModel = RepairViewModel(bank, savedState)
        assertThat(viewModel.uiState.value.step).isEqualTo(RepairStep.PAUSE)

        viewModel.onNext()
        viewModel.onNext()
        assertThat(viewModel.uiState.value.step).isEqualTo(RepairStep.GESTURE)
        viewModel.onNext()
        viewModel.onNext()

        assertThat(viewModel.uiState.value.step).isEqualTo(RepairStep.DONE)
    }

    @Test
    fun `previous steps back, and next stops at the end`() {
        val viewModel = RepairViewModel(bank, savedState)
        viewModel.onNext()

        viewModel.onPrevious()
        assertThat(viewModel.uiState.value.step).isEqualTo(RepairStep.PAUSE)
        viewModel.onPrevious()
        assertThat(viewModel.uiState.value.step).isEqualTo(RepairStep.PAUSE)

        repeat(5) { viewModel.onNext() }
        assertThat(viewModel.uiState.value.step).isEqualTo(RepairStep.DONE)
    }

    @Test
    fun `another gesture goes through every gesture before repeating one`() {
        val viewModel = RepairViewModel(bank, savedState)
        val seen = mutableListOf(viewModel.uiState.value.gesture)

        repeat(2) {
            viewModel.onOtherGesture()
            seen += viewModel.uiState.value.gesture
        }
        viewModel.onOtherGesture()

        assertThat(seen).containsExactly("Geste 1", "Geste 2", "Geste 3")
        assertThat(viewModel.uiState.value.gesture).isEqualTo(seen.first())
    }

    @Test
    fun `step and gesture survive the death of the process`() {
        val viewModel = RepairViewModel(bank, savedState)
        viewModel.onNext()
        viewModel.onNext()
        viewModel.onOtherGesture()

        // Un nouvel état, rebâti depuis ce qui a été sauvegardé, comme après la mort du processus.
        val copy = SavedStateHandle(savedState.keys().associateWith { savedState.get<Any>(it) })
        val restored = RepairViewModel(bank, copy).uiState.value

        assertThat(restored.step).isEqualTo(RepairStep.GESTURE)
        assertThat(restored.gesture).isEqualTo(viewModel.uiState.value.gesture)
    }

    @Test
    fun `an empty bank shows no gesture`() {
        val empty =
            object : RepairGestureBank {
                override fun gestures(): List<String> = emptyList()
            }

        assertThat(RepairViewModel(empty, savedState).uiState.value.gesture).isNull()
    }
}
