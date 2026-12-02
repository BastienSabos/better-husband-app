package com.bastiensabos.betterhusband.feature.talks

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.domain.model.TalkPrep
import com.bastiensabos.betterhusband.ui.component.BackTopBar
import com.bastiensabos.betterhusband.ui.component.Heading
import com.bastiensabos.betterhusband.ui.component.HideFromRecents
import com.bastiensabos.betterhusband.ui.component.UndoSnackbarEffect
import com.bastiensabos.betterhusband.ui.theme.AppTheme
import com.bastiensabos.betterhusband.ui.theme.BetterHusbandTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class TalksActions(
    val onBack: () -> Unit,
    val onNew: () -> Unit,
    val onOpen: (TalkPrep) -> Unit,
    val onAnswerChange: (TalkField, String) -> Unit,
    val onDoneChange: (Boolean) -> Unit,
    val onClose: () -> Unit,
    val onSave: () -> Unit,
    val onDelete: () -> Unit,
    val onUndo: () -> Unit = {},
    val onUndoDismissed: () -> Unit = {},
)

@Composable
fun TalksRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TalksViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Ce qu'on prépare de dire à l'autre ne s'affiche pas dans l'aperçu des applis récentes.
    HideFromRecents()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onLeaveForeground() }
    TalksScreen(
        uiState = uiState,
        actions =
            TalksActions(
                onBack = onBack,
                onNew = viewModel::onNew,
                onOpen = viewModel::onOpen,
                onAnswerChange = viewModel::onAnswerChange,
                onDoneChange = viewModel::onDoneChange,
                onClose = viewModel::onClose,
                onSave = viewModel::onSave,
                onDelete = viewModel::onDelete,
                onUndo = viewModel::onUndo,
                onUndoDismissed = viewModel::onUndoDismissed,
            ),
        modifier = modifier,
    )
}

/** La liste des discussions préparées, ou la fiche ouverte : le retour la referme (et l'enregistre si elle a un sujet). */
@Composable
fun TalksScreen(
    uiState: TalksUiState,
    actions: TalksActions,
    modifier: Modifier = Modifier,
) {
    val editor = uiState.editor
    val snackbar = remember { SnackbarHostState() }
    UndoSnackbarEffect(uiState.undo, snackbar, onUndo = actions.onUndo, onDismiss = actions.onUndoDismissed)
    BackHandler(enabled = editor != null, onBack = actions.onClose)
    val title =
        when {
            editor == null -> stringResource(R.string.talks_title)
            editor.isNew -> stringResource(R.string.talks_editor_title_new)
            else -> stringResource(R.string.talks_editor_title)
        }
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = title, onBack = if (editor == null) actions.onBack else actions.onClose) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (editor == null) {
            TalkList(uiState.talks, uiState.currentYear, actions, Modifier.padding(padding))
        } else {
            TalkEditor(editor, actions, Modifier.padding(padding))
        }
    }
}

@Composable
private fun TalkList(
    talks: List<TalkPrep>?,
    currentYear: Int,
    actions: TalksActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = spacing.screen, end = spacing.screen, top = spacing.md, bottom = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        item { Text(stringResource(R.string.talks_intro)) }
        // Avant la liste, qui peut s'allonger : le renvoi vers l'aide reste visible sans défiler.
        item { Text(text = stringResource(R.string.talks_help), style = MaterialTheme.typography.bodyMedium) }
        item {
            Button(onClick = actions.onNew, modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget)) {
                Text(stringResource(R.string.talks_new))
            }
        }
        when {
            talks == null -> item { CircularProgressIndicator() }
            talks.isEmpty() -> item { Text(stringResource(R.string.talks_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else -> items(talks, key = { it.id }) { talk -> TalkRow(talk, currentYear, onOpen = { actions.onOpen(talk) }) }
        }
    }
}

@Composable
private fun TalkRow(
    talk: TalkPrep,
    currentYear: Int,
    onOpen: () -> Unit,
) {
    val spacing = AppTheme.spacing
    val openLabel = stringResource(R.string.talks_open)
    OutlinedCard(
        onClick = onOpen,
        // TalkBack annonce « Ouvrir la discussion » plutôt qu'un simple « Toucher deux fois pour activer ».
        modifier =
            Modifier.fillMaxWidth().semantics {
                onClick(label = openLabel) {
                    onOpen()
                    true
                }
            },
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
            Text(text = talk.topic, style = MaterialTheme.typography.titleMedium)
            if (talk.request.isNotBlank()) {
                Text(
                    text = stringResource(R.string.talks_request_preview, talk.request),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                )
            }
            Text(
                text =
                    if (talk.done) {
                        stringResource(R.string.talks_status_done)
                    } else {
                        stringResource(R.string.talks_status_prepared, preparedOn(talk.createdAt, currentYear))
                    },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun preparedOn(
    instant: Instant,
    currentYear: Int,
): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(instant, currentYear, locale) {
        val date = instant.atZone(ZoneId.systemDefault()).toLocalDate()
        // L'année seulement quand ce n'est pas celle-ci : « 18 janvier », mais « 18 janvier 2026 » l'an prochain.
        val pattern = if (date.year == currentYear) "d MMMM" else "d MMMM yyyy"
        date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }
}

@Composable
private fun TalkEditor(
    editor: TalkEditorState,
    actions: TalksActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    // Une colonne plutôt qu'une liste paresseuse : une dizaine d'éléments, et le champ en cours garde le focus au défilement.
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = spacing.screen, end = spacing.screen, top = spacing.md, bottom = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        TalkField.entries.forEach { field ->
            OutlinedTextField(
                value = editor.answer(field),
                onValueChange = { actions.onAnswerChange(field, it) },
                label = { Text(stringResource(field.label)) },
                supportingText = { Text(stringResource(field.hint)) },
                // Pas de ligne unique, même pour le sujet : en police agrandie, il serait coupé.
                minLines = if (field == TalkField.TOPIC) 1 else 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        TipsCard()
        if (!editor.isNew) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = spacing.touchTarget)
                        .toggleable(value = editor.done, role = Role.Checkbox, onValueChange = actions.onDoneChange),
            ) {
                Checkbox(checked = editor.done, onCheckedChange = null)
                Text(stringResource(R.string.talks_done_label), modifier = Modifier.padding(start = spacing.sm))
            }
        }
        Button(
            onClick = actions.onSave,
            enabled = editor.canSave,
            modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget),
        ) {
            Text(stringResource(R.string.talks_save))
        }
        if (!editor.isNew) {
            OutlinedButton(onClick = actions.onDelete, modifier = Modifier.fillMaxWidth().heightIn(min = spacing.touchTarget)) {
                Text(stringResource(R.string.talks_delete))
            }
        }
    }
}

