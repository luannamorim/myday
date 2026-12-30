package io.github.luannamorim.myday.ui.feature.editor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.core.format.Dates
import io.github.luannamorim.myday.core.format.Durations
import io.github.luannamorim.myday.domain.model.MINUTES_PER_DAY
import io.github.luannamorim.myday.domain.model.SkippedTime
import io.github.luannamorim.myday.domain.model.TimeSlot
import io.github.luannamorim.myday.ui.common.localImageModel
import io.github.luannamorim.myday.ui.common.rememberPhotoSource
import io.github.luannamorim.myday.ui.common.weeklyText
import io.github.luannamorim.myday.ui.components.ConfirmDialog
import io.github.luannamorim.myday.ui.components.ContentMaxWidth
import io.github.luannamorim.myday.ui.components.MyDayChip
import io.github.luannamorim.myday.ui.components.MyDayDatePickerDialog
import io.github.luannamorim.myday.ui.components.MyDayTextField
import io.github.luannamorim.myday.ui.components.MyDayTopBar
import io.github.luannamorim.myday.ui.components.PrimaryButton
import io.github.luannamorim.myday.ui.components.SecondaryButton
import io.github.luannamorim.myday.ui.components.TextAction
import io.github.luannamorim.myday.ui.components.TimeDialog
import io.github.luannamorim.myday.ui.theme.MyDayShapes
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import io.github.luannamorim.myday.ui.theme.Spacing
import java.time.DayOfWeek

@Composable
fun ActivityEditorScreen(onClose: () -> Unit, viewModel: ActivityEditorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(state.finished) { if (state.finished) close() }

    val photos = rememberPhotoSource(viewModel::setPhoto)
    // Whatever the answer, the activity is saved; Activities warns when notifications are off.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.save() }
    ActivityEditorContent(
        state = state,
        onEdit = viewModel::edit,
        onChoosePhoto = photos::choose,
        onRemovePhoto = viewModel::removePhoto,
        onSave = {
            if (viewModel.validate()) {
                val ask = state.form?.remind == true && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                if (ask) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) else viewModel.save()
            }
        },
        onBringBack = viewModel::bringBack,
        onDelete = viewModel::delete,
        onClose = onClose,
    )
}

@Composable
fun ActivityEditorContent(
    state: EditorUiState,
    onEdit: ((ActivityForm) -> ActivityForm) -> Unit,
    onChoosePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    onBringBack: (SkippedTime) -> Unit = {},
    is24Hour: Boolean = DateFormat.is24HourFormat(LocalContext.current),
) {
    val c = MyDayTheme.colors
    var discarding by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val leave = { if (state.changed && !state.finished) discarding = true else onClose() }
    BackHandler(enabled = state.changed && !state.finished) { discarding = true }

    Scaffold(
        containerColor = c.background,
        topBar = { MyDayTopBar(stringResource(if (state.isNew) R.string.activity_new else R.string.activity_edit), onBack = leave) },
        bottomBar = { SaveBar(enabled = state.form != null && !state.importing, onSave = onSave) },
    ) { padding ->
        val form = state.form ?: return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = Spacing.screen).padding(top = Spacing.s, bottom = Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
                PhotoField(form.imagePath, state.importing, state.photoFailed, onChoosePhoto, onRemovePhoto)
                FormFields(form, state, onEdit, onBringBack, is24Hour)
                if (!state.isNew) {
                    SecondaryButton(
                        stringResource(R.string.editor_delete),
                        onClick = { deleting = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentColor = c.danger,
                    )
                }
            }
        }
    }

    if (discarding) {
        ConfirmDialog(
            title = stringResource(R.string.editor_discard_title),
            message = stringResource(R.string.editor_discard_message),
            confirmText = stringResource(R.string.action_discard),
            onConfirm = { discarding = false; onClose() },
            onDismiss = { discarding = false },
            destructive = true,
        )
    }
    if (deleting) {
        ConfirmDialog(
            title = stringResource(R.string.editor_delete_title),
            message = stringResource(R.string.editor_delete_message),
            confirmText = stringResource(R.string.action_delete),
            onConfirm = { deleting = false; onDelete() },
            onDismiss = { deleting = false },
            destructive = true,
        )
    }
}

