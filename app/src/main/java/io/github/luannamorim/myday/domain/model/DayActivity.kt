package io.github.luannamorim.myday.domain.model

import java.time.DayOfWeek
import java.time.LocalDate

/** Something the user does at a time of day: weekly on [days], or once on [date] when [days] is empty. */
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
) {
    val isRepeating: Boolean get() = days.isNotEmpty()
}
