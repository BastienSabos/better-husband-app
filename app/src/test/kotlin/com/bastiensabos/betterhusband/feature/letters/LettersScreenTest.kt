package com.bastiensabos.betterhusband.feature.letters

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bastiensabos.betterhusband.domain.model.Letter
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
// Application nue : celle de l'appli charge SQLCipher, absent de la JVM.
@Config(application = Application::class, qualifiers = "fr")
class LettersScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `a sealed letter shows only its date, a ready one opens in one tap`() {
        var opened: Letter? = null
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                LettersScreen(previewLettersState, previewLettersActions.copy(onOpen = { opened = it }))
            }
        }

        compose.onNodeWithText("Scellée jusqu'au 20 juillet 2027").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Dans six mois").assertDoesNotExist()
        compose.onNodeWithText("Ouvrir la lettre").performScrollTo().performClick()

        assertThat(opened).isEqualTo(
            previewLettersState.letters
                .orEmpty()
                .first()
                .letter,
        )
    }

    @Test
    fun `an empty letter cannot be sealed, a preset sets the date`() {
        var months: Long? = null
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                LettersScreen(previewDraftState, previewLettersActions.copy(onPreset = { months = it }))
            }
        }

        compose.onNodeWithText("Sceller la lettre").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Dans six mois").performScrollTo().performClick()

        assertThat(months).isEqualTo(6L)
    }

    @Test
    fun `an opening date that is not in the future says why the letter cannot be sealed`() {
        val draft = previewDraftState.draft?.let { it.copy(body = "Un mot", openOn = it.today) }
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                LettersScreen(previewDraftState.copy(draft = draft), previewLettersActions)
            }
        }

        compose.onNodeWithText("Choisis une date à partir de demain.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Sceller la lettre").performScrollTo().assertIsNotEnabled()
    }
}
