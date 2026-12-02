package com.bastiensabos.betterhusband.ui.component

import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf

/** Nombre d'écrans sensibles affichés. Lu par [SecureWindow] ; une seule activité, donc un seul compteur. */
private val hideRequests = mutableIntStateOf(0)

/**
 * Seul endroit qui pose ou retire `FLAG_SECURE` : masqué dans l'aperçu des applis récentes (et sans capture) quand le
 * verrou est activé ([always]) ou qu'un écran sensible est affiché. Un seul écrivain : à la recréation de l'activité, le
 * réglage du verrou ne peut plus effacer le drapeau qu'un écran sensible vient de poser.
 */
@Composable
fun SecureWindow(
    window: Window,
    always: Boolean,
    content: @Composable () -> Unit,
) {
    val secure = always || hideRequests.intValue > 0
    LaunchedEffect(window, secure) {
        if (secure) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
    content()
}

/**
 * Masque l'écran dans l'aperçu des applis récentes tant qu'il est affiché, verrou activé ou non. Pour les pages qu'un
 * regard par-dessus l'épaule ne doit pas surprendre : aide, discussion préparée…
 */
@Composable
fun HideFromRecents() {
    DisposableEffect(Unit) {
        hideRequests.intValue++
        onDispose { hideRequests.intValue-- }
    }
}
