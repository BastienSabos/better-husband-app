package com.bastiensabos.betterhusband.feature.repair

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
class RepairScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the gesture step offers another idea and moves on`() {
        var other = false
        var next = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                RepairScreen(
                    RepairUiState(RepairStep.GESTURE, PREVIEW_GESTURE),
                    previewRepairActions.copy(onOtherGesture = { other = true }, onNext = { next = true }),
                )
            }
        }

        compose.onNodeWithText(PREVIEW_GESTURE).assertExists()
        compose.onNodeWithText("Étape 3 sur 3").assertExists()
        compose.onNodeWithText("Une autre idée").performScrollTo().performClick()
        compose.onNodeWithText("Je vais le faire").performScrollTo().performClick()

        assertThat(other).isTrue()
        assertThat(next).isTrue()
    }

    @Test
    fun `help is one tap away at every step`() {
        var help = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                RepairScreen(RepairUiState(), previewRepairActions.copy(onOpenHelp = { help = true }))
            }
        }

        compose.onNodeWithText("Voir qui contacter").performScrollTo().performClick()

        assertThat(help).isTrue()
    }

    @Test
    fun `back steps back in the middle of the path`() {
        var previous = 0
        var left = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                RepairScreen(
                    RepairUiState(RepairStep.REFLECT),
                    previewRepairActions.copy(onPrevious = { previous++ }, onBack = { left = true }),
                )
            }
        }

        compose.onNodeWithContentDescription("Retour").performClick()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        assertThat(previous).isEqualTo(2)
        assertThat(left).isFalse()
    }

    @Test
    fun `on the first step, back leaves the screen`() {
        var previous = false
        var left = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                RepairScreen(RepairUiState(), previewRepairActions.copy(onPrevious = { previous = true }, onBack = { left = true }))
            }
        }

        compose.onNodeWithContentDescription("Retour").performClick()

        assertThat(left).isTrue()
        assertThat(previous).isFalse()
    }

    @Test
    fun `once done, finish leaves the screen`() {
        var left = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                RepairScreen(RepairUiState(RepairStep.DONE), previewRepairActions.copy(onBack = { left = true }))
            }
        }

        compose.onNodeWithText("Terminer").performScrollTo().performClick()

        assertThat(left).isTrue()
    }
}
