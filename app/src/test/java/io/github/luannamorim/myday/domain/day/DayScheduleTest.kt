package io.github.luannamorim.myday.domain.day

import io.github.luannamorim.myday.domain.model.DayActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.TUESDAY
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class DayScheduleTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private val tuesday = LocalDate.parse("2026-12-29")
    private val wake = DayActivity(id = 1, name = "Acordar", minuteOfDay = 390, days = DayOfWeek.entries.toSet())
    private val gym = DayActivity(id = 2, name = "Treino", minuteOfDay = 420, days = setOf(TUESDAY, FRIDAY))
    private val dentist = DayActivity(id = 3, name = "Dentista", minuteOfDay = 600, date = tuesday.plusDays(2))

    private fun at(text: String): ZonedDateTime = LocalDateTime.parse(text).atZone(zone)

    @Test
    fun occursOn_weekdays_orTheSingleDate() {
        assertTrue(DaySchedule.occursOn(gym, tuesday))
        assertFalse(DaySchedule.occursOn(gym, tuesday.plusDays(1)))
        assertTrue(DaySchedule.occursOn(dentist, LocalDate.parse("2026-12-31")))
        assertFalse(DaySchedule.occursOn(dentist, tuesday))
        assertFalse(DaySchedule.occursOn(dentist, LocalDate.parse("2027-12-31")))
    }

    @Test
    fun activitiesOn_sortsByTime_andKeepsAStableOrderOnTies() {
        val sameTime = wake.copy(id = 9, name = "Remédio")
        assertEquals(listOf(1L, 9L, 2L), DaySchedule.activitiesOn(listOf(gym, sameTime, dentist, wake), tuesday).map { it.id })
    }

    @Test
    fun nextTrigger_weekly_todayIfAhead_elseTheNextMarkedDay() {
        assertEquals(at("2026-12-29T07:00"), DaySchedule.nextTrigger(gym, at("2026-12-29T06:59")))
        assertEquals(at("2027-01-01T07:00"), DaySchedule.nextTrigger(gym, at("2026-12-29T07:00")))
        val onlyTuesday = gym.copy(days = setOf(TUESDAY))
        assertEquals(at("2027-01-05T07:00"), DaySchedule.nextTrigger(onlyTuesday, at("2026-12-29T07:00")))
    }

    @Test
    fun nextTrigger_singleDate_onceAndNeverAgain() {
        assertEquals(at("2026-12-31T10:00"), DaySchedule.nextTrigger(dentist, at("2026-12-29T12:00")))
        assertNull(DaySchedule.nextTrigger(dentist, at("2026-12-31T10:00")))
        assertNull(DaySchedule.nextTrigger(dentist.copy(date = null), at("2026-12-29T12:00")))
    }

    @Test
    fun nextTrigger_inADaylightSavingGap_movesForward() {
        val ny = ZoneId.of("America/New_York")
        val early = wake.copy(minuteOfDay = 150) // 02:30 does not exist on 2027-03-14
        val next = DaySchedule.nextTrigger(early, LocalDateTime.parse("2027-03-14T00:00").atZone(ny))!!
        assertEquals(LocalDateTime.parse("2027-03-14T03:30"), next.toLocalDateTime())
    }

    @Test
    fun isOver_onlyForSingleDatesBeforeToday() {
        assertFalse(DaySchedule.isOver(dentist, LocalDate.parse("2026-12-31")))
        assertTrue(DaySchedule.isOver(dentist, LocalDate.parse("2027-01-01")))
        assertFalse(DaySchedule.isOver(wake, LocalDate.parse("2030-01-01")))
    }

    /** "wake", "[gym 420-490]" with its end in the row, "work..." open, "end work", "NOW"; "=" where the rail below is thick. */
    private fun draw(line: DayLine): List<String> = line.rows.map { row ->
        when (row) {
            is LineRow.Start -> if (row.includesEnd) "[${row.activity.name}]" else row.activity.name
            is LineRow.End -> "end ${row.activity.name}"
            is LineRow.Now -> "NOW"
        } + if (row.busyAfter) " =" else ""
    }

    private fun a(name: String, start: Int, end: Int? = null, id: Long = start.toLong()) =
        DayActivity(id = id, name = name, minuteOfDay = start * 60, days = DayOfWeek.entries.toSet(), endMinute = end?.times(60))

    private fun line(now: String?, vararg items: DayActivity): DayLine =
        DaySchedule.dayLine(items.toList(), tuesday, if (now == null) tuesday.minusDays(1).atStartOfDay() else LocalDateTime.parse("2026-12-29T$now"))

    @Test
    fun dayLine_moments_nowBetweenWhatPassedAndWhatComes() {
        val line = DaySchedule.dayLine(listOf(wake, gym), tuesday, LocalDateTime.parse("2026-12-29T06:45:30"))
        assertEquals(405, line.nowMinute)
        assertEquals(listOf("Acordar", "NOW", "Treino"), draw(line))
        assertEquals(listOf(true, false), line.rows.filterIsInstance<LineRow.Start>().map { it.isOver })
        assertEquals(NextUp(gym, isEnd = false, minutes = 15), line.next)
    }

    @Test
    fun dayLine_aMomentIsOverFromItsExactMinuteOn() {
        val line = DaySchedule.dayLine(listOf(wake, gym), tuesday, LocalDateTime.parse("2026-12-29T07:00:00"))
        assertEquals(listOf("Acordar", "Treino", "NOW"), draw(line))
        assertTrue(line.rows.filterIsInstance<LineRow.Start>().all { it.isOver })
        assertNull(line.next)
    }

    @Test
    fun dayLine_otherDays_haveNoNow() {
        val line = DaySchedule.dayLine(listOf(wake, gym), tuesday.plusDays(1), LocalDateTime.parse("2026-12-29T23:00"))
        assertNull(line.nowMinute)
        assertNull(line.next)
        assertEquals(listOf("Acordar"), draw(line))
        assertFalse(line.rows.single().passed)
    }

    @Test
    fun end_staysInTheRow_whenNothingHappensInBetween() {
        val gym = a("gym", 7, 8)
        val work = a("work", 8, 18) // starts when the workout ends
        assertEquals(listOf("[gym]", "[work]"), draw(line(null, gym, work)))
        assertEquals(listOf("[gym]", "[work]", "NOW"), draw(line("18:00", gym, work)))
        assertTrue(line("18:00", gym, work).rows.filterIsInstance<LineRow.Start>().all { it.isOver })
    }

    @Test
    fun end_getsItsOwnRow_afterWhatHappensInBetween() {
        val work = a("work", 9, 18)
        assertEquals(listOf("work =", "[lunch] =", "call =", "end work", "sleep"), draw(line(null, work, a("lunch", 12, 13), a("call", 15), a("sleep", 22))))
        // Overlapping without one containing the other, and two that end together.
        assertEquals(listOf("work =", "party =", "end work =", "end party"), draw(line(null, work, a("party", 17, 20))))
        assertEquals(listOf("work =", "[call] =", "end work"), draw(line(null, work, a("call", 17, 18))))
        // Same start: the one registered first comes first.
        assertEquals(listOf("work =", "[call] =", "end work"), draw(line(null, work, a("call", 9, 10, id = 99))))
    }

    @Test
    fun running_isNotOver_andNowSitsInsideIt() {
        val work = a("work", 9, 18)
        val lunch = a("lunch", 12, 13)
        val line = line("10:40", work, lunch)
        assertEquals(listOf("work =", "NOW =", "[lunch] =", "end work"), draw(line))
        assertFalse((line.rows[0] as LineRow.Start).isOver)
        assertTrue(line.rows[0].passed)
        assertTrue(line.rows[2].busyBefore)
        // Alone: the end moves below now, and is back in the row once it is over.
        assertEquals(listOf("lunch =", "NOW =", "end lunch"), draw(line("12:59", lunch)))
        assertEquals(listOf("[lunch]", "NOW"), draw(line("13:00", lunch)))
    }

    @Test
    fun next_isTheNextStartOrEnd_whicheverComesFirst() {
        val work = a("work", 9, 18)
        val lunch = a("lunch", 12, 13)
        assertEquals(NextUp(lunch, isEnd = false, minutes = 80), line("10:40", work, lunch).next)
        assertEquals(NextUp(lunch, isEnd = true, minutes = 30), line("12:30", work, lunch).next)
        assertEquals(NextUp(work, isEnd = true, minutes = 240), line("14:00", work, lunch).next)
        val gym = a("gym", 18, 19)
        assertEquals("the start wins a tie", NextUp(gym, isEnd = false, minutes = 60), line("17:00", work, gym).next)
        assertNull(line("19:00", work, gym).next)
    }

    @Test
    fun pastMidnight_showsOnlyOnTheDayItStarts_andStaysOpenToTheEndOfTheLine() {
        val sleep = DayActivity(id = 1, name = "sleep", minuteOfDay = 1350, days = setOf(TUESDAY), endMinute = 390)
        assertTrue(sleep.endsNextDay)
        assertEquals(480, sleep.duration)
        assertEquals(1830, sleep.endsAt)
        val pill = a("pill", 23)
        assertEquals(listOf("sleep =", "pill ="), draw(line(null, sleep, pill)))
        val late = line("23:30", sleep, pill)
        assertEquals(listOf("sleep =", "pill =", "NOW ="), draw(late))
        assertFalse((late.rows[0] as LineRow.Start).isOver)
        assertNull("its end is not today", late.next)
        val wednesday = DaySchedule.dayLine(listOf(sleep, pill), tuesday.plusDays(1), LocalDateTime.parse("2026-12-30T00:10"))
        assertEquals(listOf("NOW", "pill"), draw(wednesday))
        // Ending exactly at midnight is the next day too.
        assertEquals(listOf("tv ="), draw(line(null, a("tv", 22, 0))))
        assertEquals(120, a("tv", 22, 0).duration)
    }
}
