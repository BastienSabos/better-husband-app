package com.bastiensabos.betterhusband.feature.papers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.domain.model.Paper
import com.bastiensabos.betterhusband.ui.component.BackTopBar
import com.bastiensabos.betterhusband.ui.component.DateField
import com.bastiensabos.betterhusband.ui.component.Heading
import com.bastiensabos.betterhusband.ui.component.UndoSnackbarEffect
import com.bastiensabos.betterhusband.ui.theme.AppTheme
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

data class PapersActions(
    val onBack: () -> Unit,
    val onNew: (String) -> Unit,
    val onEdit: (Paper) -> Unit,
    val onMarkHandled: (Paper) -> Unit,
    val onEditorTitleChange: (String) -> Unit,
    val onEditorDateChange: (LocalDate?) -> Unit,
    val onEditorYearlyChange: (Boolean) -> Unit,
    val onEditorNoteChange: (String) -> Unit,
    val onSaveEditor: () -> Unit,
    val onDeleteEditor: () -> Unit,
    val onDismissEditor: () -> Unit,
    val onUndo: () -> Unit = {},
    val onUndoDismissed: () -> Unit = {},
)

@Composable
fun PapersRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PapersViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PapersScreen(
        uiState = uiState,
        actions =
            PapersActions(
                onBack = onBack,
                onNew = viewModel::onNew,
                onEdit = viewModel::onEdit,
                onMarkHandled = viewModel::onMarkHandled,
                onEditorTitleChange = viewModel::onEditorTitleChange,
                onEditorDateChange = viewModel::onEditorDateChange,
                onEditorYearlyChange = viewModel::onEditorYearlyChange,
                onEditorNoteChange = viewModel::onEditorNoteChange,
                onSaveEditor = viewModel::onSaveEditor,
                onDeleteEditor = viewModel::onDeleteEditor,
                onDismissEditor = viewModel::onDismissEditor,
                onUndo = viewModel::onUndo,
                onUndoDismissed = viewModel::onUndoDismissed,
            ),
        modifier = modifier,
    )
}

