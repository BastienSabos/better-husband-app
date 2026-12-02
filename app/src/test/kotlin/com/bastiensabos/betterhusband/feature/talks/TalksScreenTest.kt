package com.bastiensabos.betterhusband.feature.talks

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bastiensabos.betterhusband.domain.model.TalkPrep
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
// Application nue : celle de l'appli charge SQLCipher, absent de la JVM.
@Config(application = Application::class)
class TalksScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `a prepared talk shows its request and opens on tap`() {
        var opened: TalkPrep? = null
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TalksScreen(TalksUiState(talks = previewTalks), previewTalksActions.copy(onOpen = { opened = it }))
            }
        }

        compose.onNodeWithText("Ta demande : Qu'on alterne le coucher des enfants, un soir sur deux").assertExists()
        compose.onNodeWithText("Discussion faite").assertExists()
        compose.onNodeWithText("Le partage des tâches le soir").performClick()

        assertThat(opened?.id).isEqualTo(1)
    }

    @Test
    fun `a new sheet cannot be saved without a topic and has nothing to delete`() {
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TalksScreen(TalksUiState(talks = emptyList(), editor = TalkEditorState()), previewTalksActions)
            }
        }

        compose.onNodeWithText("Nouvelle discussion").assertExists()
        compose.onNodeWithText("Enregistrer").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Supprimer la fiche").assertDoesNotExist()
        compose.onNodeWithText("La discussion a eu lieu").assertDoesNotExist()
    }

    @Test
    fun `an existing sheet can be marked as done`() {
        var done: Boolean? = null
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                TalksScreen(
                    TalksUiState(talks = previewTalks, editor = previewTalkEditor),
                    previewTalksActions.copy(onDoneChange = { done = it }),
                )
            }
        }

        compose.onNodeWithText("La discussion a eu lieu").performScrollTo().performClick()

        assertThat(done).isTrue()
    }
}
