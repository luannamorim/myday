package io.github.luannamorim.myday.domain.model

import java.time.DayOfWeek
import java.time.LocalDate

/** Something the user does at a time of day, or from then until [endMinute]: weekly on [days], or once on [date] when [days] is empty. */
data class DayActivity(
    val id: Long = 0,
    val name: String,
    /** Local time of day in minutes, 0..1439. */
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
) {
    val isRepeating: Boolean get() = days.isNotEmpty()

    val endsNextDay: Boolean get() = endMinute != null && endMinute < minuteOfDay

    /** Minutes it takes; 0 for a moment. */
    val duration: Int get() = if (endMinute == null) 0 else Math.floorMod(endMinute - minuteOfDay, MINUTES_PER_DAY)

    /** When it is over, in minutes after the midnight it starts from: above 1439 on the next day, [minuteOfDay] for a moment. */
    val endsAt: Int get() = minuteOfDay + duration

    companion object {
        const val MINUTES_PER_DAY = 24 * 60
    }
}
