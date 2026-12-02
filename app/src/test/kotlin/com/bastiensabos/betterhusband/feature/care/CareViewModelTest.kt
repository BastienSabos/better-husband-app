package com.bastiensabos.betterhusband.feature.care

import androidx.lifecycle.SavedStateHandle
import com.bastiensabos.betterhusband.data.repository.FakeCareGestures
import com.bastiensabos.betterhusband.data.repository.FakeCareRepository
import com.bastiensabos.betterhusband.data.repository.FakePartnerRepository
import com.bastiensabos.betterhusband.domain.CareMath
import com.bastiensabos.betterhusband.domain.model.AddressForm
import com.bastiensabos.betterhusband.domain.model.Partner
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

class CareViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2027, 1, 20)
    private val clock = Clock.fixed(Instant.parse("2027-01-20T09:00:00Z"), ZoneOffset.UTC)
    private val care = FakeCareRepository()
    private val bank = FakeCareGestures((1..10).map { "Geste $it" })

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        CareViewModel(care, FakePartnerRepository(Partner("Camille", AddressForm.NEUTRAL)), bank, clock, savedState)

    private fun TestScope.collect(viewModel: CareViewModel) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
    }

    @Test
    fun `off by default, then three gestures once started today`() =
        runTest {
            val viewModel = viewModel()
            collect(viewModel)
            assertThat(viewModel.uiState.value.loaded).isTrue()
            assertThat(viewModel.uiState.value.active).isFalse()
            assertThat(viewModel.uiState.value.gestures).isEmpty()

            viewModel.onStart()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertThat(care.state.value).isEqualTo(today)
            assertThat(state.active).isTrue()
            assertThat(state.daysLeft).isEqualTo(14)
            assertThat(state.partnerName).isEqualTo("Camille")
            assertThat(state.gestures).hasSize(3)
        }

    @Test
    fun `more ideas shows other gestures, and the page survives process death`() =
        runTest {
            care.start(today.minusDays(1))
            val savedState = SavedStateHandle()
            val viewModel = viewModel(savedState)
            collect(viewModel)
            val first = viewModel.uiState.value.gestures

            viewModel.onMoreIdeas()
            advanceUntilIdle()

            val second = viewModel.uiState.value.gestures
            assertThat(second).containsNoneIn(first)
            assertThat(viewModel.uiState.value.daysLeft).isEqualTo(13)
            val restored = viewModel(savedState)
            collect(restored)
            assertThat(restored.uiState.value.gestures).isEqualTo(second)
        }

    @Test
    fun `the mode ends when the partner is better, or on its own after two weeks`() =
        runTest {
            care.start(today.minusDays(CareMath.MAX_DAYS))
            val viewModel = viewModel()
            collect(viewModel)
            assertThat(viewModel.uiState.value.active).isFalse()
            // Terminé de lui-même : le jour de début est effacé dès l'ouverture de l'écran.
            assertThat(care.state.value).isNull()

            viewModel.onStart()
            advanceUntilIdle()
            viewModel.onStop()
            advanceUntilIdle()

            assertThat(care.state.value).isNull()
            assertThat(viewModel.uiState.value.active).isFalse()
        }
}
