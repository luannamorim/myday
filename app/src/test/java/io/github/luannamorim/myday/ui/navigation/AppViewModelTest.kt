package io.github.luannamorim.myday.ui.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.core.time.FakeTimeSource
import io.github.luannamorim.myday.testutil.MainDispatcherRule
import io.github.luannamorim.myday.testutil.TestEnv
import io.github.luannamorim.myday.testutil.testSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class AppViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val time = FakeTimeSource()
    private val handle = SavedStateHandle()
    private val env = TestEnv()
    private fun vm() = AppViewModel(handle, time, testSettings(), env.phrases, CoroutineScope(Dispatchers.Unconfined))

    @After fun tearDown() = env.close()

    @Test
    fun shortAbsence_keepsTheDay_longOneOpensOnToday() {
        val vm = vm()
        vm.onForeground()
        assertFalse(vm.showToday.value)
        vm.onBackground()
        time.advance(30_000)
        vm.onForeground()
        assertFalse(vm.showToday.value)
        vm.onBackground()
        time.advance(AppViewModel.BACK_TO_TODAY_MS)
        vm.onForeground()
        assertTrue(vm.showToday.value)
        vm.todayShown()
        assertFalse(vm.showToday.value)
    }

    @Test
    fun absence_isMeasuredAcrossProcessDeath() {
        vm().onBackground()
        time.advance(8 * 3_600_000L)
        val restored = vm()
        restored.onForeground()
        assertEquals(true, restored.showToday.value)
    }

    @Test
    fun leavingTheApp_hasAnotherPhraseReady() = runBlocking {
        env.phrases.save(0, "a")
        env.phrases.save(0, "b")
        val vm = vm()
        vm.onForeground()
        assertEquals("a", env.phrases.current.first()!!.text)
        vm.onBackground()
        withTimeout(5_000) { env.phrases.current.first { it!!.text == "b" } }
        Unit
    }
}
