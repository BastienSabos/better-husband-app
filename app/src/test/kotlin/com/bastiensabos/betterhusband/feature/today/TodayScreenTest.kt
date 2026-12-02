package com.bastiensabos.betterhusband.feature.today

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bastiensabos.betterhusband.domain.model.AttentionReaction
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
// Application nue : celle de l'appli charge SQLCipher, absent de la JVM.
@Config(application = Application::class)
class TodayScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the question card opens the questions`() {
        var opened = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TodayScreen(
                    uiState = previewReady,
                    actions = TodayActions({}, {}, {}, {}, {}, {}, {}, {}, onOpenQuestions = { opened = true }),
                )
            }
        }

        compose.onNodeWithText("Piocher une question").performScrollTo().performClick()

        assertThat(opened).isTrue()
    }

    @Test
    fun `the talk card opens the talk preparation`() {
        var opened = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TodayScreen(
                    uiState = previewReady,
                    actions = TodayActions({}, {}, {}, {}, {}, {}, {}, {}, onOpenTalks = { opened = true }),
                )
            }
        }

        compose.onNodeWithText("Préparer une discussion").performScrollTo().performClick()

        assertThat(opened).isTrue()
    }

    @Test
    fun `during a pause, the attention and invitations step aside and the pause can end`() {
        var resumed = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TodayScreen(
                    uiState = previewReady.copy(pausedUntil = previewReady.date.plusDays(6)),
                    actions = TodayActions({}, {}, {}, {}, {}, {}, {}, {}, onResumePause = { resumed = true }),
                )
            }
        }

        compose.onNodeWithText("Tu es en pause").assertIsDisplayed()
        compose.onNodeWithText(previewReady.attention.text).assertDoesNotExist()
        compose.onNodeWithText("Piocher une question").assertDoesNotExist()
        compose.onNodeWithText("Reprendre maintenant").performScrollTo().performClick()

        assertThat(resumed).isTrue()
    }

    @Test
    fun `the care prompt opens the care mode`() {
        var opened = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TodayScreen(
                    uiState = previewReady,
                    actions = TodayActions({}, {}, {}, {}, {}, {}, {}, {}, onOpenCare = { opened = true }),
                )
            }
        }

        compose.onNodeWithText("Voir les gestes").performScrollTo().performClick()

        assertThat(opened).isTrue()
    }

    @Test
    fun `while the partner is ill, a gesture of the day shows and the prompt hides`() {
        var opened = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TodayScreen(
                    uiState = previewReady.copy(careGesture = "Préparer une bouillotte"),
                    actions = TodayActions({}, {}, {}, {}, {}, {}, {}, {}, onOpenCare = { opened = true }),
                )
            }
        }

        compose.onNodeWithText("Préparer une bouillotte").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Voir les gestes").assertDoesNotExist()
        compose.onNodeWithText("Voir tous les gestes").performScrollTo().performClick()

        assertThat(opened).isTrue()
    }

    @Test
    fun `the dispute card opens the repair steps`() {
        var opened = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TodayScreen(
                    uiState = previewReady,
                    actions = TodayActions({}, {}, {}, {}, {}, {}, {}, {}, onOpenRepair = { opened = true }),
                )
            }
        }

        compose.onNodeWithText("Souffler après une dispute").performScrollTo().performClick()

        assertThat(opened).isTrue()
    }

    @Test
    fun `once the attention is done, the reaction can be given in one tap`() {
        var reaction: AttentionReaction? = AttentionReaction.TOUCHED
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TodayScreen(
                    uiState = previewReady.copy(attention = previewReady.attention.copy(done = true)),
                    actions = TodayActions({}, {}, {}, {}, {}, {}, {}, {}, onAttentionReaction = { reaction = it }),
                )
            }
        }

        compose.onNodeWithText("Passé inaperçu").performScrollTo().performClick()

        assertThat(reaction).isEqualTo(AttentionReaction.UNNOTICED)
    }

    @Test
    fun `a chosen reaction shows what the app does with it, and a second tap takes it back`() {
        var reaction: AttentionReaction? = AttentionReaction.MEH
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TodayScreen(
                    uiState = previewReady.copy(attention = previewReady.attention.copy(done = true, reaction = AttentionReaction.MEH)),
                    actions = TodayActions({}, {}, {}, {}, {}, {}, {}, {}, onAttentionReaction = { reaction = it }),
                )
            }
        }

        compose.onNodeWithText("Cette idée ne reviendra pas avant six mois.").assertExists()
        compose.onNodeWithText("Mitigé").performScrollTo().performClick()

        assertThat(reaction).isNull()
    }

    @Test
    fun `a ritual is checked from the home screen, and without any the card invites to choose some`() {
        var checked: Pair<Long, Boolean>? = null
        var opened = false
        var state by mutableStateOf(previewReady.copy(rituals = listOf(TodayRitual(4, "Un café ensemble", weekly = false, done = false))))
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TodayScreen(
                    uiState = state,
                    actions =
                        TodayActions({}, {}, {}, {}, {}, {}, {}, {}, onRitualDone = { id, done -> checked = id to done }, onOpenRituals = {
                            opened = true
                        }),
                )
            }
        }

        compose.onNodeWithText("Un café ensemble").performScrollTo().performClick()
        assertThat(checked).isEqualTo(4L to true)

        state = previewReady
        compose.onNodeWithText("Choisir nos rituels").performScrollTo().performClick()
        assertThat(opened).isTrue()
    }
}
