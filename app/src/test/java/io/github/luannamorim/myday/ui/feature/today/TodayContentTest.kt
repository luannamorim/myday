package io.github.luannamorim.myday.ui.feature.today

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.domain.day.DaySchedule
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.Phrase
import io.github.luannamorim.myday.domain.model.TimeSlot
import io.github.luannamorim.myday.testutil.SampleDay
import io.github.luannamorim.myday.testutil.activity
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "pt-rBR-w411dp-h891dp-xxhdpi")
class TodayContentTest {
    @get:Rule val compose = createComposeRule()

    private var state by mutableStateOf<TodayUiState?>(null)
    private var showToday by mutableStateOf(false)
    private val added = mutableListOf<LocalDate>()
    private val edited = mutableListOf<Long>()
    private val skipped = mutableListOf<JustSkipped>()
    private val undone = mutableListOf<JustSkipped>()
    private var justSkipped by mutableStateOf<JustSkipped?>(null)
    private var phraseTaps = 0
    private var logoTaps = 0
    private val links = mutableListOf<String>()

    private fun stateAt(now: String, activities: List<DayActivity>) = LocalDateTime.parse(now).let { at ->
        TodayUiState(at.toLocalDate(), List(7) { DaySchedule.dayLine(activities, at.toLocalDate().plusDays(it.toLong()), at) })
    }

