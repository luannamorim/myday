package io.github.luannamorim.myday.ui.feature.today

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.core.format.Dates
import io.github.luannamorim.myday.core.format.Durations
import io.github.luannamorim.myday.domain.day.DayLine
import io.github.luannamorim.myday.domain.day.LinkInput
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.ui.common.localImageModel
import io.github.luannamorim.myday.ui.theme.MyDayShapes
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import io.github.luannamorim.myday.ui.theme.Spacing

private val RAIL = 26.dp
private val RAIL_CENTER = 6.dp
private val CARD_TIME_TOP = 12.dp
private val NOW_HEIGHT = 44.dp
internal val PHOTO_HEIGHT = 112.dp

/** The gap after a card grows with the time until the next one, so free time is visible without wasting the screen. */
internal fun gapAfter(fromMinute: Int, toMinute: Int): Dp = (12 + (toMinute - fromMinute) * 7 / 60).coerceAtMost(46).dp

/**
 * Times on the left, the rail, and the cards. Today the rail is filled up to a green dot at the current time.
 * [onNowPlaced] gets the dot's row position, in px from the top of the list.
 */
@Composable
internal fun DayLineList(
    day: DayLine,
    onOpen: (Long) -> Unit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = DateFormat.is24HourFormat(LocalContext.current),
    onNowPlaced: (Int) -> Unit = {},
) {
    val timeWidth = rememberTimeWidth()
    Column(modifier.fillMaxWidth()) {
        day.activities.forEachIndexed { index, activity ->
            if (day.nowMinute != null && index == day.startedCount) NowRow(day, timeWidth, is24Hour, onNowPlaced)
            val following = day.activities.getOrNull(index + 1)
            ActivityRow(
                activity = activity,
                started = day.nowMinute != null && index < day.startedCount,
                isFirst = index == 0,
                nowAbove = day.nowMinute != null && index == day.startedCount,
                isLast = following == null,
                // The "now" row brings its own space.
                gap = when {
                    day.nowMinute != null && index == day.startedCount - 1 -> 6.dp
                    following == null -> 0.dp
                    else -> gapAfter(activity.minuteOfDay, following.minuteOfDay)
                },
                timeWidth = timeWidth,
                is24Hour = is24Hour,
                onOpen = { onOpen(activity.id) },
                onOpenLink = onOpenLink,
            )
        }
        if (day.nowMinute != null && day.startedCount == day.activities.size) NowRow(day, timeWidth, is24Hour, onNowPlaced)
    }
}

/** Wide enough for any time at the current font size, so the rail stays straight. */
@Composable
private fun rememberTimeWidth(): Dp {
    val measurer = rememberTextMeasurer()
    val style = MyDayTheme.type.numeric
    val density = LocalDensity.current
    return remember(style, density) { with(density) { measurer.measure("00:00", style, maxLines = 1).size.width.toDp() } + 10.dp }.coerceAtLeast(50.dp)
}

