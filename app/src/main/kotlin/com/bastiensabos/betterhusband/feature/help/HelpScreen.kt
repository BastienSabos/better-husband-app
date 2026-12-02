package com.bastiensabos.betterhusband.feature.help

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.domain.HelpChannel
import com.bastiensabos.betterhusband.domain.HelpLine
import com.bastiensabos.betterhusband.domain.HelpTopic
import com.bastiensabos.betterhusband.ui.component.BackTopBar
import com.bastiensabos.betterhusband.ui.component.Heading
import com.bastiensabos.betterhusband.ui.theme.AppTheme
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import kotlinx.coroutines.launch

/** Branche la page sur le composeur ou la messagerie du téléphone : rien ne part sans que la personne appuie. */
@Composable
fun HelpRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    HideFromRecents(context)
    HelpScreen(
        onBack = onBack,
        onContact = { line ->
            val action = if (line.channel == HelpChannel.SMS) Intent.ACTION_SENDTO else Intent.ACTION_DIAL
            // ACTION_DIAL ouvre le composeur sans appeler : aucune permission, la personne garde la main.
            try {
                context.startActivity(Intent(action, line.uri.toUri()))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        },
        modifier = modifier,
    )
}

/**
 * Une personne surveillée appuie sur « Appeler », l'app passe en arrière-plan sur cette page : sans ce drapeau, l'aperçu
 * des applis récentes montrerait « Violences dans le couple » à qui regarde le téléphone, verrou activé ou non.
 */
@Composable
private fun HideFromRecents(context: Context) {
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        val wasSecure = window != null && window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { if (!wasSecure) window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

/** Page « Trouver de l'aide » : des lignes d'écoute et d'urgence, de la plus urgente à la moins urgente. */
@Composable
fun HelpScreen(
    onBack: () -> Unit,
    onContact: (HelpLine) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val noPhone = stringResource(R.string.help_no_phone)
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.help_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screen)
                    .padding(bottom = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Text(stringResource(R.string.help_intro), style = MaterialTheme.typography.bodyLarge)
            HelpTopic.entries.forEach { topic ->
                // Juste avant les violences : lu avant d'appeler, sans repousser les numéros d'urgence.
                if (topic == HelpTopic.VIOLENCE) {
                    Text(
                        stringResource(R.string.help_discretion),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = spacing.xs),
                    )
                }
                Heading(stringResource(topic.title), MaterialTheme.typography.titleLarge, Modifier.padding(top = spacing.xs))
                if (topic == HelpTopic.COUPLE) {
                    Text(stringResource(R.string.help_couple_body), style = MaterialTheme.typography.bodyMedium)
                }
                topic.lines.forEach { line ->
                    HelpLineCard(
                        line,
                        onContact = {
                            if (!onContact(line)) scope.launch { snackbar.showSnackbar(noPhone.format(line.number)) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpLineCard(
    line: HelpLine,
    onContact: () -> Unit,
) {
    val spacing = AppTheme.spacing
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Text(stringResource(line.title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(line.body), style = MaterialTheme.typography.bodyMedium)
            val isSms = line.channel == HelpChannel.SMS
            val spoken =
                stringResource(
                    if (isSms) R.string.help_sms_a11y else R.string.help_call_a11y,
                    line.spokenNumber,
                    stringResource(line.title),
                )
            FilledTonalButton(
                onClick = onContact,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = spacing.touchTarget)
                        .semantics { contentDescription = spoken },
            ) {
                Icon(if (isSms) Icons.Outlined.Sms else Icons.Outlined.Call, contentDescription = null)
                Text(
                    stringResource(if (isSms) R.string.help_sms else R.string.help_call, line.number),
                    modifier = Modifier.padding(start = spacing.xs),
                )
            }
        }
    }
}

private val HelpTopic.title: Int
    @StringRes get() =
        when (this) {
            HelpTopic.EMERGENCY -> R.string.help_topic_emergency
            HelpTopic.VIOLENCE -> R.string.help_topic_violence
            HelpTopic.DISTRESS -> R.string.help_topic_distress
            HelpTopic.PARENTS -> R.string.help_topic_parents
            HelpTopic.COUPLE -> R.string.help_topic_couple
        }

private val HelpLine.title: Int
    @StringRes get() =
        when (this) {
            HelpLine.POLICE -> R.string.help_line_police
            HelpLine.SAMU -> R.string.help_line_samu
            HelpLine.EUROPEAN_EMERGENCY -> R.string.help_line_112
            HelpLine.EMERGENCY_SMS -> R.string.help_line_114
            HelpLine.DOMESTIC_VIOLENCE -> R.string.help_line_3919
            HelpLine.VICTIM_SUPPORT -> R.string.help_line_116006
            HelpLine.VIOLENCE_AUTHORS -> R.string.help_line_authors
            HelpLine.SUICIDE_PREVENTION -> R.string.help_line_3114
            HelpLine.SOS_AMITIE -> R.string.help_line_sos_amitie
            HelpLine.PARENTS_BABY -> R.string.help_line_parents_baby
            HelpLine.PARENTS_IN_CRISIS -> R.string.help_line_parents_crisis
            HelpLine.CHILD_IN_DANGER -> R.string.help_line_119
        }

private val HelpLine.body: Int
    @StringRes get() =
        when (this) {
            HelpLine.POLICE -> R.string.help_line_police_body
            HelpLine.SAMU -> R.string.help_line_samu_body
            HelpLine.EUROPEAN_EMERGENCY -> R.string.help_line_112_body
            HelpLine.EMERGENCY_SMS -> R.string.help_line_114_body
            HelpLine.DOMESTIC_VIOLENCE -> R.string.help_line_3919_body
            HelpLine.VICTIM_SUPPORT -> R.string.help_line_116006_body
            HelpLine.VIOLENCE_AUTHORS -> R.string.help_line_authors_body
            HelpLine.SUICIDE_PREVENTION -> R.string.help_line_3114_body
            HelpLine.SOS_AMITIE -> R.string.help_line_sos_amitie_body
            HelpLine.PARENTS_BABY -> R.string.help_line_parents_baby_body
            HelpLine.PARENTS_IN_CRISIS -> R.string.help_line_parents_crisis_body
            HelpLine.CHILD_IN_DANGER -> R.string.help_line_119_body
        }

@Preview(showBackground = true)
@Composable
private fun HelpScreenPreview() {
    BetterHusbandTheme(dynamicColor = false) { HelpScreen(onBack = {}, onContact = { true }) }
}

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun HelpScreenLargeFontPreview() {
    BetterHusbandTheme(dynamicColor = false) { HelpScreen(onBack = {}, onContact = { true }) }
}
