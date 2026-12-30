package io.github.luannamorim.myday.ui.feature.today

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.domain.model.TimeSlot
import io.github.luannamorim.myday.testutil.MainDispatcherRule
import io.github.luannamorim.myday.testutil.TestEnv
import io.github.luannamorim.myday.testutil.activity
import io.github.luannamorim.myday.testutil.awaitUntil
import java.time.DayOfWeek
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class TodayViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val env = TestEnv() // Tuesday, 2026-12-29, 06:45

    @After fun tearDown() = env.close()

    @Test
    fun showsTodayAndTheNextSixDays_eachWithItsOwnActivities() = runBlocking {
        env.repo.save(activity("Acordar", 390))
        env.repo.save(activity("Treino", 420, setOf(DayOfWeek.TUESDAY)))
        val vm = TodayViewModel(env.repo, env.phrases, env.time)
        assertNull(vm.state.value)
        val state = vm.state.awaitUntil { it != null }!!
        assertEquals((0L..6L).map { env.today.plusDays(it) }, state.days.map { it.date })
        assertEquals(listOf("Acordar", "Treino"), state.days[0].activities.map { it.name })
        assertEquals("Treino", state.days[0].next?.activity?.name)
        assertEquals(15, state.days[0].next?.minutes)
        assertEquals(listOf("Acordar"), state.days[1].activities.map { it.name })
        assertNull(state.days[1].nowMinute)
    }

    @Test
    fun theLineMovesEveryMinute_andToTheNextDayAtMidnight() = runBlocking {
        env.setNow("2026-12-29T23:58:30")
        env.repo.save(activity("Acordar", 390))
        val vm = TodayViewModel(env.repo, env.phrases, env.time)
        // Subscribed the whole time, like the screen.
        val job = launch(Dispatchers.Unconfined) { vm.state.collect {} }
        vm.state.awaitUntil { it?.days?.get(0)?.nowMinute == 23 * 60 + 58 }
        env.time.advance(30_000)
        main.dispatcher.scheduler.advanceTimeBy(30_001)
        vm.state.awaitUntil { it?.days?.get(0)?.nowMinute == 23 * 60 + 59 }
        env.time.advance(60_000)
        main.dispatcher.scheduler.advanceTimeBy(60_001)
        val next = vm.state.awaitUntil { it?.today == env.today.plusDays(1) }!!
        assertEquals(0, next.days[0].nowMinute)
        assertEquals(390, next.days[0].next?.minutes)
        job.cancel()
    }

    @Test
    fun skip_takesOffOnlyThatTimeOfTheDay_andCanBeUndone() = runBlocking {
        env.repo.save(activity("Remédio", 480).copy(moreTimes = listOf(TimeSlot(840))))
        val vm = TodayViewModel(env.repo, env.phrases, env.time)
        val job = launch(Dispatchers.Unconfined) { vm.state.collect {} }
        val state = vm.state.awaitUntil { it != null }!!
        vm.skip(state.days[0].activities[1], env.today)
        val skipped = vm.justSkipped.awaitUntil { it != null }!!
        val after = vm.state.awaitUntil { it!!.days[0].activities.size == 1 }!!
        assertEquals(480, after.days[0].activities.single().minuteOfDay)
        assertEquals(2, after.days[1].activities.size)
        vm.undo(skipped)
        vm.state.awaitUntil { it!!.days[0].activities.size == 2 }
        vm.forget(skipped)
        assertNull(vm.justSkipped.value)
        job.cancel()
    }

    @Test
    fun theLogo_changesThePhrase() = runBlocking {
        env.phrases.save(0, "a")
        env.phrases.save(0, "b")
        val vm = TodayViewModel(env.repo, env.phrases, env.time)
        val job = launch(Dispatchers.Unconfined) { vm.state.collect {} }
        assertEquals("a", vm.state.awaitUntil { it != null }!!.phrase?.text)
        vm.nextPhrase()
        vm.state.awaitUntil { it?.phrase?.text == "b" }
        job.cancel()
    }
}