@Composable
private fun FormFields(form: ActivityForm, state: EditorUiState, onEdit: ((ActivityForm) -> ActivityForm) -> Unit, onBringBack: (SkippedTime) -> Unit, is24Hour: Boolean) {
    val c = MyDayTheme.colors
    // Which of the times is in the picker; as many as there are = a new one.
    var pickingStart by rememberSaveable { mutableStateOf<Int?>(null) }
    var pickingEnd by rememberSaveable { mutableStateOf<Int?>(null) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val places = remember { FormProblem.entries.associateWith { BringIntoViewRequester() } }
    // A refused save shows the first problem, even when it is scrolled away.
    LaunchedEffect(state.refusals) {
        if (state.refusals > 0) FormProblem.entries.firstOrNull { it in state.problems }?.let { places.getValue(it).bringIntoView() }
    }

    MyDayTextField(
        value = form.name,
        onValueChange = { text -> onEdit { it.copy(name = text.take(MAX_NAME)) } },
        label = stringResource(R.string.editor_name),
        modifier = Modifier.bringIntoViewRequester(places.getValue(FormProblem.NAME)),
        placeholder = stringResource(R.string.editor_name_hint),
        isError = FormProblem.NAME in state.problems,
        supportingText = if (FormProblem.NAME in state.problems) stringResource(R.string.editor_name_required) else null,
        imeAction = ImeAction.Done,
    )

    TimeFields(
        form = form,
        refused = FormProblem.TIMES in state.problems,
        is24Hour = is24Hour,
        onStart = { pickingStart = it },
        onEnd = { pickingEnd = it },
        onEdit = onEdit,
        modifier = Modifier.bringIntoViewRequester(places.getValue(FormProblem.TIMES)),
    )

    Column(Modifier.bringIntoViewRequester(places.getValue(FormProblem.DAYS))) {
        FieldLabel(stringResource(R.string.editor_when))
        Row(Modifier.padding(top = Spacing.s, bottom = Spacing.m), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            MyDayChip(stringResource(R.string.editor_weekly), selected = form.weekly, onClick = { onEdit { it.copy(weekly = true) } })
            MyDayChip(stringResource(R.string.editor_once), selected = !form.weekly, onClick = { onEdit { it.copy(weekly = false) } })
        }
        if (form.weekly) {
            DayToggles(form.days, onToggle = { day -> onEdit { it.copy(days = if (day in it.days) it.days - day else it.days + day) } })
            Text(
                weeklyText(form.days),
                style = MyDayTheme.type.label,
                color = if (FormProblem.DAYS in state.problems) c.danger else c.textSecondary,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        } else {
            SecondaryButton(Dates.long(form.date), onClick = { pickingDate = true }, icon = Icons.Rounded.CalendarMonth)
        }
        state.skipped.forEach { SkippedRow(it, is24Hour, onBringBack = { onBringBack(it) }) }
    }

    MyDayTextField(
        value = form.description,
        onValueChange = { text -> onEdit { it.copy(description = text.take(MAX_DESCRIPTION)) } },
        label = stringResource(R.string.editor_description),
        singleLine = false,
        minLines = 2,
    )
    MyDayTextField(
        value = form.link,
        onValueChange = { text -> onEdit { it.copy(link = text) } },
        label = stringResource(R.string.editor_link),
        modifier = Modifier.bringIntoViewRequester(places.getValue(FormProblem.LINK)),
        placeholder = "https://",
        isError = FormProblem.LINK in state.problems,
        supportingText = if (FormProblem.LINK in state.problems) stringResource(R.string.editor_link_invalid) else null,
        keyboardType = KeyboardType.Uri,
        capitalization = KeyboardCapitalization.None,
        imeAction = ImeAction.Done,
    )
    NotifyRow(form, is24Hour, onChange = { on -> onEdit { it.copy(remind = on) } })

    pickingStart?.let { index ->
        val time = form.times.getOrNull(index)
        // A new time starts from an hour after the last one.
        val last = form.times.last()
        val initial = time?.start ?: (((last.end ?: last.start) + 60) % MINUTES_PER_DAY)
        TimeDialog(
            initial,
            is24Hour,
            onConfirm = { minute ->
                onEdit { if (time == null) it.plusTimeAt(minute) else it.withTime(index, time.copy(start = minute)) }
                pickingStart = null
            },
            onDismiss = { pickingStart = null },
        )
    }
    pickingEnd?.let { index ->
        val time = form.times.getOrNull(index) ?: return@let
        // Without an end yet, the picker opens one hour after the start.
        val initial = time.end ?: ((time.start + 60) % MINUTES_PER_DAY)
        TimeDialog(initial, is24Hour, onConfirm = { minute -> onEdit { it.withTime(index, time.copy(end = minute)) }; pickingEnd = null }, onDismiss = { pickingEnd = null })
    }
    if (pickingDate) {
        MyDayDatePickerDialog(
            date = form.date,
            onDate = { date -> onEdit { it.copy(dateEpochDay = date.toEpochDay()) }; pickingDate = false },
            onDismiss = { pickingDate = false },
            minDate = state.today,
        )
    }
}

/** Every time of the day, each with its start and, if the user wants one, its end. */
@Composable
private fun TimeFields(
    form: ActivityForm,
    refused: Boolean,
    is24Hour: Boolean,
    onStart: (Int) -> Unit,
    onEnd: (Int) -> Unit,
    onEdit: ((ActivityForm) -> ActivityForm) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        form.times.forEachIndexed { index, time ->
            if (index > 0) HorizontalDivider(Modifier.padding(vertical = Spacing.m), color = MyDayTheme.colors.outline)
            TimeSlotFields(
                time = time,
                problem = form.timeProblem(index),
                refused = refused,
                is24Hour = is24Hour,
                onStart = { onStart(index) },
                onEnd = { onEnd(index) },
                onRemoveEnd = { onEdit { it.withTime(index, time.copy(end = null)) } },
                onRemove = if (form.times.size == 1) null else ({ onEdit { it.withoutTime(index) } }),
            )
        }
        if (form.times.size < MAX_TIMES) {
            TextButton(onClick = { onStart(form.times.size) }, shape = MyDayShapes.pill, contentPadding = PaddingValues(end = Spacing.m), modifier = Modifier.padding(top = Spacing.xs)) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = MyDayTheme.colors.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(Spacing.s))
                Text(stringResource(R.string.editor_time_add), style = MyDayTheme.type.bodyStrong, color = MyDayTheme.colors.accent)
            }
        }
    }
}

