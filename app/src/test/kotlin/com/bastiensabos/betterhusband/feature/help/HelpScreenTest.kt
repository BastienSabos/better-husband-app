package com.bastiensabos.betterhusband.feature.help

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bastiensabos.betterhusband.domain.HelpChannel
import com.bastiensabos.betterhusband.domain.HelpLine
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
// Application nue : celle de l'appli charge SQLCipher, absent de la JVM.
@Config(application = Application::class)
class HelpScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val contacted = mutableListOf<HelpLine>()

    private fun show(canDial: Boolean = true) =
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                HelpScreen(onBack = {}, onContact = {
                    contacted += it
                    canDial
                })
            }
        }

    private fun HelpLine.label() = if (channel == HelpChannel.SMS) "Envoyer un SMS au $number" else "Appeler le $number"

    @Test
    fun `tapping a line hands it to the dialer`() {
        show()
        compose.onNodeWithText("Appeler le 3919").performScrollTo().performClick()
        assertThat(contacted).containsExactly(HelpLine.DOMESTIC_VIOLENCE)
    }

    @Test
    fun `the text emergency line offers to write, not to call`() {
        show()
        compose.onNodeWithText("Envoyer un SMS au 114").performScrollTo().performClick()
        assertThat(contacted).containsExactly(HelpLine.EMERGENCY_SMS)
    }

    @Test
    fun `every line has its button`() {
        show()
        HelpLine.entries.forEach { line -> compose.onNodeWithText(line.label()).performScrollTo() }
    }

    @Test
    fun `a device without phone says so instead of doing nothing`() {
        show(canDial = false)
        compose.onNodeWithText(HelpLine.SUICIDE_PREVENTION.label()).performScrollTo().performClick()
        compose.onNodeWithText("Cet appareil ne peut pas appeler. Compose le 3114 depuis un téléphone.").assertIsDisplayed()
    }
}
