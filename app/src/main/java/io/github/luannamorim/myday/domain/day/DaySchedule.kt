package io.github.luannamorim.myday.domain.day

import io.github.luannamorim.myday.domain.model.DayActivity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** One day of the line: its activities in order and, only for today, where "now" is. */
data class DayLine(
    val date: LocalDate,
    val activities: List<DayActivity>,
    /** Minutes after midnight, null on any day but today. */
    val nowMinute: Int? = null,
    /** How many activities (from the first) have already started today. */
    val startedCount: Int = 0,
) {
    /** The next activity of today, null when there is none left or on another day. */
    val next: DayActivity? get() = if (nowMinute == null) null else activities.getOrNull(startedCount)
    val minutesToNext: Int? get() = next?.let { it.minuteOfDay - nowMinute!! }
}

/** Pure rules of what happens when. */
object DaySchedule {
    private const val MINUTES_PER_DAY = 24 * 60

    fun localTime(minuteOfDay: Int): LocalTime = LocalTime.ofSecondOfDay(minuteOfDay.coerceIn(0, MINUTES_PER_DAY - 1) * 60L)

    fun occursOn(activity: DayActivity, date: LocalDate): Boolean =
        if (activity.isRepeating) date.dayOfWeek in activity.days else activity.date == date

    /** Activities of [date] by time; the oldest one first when two share a time. */
    fun activitiesOn(activities: List<DayActivity>, date: LocalDate): List<DayActivity> =
        activities.filter { occursOn(it, date) }.sortedWith(ORDER)

    /** The line of [date]; an activity counts as started from its exact minute on. */
    fun dayLine(activities: List<DayActivity>, date: LocalDate, now: LocalDateTime): DayLine {
        val items = activitiesOn(activities, date)
        if (date != now.toLocalDate()) return DayLine(date, items)
        val minute = now.toLocalTime().get(java.time.temporal.ChronoField.MINUTE_OF_DAY)
        return DayLine(date, items, minute, items.count { it.minuteOfDay <= minute })
    }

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
