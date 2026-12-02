package com.bastiensabos.betterhusband.feature.pause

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
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
// Application nue : celle de l'appli charge SQLCipher, absent de la JVM.
@Config(application = Application::class, qualifiers = "fr")
class PauseScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `a length is picked in one tap`() {
        var days: Long? = null
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                PauseScreen(PauseUiState(loaded = true), previewPauseActions.copy(onStart = { days = it }))
            }
        }

        compose.onNodeWithText("Deux semaines").performScrollTo().performClick()

        assertThat(days).isEqualTo(14L)
    }

    @Test
    fun `while paused, the end date shows and the pause can end now`() {
        var resumed = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                PauseScreen(
                    PauseUiState(loaded = true, pausedUntil = LocalDate.of(2027, 1, 26)),
                    previewPauseActions.copy(onResume = { resumed = true }),
                )
            }
        }

        compose.onNodeWithText("En pause jusqu'au 26 janvier 2027 inclus").assertIsDisplayed()
        compose.onNodeWithText("Reprendre maintenant").performScrollTo().performClick()

        assertThat(resumed).isTrue()
    }
}
