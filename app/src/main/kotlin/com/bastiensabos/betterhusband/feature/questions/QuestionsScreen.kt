package com.bastiensabos.betterhusband.feature.questions

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.bastiensabos.betterhusband.domain.QuestionTheme
import com.bastiensabos.betterhusband.ui.component.BackTopBar
import com.bastiensabos.betterhusband.ui.theme.AppTheme
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme

data class QuestionsActions(
    val onBack: () -> Unit,
    val onThemeChange: (QuestionTheme) -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
)

@Composable
fun QuestionsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuestionsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    QuestionsScreen(
        uiState = uiState,
        actions = QuestionsActions(onBack, viewModel::onThemeChange, viewModel::onNext, viewModel::onPrevious),
        modifier = modifier,
    )
}

/** Une question à poser à l'autre, en grand, et de quoi en piocher une autre. Rien n'est noté ni gardé. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionsScreen(
    uiState: QuestionsUiState,
    actions: QuestionsActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.questions_title), onBack = actions.onBack) },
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
            Text(stringResource(R.string.questions_intro), style = MaterialTheme.typography.bodyLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                QuestionTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = uiState.theme == theme,
                        onClick = { actions.onThemeChange(theme) },
                        label = { Text(stringResource(theme.labelRes())) },
                        modifier = Modifier.heightIn(min = spacing.touchTarget),
                    )
                }
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors =
                    CardDefaults.cardColors(
                        // Conteneur clair : le bordeaux plein reste réservé à l'attention du jour (docs/design-system.md).
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
            ) {
                Column(modifier = Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    // Région vivante : TalkBack lit la nouvelle question dès qu'on en pioche une.
                    Text(
                        text = uiState.question ?: stringResource(R.string.questions_empty),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    if (uiState.total > 0) {
                        Text(
                            stringResource(R.string.questions_progress, uiState.number, uiState.total),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            Button(
                onClick = actions.onNext,
                enabled = uiState.total > 0,
                modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget),
            ) { Text(stringResource(R.string.questions_next)) }
            OutlinedButton(
                onClick = actions.onPrevious,
                enabled = uiState.number > 1,
                modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget),
            ) { Text(stringResource(R.string.questions_previous)) }
            Text(stringResource(R.string.questions_tip), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@StringRes
private fun QuestionTheme.labelRes(): Int =
    when (this) {
        QuestionTheme.LIGHT -> R.string.questions_theme_light
        QuestionTheme.MEMORIES -> R.string.questions_theme_memories
        QuestionTheme.FUTURE -> R.string.questions_theme_future
        QuestionTheme.DEEP -> R.string.questions_theme_deep
        QuestionTheme.US -> R.string.questions_theme_us
    }

internal val previewQuestionsActions = QuestionsActions({}, {}, {}, {})

internal val previewQuestions =
    QuestionsUiState(
        theme = QuestionTheme.MEMORIES,
        question = "Quel est ton souvenir préféré de nous deux ?",
        number = 4,
        total = 30,
    )

@Preview(showBackground = true)
@Composable
private fun QuestionsScreenPreview() {
    BetterHusbandTheme(dynamicColor = false) { QuestionsScreen(previewQuestions, previewQuestionsActions) }
}

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun QuestionsScreenLargeFontPreview() {
    BetterHusbandTheme(dynamicColor = false) { QuestionsScreen(previewQuestions, previewQuestionsActions) }
}

@Preview(showBackground = true)
@Composable
private fun QuestionsScreenEmptyPreview() {
    BetterHusbandTheme(dynamicColor = false) { QuestionsScreen(QuestionsUiState(), previewQuestionsActions) }
}
