package io.github.luannamorim.myday.domain.day

import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.MINUTES_PER_DAY
import io.github.luannamorim.myday.domain.model.SkippedTime
import io.github.luannamorim.myday.domain.model.TimeSlot
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

/** One day of the line: its activities in order and, only for today, where "now" is. */
data class DayLine(
    val date: LocalDate,
    val activities: List<DayActivity>,
    /** Minutes after midnight, null on any day but today. */
    val nowMinute: Int? = null,
    /** The day from top to bottom, "now" included. */
    val rows: List<LineRow> = emptyList(),
    /** What happens next today; null when nothing else does, or on another day. */
    val next: NextUp? = null,
)

/** The next start or, when it comes first, the end of what is going on. */
data class NextUp(val activity: DayActivity, val isEnd: Boolean, val minutes: Int)

/** How far the time went ([progress], 0..1) from the start of a row to the next time on the bar. */
data class NowBeside(val minute: Int, val progress: Float)

/** One row of the line. The rail is thick while something with an end is going on ("busy") and thin otherwise. */
sealed interface LineRow {
    val minute: Int
    /** Before "now", which fills the rail; "now" itself counts as passed. */
    val passed: Boolean
    val busyBefore: Boolean
    val busyAfter: Boolean

    data class Start(
        val activity: DayActivity,
        /** It has ended, or was a moment that is gone. */
        val isOver: Boolean,
        /** Nothing happens until it ends, so the row itself goes from the start to the end. */
        val includesEnd: Boolean,
        override val passed: Boolean,
        override val busyBefore: Boolean,
        /** Below the whole row, so after the end when the row includes it. */
        override val busyAfter: Boolean,
        /** "Now", while the bar goes on beside this row; it has no row of its own then. */
        val now: NowBeside? = null,
    ) : LineRow {
        override val minute: Int get() = activity.minuteOfDay
    }

    /** The end of an activity that has something else in between. */
    data class End(
        val activity: DayActivity,
        override val passed: Boolean,
        override val busyBefore: Boolean,
        override val busyAfter: Boolean,
    ) : LineRow {
        override val minute: Int get() = activity.endsAt
    }

    data class Now(override val minute: Int, override val busyBefore: Boolean, override val busyAfter: Boolean) : LineRow {
        override val passed: Boolean get() = true
    }
}

/** Pure rules of what happens when. */
object DaySchedule {
    fun localTime(minuteOfDay: Int): LocalTime = LocalTime.ofSecondOfDay(minuteOfDay.coerceIn(0, MINUTES_PER_DAY - 1) * 60L)

    /** By its schedule, whether or not something is off on that day. */
    fun occursOn(activity: DayActivity, date: LocalDate): Boolean =
        if (activity.isRepeating) date.dayOfWeek in activity.days else activity.date == date

    /** When [activity] happens on [date], in order, without the times that are off that day. */
    fun timesOn(activity: DayActivity, date: LocalDate): List<TimeSlot> =
        if (occursOn(activity, date)) activity.times.filterNot { SkippedTime(date, it.start) in activity.skipped } else emptyList()

    /** What happens on [date], by time: one item per time, so an activity can be there more than once. The oldest one first when two share a time. */
    fun activitiesOn(activities: List<DayActivity>, date: LocalDate): List<DayActivity> =
        activities.flatMap { activity -> timesOn(activity, date).map(activity::at) }.sortedWith(ORDER)

    /** The line of [date]; starts and ends count from their exact minute on. */
    fun dayLine(activities: List<DayActivity>, date: LocalDate, now: LocalDateTime): DayLine {
        val items = activitiesOn(activities, date)
        if (date != now.toLocalDate()) return DayLine(date, items, rows = rows(items, null))
        val minute = now.toLocalTime().get(ChronoField.MINUTE_OF_DAY)
        return DayLine(date, items, minute, rows(items, minute), next(items, minute))
    }

