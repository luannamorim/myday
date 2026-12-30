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

    @Test
    fun dayLine_today_splitsStartedAndNext() {
        val line = DaySchedule.dayLine(listOf(wake, gym), tuesday, LocalDateTime.parse("2026-12-29T06:45:30"))
        assertEquals(1, line.startedCount)
        assertEquals(405, line.nowMinute)
        assertEquals("Treino", line.next?.name)
        assertEquals(15, line.minutesToNext)
    }

    @Test
    fun dayLine_exactlyAtTheTime_countsAsStarted() {
        val line = DaySchedule.dayLine(listOf(wake, gym), tuesday, LocalDateTime.parse("2026-12-29T07:00:00"))
        assertEquals(2, line.startedCount)
        assertNull(line.next)
        assertNull(line.minutesToNext)
    }

    @Test
    fun dayLine_otherDays_haveNoNow() {
        val line = DaySchedule.dayLine(listOf(wake, gym), tuesday.plusDays(1), LocalDateTime.parse("2026-12-29T23:00"))
        assertNull(line.nowMinute)
        assertEquals(0, line.startedCount)
        assertNull(line.next)
        assertEquals(listOf("Acordar"), line.activities.map { it.name })
    }
}
