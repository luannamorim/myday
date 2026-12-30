package io.github.luannamorim.myday.ui.feature.today

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.domain.day.DaySchedule
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.testutil.SampleDay
import io.github.luannamorim.myday.testutil.activity
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "pt-rBR-w411dp-h891dp-xxhdpi")
class TodayContentTest {
    @get:Rule val compose = createComposeRule()

    private var state by mutableStateOf<TodayUiState?>(null)
    private var showToday by mutableStateOf(false)
    private val added = mutableListOf<LocalDate>()
    private val opened = mutableListOf<Long>()
    private val links = mutableListOf<String>()

    private fun stateAt(now: String, activities: List<DayActivity>) = LocalDateTime.parse(now).let { at ->
        TodayUiState(at.toLocalDate(), List(7) { DaySchedule.dayLine(activities, at.toLocalDate().plusDays(it.toLong()), at) })
    }

    private fun show(now: String, activities: List<DayActivity>) {
        state = stateAt(now, activities)
        compose.setContent {
            MyDayTheme { TodayContent(state, added::add, opened::add, links::add, showToday = showToday, onTodayShown = { showToday = false }) }
        }
    }

    private fun top(tag: String) = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot().top
    private fun textTop(text: String) = compose.onNodeWithText(text).getUnclippedBoundsInRoot().top

    private val simple = listOf(activity("Acordar", 390, id = 1), activity("Treino", 420, id = 2), activity("Almoço", 750, id = 3))

    @Test
    fun now_sitsBetweenWhatStartedAndWhatComesNext() {
        show("2026-12-29T06:45", simple)
        compose.onNodeWithText("Terça-feira, 29 de dezembro").assertIsDisplayed()
        compose.onNodeWithText("06:45").assertIsDisplayed()
        compose.onNodeWithText("Treino em 15 min").assertIsDisplayed()
        assertTrue(textTop("Acordar") < top("now") && top("now") < textTop("Treino"))

        // The clock reaches the workout: it has started and lunch is next.
        state = stateAt("2026-12-29T07:00", simple)
        compose.onNodeWithText("Almoço em 5 h 30 min").assertIsDisplayed()
        assertTrue(textTop("Treino") < top("now"))
    }

    @Test
    fun beforeTheFirst_andAfterTheLast() {
        show("2026-12-29T05:00", simple)
        assertTrue(top("now") < textTop("Acordar"))
        state = stateAt("2026-12-29T23:00", simple)
        compose.onNodeWithText("Nada mais marcado para hoje").assertIsDisplayed()
        assertTrue(textTop("Almoço") < top("now"))
    }

    @Test
    fun whileSomethingIsGoingOn_nowSitsInsideIt_andItsEndComesBelow() {
        val work = activity("Trabalho", 540, id = 1, endMinute = 1080).copy(description = "Começar cedo")
        val lunch = activity("Almoço", 750, id = 2, endMinute = 810)
        show("2026-12-29T10:40", listOf(work, lunch))
        compose.onNodeWithText("Até 18:00. Começar cedo").assertIsDisplayed()
        compose.onNodeWithText("Almoço em 1 h 50 min").assertIsDisplayed()
        compose.onNodeWithContentDescription("Até 13:30").assertIsDisplayed()
        assertTrue(textTop("Trabalho") < top("now") && top("now") < textTop("Almoço") && textTop("Almoço") < textTop("Fim: Trabalho"))

        state = stateAt("2026-12-29T14:00", listOf(work, lunch))
        compose.onNodeWithText("Trabalho termina em 4 h").assertIsDisplayed()
        assertTrue(textTop("Almoço") < top("now") && top("now") < textTop("Fim: Trabalho"))
    }

    @Test
    fun pastMidnight_saysOfWhichDayTheEndIs() {
        show("2026-12-29T23:00", listOf(activity("Dormir", 1350, id = 1, endMinute = 390)))
        compose.onNodeWithText("Até 06:30 de amanhã").assertIsDisplayed()
        compose.onNodeWithText("Nada mais marcado para hoje").assertIsDisplayed()
        compose.onNodeWithTag("end").assertDoesNotExist()
        compose.onNodeWithTag("days").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("Até 06:30 do dia seguinte").assertIsDisplayed()
    }

    @Test
    fun swipingSideways_opensTheNextDay_whichHasNoNow_andAddsOnThatDate() {
        show("2026-12-29T06:45", simple)
        compose.onNodeWithTag("days").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("Amanhã").assertIsDisplayed()
        compose.onNodeWithText("Quarta-feira, 30 de dezembro").assertIsDisplayed()
        compose.onNodeWithTag("now").assertDoesNotExist()
        compose.onNodeWithContentDescription("Nova atividade").performClick()
        assertEquals(listOf(LocalDate.parse("2026-12-30")), added)
    }

    @Test
    fun dayStrip_opensADay_andTheTodayRequestComesBack() {
        show("2026-12-29T06:45", simple)
        compose.onNodeWithContentDescription("Sexta-feira, 1 de janeiro").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Sexta-feira").assertIsDisplayed()
        compose.onNodeWithContentDescription("Sexta-feira, 1 de janeiro").assertIsSelected()
        showToday = true
        compose.waitForIdle()
        compose.onNodeWithText("Treino em 15 min").assertIsDisplayed()
        assertEquals(false, showToday)
    }

    @Test
    fun whenTheDayTurns_theLineReturnsToTheNewToday() {
        show("2026-12-29T23:59", simple)
        compose.onNodeWithContentDescription("Quinta-feira, 31 de dezembro").performClick()
        compose.waitForIdle()
        state = stateAt("2026-12-30T00:00", simple)
        compose.waitForIdle()
        compose.onNodeWithText("Quarta-feira, 30 de dezembro").assertIsDisplayed()
        compose.onNodeWithText("Acordar em 6 h 30 min").assertIsDisplayed()
    }

    @Test
    fun aLongDay_opensAtTheCurrentTime() {
        SampleDay.loadPhotosSynchronously()
        show("2026-12-29T18:10", SampleDay(portuguese = true).activities)
        compose.onNodeWithTag("now").assertIsDisplayed()
        compose.onNodeWithText("Dormir em 4 h 20 min").assertIsDisplayed()
    }

    @Test
    fun card_opensTheActivity_andItsLinkOpensTheLink() {
        show("2026-12-29T06:45", listOf(activity("Reunião", 900, id = 5).copy(link = "https://www.example.com/sala")))
        compose.onNodeWithText("example.com").performClick()
        assertEquals(listOf("https://www.example.com/sala"), links)
        assertTrue(opened.isEmpty())
        compose.onNodeWithText("Reunião").performClick()
        assertEquals(listOf(5L), opened)
    }

    @Test
    fun emptyDay_offersToAdd() {
        show("2026-12-29T06:45", emptyList())
        compose.onNodeWithText("Nova atividade").performClick()
        assertEquals(listOf(LocalDate.parse("2026-12-29")), added)
    }
}
