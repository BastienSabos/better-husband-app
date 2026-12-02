package com.bastiensabos.betterhusband.feature.rituals

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
// Application nue : celle de l'appli charge SQLCipher, absent de la JVM.
@Config(application = Application::class)
class RitualsScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `an idea is added in one tap and an empty field cannot be added`() {
        var added: String? = null
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                RitualsScreen(previewRitualsState, previewRitualsActions.copy(onAddSuggestion = { added = it }))
            }
        }

        val list = compose.onNode(hasScrollAction())
        list.performScrollToNode(hasText("Ajouter le rituel"))
        compose.onNodeWithText("Ajouter le rituel").assertIsNotEnabled()
        val idea = previewRitualsState.suggestions.first()
        list.performScrollToNode(hasContentDescription("Ajouter\u00A0: $idea"))
        compose.onNodeWithContentDescription("Ajouter\u00A0: $idea").performClick()

        assertThat(added).isEqualTo(idea)
    }

    @Test
    fun `a ritual is removed from its bin icon`() {
        var removed: Ritual? = null
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                RitualsScreen(previewRitualsState, previewRitualsActions.copy(onDelete = { removed = it }))
            }
        }

        val ritual = previewRitualsState.rituals.orEmpty().first()
        compose.onNodeWithContentDescription("Retirer\u00A0: ${ritual.title}").performClick()

        assertThat(removed).isEqualTo(ritual)
    }

    @Test
    fun `without any ritual the screen says where to start`() {
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                RitualsScreen(RitualsUiState(rituals = emptyList()), previewRitualsActions)
            }
        }

        compose.onNodeWithText("Aucun rituel pour l'instant. Choisis-en un parmi les idées plus bas, ou écris le tien.").assertExists()
    }
}
