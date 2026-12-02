package com.bastiensabos.betterhusband.feature.pause

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bastiensabos.betterhusband.data.repository.PauseRepository
import com.bastiensabos.betterhusband.domain.PauseMath
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class PauseUiState(
    /** `false` tant que les pauses ne sont pas lues. */
    val loaded: Boolean = false,
    /** Dernier jour de la pause en cours, `null` hors pause. */
    val pausedUntil: LocalDate? = null,
)

/** Mode pause : se mettre en retrait une semaine, deux ou un mois, et reprendre quand on veut. */
@HiltViewModel
class PauseViewModel
    @Inject
    constructor(
        private val repository: PauseRepository,
        private val clock: Clock,
    ) : ViewModel() {
        /** Le jour affiché : il change au retour au premier plan ([refreshDay]). */
        private val day = MutableStateFlow(LocalDate.now(clock))

        val uiState: StateFlow<PauseUiState> =
            combine(
                repository.observeAll(),
                day,
            ) { periods, today -> PauseUiState(loaded = true, pausedUntil = PauseMath.active(periods, today)?.until) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PauseUiState())

        fun refreshDay() {
            day.value = LocalDate.now(clock)
        }

        fun onStart(days: Long) {
            viewModelScope.launch { repository.start(LocalDate.now(clock), days) }
        }

        fun onResume() {
            viewModelScope.launch { repository.resume(LocalDate.now(clock)) }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
