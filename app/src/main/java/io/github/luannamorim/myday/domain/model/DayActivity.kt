package io.github.luannamorim.myday.domain.model

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate

const val MINUTES_PER_DAY = 24 * 60

/** A moment of the day ([end] null) or a stretch of it, in minutes after midnight, 0..1439. An end before the start is on the next day. */
@Serializable
data class TimeSlot(val start: Int, val end: Int? = null) {
    val endsNextDay: Boolean get() = end != null && end < start

    /** Minutes it takes; 0 for a moment. */
    val duration: Int get() = if (end == null) 0 else Math.floorMod(end - start, MINUTES_PER_DAY)

    /** The same length at another time. */
    fun startingAt(minute: Int): TimeSlot = TimeSlot(minute, end?.let { (minute + duration) % MINUTES_PER_DAY })
}

/** The time starting at [minuteOfDay] is off on [date], and only then. */
data class SkippedTime(val date: LocalDate, val minuteOfDay: Int)

/**
 * Something the user does at a time of day, or from then until [endMinute]: weekly on [days], or once on
 * [date] when [days] is empty. It can happen again at [moreTimes] of the same day.
 */
data class DayActivity(
    val id: Long = 0,
    val name: String,
    /** Local time of day in minutes, 0..1439; the earliest one when there are [moreTimes]. */
    val minuteOfDay: Int,
    val days: Set<DayOfWeek> = emptySet(),
    val date: LocalDate? = null,
    val description: String? = null,
    val link: String? = null,
    /** Photo path relative to filesDir (see ImageStore). */
    val imagePath: String? = null,
    /** Notify at the time. */
    val remind: Boolean = true,
    val createdAtMs: Long = 0,
    /** Local time it ends, in minutes, 0..1439; before [minuteOfDay] it is on the next day; null for a moment. */
    val endMinute: Int? = null,
    val moreTimes: List<TimeSlot> = emptyList(),
    /** What is off on single days. Read only: saving the activity doesn't touch it (see ActivityRepository). */
    val skipped: Set<SkippedTime> = emptySet(),
) {
    val isRepeating: Boolean get() = days.isNotEmpty()

    private val firstTime: TimeSlot get() = TimeSlot(minuteOfDay, endMinute)

    /** Every time of the day it happens, in order. */
    val times: List<TimeSlot> get() = (moreTimes + firstTime).sortedBy { it.start }

    val endsNextDay: Boolean get() = firstTime.endsNextDay

    /** Minutes it takes; 0 for a moment. */
    val duration: Int get() = firstTime.duration

    /** When it is over, in minutes after the midnight it starts from: above 1439 on the next day, [minuteOfDay] for a moment. */
    val endsAt: Int get() = minuteOfDay + duration

    /** Just one of its times, as the line and the reminders see it. */
    fun at(slot: TimeSlot): DayActivity = copy(minuteOfDay = slot.start, endMinute = slot.end, moreTimes = emptyList(), skipped = emptySet())
}
