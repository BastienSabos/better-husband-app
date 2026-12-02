package com.bastiensabos.betterhusband.feature.repair

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.ui.component.BackTopBar
import com.bastiensabos.betterhusband.ui.component.Heading
import com.bastiensabos.betterhusband.ui.theme.AppTheme
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme

data class RepairActions(
    /** Quitte l'écran. */
    val onBack: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onOtherGesture: () -> Unit,
    val onOpenHelp: () -> Unit,
)

@Composable
fun RepairRoute(
    onBack: () -> Unit,
    onOpenHelp: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RepairViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RepairScreen(
        uiState = uiState,
        actions =
            RepairActions(
                onBack = onBack,
                onNext = viewModel::onNext,
                onPrevious = viewModel::onPrevious,
                onOtherGesture = viewModel::onOtherGesture,
                onOpenHelp = onOpenHelp,
            ),
        modifier = modifier,
    )
}

/** « Réparer après une dispute » : une étape à la fois. Le retour revient à l'étape d'avant, puis quitte l'écran. */
@Composable
fun RepairScreen(
    uiState: RepairUiState,
    actions: RepairActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    // Depuis la première étape, ou une fois le parcours fini, le retour quitte l'écran ; sinon il revient d'une étape.
    val stepsBack = uiState.step != RepairStep.PAUSE && uiState.step != RepairStep.DONE
    val back = if (stepsBack) actions.onPrevious else actions.onBack
    BackHandler(enabled = stepsBack, onBack = actions.onPrevious)
    // Un défilement par étape : la suivante s'ouvre en haut, sur son titre, même en police agrandie.
    val scroll = key(uiState.step) { rememberScrollState() }
    Scaffold(modifier = modifier, topBar = { BackTopBar(title = stringResource(R.string.repair_title), onBack = back) }) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(scroll)
                    .padding(spacing.screen),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            if (uiState.step != RepairStep.DONE) {
                Text(
                    text = stringResource(R.string.repair_progress, uiState.step.ordinal + 1, STEP_COUNT),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // TalkBack annonce l'étape quand elle change : le bouton qui avait le focus vient de disparaître.
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            // Avant le parcours : qui a peur doit voir l'aide avant d'être guidé vers la réconciliation.
            HelpHint(actions.onOpenHelp)
            when (uiState.step) {
                RepairStep.PAUSE -> PauseStep(actions.onNext)
                RepairStep.REFLECT -> ReflectStep(actions.onNext)
                RepairStep.GESTURE -> GestureStep(uiState.gesture, actions)
                RepairStep.DONE -> DoneStep(actions.onBack)
            }
        }
    }
}

@Composable
private fun PauseStep(onNext: () -> Unit) {
    StepColumn {
        Heading(text = stringResource(R.string.repair_pause_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.repair_pause_body))
        PromptCard(stringResource(R.string.repair_pause_quote))
        PrimaryButton(R.string.repair_pause_action, onNext)
    }
}

@Composable
private fun ReflectStep(onNext: () -> Unit) {
    StepColumn {
        Heading(text = stringResource(R.string.repair_reflect_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.repair_reflect_body))
        listOf(
            R.string.repair_reflect_question_why,
            R.string.repair_reflect_question_mine,
            R.string.repair_reflect_question_other,
        ).forEach {
            PromptCard(stringResource(it))
        }
        PrimaryButton(R.string.repair_reflect_action, onNext)
    }
}

@Composable
private fun GestureStep(
    gesture: String?,
    actions: RepairActions,
) {
    val spacing = AppTheme.spacing
    StepColumn {
        Heading(text = stringResource(R.string.repair_gesture_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.repair_gesture_body))
        gesture?.let { PromptCard(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        OutlinedButton(
            onClick = actions.onOtherGesture,
            // Bordure et texte plus marqués que par défaut : le bouton ne doit pas avoir l'air désactivé.
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget),
        ) {
            Text(stringResource(R.string.repair_gesture_other))
        }
        PrimaryButton(R.string.repair_gesture_action, actions.onNext)
    }
}

@Composable
private fun DoneStep(onFinish: () -> Unit) {
    StepColumn {
        Heading(text = stringResource(R.string.repair_done_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.repair_done_body))
        PrimaryButton(R.string.repair_done_action, onFinish)
    }
}

/** Une étape : un seul bloc émis, ses éléments espacés comme le reste de l'écran. */
@Composable
private fun StepColumn(content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) { content() }
}

@Composable
private fun PromptCard(
    text: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = MaterialTheme.shapes.large,
    ) {
        Text(text = text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(AppTheme.spacing.md))
    }
}

@Composable
private fun PrimaryButton(
    label: Int,
    onClick: () -> Unit,
) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = AppTheme.spacing.touchTarget)) {
        Text(stringResource(label))
    }
}

/** Coach, pas thérapeute : quand les disputes se répètent ou font peur, l'écran oriente vers des pros. */
@Composable
private fun HelpHint(onOpenHelp: () -> Unit) {
    Column {
        Text(text = stringResource(R.string.repair_help), style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = onOpenHelp, modifier = Modifier.heightIn(min = AppTheme.spacing.touchTarget)) {
            Text(stringResource(R.string.repair_help_action))
        }
    }
}

/** Les étapes comptées : toutes sauf le mot de la fin. */
private val STEP_COUNT = RepairStep.DONE.ordinal

internal val previewRepairActions = RepairActions({}, {}, {}, {}, {})

internal const val PREVIEW_GESTURE = "Propose une marche de dix minutes, côte à côte, sans reparler de la dispute."

@Preview(showBackground = true)
@Composable
private fun RepairPausePreview() {
    BetterHusbandTheme(dynamicColor = false) { RepairScreen(RepairUiState(), previewRepairActions) }
}

@Preview(showBackground = true)
@Composable
private fun RepairGesturePreview() {
    BetterHusbandTheme(dynamicColor = false) {
        RepairScreen(RepairUiState(RepairStep.GESTURE, PREVIEW_GESTURE), previewRepairActions)
    }
}

@Preview(showBackground = true)
@Composable
private fun RepairDonePreview() {
    BetterHusbandTheme(dynamicColor = false) { RepairScreen(RepairUiState(RepairStep.DONE), previewRepairActions) }
}

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun RepairReflectLargeFontPreview() {
    BetterHusbandTheme(dynamicColor = false) { RepairScreen(RepairUiState(RepairStep.REFLECT), previewRepairActions) }
}