@Composable
private fun NowRow(day: DayLine, timeWidth: Dp, is24Hour: Boolean, onPlaced: (Int) -> Unit) {
    val c = MyDayTheme.colors
    val next = day.next
    val isStart = day.startedCount == 0
    Row(
        Modifier
            .fillMaxWidth()
            .testTag("now")
            .onGloballyPositioned { onPlaced(it.positionInParent().y.toInt()) }
            .drawBehind {
                val x = (timeWidth + RAIL_CENTER).toPx()
                val y = size.height / 2
                val clear = 13.dp.toPx() // 8 dp dot radius + the logo's gap between dot and stroke
                if (!isStart) rail(c.textPrimary, x, 0f, y - clear)
                if (next != null) rail(c.outlineStrong, x, y + clear, size.height)
                drawCircle(c.accent, 8.dp.toPx(), Offset(x, y))
            }
            .heightIn(min = NOW_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimeText(day.nowMinute!!, is24Hour, c.accent, Modifier.width(timeWidth))
        Spacer(Modifier.width(RAIL))
        Text(
            if (next != null) stringResource(R.string.today_next, next.name, Durations.short(day.minutesToNext!!)) else stringResource(R.string.today_nothing_left),
            style = MyDayTheme.type.label,
            color = c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActivityRow(
    activity: DayActivity,
    started: Boolean,
    isFirst: Boolean,
    /** The "now" row sits right above this one. */
    nowAbove: Boolean,
    isLast: Boolean,
    gap: Dp,
    timeWidth: Dp,
    is24Hour: Boolean,
    onOpen: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val c = MyDayTheme.colors
    val timeLine = with(LocalDensity.current) { MyDayTheme.type.numeric.lineHeight.toDp() }
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                val x = (timeWidth + RAIL_CENTER).toPx()
                val y = (CARD_TIME_TOP + timeLine / 2).toPx()
                val clear = 8.dp.toPx()
                val color = if (started) c.textPrimary else c.outlineStrong
                // The rail starts at the day's first activity; before "now" it continues below the last one.
                if (!isFirst || nowAbove) rail(color, x, 0f, y - clear)
                if (!isLast || started) rail(color, x, y + clear, size.height)
                if (started) {
                    drawCircle(c.textPrimary, 5.dp.toPx(), Offset(x, y))
                } else {
                    drawCircle(c.outlineStrong, 4.dp.toPx(), Offset(x, y), style = Stroke(2.dp.toPx()))
                }
            }
            .padding(bottom = gap),
    ) {
        TimeText(activity.minuteOfDay, is24Hour, if (started) c.textTertiary else c.textPrimary, Modifier.padding(top = CARD_TIME_TOP).width(timeWidth))
        Spacer(Modifier.width(RAIL))
        ActivityCard(activity, started, onOpen, onOpenLink, Modifier.weight(1f))
    }
}

private fun DrawScope.rail(color: Color, x: Float, from: Float, to: Float) {
    if (to > from) drawLine(color, Offset(x, from), Offset(x, to), strokeWidth = 2.dp.toPx())
}

/** "06:30", or "6:30" over a small "AM". */
@Composable
private fun TimeText(minuteOfDay: Int, is24Hour: Boolean, color: Color, modifier: Modifier) {
    val (digits, period) = Dates.timeParts(minuteOfDay, is24Hour)
    Column(modifier) {
        Text(digits, style = MyDayTheme.type.numeric, color = color, maxLines = 1, softWrap = false)
        if (period != null) Text(period, style = MyDayTheme.type.caption, color = color, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun ActivityCard(activity: DayActivity, started: Boolean, onOpen: () -> Unit, onOpenLink: (String) -> Unit, modifier: Modifier) {
    val c = MyDayTheme.colors
    Surface(
        onClick = onOpen,
        modifier = modifier,
        shape = MyDayShapes.medium,
        color = c.surface,
        border = BorderStroke(1.dp, c.outline),
    ) {
        Column {
            if (activity.imagePath != null) {
                Box(Modifier.fillMaxWidth().height(PHOTO_HEIGHT)) {
                    AsyncImage(
                        model = localImageModel(activity.imagePath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize().alpha(if (started) 0.42f else 1f),
                    )
                }
            }
            Column(Modifier.padding(horizontal = 14.dp).padding(top = 11.dp, bottom = if (activity.link == null) 12.dp else 0.dp)) {
                Text(activity.name, style = MyDayTheme.type.title, color = if (started) c.textSecondary else c.textPrimary)
                if (activity.description != null) {
                    Text(
                        activity.description,
                        style = MyDayTheme.type.label,
                        color = if (started) c.textTertiary else c.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (activity.link != null) {
                Row(
                    Modifier
                        .clickable(role = Role.Button) { onOpenLink(activity.link) }
                        .heightIn(min = 44.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Spacing.s))
                    Text(LinkInput.label(activity.link), style = MyDayTheme.type.label, color = c.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
