package com.bastiensabos.betterhusband.feature.settings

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
class SettingsScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `tapping find help opens the help page`() {
        var opened = false
        compose.setContent {
            BetterHusbandTheme(dynamicColor = false) {
                SettingsScreen(onBack = {}, onOpenCoupleProfile = {}, onOpenMyData = {}, onOpenHelp = { opened = true })
            }
        }
        compose.onNodeWithText("Trouver de l'aide").performClick()
        assertThat(opened).isTrue()
    }
}