@Composable
private fun TimeSlotFields(
    time: TimeSlot,
    problem: TimeProblem?,
    refused: Boolean,
    is24Hour: Boolean,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    onRemoveEnd: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    val c = MyDayTheme.colors
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            // Side by side; the end goes below when the font is too large for that.
            FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                BigTime(stringResource(R.string.editor_start), time.start, is24Hour, onStart, Modifier.testTag("start"))
                BigTime(stringResource(R.string.editor_end), time.end, is24Hour, onEnd, Modifier.testTag("end"))
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.padding(bottom = 4.dp).offset(x = Spacing.m)) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.editor_time_remove, Dates.time(time.start, is24Hour)), tint = c.textSecondary)
                }
            }
        }
        val text = when {
            problem == TimeProblem.SAME_END -> stringResource(R.string.editor_end_same)
            problem == TimeProblem.REPEATED -> stringResource(R.string.editor_time_repeated)
            time.end == null -> null
            else -> stringResource(if (time.endsNextDay) R.string.editor_lasts_overnight else R.string.editor_lasts, Durations.short(time.duration))
        }
        if (text != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(text, style = MyDayTheme.type.label, color = if (refused && problem != null) c.danger else c.textSecondary, modifier = Modifier.weight(1f))
                if (time.end != null) TextAction(stringResource(R.string.editor_end_remove), onClick = onRemoveEnd, modifier = Modifier.offset(x = Spacing.m))
            }
        }
    }
}

/** "Off on December 30, 14:00", with the way back. */
@Composable
private fun SkippedRow(time: SkippedTime, is24Hour: Boolean, onBringBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.editor_skipped, Dates.dayMonth(time.date), Dates.time(time.minuteOfDay, is24Hour)),
            style = MyDayTheme.type.label,
            color = MyDayTheme.colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        TextAction(stringResource(R.string.editor_skipped_back), onClick = onBringBack, modifier = Modifier.offset(x = Spacing.m))
    }
}

/** A label over the time in large digits, "--:--" when there is none; opens the picker. */
@Composable
private fun BigTime(label: String, minuteOfDay: Int?, is24Hour: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val c = MyDayTheme.colors
    val (digits, period) = if (minuteOfDay == null) "--:--" to null else Dates.timeParts(minuteOfDay, is24Hour)
    Column(modifier.clip(MyDayShapes.small).clickable(role = Role.Button, onClickLabel = label, onClick = onClick).padding(end = Spacing.s)) {
        FieldLabel(label)
        Row(Modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                digits,
                style = MyDayTheme.type.numericHero,
                color = if (minuteOfDay == null) c.textTertiary else c.textPrimary,
                maxLines = 1,
                softWrap = false,
                // Dashes say nothing when read aloud.
                modifier = if (minuteOfDay == null) Modifier.clearAndSetSemantics { } else Modifier,
            )
            if (period != null) Text(period, style = MyDayTheme.type.title, color = c.textSecondary, modifier = Modifier.padding(start = Spacing.xs))
        }
    }
}

