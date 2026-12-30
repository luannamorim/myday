package io.github.luannamorim.myday.ui.feature.phrases

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.domain.model.Phrase
import io.github.luannamorim.myday.ui.components.ContentMaxWidth
import io.github.luannamorim.myday.ui.components.EmptyState
import io.github.luannamorim.myday.ui.components.MyDayCard
import io.github.luannamorim.myday.ui.components.MyDayTextField
import io.github.luannamorim.myday.ui.components.MyDayTopBar
import io.github.luannamorim.myday.ui.components.PrimaryButton
import io.github.luannamorim.myday.ui.components.TextAction
import io.github.luannamorim.myday.ui.theme.MyDayShapes
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import io.github.luannamorim.myday.ui.theme.Spacing

@Composable
fun PhrasesScreen(startAdding: Boolean, onBack: () -> Unit, viewModel: PhrasesViewModel = hiltViewModel()) {
    val phrases by viewModel.phrases.collectAsStateWithLifecycle()
    PhrasesContent(phrases, onSave = viewModel::save, onDelete = viewModel::delete, onBack = onBack, startAdding = startAdding)
}

/** The user's phrases: tap one to change or delete it. */
@Composable
fun PhrasesContent(phrases: List<Phrase>?, onSave: (Long, String) -> Unit, onDelete: (Long) -> Unit, onBack: () -> Unit, startAdding: Boolean = false) {
    val c = MyDayTheme.colors
    // The phrase in the dialog: 0 for a new one, null when closed.
    var editing by rememberSaveable { mutableStateOf(if (startAdding) 0L else null) }
    Scaffold(
        containerColor = c.background,
        topBar = {
            MyDayTopBar(stringResource(R.string.phrases_title), onBack = onBack, actions = {
                IconButton(onClick = { editing = 0 }) { Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.phrase_add)) }
            })
        },
    ) { padding ->
        if (phrases == null) return@Scaffold
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = Spacing.screen).padding(top = Spacing.s, bottom = Spacing.xxl),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                if (phrases.isEmpty()) {
                    EmptyState(
                        title = stringResource(R.string.phrases_empty_title),
                        message = stringResource(R.string.phrases_empty_message),
                        action = { PrimaryButton(stringResource(R.string.phrase_add), onClick = { editing = 0 }, icon = Icons.Rounded.Add) },
                    )
                } else {
                    Text(stringResource(R.string.phrases_hint), style = MyDayTheme.type.label, color = c.textSecondary, modifier = Modifier.padding(bottom = Spacing.xs))
                }
                phrases.forEach { phrase ->
                    MyDayCard(Modifier.fillMaxWidth(), onClick = { editing = phrase.id }) { Text(phrase.text, style = MyDayTheme.type.bodyStrong, color = c.textPrimary) }
                }
            }
        }
    }
    editing?.let { id ->
        val phrase = phrases?.firstOrNull { it.id == id }
        if (id == 0L || phrase != null) {
            Dialog(onDismissRequest = { editing = null }) {
                PhraseForm(
                    text = phrase?.text.orEmpty(),
                    onSave = { onSave(id, it); editing = null },
                    onDelete = if (phrase == null) null else ({ onDelete(id); editing = null }),
                    onDismiss = { editing = null },
                )
            }
        }
    }
}

/** Writes a new phrase or, with [onDelete], changes one. Apart from its window, which tests can't have with a text field in it. */
@Composable
internal fun PhraseForm(text: String, onSave: (String) -> Unit, onDelete: (() -> Unit)?, onDismiss: () -> Unit) {
    val c = MyDayTheme.colors
    var typed by rememberSaveable { mutableStateOf(text) }
    Surface(shape = MyDayShapes.large, color = c.surfaceRaised) {
        Column(Modifier.padding(top = Spacing.xl, bottom = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            Text(
                stringResource(if (onDelete == null) R.string.phrase_add else R.string.phrase_edit),
                style = MyDayTheme.type.title,
                color = c.textPrimary,
                modifier = Modifier.padding(horizontal = Spacing.xl).semantics { heading() },
            )
            MyDayTextField(
                value = typed,
                onValueChange = { typed = it.take(MAX_PHRASE) },
                label = stringResource(R.string.phrase_text),
                modifier = Modifier.padding(horizontal = Spacing.xl),
                singleLine = false,
                minLines = 2,
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.m)) {
                if (onDelete != null) TextAction(stringResource(R.string.action_delete), onClick = onDelete, color = c.danger)
                Spacer(Modifier.weight(1f))
                TextAction(stringResource(R.string.action_cancel), onClick = onDismiss, color = c.textSecondary)
                TextAction(stringResource(R.string.action_save), onClick = { onSave(typed) }, enabled = typed.isNotBlank())
            }
        }
    }
}

/** Four lines on Today, more or less. */
private const val MAX_PHRASE = 160
