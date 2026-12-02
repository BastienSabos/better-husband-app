package com.bastiensabos.betterhusband.feature.rituals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.domain.model.Ritual
import com.bastiensabos.betterhusband.domain.model.RitualRhythm
import com.bastiensabos.betterhusband.ui.component.BackTopBar
import com.bastiensabos.betterhusband.ui.component.Heading
import com.bastiensabos.betterhusband.ui.component.UndoSnackbarEffect
import com.bastiensabos.betterhusband.ui.theme.AppTheme
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import java.time.LocalDate

data class RitualsActions(
    val onBack: () -> Unit,
    val onDraftChange: (String) -> Unit,
    val onDraftRhythmChange: (RitualRhythm) -> Unit,
    val onAdd: () -> Unit,
    val onAddSuggestion: (String) -> Unit,
    val onDelete: (Ritual) -> Unit,
    val onUndo: () -> Unit = {},
    val onUndoDismissed: () -> Unit = {},
)

@Composable
fun RitualsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RitualsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RitualsScreen(
        uiState = uiState,
        actions =
            RitualsActions(
                onBack = onBack,
                onDraftChange = viewModel::onDraftChange,
                onDraftRhythmChange = viewModel::onDraftRhythmChange,
                onAdd = viewModel::onAdd,
                onAddSuggestion = viewModel::onAddSuggestion,
                onDelete = viewModel::onDelete,
                onUndo = viewModel::onUndo,
                onUndoDismissed = viewModel::onUndoDismissed,
            ),
        modifier = modifier,
    )
}

/** « Nos rituels » : ceux qu'on s'est choisis, puis de quoi en ajouter. Ils se cochent depuis l'accueil. */
@Composable
fun RitualsScreen(
    uiState: RitualsUiState,
    actions: RitualsActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    val snackbar = remember { SnackbarHostState() }
    UndoSnackbarEffect(uiState.undo, snackbar, onUndo = actions.onUndo, onDismiss = actions.onUndoDismissed)
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.rituals_title), onBack = actions.onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = spacing.screen, end = spacing.screen, top = spacing.md, bottom = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            item { Text(stringResource(R.string.rituals_intro)) }
            item { Heading(text = stringResource(R.string.rituals_mine_title), style = MaterialTheme.typography.titleLarge) }
            val rituals = uiState.rituals
            when {
                rituals == null -> {
                    item { CircularProgressIndicator() }
                }

                rituals.isEmpty() -> {
                    item {
                        Text(
                            stringResource(R.string.rituals_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    items(rituals, key = { it.id }) { ritual -> RitualRow(ritual, onDelete = { actions.onDelete(ritual) }) }
                }
            }
            item { Heading(text = stringResource(R.string.rituals_add_title), style = MaterialTheme.typography.titleLarge) }
            item { RhythmPicker(uiState.draftRhythm, actions.onDraftRhythmChange) }
            item {
                OutlinedTextField(
                    value = uiState.draft,
                    onValueChange = actions.onDraftChange,
                    label = { Text(stringResource(R.string.rituals_input_label)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { actions.onAdd() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Button(
                    onClick = actions.onAdd,
                    enabled = uiState.canAdd,
                    modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget),
                ) {
                    Text(stringResource(R.string.rituals_add))
                }
            }
            if (uiState.suggestions.isNotEmpty()) {
                item { Heading(text = stringResource(R.string.rituals_ideas_title), style = MaterialTheme.typography.titleMedium) }
                items(uiState.suggestions, key = { "idea-$it" }) { idea -> SuggestionRow(idea, onAdd = { actions.onAddSuggestion(idea) }) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RhythmPicker(
    rhythm: RitualRhythm,
    onChange: (RitualRhythm) -> Unit,
) {
    val spacing = AppTheme.spacing
    FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.xs), modifier = Modifier.selectableGroup()) {
        RitualRhythm.entries.forEach { option ->
            FilterChip(
                selected = rhythm == option,
                onClick = { onChange(option) },
                label = { Text(stringResource(option.label)) },
                modifier = Modifier.heightIn(min = spacing.touchTarget).semantics { role = Role.RadioButton },
            )
        }
    }
}

@Composable
private fun RitualRow(
    ritual: Ritual,
    onDelete: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(ritual.title) },
        supportingContent = { Text(stringResource(ritual.rhythm.label)) },
        trailingContent = {
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.rituals_delete_description, ritual.title))
            }
        },
    )
}

@Composable
private fun SuggestionRow(
    idea: String,
    onAdd: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(idea) },
        trailingContent = {
            IconButton(onClick = onAdd) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.rituals_add_description, idea))
            }
        },
    )
}

private val RitualRhythm.label: Int
    get() =
        when (this) {
            RitualRhythm.DAILY -> R.string.rituals_daily
            RitualRhythm.WEEKLY -> R.string.rituals_weekly
        }

internal val previewRitualsState =
    RitualsUiState(
        rituals =
            listOf(
                Ritual(1, "Un câlin de six secondes au retour", RitualRhythm.DAILY, LocalDate.of(2027, 1, 4)),
                Ritual(2, "Une soirée à deux, même à la maison", RitualRhythm.WEEKLY, LocalDate.of(2027, 1, 4)),
            ),
        suggestions = listOf("Un bisou sans se presser, en se quittant le matin", "Dix minutes sans téléphone pour se parler le soir"),
    )

internal val previewRitualsActions = RitualsActions({}, {}, {}, {}, {}, {})

@Preview(showBackground = true)
@Composable
private fun RitualsPreview() {
    BetterHusbandTheme(dynamicColor = false) { RitualsScreen(previewRitualsState, previewRitualsActions) }
}

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun RitualsEmptyLargeFontPreview() {
    BetterHusbandTheme(dynamicColor = false) {
        RitualsScreen(RitualsUiState(rituals = emptyList(), suggestions = previewRitualsState.suggestions), previewRitualsActions)
    }
}

@Preview(showBackground = true)
@Composable
private fun RitualsLoadingPreview() {
    BetterHusbandTheme(dynamicColor = false) { RitualsScreen(RitualsUiState(), previewRitualsActions) }
}