/** « Papiers et échéances » : ce qui arrive, du plus proche au plus lointain, et de quoi en ajouter. */
@Composable
fun PapersScreen(
    uiState: PapersUiState,
    actions: PapersActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    val snackbar = remember { SnackbarHostState() }
    UndoSnackbarEffect(uiState.undo, snackbar, onUndo = actions.onUndo, onDismiss = actions.onUndoDismissed)
    uiState.editor?.let { PaperEditorDialog(it, actions) }
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.papers_title), onBack = actions.onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = spacing.screen, end = spacing.screen, top = spacing.md, bottom = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            item { Text(stringResource(R.string.papers_intro)) }
            item {
                Button(onClick = { actions.onNew("") }, modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget)) {
                    Text(stringResource(R.string.papers_add))
                }
            }
            val papers = uiState.papers
            when {
                papers == null -> item { CircularProgressIndicator() }
                papers.isEmpty() -> item { Text(stringResource(R.string.papers_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                else -> items(papers, key = { it.paper.id }) { PaperRowItem(it, actions) }
            }
            if (uiState.suggestions.isNotEmpty()) {
                item { Heading(text = stringResource(R.string.papers_ideas_title), style = MaterialTheme.typography.titleMedium) }
                items(uiState.suggestions.take(MAX_SHOWN_IDEAS), key = { "idea-$it" }) { idea ->
                    ListItem(
                        headlineContent = { Text(idea) },
                        trailingContent = {
                            IconButton(onClick = { actions.onNew(idea) }) {
                                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.papers_idea_description, idea))
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PaperRowItem(
    row: PaperRow,
    actions: PapersActions,
) {
    val paper = row.paper
    ListItem(
        modifier =
            Modifier.clickable(onClickLabel = stringResource(R.string.papers_edit_label), role = Role.Button) {
                actions.onEdit(paper)
            },
        headlineContent = { Text(paper.title) },
        supportingContent = {
            Column {
                // Une date passée se dit sans rouge ni reproche : le texte suffit.
                Text(dueText(row), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (paper.yearly) Text(stringResource(R.string.papers_yearly))
                if (paper.note.isNotBlank()) Text(paper.note, fontStyle = FontStyle.Italic)
                // Sous le texte plutôt qu'à droite : en police agrandie, le titre garde toute la largeur.
                val handledDescription = stringResource(R.string.papers_handled_description, paper.title)
                OutlinedButton(
                    onClick = { actions.onMarkHandled(paper) },
                    modifier =
                        Modifier
                            .padding(top = AppTheme.spacing.xs)
                            .heightIn(min = AppTheme.spacing.touchTarget)
                            .semantics { contentDescription = handledDescription },
                ) { Text(stringResource(R.string.papers_handled_action)) }
            }
        },
    )
}

@Composable
private fun dueText(row: PaperRow): String {
    val days = row.daysUntil
    val locale = LocalConfiguration.current.locales[0]
    val date =
        remember(row.paper.dueOn, locale) { row.paper.dueOn.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)) }
    return when {
        days < 0 -> pluralStringResource(R.plurals.papers_late, (-days).toInt(), (-days).toInt())
        days == 0L -> stringResource(R.string.papers_today)
        days <= SOON_DAYS -> pluralStringResource(R.plurals.papers_in_days, days.toInt(), days.toInt(), date)
        else -> stringResource(R.string.papers_on_date, date)
    }
}

@Composable
private fun PaperEditorDialog(
    state: PaperEditorState,
    actions: PapersActions,
) {
    val spacing = AppTheme.spacing
    AlertDialog(
        onDismissRequest = actions.onDismissEditor,
        title = { Text(stringResource(if (state.isNew) R.string.papers_editor_new else R.string.papers_editor_edit)) },
        text = {
            // En police agrandie, la fiche dépasse l'écran : elle défile.
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = actions.onEditorTitleChange,
                    label = { Text(stringResource(R.string.papers_editor_title_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                DateField(
                    label = stringResource(R.string.papers_editor_date_label),
                    value = state.dueOn,
                    onValueChange = actions.onEditorDateChange,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = spacing.touchTarget)
                            .toggleable(value = state.yearly, role = Role.Checkbox, onValueChange = actions.onEditorYearlyChange),
                ) {
                    Checkbox(checked = state.yearly, onCheckedChange = null)
                    Text(stringResource(R.string.papers_editor_yearly), modifier = Modifier.padding(start = spacing.xs))
                }
                OutlinedTextField(
                    value = state.note,
                    onValueChange = actions.onEditorNoteChange,
                    label = { Text(stringResource(R.string.papers_editor_note_label)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = actions.onSaveEditor, enabled = state.canSave) { Text(stringResource(R.string.papers_editor_save)) }
        },
        dismissButton = {
            Row {
                if (!state.isNew) TextButton(onClick = actions.onDeleteEditor) { Text(stringResource(R.string.papers_editor_delete)) }
                TextButton(onClick = actions.onDismissEditor) { Text(stringResource(R.string.papers_editor_cancel)) }
            }
        },
    )
}

/** Au-delà d'un mois, la date se lit mieux qu'un nombre de jours. */
private const val SOON_DAYS = 30L

/** Une poignée d'idées à la fois : une idée prise laisse sa place à la suivante. */
private const val MAX_SHOWN_IDEAS = 6

internal val previewPapersState =
    PapersUiState(
        papers =
            listOf(
                PaperRow(Paper(1, "Contrôle technique", LocalDate.of(2027, 1, 17)), daysUntil = -3),
                PaperRow(
                    Paper(2, "Assurance habitation", LocalDate.of(2027, 2, 1), yearly = true, note = "Comparer avant de renouveler"),
                    12,
                ),
                PaperRow(Paper(3, "Passeport", LocalDate.of(2027, 6, 30)), 161),
            ),
        suggestions = listOf("Taxe foncière", "Entretien de la chaudière"),
    )

internal val previewPapersActions = PapersActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})

@Preview(showBackground = true)
@Composable
private fun PapersPreview() {
    BetterHusbandTheme(dynamicColor = false) { PapersScreen(previewPapersState, previewPapersActions) }
}

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun PapersEmptyLargeFontPreview() {
    BetterHusbandTheme(dynamicColor = false) {
        PapersScreen(PapersUiState(papers = emptyList(), suggestions = previewPapersState.suggestions), previewPapersActions)
    }
}

@Preview(showBackground = true)
@Composable
private fun PapersEditorPreview() {
    BetterHusbandTheme(dynamicColor = false) {
        PapersScreen(previewPapersState.copy(editor = PaperEditorState(title = "Passeport", yearly = false)), previewPapersActions)
    }
}

@Preview(showBackground = true)
@Composable
private fun PapersLoadingPreview() {
    BetterHusbandTheme(dynamicColor = false) { PapersScreen(PapersUiState(), previewPapersActions) }
}
