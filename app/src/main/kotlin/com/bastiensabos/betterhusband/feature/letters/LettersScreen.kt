package com.bastiensabos.betterhusband.feature.letters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.domain.LetterMath
import com.bastiensabos.betterhusband.domain.model.Letter
import com.bastiensabos.betterhusband.ui.component.BackTopBar
import com.bastiensabos.betterhusband.ui.component.DateField
import com.bastiensabos.betterhusband.ui.component.Heading
import com.bastiensabos.betterhusband.ui.component.HideFromRecents
import com.bastiensabos.betterhusband.ui.component.UndoSnackbarEffect
import com.bastiensabos.betterhusband.ui.theme.AppTheme
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

data class LettersActions(
    val onBack: () -> Unit,
    val onCompose: () -> Unit,
    val onCancelCompose: () -> Unit,
    val onBodyChange: (String) -> Unit,
    val onOpenOnChange: (LocalDate?) -> Unit,
    val onPreset: (Long) -> Unit,
    val onOtherPrompt: () -> Unit,
    val onSeal: () -> Unit,
    val onOpen: (Letter) -> Unit,
    val onDelete: (Letter) -> Unit,
    val onUndo: () -> Unit = {},
    val onUndoDismissed: () -> Unit = {},
)

@Composable
fun LettersRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LettersViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LettersScreen(
        uiState = uiState,
        actions =
            LettersActions(
                onBack = onBack,
                onCompose = viewModel::onCompose,
                onCancelCompose = viewModel::onCancelCompose,
                onBodyChange = viewModel::onBodyChange,
                onOpenOnChange = viewModel::onOpenOnChange,
                onPreset = viewModel::onPreset,
                onOtherPrompt = viewModel::onOtherPrompt,
                onSeal = viewModel::onSeal,
                onOpen = viewModel::onOpen,
                onDelete = viewModel::onDelete,
                onUndo = viewModel::onUndo,
                onUndoDismissed = viewModel::onUndoDismissed,
            ),
        modifier = modifier,
    )
}

