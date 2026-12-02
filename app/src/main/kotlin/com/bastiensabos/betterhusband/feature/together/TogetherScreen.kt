package com.bastiensabos.betterhusband.feature.together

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.domain.model.TogetherItem
import com.bastiensabos.betterhusband.ui.component.BackTopBar
import com.bastiensabos.betterhusband.ui.component.Heading
import com.bastiensabos.betterhusband.ui.component.HideFromRecents
import com.bastiensabos.betterhusband.ui.component.UndoSnackbarEffect
import com.bastiensabos.betterhusband.ui.theme.AppTheme
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

data class TogetherActions(
    val onBack: () -> Unit,
    val onDraftChange: (String) -> Unit,
    val onAdd: () -> Unit,
    val onAddSuggestion: (String) -> Unit,
    val onOpenDone: (TogetherItem) -> Unit,
    val onMemoryChange: (String) -> Unit,
    val onConfirmDone: () -> Unit,
    val onDismissDone: () -> Unit,
    val onDelete: (TogetherItem) -> Unit,
    val onUndo: () -> Unit = {},
    val onUndoDismissed: () -> Unit = {},
)

@Composable
fun TogetherRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TogetherViewModel = hiltViewModel(),
) {
    // Les souvenirs sont personnels : l'écran ne s'affiche pas dans les applis récentes.
    HideFromRecents()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TogetherScreen(
        uiState = uiState,
        actions =
            TogetherActions(
                onBack = onBack,
                onDraftChange = viewModel::onDraftChange,
                onAdd = viewModel::onAdd,
                onAddSuggestion = viewModel::onAddSuggestion,
                onOpenDone = viewModel::onOpenDone,
                onMemoryChange = viewModel::onMemoryChange,
                onConfirmDone = viewModel::onConfirmDone,
                onDismissDone = viewModel::onDismissDone,
                onDelete = viewModel::onDelete,
                onUndo = viewModel::onUndo,
                onUndoDismissed = viewModel::onUndoDismissed,
            ),
        modifier = modifier,
    )
}

/** « À faire ensemble » : ce qui reste à faire, de quoi en ajouter, puis ce qu'on a déjà fait, avec un mot. */
@Composable
fun TogetherScreen(
    uiState: TogetherUiState,
    actions: TogetherActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    val snackbar = remember { SnackbarHostState() }
    UndoSnackbarEffect(uiState.undo, snackbar, onUndo = actions.onUndo, onDismiss = actions.onUndoDismissed)
    uiState.doneDialog?.let { DoneDialog(it, actions) }
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.together_title), onBack = actions.onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = spacing.screen, end = spacing.screen, top = spacing.md, bottom = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            item { Text(stringResource(R.string.together_intro)) }
            item { Heading(text = stringResource(R.string.together_todo_title), style = MaterialTheme.typography.titleLarge) }
            val toDo = uiState.toDo
            when {
                toDo == null -> item { CircularProgressIndicator() }
                toDo.isEmpty() -> item { Text(stringResource(R.string.together_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                else -> items(toDo, key = { it.id }) { ToDoRow(it, actions) }
            }
            item { Heading(text = stringResource(R.string.together_add_title), style = MaterialTheme.typography.titleMedium) }
            item { AddField(uiState, actions) }
            if (uiState.suggestions.isNotEmpty()) {
                item { Heading(text = stringResource(R.string.together_ideas_title), style = MaterialTheme.typography.titleMedium) }
                items(uiState.suggestions.take(MAX_SHOWN_IDEAS), key = { "idea-$it" }) { idea ->
                    SuggestionRow(idea, onAdd = { actions.onAddSuggestion(idea) })
                }
            }
            if (uiState.done.isNotEmpty()) {
                item { Heading(text = stringResource(R.string.together_done_title), style = MaterialTheme.typography.titleLarge) }
                items(uiState.done, key = { "done-${it.id}" }) { DoneRow(it, onDelete = { actions.onDelete(it) }) }
            }
        }
    }
}

