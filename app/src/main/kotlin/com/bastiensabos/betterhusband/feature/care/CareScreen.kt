package com.bastiensabos.betterhusband.feature.care

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.domain.CareMath
import com.bastiensabos.betterhusband.ui.component.BackTopBar
import com.bastiensabos.betterhusband.ui.component.Heading
import com.bastiensabos.betterhusband.ui.component.HideFromRecents
import com.bastiensabos.betterhusband.ui.theme.AppTheme
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme

data class CareActions(
    val onBack: () -> Unit,
    val onStart: () -> Unit,
    val onStop: () -> Unit,
    val onMoreIdeas: () -> Unit,
    val onOpenTasks: () -> Unit,
)

@Composable
fun CareRoute(
    onBack: () -> Unit,
    onOpenTasks: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CareViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CareScreen(
        uiState = uiState,
        actions =
            CareActions(
                onBack = onBack,
                onStart = viewModel::onStart,
                onStop = viewModel::onStop,
                onMoreIdeas = viewModel::onMoreIdeas,
                onOpenTasks = onOpenTasks,
            ),
        modifier = modifier,
    )
}

/** « Quand l'autre est malade » : des gestes simples pendant quelques jours, puis on revient au quotidien. */
@Composable
fun CareScreen(
    uiState: CareUiState,
    actions: CareActions,
    modifier: Modifier = Modifier,
) {
    // Le titre de l'écran dit déjà que quelqu'un est malade : rien à montrer dans les applications récentes.
    HideFromRecents()
    val spacing = AppTheme.spacing
    val name = uiState.partnerName ?: stringResource(R.string.care_partner_fallback)
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.care_title), onBack = actions.onBack) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(spacing.screen),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            when {
                !uiState.loaded -> CircularProgressIndicator()
                uiState.active -> ActiveCare(uiState, name, actions)
                else -> InactiveCare(name, actions.onStart)
            }
            Text(
                text = stringResource(R.string.care_urgent),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InactiveCare(
    name: String,
    onStart: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
        Text(stringResource(R.string.care_intro, name))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().heightIn(min = AppTheme.spacing.touchTarget)) {
            Text(stringResource(R.string.care_start, name))
        }
    }
}

@Composable
private fun ActiveCare(
    uiState: CareUiState,
    name: String,
    actions: CareActions,
) {
    val spacing = AppTheme.spacing
    val daysLeft = (CareMath.MAX_DAYS - uiState.daysSince).toInt()
    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Heading(text = stringResource(R.string.care_active_title, name), style = MaterialTheme.typography.headlineSmall)
        Text(pluralStringResource(R.plurals.care_days_left, daysLeft, daysLeft))
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            uiState.gestures.forEach { GestureCard(it) }
        }
        OutlinedButton(
            onClick = actions.onMoreIdeas,
            // Bordure et texte plus marqués que par défaut : le bouton ne doit pas avoir l'air désactivé.
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget),
        ) {
            Text(stringResource(R.string.care_more))
        }
        Text(stringResource(R.string.care_tasks_body))
        TextButton(onClick = actions.onOpenTasks, modifier = Modifier.heightIn(min = spacing.touchTarget)) {
            Text(stringResource(R.string.care_tasks_action))
        }
        Button(onClick = actions.onStop, modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget)) {
            Text(stringResource(R.string.care_stop, name))
        }
    }
}

@Composable
private fun GestureCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = MaterialTheme.shapes.large,
    ) {
        Text(text = text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(AppTheme.spacing.md))
    }
}

internal val previewCareActions = CareActions({}, {}, {}, {}, {})

internal val previewCareActive =
    CareUiState(
        loaded = true,
        partnerName = "Camille",
        active = true,
        daysSince = 1,
        gestures =
            listOf(
                "Préparer une soupe ou un bouillon chaud",
                "Faire les courses de la semaine",
                "Laisser un plaid, de l'eau et la télécommande à portée de main",
            ),
    )

@Preview(showBackground = true)
@Composable
private fun CareActivePreview() {
    BetterHusbandTheme(dynamicColor = false) { CareScreen(previewCareActive, previewCareActions) }
}

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun CareInactiveLargeFontPreview() {
    BetterHusbandTheme(dynamicColor = false) {
        CareScreen(CareUiState(loaded = true, partnerName = "Camille"), previewCareActions)
    }
}

@Preview(showBackground = true)
@Composable
private fun CareLoadingPreview() {
    BetterHusbandTheme(dynamicColor = false) { CareScreen(CareUiState(), previewCareActions) }
}
