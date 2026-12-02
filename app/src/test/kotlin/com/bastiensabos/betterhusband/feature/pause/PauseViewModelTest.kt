package com.bastiensabos.betterhusband.feature.pause

import com.bastiensabos.betterhusband.data.repository.FakePauseRepository
import com.bastiensabos.betterhusband.testutil.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class PauseViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2027, 1, 20)
    private val clock = Clock.fixed(Instant.parse("2027-01-20T09:00:00Z"), ZoneOffset.UTC)
    private val pauses = FakePauseRepository()

    @Test
    fun `a pause starts for the chosen length and ends on demand`() =
        runTest {
            val viewModel = PauseViewModel(pauses, clock)
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.loaded).isTrue()
            assertThat(viewModel.uiState.value.pausedUntil).isNull()

            viewModel.onStart(14)
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.pausedUntil).isEqualTo(today.plusDays(13))

            viewModel.onResume()
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.pausedUntil).isNull()
            assertThat(pauses.state.value).isEmpty()
        }
}
