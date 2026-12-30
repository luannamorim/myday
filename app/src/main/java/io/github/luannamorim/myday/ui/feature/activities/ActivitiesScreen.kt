package io.github.luannamorim.myday.ui.feature.activities

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.core.format.Dates
import io.github.luannamorim.myday.core.format.appLocale
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.ui.common.localImageModel
import io.github.luannamorim.myday.ui.common.onceText
import io.github.luannamorim.myday.ui.common.openNotificationSettings
import io.github.luannamorim.myday.ui.common.weeklyText
import io.github.luannamorim.myday.ui.components.EmptyState
import io.github.luannamorim.myday.ui.components.MyDayCard
import io.github.luannamorim.myday.ui.components.PrimaryButton
import io.github.luannamorim.myday.ui.components.TabScreen
import io.github.luannamorim.myday.ui.components.TextAction
import io.github.luannamorim.myday.ui.theme.MyDayShapes
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import io.github.luannamorim.myday.ui.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun ActivitiesScreen(
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ActivitiesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    ActivitiesContent(state, onAdd, onOpen, onOpenSettings, onOpenNotifications = { openNotificationSettings(context) })
}

/** Everything the user registered, whatever the day. */
@Composable
fun ActivitiesContent(
    state: ActivitiesUiState?,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    is24Hour: Boolean = DateFormat.is24HourFormat(LocalContext.current),
) {
    val c = MyDayTheme.colors
    TabScreen(
        title = stringResource(R.string.nav_activities),
        actions = {
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.nav_settings), tint = c.textSecondary)
            }
            IconButton(onClick = onAdd) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.activity_new), tint = c.textPrimary)
            }
        },
    ) {
        if (state == null) return@TabScreen
        if (state.remindersBlocked) NotificationsOffRow(onOpenNotifications)
        if (state.activities.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.activities_empty_title),
                message = stringResource(R.string.activities_empty_message),
                action = { PrimaryButton(stringResource(R.string.activity_new), onClick = onAdd, icon = Icons.Rounded.Add) },
            )
        }
        state.activities.forEach { activity ->
            ActivityRow(activity, state.today, over = state.isOver(activity), is24Hour = is24Hour, onClick = { onOpen(activity.id) })
        }
    }
}

@Composable
private fun NotificationsOffRow(onOpen: () -> Unit) {
    val c = MyDayTheme.colors
    MyDayCard(Modifier.fillMaxWidth(), contentPadding = Spacing.m) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = c.warning, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(Spacing.m))
            Text(stringResource(R.string.activities_notifications_off), style = MyDayTheme.type.label, color = c.textSecondary, modifier = Modifier.weight(1f))
            TextAction(stringResource(R.string.settings_open), onClick = onOpen)
        }
    }
}

@Composable
private fun ActivityRow(activity: DayActivity, today: LocalDate, over: Boolean, is24Hour: Boolean, onClick: () -> Unit) {
    val c = MyDayTheme.colors
    MyDayCard(Modifier.fillMaxWidth(), onClick = onClick, contentPadding = Spacing.m) {
        Row(Modifier.alpha(if (over) 0.5f else 1f), verticalAlignment = Alignment.CenterVertically) {
            Thumb(activity)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(activity.name, style = MyDayTheme.type.title, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val date = activity.date
                if (activity.isRepeating || date == null) {
                    WeekLetters(activity.days)
                } else {
                    Text(onceText(date, today), style = MyDayTheme.type.label, color = c.textSecondary)
                }
            }
            Spacer(Modifier.width(Spacing.m))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val times = activity.times
                // Several times: the starts, and how many more there are.
                val shown = if (times.size > MAX_TIMES_SHOWN) MAX_TIMES_SHOWN - 1 else times.size
                times.take(shown).forEach { Text(Dates.time(it.start, is24Hour), style = MyDayTheme.type.numeric, color = c.textPrimary, maxLines = 1) }
                if (shown < times.size) Text("+${times.size - shown}", style = MyDayTheme.type.numeric, color = c.textSecondary, maxLines = 1)
                if (times.size == 1 && activity.endMinute != null) {
                    val end = Dates.time(activity.endMinute, is24Hour)
                    val spoken = stringResource(R.string.line_until, end)
                    Text(end, style = MyDayTheme.type.numeric, color = c.textSecondary, maxLines = 1, modifier = Modifier.clearAndSetSemantics { contentDescription = spoken })
                }
            }
        }
    }
}

@Composable
private fun Thumb(activity: DayActivity) {
    val c = MyDayTheme.colors
    Box(Modifier.size(52.dp).clip(MyDayShapes.small).background(c.surfaceRaised), contentAlignment = Alignment.Center) {
        // The initial stays below the photo, so a missing file never leaves an empty square.
        Text(
            activity.name.trim().take(1).uppercase(appLocale),
            style = MyDayTheme.type.title,
            color = c.textSecondary,
            modifier = Modifier.clearAndSetSemantics { },
        )
        if (activity.imagePath != null) {
            AsyncImage(localImageModel(activity.imagePath), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

/** The week's seven letters with the activity's days lit; read aloud as "Tue, Thu". */
@Composable
private fun WeekLetters(days: Set<DayOfWeek>) {
    val c = MyDayTheme.colors
    val spoken = weeklyText(days)
    Row(Modifier.clearAndSetSemantics { contentDescription = spoken }) {
        DayOfWeek.entries.forEach { day ->
            Text(Dates.weekdayNarrow(day), style = MyDayTheme.type.caption, color = if (day in days) c.textPrimary else c.textTertiary.copy(alpha = 0.6f), modifier = Modifier.width(16.dp))
        }
    }
}

private const val MAX_TIMES_SHOWN = 3