    private fun show(now: String, activities: List<DayActivity>) {
        state = stateAt(now, activities)
        compose.setContent {
            val actions = TodayActions(
                onAdd = added::add,
                onEdit = edited::add,
                onSkip = { activity, date -> skipped += JustSkipped(activity, date) },
                onUndo = undone::add,
                onUndoGone = { justSkipped = null },
                onOpenLink = links::add,
                onNextPhrase = { logoTaps++ },
                onOpenPhrases = { phraseTaps++ },
            )
            MyDayTheme { TodayContent(state, actions, justSkipped = justSkipped, showToday = showToday, onTodayShown = { showToday = false }) }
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
        compose.onNodeWithText("Em 1 h 50 min").assertIsDisplayed()
        compose.onNodeWithContentDescription("Até 13:30").assertIsDisplayed()
        assertTrue(textTop("09:00") < top("now") && top("now") < textTop("Almoço") && textTop("Almoço") < textTop("Fim: Trabalho"))

        state = stateAt("2026-12-29T14:00", listOf(work, lunch))
        compose.onNodeWithText("Trabalho termina em 4 h").assertIsDisplayed()
        assertTrue(textTop("Almoço") < top("now") && top("now") < textTop("Fim: Trabalho"))
    }

    @Test
    fun pastMidnight_saysOfWhichDayTheEndIs() {
        show("2026-12-29T23:00", listOf(activity("Dormir", 1350, id = 1, endMinute = 390)))
        compose.onNodeWithText("Até 06:30 de amanhã").assertIsDisplayed()
        assertTrue(textTop("22:30") < top("now"))
        compose.onNodeWithTag("end").assertDoesNotExist()
        compose.onNodeWithTag("days").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("Até 06:30 do dia seguinte").assertIsDisplayed()
    }

    @Test
    fun swipingSideways_opensTheNextDay_whichHasNoNow_andAddsOnThatDate() {
        show("2026-12-29T06:45", simple.map { it.copy(days = setOf(DayOfWeek.TUESDAY)) })
        compose.onNodeWithTag("days").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("Amanhã").assertIsDisplayed()
        compose.onNodeWithText("Quarta-feira, 30 de dezembro").assertIsDisplayed()
        compose.onNodeWithTag("now").assertDoesNotExist()
        compose.onNodeWithText("Nova atividade").performClick()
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
        compose.onNodeWithText("Treino em 20 min").assertIsDisplayed()
    }

    @Test
    fun card_showsTheActivity_withNothingToChange_andItsLinkOpensTheLink() {
        show("2026-12-29T06:45", listOf(activity("Reunião", 900, id = 5).copy(description = "Levar o relatório", link = "https://www.example.com/sala")))
        compose.onNodeWithText("example.com").performClick()
        assertEquals(listOf("https://www.example.com/sala"), links)
        compose.onNodeWithTag("detail").assertDoesNotExist()
        compose.onNodeWithText("Reunião").performClick()
        compose.onNodeWithTag("detail").assertIsDisplayed()
        compose.onNode(hasText("15:00") and hasAnyAncestor(hasTestTag("detail"))).assertDoesNotExist()
        assertTrue(edited.isEmpty())
        compose.onNode(hasText("example.com") and hasAnyAncestor(hasTestTag("detail"))).performClick()
        assertEquals(2, links.size)
        compose.onNodeWithContentDescription("Fechar").performClick()
        compose.onNodeWithTag("detail").assertDoesNotExist()
    }

    @Test
    fun emptyDay_offersToAdd() {
        show("2026-12-29T06:45", emptyList())
        compose.onNodeWithText("Nova atividade").performClick()
        assertEquals(listOf(LocalDate.parse("2026-12-29")), added)
    }

    /** The dot goes down beside the card as the time passes, between the start and the end. */
    @Test
    fun theDot_followsTheTime_besideTheCard() {
        val flow = activity("flow", 450, id = 1, endMinute = 720).copy(description = "a\nb", link = "https://example.com")
        show("2026-12-29T07:47", listOf(flow))
        compose.onNodeWithText("Termina em 4 h 13 min").assertIsDisplayed()
        val start = textTop("07:30")
        val end = compose.onNodeWithContentDescription("Até 12:00").getUnclippedBoundsInRoot().top
        val early = top("now")
        state = stateAt("2026-12-29T09:45", listOf(flow))
        val middle = top("now")
        state = stateAt("2026-12-29T11:40", listOf(flow))
        val late = top("now")
        assertTrue("$start $early $middle $late $end", start + 20.dp <= early && early < middle && middle < late && late + 20.dp <= end)
        assertEquals("the middle", ((start + end) / 2).value, middle.value, 1f)
        assertTrue("near the start", early - start < (end - start) / 3)
    }

    @Test
    fun aSmallCard_makesRoomForTheThreeTimes() {
        show("2026-12-29T07:31", listOf(activity("flow", 450, id = 1, endMinute = 720)))
        val now = compose.onNodeWithTag("now").getUnclippedBoundsInRoot()
        assertTrue(compose.onNodeWithText("07:30").getUnclippedBoundsInRoot().bottom <= now.top)
        assertTrue(now.bottom <= compose.onNodeWithContentDescription("Até 12:00").getUnclippedBoundsInRoot().top)
    }

    @Test
    fun holdingACard_takesItOffThatDay_orEdits() {
        val pill = activity("Remédio", 480, id = 4).copy(moreTimes = listOf(TimeSlot(840)))
        show("2026-12-29T06:45", listOf(pill))
        compose.onAllNodesWithText("Remédio")[1].performTouchInput { longClick() }
        compose.onNodeWithText("Repetir hoje").assertDoesNotExist()
        compose.onNodeWithText("Tirar só de hoje").performClick()
        assertEquals(840 to LocalDate.parse("2026-12-29"), skipped.single().let { it.activity.minuteOfDay to it.date })
        compose.onNodeWithTag("detail").assertDoesNotExist()

        justSkipped = skipped.single()
        compose.onNodeWithText("Remédio (14:00) saiu de hoje").assertIsDisplayed()
        compose.onNodeWithText("Desfazer").performClick()
        compose.waitForIdle()
        assertEquals(skipped, undone)
        assertEquals(null, justSkipped)

        compose.onNodeWithTag("days").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onAllNodesWithText("Remédio")[0].performTouchInput { longClick() }
        compose.onNodeWithText("Tirar só deste dia").assertIsDisplayed()
        compose.onNodeWithText("Editar").performClick()
        assertEquals(listOf(4L), edited)
    }

    @Test
    fun thePhrase_opensTheList_andTheLogoAsksForAnother() {
        show("2026-12-29T06:45", simple)
        compose.onNodeWithText("Adicionar frase").assertIsDisplayed()
        state = state!!.copy(phrase = Phrase(1, "Um dia de cada vez"))
        compose.onNodeWithText("Um dia de cada vez").performClick()
        assertEquals(1 to 0, phraseTaps to logoTaps)
        compose.onNodeWithContentDescription("Trocar a frase").performClick()
        assertEquals(1 to 1, phraseTaps to logoTaps)
        compose.onNodeWithContentDescription("MyDay").assertDoesNotExist()
    }
}
