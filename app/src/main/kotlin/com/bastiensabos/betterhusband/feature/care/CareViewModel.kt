package com.bastiensabos.betterhusband.feature.care

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bastiensabos.betterhusband.data.repository.CareGestures
import com.bastiensabos.betterhusband.data.repository.CareRepository
import com.bastiensabos.betterhusband.data.repository.PartnerRepository
import com.bastiensabos.betterhusband.domain.CareMath
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class CareUiState(
    /** `false` tant que l'état du mode n'est pas lu. */
    val loaded: Boolean = false,
    val partnerName: String? = null,
    val active: Boolean = false,
    /** Jours écoulés depuis le début du mode (0 le premier jour). */
    val daysSince: Long = 0,
    val gestures: List<String> = emptyList(),
)

/**
 * « Quand l'autre est malade » : quelques jours où l'app propose des gestes simples au lieu des attentions habituelles.
 * Seul le jour de début est enregistré, jamais ce dont la personne souffre.
 */
@HiltViewModel
class CareViewModel
    @Inject
    constructor(
        private val repository: CareRepository,
        private val partners: PartnerRepository,
        private val bank: CareGestures,
        private val clock: Clock,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val page = savedState.getStateFlow(KEY_PAGE, 0)

        /** Lue une seule fois : la banque ne change pas pendant la vie de l'écran. */
        private val gestures by lazy { bank.all() }

        val uiState: StateFlow<CareUiState> =
            combine(repository.observeSince(), partners.observePartner(), page) { since, partner, currentPage ->
                val today = LocalDate.now(clock)
                val active = CareMath.isActive(since, today)
                CareUiState(
                    loaded = true,
                    partnerName = partner?.firstName,
                    active = active,
                    daysSince = if (active && since != null) ChronoUnit.DAYS.between(since, today) else 0,
                    gestures = if (active) CareMath.gestures(gestures, today, currentPage, GESTURES_PER_PAGE) else emptyList(),
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CareUiState())

        fun onStart() {
            savedState[KEY_PAGE] = 0
            viewModelScope.launch { repository.start(LocalDate.now(clock)) }
        }

        /** « Va mieux » : le mode s'arrête et l'accueil retrouve ses attentions. */
        fun onStop() {
            viewModelScope.launch { repository.stop() }
        }

        fun onMoreIdeas() {
            savedState[KEY_PAGE] = page.value + 1
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val GESTURES_PER_PAGE = 3
            const val KEY_PAGE = "care_page"
        }
    }
