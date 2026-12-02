package com.bastiensabos.betterhusband.feature.care

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
// Application nue : celle de l'appli charge SQLCipher, absent de la JVM.
@Config(application = Application::class)
class CareScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `starting the mode names the partner`() {
        var started = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                CareScreen(CareUiState(loaded = true, partnerName = "Camille"), previewCareActions.copy(onStart = { started = true }))
            }
        }

        compose.onNodeWithText("Signaler que Camille est malade").performClick()

        assertThat(started).isTrue()
    }

    @Test
    fun `while active, gestures show and the mode can end or offer more`() {
        var more = false
        var stopped = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                CareScreen(previewCareActive, previewCareActions.copy(onMoreIdeas = { more = true }, onStop = { stopped = true }))
            }
        }

        compose.onNodeWithText("Pendant que Camille se remet").assertIsDisplayed()
        compose.onNodeWithText(previewCareActive.gestures.first()).assertIsDisplayed()
        compose.onNodeWithText("Le mode s'arrête de lui-même dans 13 jours, ou dès que tu le dis.").assertIsDisplayed()
        compose.onNodeWithText("Voir d'autres idées de gestes").performScrollTo().performClick()
        compose.onNodeWithText("Arrêter\u00A0: Camille va mieux").performScrollTo().performClick()

        assertThat(more).isTrue()
        assertThat(stopped).isTrue()
    }

    @Test
    fun `an emergency note is always there`() {
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) { CareScreen(CareUiState(loaded = true), previewCareActions) }
        }

        compose.onNodeWithText("le 15 ou le 112", substring = true).performScrollTo().assertIsDisplayed()
    }
}