@Composable
private fun FieldLabel(text: String) = Text(text, style = MyDayTheme.type.label, color = MyDayTheme.colors.textSecondary)

/** Seven round toggles, Monday to Sunday. */
@Composable
private fun DayToggles(days: Set<DayOfWeek>, onToggle: (DayOfWeek) -> Unit) {
    val c = MyDayTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        DayOfWeek.entries.forEach { day ->
            val on = day in days
            val spoken = Dates.weekday(day)
            // The whole cell reacts, not only the circle.
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .toggleable(value = on, interactionSource = null, indication = null, role = Role.Checkbox) { onToggle(day) }
                    .semantics(mergeDescendants = true) { contentDescription = spoken },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = if (on) c.accent else c.surface,
                    contentColor = if (on) c.onAccent else c.textSecondary,
                    border = BorderStroke(1.dp, if (on) c.accent else c.outlineStrong),
                ) {
                    Box(contentAlignment = Alignment.Center) { Text(Dates.weekdayNarrow(day), style = MyDayTheme.type.label) }
                }
            }
        }
    }
}

@Composable
private fun NotifyRow(form: ActivityForm, is24Hour: Boolean, onChange: (Boolean) -> Unit) {
    val c = MyDayTheme.colors
    Row(
        Modifier.fillMaxWidth().toggleable(value = form.remind, role = Role.Switch, onValueChange = onChange).padding(vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.editor_notify), style = MyDayTheme.type.bodyStrong, color = c.textPrimary)
            Text(
                if (form.remind) stringResource(R.string.editor_notify_hint, form.times.map { it.start }.sorted().distinct().joinToString { Dates.time(it, is24Hour) }) else stringResource(R.string.editor_notify_off),
                style = MyDayTheme.type.caption,
                color = c.textSecondary,
            )
        }
        Switch(checked = form.remind, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = c.onAccent))
    }
}

@Composable
private fun PhotoField(path: String?, importing: Boolean, failed: Boolean, onChoose: () -> Unit, onRemove: () -> Unit) {
    val c = MyDayTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Surface(
            onClick = onChoose,
            enabled = !importing,
            modifier = Modifier.fillMaxWidth().height(if (path == null) 72.dp else 132.dp),
            shape = MyDayShapes.medium,
            color = c.surface,
            border = BorderStroke(1.dp, c.outline),
        ) {
            Box(contentAlignment = Alignment.Center) {
                when {
                    importing -> CircularProgressIndicator(Modifier.size(24.dp), color = c.textSecondary, strokeWidth = 2.dp)
                    path == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(Spacing.m))
                        Text(stringResource(R.string.editor_photo_add), style = MyDayTheme.type.bodyStrong, color = c.textSecondary)
                    }
                    else -> {
                        AsyncImage(localImageModel(path), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        Row(Modifier.align(Alignment.BottomEnd).padding(horizontal = Spacing.s), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                            PhotoAction(stringResource(R.string.editor_photo_remove), onRemove)
                            PhotoAction(stringResource(R.string.editor_photo_change), onChoose)
                        }
                    }
                }
            }
        }
        if (failed) Text(stringResource(R.string.editor_photo_failed), style = MyDayTheme.type.label, color = c.danger)
    }
}

@Composable
private fun PhotoAction(text: String, onClick: () -> Unit) {
    val c = MyDayTheme.colors
    Surface(onClick = onClick, shape = MyDayShapes.pill, color = c.background, contentColor = c.textPrimary) {
        Text(text, style = MyDayTheme.type.label, modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp))
    }
}

@Composable
private fun SaveBar(enabled: Boolean, onSave: () -> Unit) {
    val c = MyDayTheme.colors
    Column(
        Modifier.background(c.background).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(color = c.outline)
        PrimaryButton(
            stringResource(R.string.editor_save),
            onClick = onSave,
            enabled = enabled,
            modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.m),
        )
    }
}

private const val MAX_NAME = 80
private const val MAX_TIMES = 12
private const val MAX_DESCRIPTION = 1000
