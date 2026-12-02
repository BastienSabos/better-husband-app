package com.bastiensabos.betterhusband.feature.ideas

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
class IdeasScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the notebook opens the list of things to do together`() {
        var opened = false
        val actions = IdeasActions({}, {}, {}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {}, onOpenTogether = { opened = true })
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                IdeasScreen(IdeasUiState(list = IdeasListState.Ready(emptyList())), actions)
            }
        }

        compose.onNodeWithText("Voir nos envies à deux").performClick()

        assertThat(opened).isTrue()
    }
}