@Composable
private fun AddField(
    uiState: TogetherUiState,
    actions: TogetherActions,
) {
    val spacing = AppTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        OutlinedTextField(
            value = uiState.draft,
            onValueChange = actions.onDraftChange,
            label = { Text(stringResource(R.string.together_input_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { actions.onAdd() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = actions.onAdd,
            enabled = uiState.canAdd,
            modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget),
        ) {
            Text(stringResource(R.string.together_add))
        }
    }
}

@Composable
private fun ToDoRow(
    item: TogetherItem,
    actions: TogetherActions,
) {
    ListItem(
        headlineContent = { Text(item.text) },
        trailingContent = {
            Row {
                IconButton(onClick = { actions.onOpenDone(item) }) {
                    Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.together_done_description, item.text))
                }
                IconButton(onClick = { actions.onDelete(item) }) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.together_delete_description, item.text))
                }
            }
        },
    )
}

@Composable
private fun DoneRow(
    item: TogetherItem,
    onDelete: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(item.doneOn, locale) { item.doneOn?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)) }
    ListItem(
        headlineContent = { Text(item.text) },
        supportingContent = {
            Column {
                date?.let { Text(stringResource(R.string.together_done_on, it)) }
                if (item.memory.isNotBlank()) Text(item.memory, fontStyle = FontStyle.Italic)
            }
        },
        trailingContent = {
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.together_delete_description, item.text))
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
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.together_add_description, idea))
            }
        },
    )
}

@Composable
private fun DoneDialog(
    state: DoneDialogState,
    actions: TogetherActions,
) {
    AlertDialog(
        onDismissRequest = actions.onDismissDone,
        title = { Text(stringResource(R.string.together_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                Text(state.item.text, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = state.memory,
                    onValueChange = actions.onMemoryChange,
                    label = { Text(stringResource(R.string.together_dialog_memory)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = actions.onConfirmDone) { Text(stringResource(R.string.together_dialog_save)) } },
        dismissButton = { TextButton(onClick = actions.onDismissDone) { Text(stringResource(R.string.together_dialog_cancel)) } },
    )
}

/** Une poignée d'idées à la fois : la liste reste courte, une idée prise laisse sa place à la suivante. */
private const val MAX_SHOWN_IDEAS = 8

internal val previewTogetherState =
    TogetherUiState(
        toDo =
            listOf(
                TogetherItem(1, "Voir le lever du soleil depuis un point de vue", LocalDate.of(2027, 1, 4)),
                TogetherItem(2, "Faire un long trajet en train de nuit", LocalDate.of(2027, 1, 4)),
            ),
        done =
            listOf(
                TogetherItem(
                    3,
                    "Apprendre une danse ensemble",
                    LocalDate.of(2026, 9, 1),
                    LocalDate.of(2027, 1, 16),
                    "On a ri tout le cours.",
                ),
            ),
        suggestions = listOf("Dormir une nuit sous la tente", "Faire un pique-nique au bord de l'eau"),
    )

internal val previewTogetherActions = TogetherActions({}, {}, {}, {}, {}, {}, {}, {}, {})

@Preview(showBackground = true)
@Composable
private fun TogetherPreview() {
    BetterHusbandTheme(dynamicColor = false) { TogetherScreen(previewTogetherState, previewTogetherActions) }
}

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun TogetherEmptyLargeFontPreview() {
    BetterHusbandTheme(dynamicColor = false) {
        TogetherScreen(TogetherUiState(toDo = emptyList(), suggestions = previewTogetherState.suggestions), previewTogetherActions)
    }
}

@Preview(showBackground = true)
@Composable
private fun TogetherDialogPreview() {
    BetterHusbandTheme(dynamicColor = false) {
        TogetherScreen(
            previewTogetherState.copy(doneDialog = DoneDialogState(previewTogetherState.toDo.orEmpty().first(), "Il faisait froid.")),
            previewTogetherActions,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TogetherLoadingPreview() {
    BetterHusbandTheme(dynamicColor = false) { TogetherScreen(TogetherUiState(), previewTogetherActions) }
}
