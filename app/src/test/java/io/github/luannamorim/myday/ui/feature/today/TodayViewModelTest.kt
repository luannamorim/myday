package io.github.luannamorim.myday.ui.feature.today

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.testutil.MainDispatcherRule
import io.github.luannamorim.myday.testutil.TestEnv
import io.github.luannamorim.myday.testutil.activity
import io.github.luannamorim.myday.testutil.awaitUntil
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
import java.time.DayOfWeek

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
        val vm = TodayViewModel(env.repo, env.time)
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
        val vm = TodayViewModel(env.repo, env.time)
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
}