/** « Lettres pour plus tard » : en écrire une, la sceller jusqu'à une date, l'ouvrir le jour venu. */
@Composable
fun LettersScreen(
    uiState: LettersUiState,
    actions: LettersActions,
    modifier: Modifier = Modifier,
) {
    // Des mots intimes : rien dans l'aperçu des applications récentes.
    HideFromRecents()
    val spacing = AppTheme.spacing
    val snackbar = remember { SnackbarHostState() }
    UndoSnackbarEffect(uiState.undo, snackbar, onUndo = actions.onUndo, onDismiss = actions.onUndoDismissed)
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.letters_title), onBack = actions.onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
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
            Text(stringResource(R.string.letters_intro))
            val draft = uiState.draft
            if (draft == null) {
                Button(onClick = actions.onCompose, modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget)) {
                    Text(stringResource(R.string.letters_compose))
                }
            } else {
                DraftEditor(draft, actions)
            }
            Heading(text = stringResource(R.string.letters_mine_title), style = MaterialTheme.typography.titleLarge)
            val letters = uiState.letters
            when {
                letters == null -> CircularProgressIndicator()
                letters.isEmpty() -> Text(stringResource(R.string.letters_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> letters.forEach { LetterCard(it, actions) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DraftEditor(
    draft: LetterDraft,
    actions: LettersActions,
) {
    val spacing = AppTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        draft.prompt?.let {
            Text(stringResource(R.string.letters_prompt), style = MaterialTheme.typography.labelLarge)
            Text(it, style = MaterialTheme.typography.bodyLarge)
            TextButton(onClick = actions.onOtherPrompt, modifier = Modifier.heightIn(min = spacing.touchTarget)) {
                Text(stringResource(R.string.letters_other_prompt))
            }
        }
        OutlinedTextField(
            value = draft.body,
            onValueChange = actions.onBodyChange,
            label = { Text(stringResource(R.string.letters_body_label)) },
            minLines = BODY_MIN_LINES,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        DateField(
            label = stringResource(R.string.letters_open_on_label),
            value = draft.openOn,
            onValueChange = actions.onOpenOnChange,
        )
        if (draft.openOn != null && !LetterMath.isValidOpenOn(draft.openOn, draft.today)) {
            Text(
                text = stringResource(R.string.letters_open_on_invalid),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.xs), modifier = Modifier.selectableGroup()) {
            LetterMath.PRESET_MONTHS.forEach { months ->
                FilterChip(
                    selected = draft.openOn == draft.today.plusMonths(months),
                    onClick = { actions.onPreset(months) },
                    label = { Text(stringResource(presetLabel(months))) },
                    modifier = Modifier.heightIn(min = spacing.touchTarget).semantics { role = Role.RadioButton },
                )
            }
        }
        Text(
            text = stringResource(R.string.letters_draft_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = actions.onSeal,
            enabled = draft.canSeal,
            modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget),
        ) {
            Text(stringResource(R.string.letters_seal))
        }
        TextButton(onClick = actions.onCancelCompose, modifier = Modifier.heightIn(min = spacing.touchTarget)) {
            Text(stringResource(R.string.letters_cancel))
        }
    }
}

@Composable
private fun LetterCard(
    row: LetterRow,
    actions: LettersActions,
) {
    val spacing = AppTheme.spacing
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale) }
    val letter = row.letter
    OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(modifier = Modifier.padding(spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            when (row.status) {
                LetterStatus.SEALED -> {
                    Heading(
                        text = stringResource(R.string.letters_sealed_until, letter.openOn.format(formatter)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(R.string.letters_written_on, letter.writtenOn.format(formatter)))
                }

                LetterStatus.READY -> {
                    Heading(text = stringResource(R.string.letters_ready), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.letters_written_on, letter.writtenOn.format(formatter)))
                    val openDescription = stringResource(R.string.letters_open_description, letter.writtenOn.format(formatter))
                    Button(
                        onClick = { actions.onOpen(letter) },
                        modifier = Modifier.heightIn(min = spacing.touchTarget).semantics { contentDescription = openDescription },
                    ) {
                        Text(stringResource(R.string.letters_open))
                    }
                }

                LetterStatus.OPENED -> {
                    Heading(
                        text = stringResource(R.string.letters_written_on, letter.writtenOn.format(formatter)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(letter.body, style = MaterialTheme.typography.bodyLarge)
                }
            }
            val deleteDescription = stringResource(R.string.letters_delete_description, letter.writtenOn.format(formatter))
            TextButton(
                onClick = { actions.onDelete(letter) },
                modifier = Modifier.heightIn(min = spacing.touchTarget).semantics { contentDescription = deleteDescription },
            ) {
                Text(stringResource(R.string.letters_delete))
            }
        }
    }
}

private fun presetLabel(months: Long): Int =
    when (months) {
        1L -> R.string.letters_in_one_month
        6L -> R.string.letters_in_six_months
        else -> R.string.letters_in_one_year
    }

private const val BODY_MIN_LINES = 6

private val previewToday = LocalDate.of(2027, 1, 20)

internal val previewLettersState =
    LettersUiState(
        letters =
            listOf(
                LetterRow(Letter(1, "Pour notre anniversaire", previewToday.minusYears(1), previewToday), LetterStatus.READY),
                LetterRow(Letter(2, "Dans six mois", previewToday, previewToday.plusMonths(6)), LetterStatus.SEALED),
                LetterRow(
                    Letter(
                        3,
                        "Je voulais te dire merci pour cette année. Tu as tenu bon quand moi je flanchais.",
                        previewToday.minusYears(2),
                        previewToday.minusYears(1),
                        openedOn = previewToday.minusYears(1),
                    ),
                    LetterStatus.OPENED,
                ),
            ),
    )

internal val previewDraftState =
    LettersUiState(
        letters = emptyList(),
        draft =
            LetterDraft(
                body = "",
                openOn = previewToday.plusYears(1),
                prompt = "Un souvenir récent qui me fait sourire",
                today = previewToday,
            ),
    )

internal val previewLettersActions = LettersActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {})

@Preview(showBackground = true)
@Composable
private fun LettersPreview() {
    BetterHusbandTheme(dynamicColor = false) { LettersScreen(previewLettersState, previewLettersActions) }
}

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun LettersDraftLargeFontPreview() {
    BetterHusbandTheme(dynamicColor = false) { LettersScreen(previewDraftState, previewLettersActions) }
}

@Preview(showBackground = true)
@Composable
private fun LettersLoadingPreview() {
    BetterHusbandTheme(dynamicColor = false) { LettersScreen(LettersUiState(), previewLettersActions) }
}
