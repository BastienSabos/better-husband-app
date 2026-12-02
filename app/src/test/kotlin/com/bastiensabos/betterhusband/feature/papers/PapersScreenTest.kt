package com.bastiensabos.betterhusband.feature.papers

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
import com.bastiensabos.betterhusband.domain.model.Paper
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
// Application nue : celle de l'appli charge SQLCipher, absent de la JVM. Français : la date suit la langue.
@Config(application = Application::class, qualifiers = "fr")
class PapersScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `each paper says when it falls due`() {
        compose.setContent { BetterHusbandTheme(dynamicColor = false) { PapersScreen(previewPapersState, previewPapersActions) } }

        compose.onNodeWithText("Date passée depuis 3 jours").assertExists()
        compose.onNodeWithText("Dans 12 jours · 1 février 2027").assertExists()
        compose.onNodeWithText("Chaque année").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Le 30 juin 2027"))
    }

    @Test
    fun `a paper is handled from its button and edited from its row`() {
        var handled: Paper? = null
        var edited: Paper? = null
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                PapersScreen(previewPapersState, previewPapersActions.copy(onMarkHandled = { handled = it }, onEdit = { edited = it }))
            }
        }
        val first =
            previewPapersState.papers
                .orEmpty()
                .first()
                .paper

        compose.onNodeWithContentDescription("C'est réglé\u00A0: ${first.title}").performClick()
        compose.onNodeWithText(first.title).performClick()

        assertThat(handled).isEqualTo(first)
        assertThat(edited).isEqualTo(first)
    }

    @Test
    fun `an idea opens a new sheet with its title`() {
        var opened: String? = null
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                PapersScreen(previewPapersState, previewPapersActions.copy(onNew = { opened = it }))
            }
        }
        val idea = previewPapersState.suggestions.first()

        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Ajouter : $idea"))
        compose.onNodeWithContentDescription("Ajouter : $idea").performClick()

        assertThat(opened).isEqualTo(idea)
    }

    @Test
    fun `a new sheet needs a date before saving and has nothing to delete`() {
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                PapersScreen(previewPapersState.copy(editor = PaperEditorState(title = "Passeport")), previewPapersActions)
            }
        }

        compose.onNodeWithText("Nouvelle échéance").assertExists()
        compose.onNodeWithText("Enregistrer").assertIsNotEnabled()
        compose.onNodeWithText("Supprimer").assertDoesNotExist()
    }
}
