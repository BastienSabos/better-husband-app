package com.bastiensabos.betterhusband.feature.repair

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.bastiensabos.betterhusband.data.repository.RepairGestureBank
import com.bastiensabos.betterhusband.domain.QuestionDeck
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import kotlin.random.Random

/** Les trois temps d'une réparation : se calmer, prendre du recul, faire un geste. Puis un mot pour finir. */
enum class RepairStep {
    PAUSE,
    REFLECT,
    GESTURE,
    DONE,
}

data class RepairUiState(
    val step: RepairStep = RepairStep.PAUSE,
    /** `null` si la banque est vide. */
    val gesture: String? = null,
)

/**
 * Un parcours court, sans rien écrire ni enregistrer : ce qui se dit après une dispute reste entre les deux. Étape et
 * geste proposé survivent à la mort du processus.
 */
@HiltViewModel
class RepairViewModel
    @Inject
    constructor(
        private val bank: RepairGestureBank,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val seed: Long = savedState[KEY_SEED] ?: Random.nextLong().also { savedState[KEY_SEED] = it }

        private var position: Int = savedState[KEY_POSITION] ?: 0

        private val state =
            MutableStateFlow(
                build(
                    step =
                        savedState.get<String>(KEY_STEP)?.let { name -> RepairStep.entries.firstOrNull { it.name == name } }
                            ?: RepairStep.PAUSE,
                    position = position,
                ),
            )

        val uiState: StateFlow<RepairUiState> = state.asStateFlow()

        fun onNext() {
            val next = RepairStep.entries.getOrNull(state.value.step.ordinal + 1) ?: return
            show(next)
        }

        /** Retour à l'étape d'avant ; `false` à la première, pour laisser le retour quitter l'écran. */
        fun onPrevious(): Boolean {
            val previous = RepairStep.entries.getOrNull(state.value.step.ordinal - 1) ?: return false
            show(previous)
            return true
        }

        fun onOtherGesture() {
            position++
            savedState[KEY_POSITION] = position
            state.value = build(state.value.step, position)
        }

        private fun show(step: RepairStep) {
            savedState[KEY_STEP] = step.name
            state.value = build(step, position)
        }

        private fun build(
            step: RepairStep,
            position: Int,
        ): RepairUiState {
            val gestures = bank.gestures()
            // Même mélange que les questions : chaque geste revient une fois que tous ont été proposés.
            val index = QuestionDeck.indexAt(gestures.size, seed, position)
            return RepairUiState(step = step, gesture = index?.let { gestures[it] })
        }

        private companion object {
            const val KEY_SEED = "repair_seed"
            const val KEY_STEP = "repair_step"
            const val KEY_POSITION = "repair_position"
        }
    }
