package io.github.luannamorim.myday.ui.feature.today

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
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

/** What can be done with a card: tap to see it, hold for the menu. */
internal class CardActions(
    val onOpen: (DayActivity) -> Unit,
    val onEdit: (DayActivity) -> Unit,
    val onSkip: (DayActivity) -> Unit,
    val onOpenLink: (String) -> Unit,
)

/**
 * Times on the left, the rail, and the cards. The rail is thick while something with an end is going on.
 * Today it is filled up to a green dot at the current time, which moves beside the card of what is going on.
 * [onNowPlaced] gets where to scroll to so that "now" is seen, in px from the top of the list.
 */
@Composable
internal fun DayLineList(
    day: DayLine,
    actions: CardActions,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = DateFormat.is24HourFormat(LocalContext.current),
    onNowPlaced: (Int) -> Unit = {},
) {
    val timeWidth = rememberTimeWidth()
    // Without a row for "now", what comes next is told on the row it is about.
    val next = day.next.takeIf { day.rows.none { it is LineRow.Now } }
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
                is LineRow.End -> EndRow(row, next?.takeIf { it.isEnd && it.activity == row.activity }, isLast, gap, timeWidth, is24Hour)
                is LineRow.Start -> ActivityRow(
                    row = row,
                    isToday = day.nowMinute != null,
                    status = when {
                        next == null -> null
                        next.isEnd -> if (row.includesEnd && next.activity == row.activity) stringResource(R.string.line_ends_in, Durations.short(next.minutes)) else null
                        else -> if (row.minute == next.activity.minuteOfDay) stringResource(R.string.line_starts_in, Durations.short(next.minutes)) else null
                    },
                    isFirst = isFirst,
                    following = following,
                    gap = gap,
                    timeWidth = timeWidth,
                    is24Hour = is24Hour,
                    actions = actions,
                    onNowPlaced = onNowPlaced,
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
private fun EndRow(row: LineRow.End, next: NextUp?, isLast: Boolean, gap: Dp, timeWidth: Dp, is24Hour: Boolean) {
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
        RowNote(
            if (next == null) stringResource(R.string.line_end, row.activity.name) else stringResource(R.string.today_ends_in, next.activity.name, Durations.short(next.minutes)),
            text,
        )
    }
}

@Composable
private fun RowNote(text: String, color: Color = MyDayTheme.colors.textSecondary) =
    Text(text, style = MyDayTheme.type.label, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)

/**
 * Heights along a row, for the times and the bar beside its card. [content] is the row without the gap below it.
 * The dot never gets closer to another time than one label, so near the start and the end it is a little off.
 */
private class RowGeometry(private val row: LineRow.Start, private val following: LineRow?, private val gap: Dp, private val digits: Dp, private val period: Dp) {
    /** The row's own time. */
    val start: Dp = CARD_TIME_TOP + digits / 2

    /** From one time to the next one right below it. */
    private val clear: Dp = digits + period + 2.dp

    /** The end of the row's activity, when the row includes it. */
    fun end(content: Dp): Dp = content - CARD_TIME_TOP - period - digits / 2

    fun now(content: Dp, progress: Float): Dp {
        val from = start + clear
        val to = when {
            row.includesEnd -> end(content) - clear
            following == null -> end(content)
            following is LineRow.End -> content + gap + (END_HEIGHT - digits - period).coerceAtLeast(0.dp) / 2 + digits / 2 - clear
            else -> content + gap + start - clear
        }
        return from + (to - from).coerceAtLeast(0.dp) * progress
    }
}

@Composable
private fun ActivityRow(
    row: LineRow.Start,
    isToday: Boolean,
    status: String?,
    isFirst: Boolean,
    following: LineRow?,
    gap: Dp,
    timeWidth: Dp,
    is24Hour: Boolean,
    actions: CardActions,
    onNowPlaced: (Int) -> Unit,
) {
    val c = MyDayTheme.colors
    val activity = row.activity
    val now = row.now
    val isLast = following == null
    val density = LocalDensity.current
    val (digits, period) = with(density) { MyDayTheme.type.numeric.lineHeight.toDp() to if (is24Hour) 0.dp else MyDayTheme.type.caption.lineHeight.toDp() }
    val geometry = remember(row, following, gap, digits, period) { RowGeometry(row, following, gap, digits, period) }
    // As tall as the card, or as its times when they need more.
    val measuresTimes = row.includesEnd || now != null
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (now == null) {
                    Modifier
                } else {
                    Modifier.onGloballyPositioned {
                        // The top of the card, unless the dot is far down a tall one.
                        val dot = with(density) { (geometry.now(it.size.height.toDp() - gap, now.progress) - 220.dp).coerceAtLeast(0.dp).roundToPx() }
                        onNowPlaced(it.positionInParent().y.toInt() + dot)
                    }
                },
            )
            .drawBehind {
                val x = (timeWidth + RAIL_CENTER).toPx()
                val y = geometry.start.toPx()
                val clear = 8.dp.toPx()
                val content = size.height.toDp() - gap
                val busyFromHere = row.includesEnd || row.busyAfter
                val before = if (row.passed) c.textPrimary else c.outlineStrong
                val after = if (row.passed && now == null) c.textPrimary else c.outlineStrong
                // The rail starts at the day's first row and stops at the last one.
                if (row.busyBefore) busyRail(before, x, 0f, y) else if (!isFirst) rail(before, x, 0f, if (busyFromHere) y else y - clear)
                when {
                    row.includesEnd -> {
                        val end = geometry.end(content).toPx()
                        busyRail(after, x, y, end, roundTop = !row.busyBefore, roundBottom = !row.busyAfter)
                        if (row.busyAfter) busyRail(after, x, end, size.height, roundBottom = isLast) else if (!isLast) rail(after, x, end, size.height)
                    }
                    row.busyAfter -> busyRail(after, x, y, size.height - if (isLast) CARD_TIME_TOP.toPx() else 0f, roundTop = !row.busyBefore, roundBottom = isLast)
                    !isLast -> rail(after, x, y + clear, size.height)
                }
                if (now != null) {
                    val dot = geometry.now(content, now.progress).toPx()
                    busyRail(c.textPrimary, x, y, dot, roundTop = !row.busyBefore)
                    drawCircle(c.background, 12.dp.toPx(), Offset(x, dot))
                    drawCircle(c.accent, 8.dp.toPx(), Offset(x, dot))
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
            .then(if (measuresTimes) Modifier.height(IntrinsicSize.Min) else Modifier),
    ) {
        Box(Modifier.width(timeWidth).then(if (measuresTimes) Modifier.fillMaxHeight() else Modifier)) {
            Column((if (measuresTimes) Modifier.fillMaxHeight() else Modifier).padding(vertical = CARD_TIME_TOP)) {
                TimeText(activity.minuteOfDay, is24Hour, if (row.isOver) c.textTertiary else c.textPrimary)
                // Room for the current time between the two.
                if (measuresTimes) Spacer(Modifier.heightIn(min = if (now == null) Spacing.xs else digits + period + 4.dp).weight(1f))
                if (row.includesEnd) {
                    val spoken = stringResource(R.string.line_until, Dates.time(activity.endMinute!!, is24Hour))
                    TimeText(activity.endMinute, is24Hour, if (row.isOver) c.textTertiary else c.textSecondary, Modifier.clearAndSetSemantics { contentDescription = spoken })
                }
            }
            if (now != null) {
                TimeText(
                    now.minute,
                    is24Hour,
                    c.accent,
                    Modifier.layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minHeight = 0))
                        val top = geometry.now(constraints.maxHeight.toDp(), now.progress) - digits / 2
                        layout(placeable.width, 0) { placeable.place(0, top.roundToPx()) }
                    }.testTag("now"),
                )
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
            status = status,
            note = listOfNotNull(until, activity.description).joinToString(". ").ifEmpty { null },
            isToday = isToday,
            isOver = row.isOver,
            isRunning = row.passed && !row.isOver,
            actions = actions,
            fillHeight = measuresTimes,
            modifier = Modifier.weight(1f).then(if (measuresTimes) Modifier.fillMaxHeight() else Modifier),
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
    status: String?,
    note: String?,
    isToday: Boolean,
    isOver: Boolean,
    isRunning: Boolean,
    actions: CardActions,
    fillHeight: Boolean,
    modifier: Modifier,
) {
    val c = MyDayTheme.colors
    var showMenu by remember { mutableStateOf(false) }
    val menuLabel = stringResource(R.string.line_menu)
    Box(modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .clip(MyDayShapes.medium)
                .combinedClickable(role = Role.Button, onLongClickLabel = menuLabel, onLongClick = { showMenu = true }, onClick = { actions.onOpen(activity) }),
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
                    if (status != null) Text(status, style = MyDayTheme.type.label, color = c.textPrimary)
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
                    LinkRow(
                        activity.link,
                        // Holding the link is holding the card.
                        Modifier
                            .combinedClickable(role = Role.Button, onLongClickLabel = menuLabel, onLongClick = { showMenu = true }, onClick = { actions.onOpenLink(activity.link) })
                            .heightIn(min = 44.dp)
                            .padding(horizontal = 14.dp),
                    )
                }
            }
        }
        // Opens under the right end of the card.
        Box(Modifier.align(Alignment.BottomEnd)) {
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                shape = MyDayShapes.medium,
                containerColor = c.surfaceRaised,
                border = BorderStroke(1.dp, c.outlineStrong),
            ) {
                CardMenuItem(Icons.Rounded.EventBusy, stringResource(if (isToday) R.string.line_skip_today else R.string.line_skip_day)) { showMenu = false; actions.onSkip(activity) }
                CardMenuItem(Icons.Rounded.Edit, stringResource(R.string.line_edit)) { showMenu = false; actions.onEdit(activity) }
            }
        }
    }
}

@Composable
private fun CardMenuItem(icon: ImageVector, text: String, onClick: () -> Unit) = DropdownMenuItem(
    text = { Text(text, style = MyDayTheme.type.bodyStrong, color = MyDayTheme.colors.textPrimary) },
    leadingIcon = { Icon(icon, contentDescription = null, tint = MyDayTheme.colors.textSecondary, modifier = Modifier.size(20.dp)) },
    onClick = onClick,
)

/** The link's site in green; [modifier] makes it clickable. */
@Composable
internal fun LinkRow(link: String, modifier: Modifier = Modifier) {
    val c = MyDayTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Link, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(Spacing.s))
        Text(LinkInput.label(link), style = MyDayTheme.type.label, color = c.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
