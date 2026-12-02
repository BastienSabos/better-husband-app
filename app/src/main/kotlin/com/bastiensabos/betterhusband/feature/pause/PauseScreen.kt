package com.bastiensabos.betterhusband.feature.pause

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.domain.PauseMath
import com.bastiensabos.betterhusband.ui.component.BackTopBar
import com.bastiensabos.betterhusband.ui.component.Heading
import com.bastiensabos.betterhusband.ui.theme.AppTheme
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

data class PauseActions(
    val onBack: () -> Unit,
    val onStart: (Long) -> Unit,
    val onResume: () -> Unit,
)

@Composable
fun PauseRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PauseViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshDay()
        onPauseOrDispose {}
    }
    PauseScreen(uiState, PauseActions(onBack, viewModel::onStart, viewModel::onResume), modifier)
}

/** « Faire une pause » : l'appli se met en retrait quelques jours, sans rien briser. */
@Composable
fun PauseScreen(
    uiState: PauseUiState,
    actions: PauseActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.pause_title), onBack = actions.onBack) },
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
            val until = uiState.pausedUntil
            when {
                !uiState.loaded -> CircularProgressIndicator()
                until != null -> Paused(until, actions.onResume)
                else -> Choices(actions.onStart)
            }
        }
    }
}

@Composable
private fun Paused(
    until: LocalDate,
    onResume: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val untilText = remember(until, locale) { until.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)) }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
        Heading(text = stringResource(R.string.pause_active, untilText), style = MaterialTheme.typography.titleLarge)
        Button(onClick = onResume, modifier = Modifier.fillMaxWidth().heightIn(min = AppTheme.spacing.touchTarget)) {
            Text(stringResource(R.string.pause_resume))
        }
    }
}

@Composable
private fun Choices(onStart: (Long) -> Unit) {
    val spacing = AppTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        // L'explication ne sert qu'avant de choisir : en pause, l'écran va droit à la date et à la reprise.
        Text(stringResource(R.string.pause_intro))
        Heading(text = stringResource(R.string.pause_choose), style = MaterialTheme.typography.titleLarge)
        PauseMath.PRESET_DAYS.forEach { days ->
            val label = stringResource(durationLabel(days))
            val description = stringResource(R.string.pause_start_description, label)
            FilledTonalButton(
                onClick = { onStart(days) },
                modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget).semantics { contentDescription = description },
            ) {
                Text(label)
            }
        }
    }
}

private fun durationLabel(days: Long): Int =
    when (days) {
        7L -> R.string.pause_one_week
        14L -> R.string.pause_two_weeks
        else -> R.string.pause_one_month
    }

internal val previewPauseActions = PauseActions({}, {}, {})

@Preview(showBackground = true)
@Composable
private fun PauseChoicesPreview() {
    BetterHusbandTheme(dynamicColor = false) { PauseScreen(PauseUiState(loaded = true), previewPauseActions) }
}

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun PauseActiveLargeFontPreview() {
    BetterHusbandTheme(dynamicColor = false) {
        PauseScreen(PauseUiState(loaded = true, pausedUntil = LocalDate.of(2027, 1, 26)), previewPauseActions)
    }
}

@Preview(showBackground = true)
@Composable
private fun PauseLoadingPreview() {
    BetterHusbandTheme(dynamicColor = false) { PauseScreen(PauseUiState(), previewPauseActions) }
}
