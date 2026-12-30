package io.github.luannamorim.myday.domain.day

import io.github.luannamorim.myday.domain.model.DayActivity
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
    private const val MINUTES_PER_DAY = DayActivity.MINUTES_PER_DAY

    fun localTime(minuteOfDay: Int): LocalTime = LocalTime.ofSecondOfDay(minuteOfDay.coerceIn(0, MINUTES_PER_DAY - 1) * 60L)

    fun occursOn(activity: DayActivity, date: LocalDate): Boolean =
        if (activity.isRepeating) date.dayOfWeek in activity.days else activity.date == date

    /** Activities of [date] by time; the oldest one first when two share a time. */
    fun activitiesOn(activities: List<DayActivity>, date: LocalDate): List<DayActivity> =
        activities.filter { occursOn(it, date) }.sortedWith(ORDER)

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
        // A start, "now" or another end between the start and the end pushes the end to a row of its own.
        fun needsEndRow(index: Int): Boolean {
            val a = items[index]
            if (a.duration == 0 || a.endsNextDay) return false
            return (now != null && a.minuteOfDay <= now && now < a.endsAt) ||
                items.drop(index + 1).any { it.minuteOfDay < a.endsAt } ||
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
        return marks.map { (minute, kind, index) ->
            val before = open.isNotEmpty()
            val passed = now != null && minute <= now
            when (kind) {
                0 -> {
                    open -= index
                    LineRow.End(items[index], passed, before, open.isNotEmpty())
                }
                1 -> {
                    val a = items[index]
                    val includesEnd = a.duration > 0 && !a.endsNextDay && index !in endRows
                    if (a.duration > 0 && !includesEnd) open += index
                    LineRow.Start(a, isOver = now != null && a.endsAt <= now, includesEnd, passed, before, open.isNotEmpty())
                }
                else -> LineRow.Now(minute, before, open.isNotEmpty())
            }
        }
    }

    private data class Mark(val minute: Int, val kind: Int, val index: Int)

    /**
     * Next moment to notify about [activity], strictly after [now] and in now's zone; null when it never
     * will (a single date in the past). Ignores [DayActivity.remind]. On a DST gap the time moves forward
     * by the gap (02:30 becomes 03:30); on an overlap the earlier of the two instants is used.
     */
    fun nextTrigger(activity: DayActivity, now: ZonedDateTime): ZonedDateTime? {
        val time = localTime(activity.minuteOfDay)
        if (!activity.isRepeating) {
            return activity.date?.let { ZonedDateTime.of(it, time, now.zone) }?.takeIf { it.isAfter(now) }
        }
        val today = now.toLocalDate()
        // Today (if still ahead) through the same weekday next week.
        return (0L..7L).asSequence()
            .map { today.plusDays(it) }
            .filter { it.dayOfWeek in activity.days }
            .map { ZonedDateTime.of(it, time, now.zone) }
            .firstOrNull { it.isAfter(now) }
    }

    /** A single-date activity whose day has passed. */
    fun isOver(activity: DayActivity, today: LocalDate): Boolean = !activity.isRepeating && activity.date?.isBefore(today) != false

    /** Milliseconds until the next full minute (when the line has to move). */
    fun millisToNextMinute(now: LocalDateTime): Long =
        ChronoUnit.MILLIS.between(now, now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)).coerceIn(1, 60_000)

    val ORDER: Comparator<DayActivity> = compareBy({ it.minuteOfDay }, { it.id })
}
