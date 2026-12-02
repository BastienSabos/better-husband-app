package com.bastiensabos.betterhusband.ui.component

import android.app.Application
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
// Application nue : celle de l'appli charge SQLCipher, absent de la JVM.
@Config(application = Application::class)
class SecureWindowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val secure: Boolean
        get() = compose.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0

    @Test
    fun `a sensitive screen stays hidden while the lock is off, and only while it is shown`() {
        var sensitive by mutableStateOf(true)
        compose.setContent {
            SecureWindow(compose.activity.window, always = false) {
                if (sensitive) HideFromRecents()
            }
        }
        compose.waitForIdle()
        assertThat(secure).isTrue()

        sensitive = false
        compose.waitForIdle()

        assertThat(secure).isFalse()
    }

    @Test
    fun `leaving a sensitive screen keeps the window hidden when the lock is on`() {
        var sensitive by mutableStateOf(true)
        compose.setContent {
            SecureWindow(compose.activity.window, always = true) {
                if (sensitive) HideFromRecents()
            }
        }

        sensitive = false
        compose.waitForIdle()

        assertThat(secure).isTrue()
    }
}
