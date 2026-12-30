package io.github.luannamorim.myday.core.format

import io.github.luannamorim.myday.domain.day.DaySchedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** Locale used for formatting: the device's current one. */
val appLocale: Locale get() = Locale.getDefault()

private val isPortuguese: Boolean get() = appLocale.language == "pt"

private fun String.capitalized() = replaceFirstChar { it.titlecase(appLocale) }

object Dates {
    private fun pattern(pt: String, en: String) = DateTimeFormatter.ofPattern(if (isPortuguese) pt else en, appLocale)

    /** "Terça-feira, 29 de dezembro" / "Tuesday, December 29" */
    fun long(date: LocalDate): String = date.format(pattern("EEEE, d 'de' MMMM", "EEEE, MMMM d")).capitalized()

    /** "29 de dezembro" / "December 29" */
    fun dayMonth(date: LocalDate): String = date.format(pattern("d 'de' MMMM", "MMMM d"))

    /** "12 de nov. de 2026" / "Nov 12, 2026" */
    fun medium(date: LocalDate): String = date.format(pattern("d 'de' MMM 'de' yyyy", "MMM d, yyyy"))

    /** Time of day in the locale's style: "18:30" / "6:30 PM". */
    fun time(time: java.time.LocalTime): String = time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(appLocale))

    /** Clock digits and, in 12-hour format, the AM/PM marker apart: "18:30" / ("6:30", "PM"). */
    fun timeParts(minuteOfDay: Int, is24Hour: Boolean): Pair<String, String?> {
        val time = DaySchedule.localTime(minuteOfDay)
        return if (is24Hour) {
            time.format(DateTimeFormatter.ofPattern("HH:mm", appLocale)) to null
        } else {
            time.format(DateTimeFormatter.ofPattern("h:mm", appLocale)) to time.format(DateTimeFormatter.ofPattern("a", appLocale))
        }
    }

    fun time(minuteOfDay: Int, is24Hour: Boolean): String =
        timeParts(minuteOfDay, is24Hour).let { (digits, period) -> if (period == null) digits else "$digits $period" }

    /** "Terça-feira" / "Tuesday" */
    fun weekday(day: DayOfWeek): String = day.getDisplayName(TextStyle.FULL, appLocale).capitalized()

    /** "Ter" / "Tue" */
    fun weekdayShort(day: DayOfWeek): String = day.getDisplayName(TextStyle.SHORT, appLocale).take(3).replace(".", "").capitalized()

    /** "T" */
    fun weekdayNarrow(day: DayOfWeek): String = day.getDisplayName(TextStyle.NARROW, appLocale).uppercase(appLocale)
}

object Durations {
    /** "15 min", "2 h", "1 h 10 min". */
    fun short(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0 -> "$m min"
            m == 0 -> "$h h"
            else -> "$h h $m min"
        }
    }
}

/** "1,5" / "1.5" */
fun formatOneDecimal(value: Double): String = String.format(appLocale, "%.1f", value)
