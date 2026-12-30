package io.github.luannamorim.myday.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.core.format.Dates
import java.time.DayOfWeek
import java.time.LocalDate

private val WORK_WEEK = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

/** "Every day", "Monday to Friday", "Weekends", "Tuesday" or "Tue, Fri". */
@Composable
fun weeklyText(days: Set<DayOfWeek>): String = when {
    days.isEmpty() -> stringResource(R.string.schedule_pick_day)
    days.size == DayOfWeek.entries.size -> stringResource(R.string.schedule_every_day)
    days == WORK_WEEK -> stringResource(R.string.schedule_weekdays)
    days == WEEKEND -> stringResource(R.string.schedule_weekend)
    days.size == 1 -> Dates.weekday(days.single())
    else -> DayOfWeek.entries.filter { it in days }.joinToString(", ") { Dates.weekdayShort(it) }
}

/** "Only on December 31", with the year when it isn't this one. */
@Composable
fun onceText(date: LocalDate, today: LocalDate): String =
    stringResource(R.string.schedule_once, if (date.year == today.year) Dates.dayMonth(date) else Dates.medium(date))
