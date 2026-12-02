package com.bastiensabos.betterhusband.feature.repair

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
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
    /** Étape précédente ; `false` à la première. */
    val onPrevious: () -> Boolean,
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
    val back = { if (!actions.onPrevious()) actions.onBack() }
    BackHandler(enabled = uiState.step != RepairStep.PAUSE) { back() }
    Scaffold(modifier = modifier, topBar = { BackTopBar(title = stringResource(R.string.repair_title), onBack = back) }) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(spacing.screen),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            if (uiState.step != RepairStep.DONE) {
                Text(
                    text = stringResource(R.string.repair_progress, uiState.step.ordinal + 1, STEP_COUNT),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            when (uiState.step) {
                RepairStep.PAUSE -> PauseStep(actions.onNext)
                RepairStep.REFLECT -> ReflectStep(actions.onNext)
                RepairStep.GESTURE -> GestureStep(uiState.gesture, actions)
                RepairStep.DONE -> DoneStep(actions.onBack)
            }
            HelpHint(actions.onOpenHelp)
        }
    }
}

@Composable
private fun PauseStep(onNext: () -> Unit) {
    StepColumn {
        Heading(text = stringResource(R.string.repair_pause_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.repair_pause_body))
        QuoteCard(stringResource(R.string.repair_pause_quote))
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
            QuoteCard(stringResource(it))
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
        gesture?.let { QuoteCard(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        OutlinedButton(onClick = actions.onOtherGesture, modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget)) {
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
private fun QuoteCard(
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
    Column(modifier = Modifier.padding(top = AppTheme.spacing.sm)) {
        Text(text = stringResource(R.string.repair_help), style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = onOpenHelp, modifier = Modifier.heightIn(min = AppTheme.spacing.touchTarget)) {
            Text(stringResource(R.string.repair_help_action))
        }
    }
}

private const val STEP_COUNT = 3

internal val previewRepairActions = RepairActions({}, {}, { true }, {}, {})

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

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun RepairReflectLargeFontPreview() {
    BetterHusbandTheme(dynamicColor = false) { RepairScreen(RepairUiState(RepairStep.REFLECT), previewRepairActions) }
}