/** Quatre rappels pour le moment de la discussion : courts, concrets, sans faire la leçon. */
@Composable
private fun TipsCard() {
    val spacing = AppTheme.spacing
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Heading(text = stringResource(R.string.talks_tips_title), style = MaterialTheme.typography.titleMedium)
            listOf(R.string.talks_tip_feeling, R.string.talks_tip_one, R.string.talks_tip_listen, R.string.talks_tip_pause).forEach {
                Text(text = stringResource(it), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private val TalkField.label: Int
    get() =
        when (this) {
            TalkField.TOPIC -> R.string.talks_topic_label
            TalkField.FEELING -> R.string.talks_feeling_label
            TalkField.NEED -> R.string.talks_need_label
            TalkField.REQUEST -> R.string.talks_request_label
            TalkField.MOMENT -> R.string.talks_moment_label
        }

private val TalkField.hint: Int
    get() =
        when (this) {
            TalkField.TOPIC -> R.string.talks_topic_hint
            TalkField.FEELING -> R.string.talks_feeling_hint
            TalkField.NEED -> R.string.talks_need_hint
            TalkField.REQUEST -> R.string.talks_request_hint
            TalkField.MOMENT -> R.string.talks_moment_hint
        }

internal val previewTalks =
    listOf(
        TalkPrep(
            id = 1,
            topic = "Le partage des tâches le soir",
            request = "Qu'on alterne le coucher des enfants, un soir sur deux",
            createdAt = Instant.parse("2027-01-18T12:00:00Z"),
        ),
        TalkPrep(id = 2, topic = "Les vacances d'été", createdAt = Instant.parse("2027-01-05T12:00:00Z"), done = true),
    )

internal val previewTalkEditor =
    TalkEditorState(
        id = 1,
        answers =
            mapOf(
                TalkField.TOPIC to "Le partage des tâches le soir",
                TalkField.FEELING to "Je me sens à bout le soir, et j'ai l'impression de porter le coucher sans aide",
                TalkField.NEED to "Du temps pour souffler",
                TalkField.REQUEST to "Qu'on alterne le coucher des enfants, un soir sur deux",
            ),
        createdAt = Instant.parse("2027-01-18T12:00:00Z"),
    )

internal val previewTalksActions = TalksActions({}, {}, {}, { _, _ -> }, {}, {}, {}, {})

@Preview(showBackground = true)
@Composable
private fun TalksListPreview() {
    BetterHusbandTheme(dynamicColor = false) { TalksScreen(TalksUiState(currentYear = 2027, talks = previewTalks), previewTalksActions) }
}

@Preview(showBackground = true)
@Composable
private fun TalksEmptyPreview() {
    BetterHusbandTheme(dynamicColor = false) { TalksScreen(TalksUiState(talks = emptyList()), previewTalksActions) }
}

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun TalkEditorLargeFontPreview() {
    BetterHusbandTheme(dynamicColor = false) {
        TalksScreen(TalksUiState(currentYear = 2027, talks = previewTalks, editor = previewTalkEditor), previewTalksActions)
    }
}