    private fun next(items: List<DayActivity>, now: Int): NextUp? {
        val start = items.firstOrNull { it.minuteOfDay > now }?.let { NextUp(it, isEnd = false, minutes = it.minuteOfDay - now) }
        val end = items.filter { it.minuteOfDay <= now && it.endsAt > now && !it.endsNextDay }.minByOrNull { it.endsAt }
            ?.let { NextUp(it, isEnd = true, minutes = it.endsAt - now) }
        return listOfNotNull(start, end).minByOrNull { it.minutes }
    }

    /** [items] in order; [now] is null on any day but today. */
    private fun rows(items: List<DayActivity>, now: Int?): List<LineRow> {
        // A start or another end between the start and the end pushes the end to a row of its own.
        fun needsEndRow(index: Int): Boolean {
            val a = items[index]
            if (a.duration == 0 || a.endsNextDay) return false
            return items.drop(index + 1).any { it.minuteOfDay < a.endsAt } ||
                items.take(index).any { it.endsAt > a.minuteOfDay && it.endsAt < a.endsAt }
        }

        val endRows = items.indices.filterTo(mutableSetOf(), ::needsEndRow)
        // At the same minute: ends (the last to start first), then starts, then now.
        val marks = (
            endRows.sortedDescending().map { Mark(items[it].endsAt, 0, it) } +
                items.indices.map { Mark(items[it].minuteOfDay, 1, it) } +
                listOfNotNull(now?.let { Mark(it, 2, -1) })
            ).sortedWith(compareBy({ it.minute }, { it.kind }))

        val open = mutableSetOf<Int>()
        val rows = mutableListOf<LineRow>()
        marks.forEachIndexed { position, (minute, kind, index) ->
            val before = open.isNotEmpty()
            val passed = now != null && minute <= now
            when (kind) {
                0 -> {
                    open -= index
                    rows += LineRow.End(items[index], passed, before, open.isNotEmpty())
                }
                1 -> {
                    val a = items[index]
                    val includesEnd = a.duration > 0 && !a.endsNextDay && index !in endRows
                    if (a.duration > 0 && !includesEnd) open += index
                    rows += LineRow.Start(a, isOver = now != null && a.endsAt <= now, includesEnd, passed, before, open.isNotEmpty())
                }
                else -> {
                    val last = rows.lastOrNull() as? LineRow.Start
                    // The next time on the bar beside the last card, if the bar goes on there.
                    val until = when {
                        last == null -> null
                        last.includesEnd -> last.activity.endsAt.takeIf { it > minute }
                        open.isEmpty() -> null
                        else -> marks.getOrNull(position + 1)?.minute ?: open.minOf { items[it].endsAt }
                    }
                    if (last == null || until == null) {
                        rows += LineRow.Now(minute, before, open.isNotEmpty())
                    } else {
                        rows[rows.lastIndex] = last.copy(now = NowBeside(minute, (minute - last.minute).toFloat() / (until - last.minute)))
                    }
                }
            }
        }
        return rows
    }

    private data class Mark(val minute: Int, val kind: Int, val index: Int)

    /**
     * Next moment to notify about [activity], strictly after [now] and in now's zone; null when it never
     * will (a single date in the past). Ignores [DayActivity.remind]. On a DST gap the time moves forward
     * by the gap (02:30 becomes 03:30); on an overlap the earlier of the two instants is used.
     */
    fun nextTrigger(activity: DayActivity, now: ZonedDateTime): ZonedDateTime? {
        val today = now.toLocalDate()
        // Today through the same weekday in two weeks: next week's may be off.
        val dates = if (activity.isRepeating) (0L..14L).map(today::plusDays) else listOfNotNull(activity.date)
        return dates.asSequence()
            .flatMap { date -> timesOn(activity, date).map { ZonedDateTime.of(date, localTime(it.start), now.zone) } }
            .firstOrNull { it.isAfter(now) }
    }

    /** A single-date activity whose day has passed. */
    fun isOver(activity: DayActivity, today: LocalDate): Boolean = !activity.isRepeating && activity.date?.isBefore(today) != false

    /** Milliseconds until the next full minute (when the line has to move). */
    fun millisToNextMinute(now: LocalDateTime): Long =
        ChronoUnit.MILLIS.between(now, now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)).coerceIn(1, 60_000)

    val ORDER: Comparator<DayActivity> = compareBy({ it.minuteOfDay }, { it.id })
}
