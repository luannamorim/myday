package io.github.luannamorim.myday.ui.feature.today

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import io.github.luannamorim.myday.domain.day.LineRow
import io.github.luannamorim.myday.domain.day.LinkInput
import io.github.luannamorim.myday.domain.day.NextUp
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.ui.common.localImageModel
import io.github.luannamorim.myday.ui.theme.MyDayShapes
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import io.github.luannamorim.myday.ui.theme.Spacing

private val RAIL = 26.dp
private val RAIL_CENTER = 6.dp
private val CARD_TIME_TOP = 12.dp
private val NOW_HEIGHT = 44.dp
private val END_HEIGHT = 32.dp
private val BUSY_WIDTH = 10.dp
internal val PHOTO_HEIGHT = 112.dp

/** The gap after a card grows with the time until the next one, so free time is visible without wasting the screen. */
internal fun gapAfter(fromMinute: Int, toMinute: Int): Dp = (12 + (toMinute - fromMinute) * 7 / 60).coerceAtMost(46).dp

/**
 * Times on the left, the rail, and the cards. The rail is thick while something with an end is going on.
 * Today it is filled up to a green dot at the current time.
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
        day.rows.forEachIndexed { index, row ->
            val following = day.rows.getOrNull(index + 1)
            // The "now" row brings its own space.
            val gap = when (following) {
                null -> 0.dp
                is LineRow.Now -> 6.dp
                else -> gapAfter(if (row is LineRow.Start && row.includesEnd) row.activity.endsAt else row.minute, following.minute)
            }
            val isFirst = index == 0
            val isLast = following == null
            when (row) {
                is LineRow.Now -> NowRow(row, day.next, isFirst, isLast, timeWidth, is24Hour, onNowPlaced)
                is LineRow.End -> EndRow(row, isLast, gap, timeWidth, is24Hour)
                is LineRow.Start -> ActivityRow(
                    row = row,
                    isToday = day.nowMinute != null,
                    isFirst = isFirst,
                    isLast = isLast,
                    gap = gap,
                    timeWidth = timeWidth,
                    is24Hour = is24Hour,
                    onOpen = { onOpen(row.activity.id) },
                    onOpenLink = onOpenLink,
                )
            }
        }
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
private fun NowRow(row: LineRow.Now, next: NextUp?, isFirst: Boolean, isLast: Boolean, timeWidth: Dp, is24Hour: Boolean, onPlaced: (Int) -> Unit) {
    val c = MyDayTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .testTag("now")
            .onGloballyPositioned { onPlaced(it.positionInParent().y.toInt()) }
            .drawBehind {
                val x = (timeWidth + RAIL_CENTER).toPx()
                val y = size.height / 2
                val clear = 13.dp.toPx() // 8 dp dot radius + the logo's gap between dot and stroke
                if (row.busyBefore) busyRail(c.textPrimary, x, 0f, y) else if (!isFirst) rail(c.textPrimary, x, 0f, y - clear)
                // Something that goes on past midnight continues below, even with nothing else today.
                if (row.busyAfter) busyRail(c.outlineStrong, x, y, size.height, roundBottom = isLast) else if (!isLast) rail(c.outlineStrong, x, y + clear, size.height)
                drawCircle(c.background, 12.dp.toPx(), Offset(x, y))
                drawCircle(c.accent, 8.dp.toPx(), Offset(x, y))
            }
            .heightIn(min = NOW_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimeText(row.minute, is24Hour, c.accent, Modifier.width(timeWidth))
        Spacer(Modifier.width(RAIL))
        RowNote(
            if (next == null) {
                stringResource(R.string.today_nothing_left)
            } else {
                stringResource(if (next.isEnd) R.string.today_ends_in else R.string.today_next, next.activity.name, Durations.short(next.minutes))
            },
        )
    }
}

/** "18:00 End: Work", after what happened in between. */
@Composable
private fun EndRow(row: LineRow.End, isLast: Boolean, gap: Dp, timeWidth: Dp, is24Hour: Boolean) {
    val c = MyDayTheme.colors
    val text = if (row.passed) c.textTertiary else c.textSecondary
    Row(
        Modifier
            .fillMaxWidth()
            .testTag("end")
            .drawBehind {
                val x = (timeWidth + RAIL_CENTER).toPx()
                val y = (size.height - gap.toPx()) / 2
                val color = if (row.passed) c.textPrimary else c.outlineStrong
                busyRail(color, x, 0f, y, roundBottom = !row.busyAfter)
                if (row.busyAfter) {
                    busyRail(color, x, y, size.height, roundBottom = isLast)
                    drawCircle(if (row.passed) c.background else c.textPrimary, 3.dp.toPx(), Offset(x, y))
                } else if (!isLast) {
                    rail(color, x, y, size.height)
                }
            }
            .padding(bottom = gap)
            .heightIn(min = END_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimeText(row.activity.endMinute!!, is24Hour, text, Modifier.width(timeWidth))
        Spacer(Modifier.width(RAIL))
        RowNote(stringResource(R.string.line_end, row.activity.name), text)
    }
}

@Composable
private fun RowNote(text: String, color: Color = MyDayTheme.colors.textSecondary) =
    Text(text, style = MyDayTheme.type.label, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)

@Composable
private fun ActivityRow(
    row: LineRow.Start,
    isToday: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    gap: Dp,
    timeWidth: Dp,
    is24Hour: Boolean,
    onOpen: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val c = MyDayTheme.colors
    val activity = row.activity
    val (timeLine, periodLine) = with(LocalDensity.current) { MyDayTheme.type.numeric.lineHeight.toDp() to if (is24Hour) 0.dp else MyDayTheme.type.caption.lineHeight.toDp() }
    val busyFromHere = row.includesEnd || row.busyAfter
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                val x = (timeWidth + RAIL_CENTER).toPx()
                val y = (CARD_TIME_TOP + timeLine / 2).toPx()
                val clear = 8.dp.toPx()
                val color = if (row.passed) c.textPrimary else c.outlineStrong
                // The rail starts at the day's first row and stops at the last one.
                if (row.busyBefore) busyRail(color, x, 0f, y) else if (!isFirst) rail(color, x, 0f, if (busyFromHere) y else y - clear)
                when {
                    row.includesEnd -> {
                        val end = size.height - (gap + CARD_TIME_TOP + periodLine + timeLine / 2).toPx()
                        busyRail(color, x, y, end, roundTop = !row.busyBefore, roundBottom = !row.busyAfter)
                        if (row.busyAfter) busyRail(color, x, end, size.height, roundBottom = isLast) else if (!isLast) rail(color, x, end, size.height)
                    }
                    row.busyAfter -> busyRail(color, x, y, size.height - if (isLast) CARD_TIME_TOP.toPx() else 0f, roundTop = !row.busyBefore, roundBottom = isLast)
                    !isLast -> rail(color, x, y + clear, size.height)
                }
                when {
                    // Inside something longer: a small mark on the thick rail.
                    row.busyBefore -> drawCircle(if (row.passed) c.background else c.textPrimary, 3.dp.toPx(), Offset(x, y))
                    busyFromHere -> Unit
                    row.passed -> drawCircle(c.textPrimary, 5.dp.toPx(), Offset(x, y))
                    else -> drawCircle(c.outlineStrong, 4.dp.toPx(), Offset(x, y), style = Stroke(2.dp.toPx()))
                }
            }
            .padding(bottom = gap)
            // As tall as the card, or as the two times when they need more.
            .then(if (row.includesEnd) Modifier.height(IntrinsicSize.Min) else Modifier),
    ) {
        Column(Modifier.width(timeWidth).then(if (row.includesEnd) Modifier.fillMaxHeight() else Modifier).padding(vertical = CARD_TIME_TOP)) {
            TimeText(activity.minuteOfDay, is24Hour, if (row.isOver) c.textTertiary else c.textPrimary)
            if (row.includesEnd) {
                Spacer(Modifier.heightIn(min = Spacing.xs).weight(1f))
                val spoken = stringResource(R.string.line_until, Dates.time(activity.endMinute!!, is24Hour))
                TimeText(activity.endMinute, is24Hour, if (row.isOver) c.textTertiary else c.textSecondary, Modifier.clearAndSetSemantics { contentDescription = spoken })
            }
        }
        Spacer(Modifier.width(RAIL))
        val until = when {
            row.includesEnd || activity.endMinute == null -> null
            !activity.endsNextDay -> stringResource(R.string.line_until, Dates.time(activity.endMinute, is24Hour))
            else -> stringResource(if (isToday) R.string.line_until_tomorrow else R.string.line_until_next_day, Dates.time(activity.endMinute, is24Hour))
        }
        ActivityCard(
            activity = activity,
            note = listOfNotNull(until, activity.description).joinToString(". ").ifEmpty { null },
            isOver = row.isOver,
            isRunning = row.passed && !row.isOver,
            onOpen = onOpen,
            onOpenLink = onOpenLink,
            modifier = Modifier.weight(1f).then(if (row.includesEnd) Modifier.fillMaxHeight() else Modifier),
        )
    }
}

