package com.bastiensabos.betterhusband.feature.together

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
import com.bastiensabos.betterhusband.domain.model.TogetherItem
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
// Application nue : celle de l'appli charge SQLCipher, absent de la JVM.
// Français : la date « Fait le 16 janvier 2027 » suit la langue du téléphone.
@Config(application = Application::class, qualifiers = "fr")
class TogetherScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val first = previewTogetherState.toDo.orEmpty().first()

    @Test
    fun `a thing to do opens the done dialog from its check icon`() {
        var opened: TogetherItem? = null
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TogetherScreen(previewTogetherState, previewTogetherActions.copy(onOpenDone = { opened = it }))
            }
        }

        compose.onNodeWithContentDescription("Marquer comme fait : ${first.text}").performClick()

        assertThat(opened).isEqualTo(first)
    }

    @Test
    fun `what was done shows its date and memory, and an empty field cannot be added`() {
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) { TogetherScreen(previewTogetherState, previewTogetherActions) }
        }

        val list = compose.onNode(hasScrollAction())
        list.performScrollToNode(hasText("Ajouter à la liste"))
        compose.onNodeWithText("Ajouter à la liste").assertIsNotEnabled()
        list.performScrollToNode(hasText("Fait le 16 janvier 2027"))
        compose.onNodeWithText("On a ri tout le cours.").assertExists()
    }

    @Test
    fun `an idea is added in one tap`() {
        var added: String? = null
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TogetherScreen(previewTogetherState, previewTogetherActions.copy(onAddSuggestion = { added = it }))
            }
        }

        val idea = previewTogetherState.suggestions.first()
        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Ajouter : $idea"))
        compose.onNodeWithContentDescription("Ajouter : $idea").performClick()

        assertThat(added).isEqualTo(idea)
    }

    @Test
    fun `a thing is removed from its bin, to do or already done`() {
        val removed = mutableListOf<TogetherItem>()
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TogetherScreen(previewTogetherState, previewTogetherActions.copy(onDelete = { removed += it }))
            }
        }
        val done = previewTogetherState.done.first()

        compose.onNodeWithContentDescription("Retirer\u00A0: ${first.text}").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Retirer\u00A0: ${done.text}"))
        compose.onNodeWithContentDescription("Retirer\u00A0: ${done.text}").performClick()

        assertThat(removed).containsExactly(first, done).inOrder()
    }

    @Test
    fun `the done dialog saves or cancels`() {
        var saved = false
        var cancelled = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TogetherScreen(
                    previewTogetherState.copy(doneDialog = DoneDialogState(first)),
                    previewTogetherActions.copy(onConfirmDone = { saved = true }, onDismissDone = { cancelled = true }),
                )
            }
        }

        compose.onNodeWithText("Un mot pour t'en souvenir (facultatif)").assertExists()
        compose.onNodeWithText("Enregistrer").performClick()
        compose.onNodeWithText("Annuler").performClick()

        assertThat(saved).isTrue()
        assertThat(cancelled).isTrue()
    }
}