private fun DrawScope.rail(color: Color, x: Float, from: Float, to: Float) {
    if (to > from) drawLine(color, Offset(x, from), Offset(x, to), strokeWidth = 2.dp.toPx())
}

/** The thick rail; rounded ends go half its width further, around the time they mark. */
private fun DrawScope.busyRail(color: Color, x: Float, from: Float, to: Float, roundTop: Boolean = false, roundBottom: Boolean = false) {
    val width = BUSY_WIDTH.toPx()
    if (to > from) drawLine(color, Offset(x, from), Offset(x, to), strokeWidth = width)
    if (roundTop) drawCircle(color, width / 2, Offset(x, from))
    if (roundBottom) drawCircle(color, width / 2, Offset(x, to))
}

/** "06:30", or "6:30" over a small "AM". */
@Composable
private fun TimeText(minuteOfDay: Int, is24Hour: Boolean, color: Color, modifier: Modifier = Modifier) {
    val (digits, period) = Dates.timeParts(minuteOfDay, is24Hour)
    Column(modifier) {
        Text(digits, style = MyDayTheme.type.numeric, color = color, maxLines = 1, softWrap = false)
        if (period != null) Text(period, style = MyDayTheme.type.caption, color = color, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun ActivityCard(
    activity: DayActivity,
    note: String?,
    isOver: Boolean,
    isRunning: Boolean,
    onOpen: () -> Unit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier,
) {
    val c = MyDayTheme.colors
    Surface(
        onClick = onOpen,
        modifier = modifier,
        shape = MyDayShapes.medium,
        color = c.surface,
        border = BorderStroke(1.dp, if (isRunning) c.outlineStrong else c.outline),
    ) {
        Column {
            if (activity.imagePath != null) {
                Box(Modifier.fillMaxWidth().height(PHOTO_HEIGHT)) {
                    AsyncImage(
                        model = localImageModel(activity.imagePath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize().alpha(if (isOver) 0.42f else 1f),
                    )
                }
            }
            Column(Modifier.padding(horizontal = 14.dp).padding(top = 11.dp, bottom = if (activity.link == null) 12.dp else 0.dp)) {
                Text(activity.name, style = MyDayTheme.type.title, color = if (isOver) c.textSecondary else c.textPrimary)
                if (note != null) {
                    Text(
                        note,
                        style = MyDayTheme.type.label,
                        color = if (isOver) c.textTertiary else c.textSecondary,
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
