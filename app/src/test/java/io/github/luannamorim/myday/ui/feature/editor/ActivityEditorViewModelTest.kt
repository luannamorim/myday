package io.github.luannamorim.myday.ui.feature.editor

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.navigation.testing.invoke
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.SkippedTime
import io.github.luannamorim.myday.domain.model.TimeSlot
import io.github.luannamorim.myday.testutil.EVERY_DAY
import io.github.luannamorim.myday.testutil.MainDispatcherRule
import io.github.luannamorim.myday.testutil.TestEnv
import io.github.luannamorim.myday.testutil.activity
import io.github.luannamorim.myday.testutil.awaitUntil
import io.github.luannamorim.myday.ui.navigation.ActivityEditorRoute
import java.io.File
import java.time.DayOfWeek
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ActivityEditorViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val env = TestEnv()

    @After fun tearDown() = env.close()

    private suspend fun editor(route: ActivityEditorRoute = ActivityEditorRoute(), handle: SavedStateHandle = SavedStateHandle(route)): ActivityEditorViewModel {
        val vm = ActivityEditorViewModel(handle, env.repo, env.images, CoroutineScope(Dispatchers.Unconfined), env.time)
        vm.state.awaitUntil { it.form != null || it.finished }
        return vm
    }

    private val ActivityEditorViewModel.form get() = state.value.form!!

    /** What navigation does when the screen is left for good. */
    private fun ActivityEditorViewModel.leave() = ViewModelStore().also { it.put("vm", this) }.clear()

    private suspend fun ActivityEditorViewModel.pick(uri: Uri): String {
        setPhoto(uri)
        return state.awaitUntil { !it.importing }.form!!.imagePath!!
    }

    @Test
    fun new_isWeeklyEveryDay_withReminder_andSavesTrimmed() = runBlocking {
        val vm = editor()
        assertTrue(vm.state.value.isNew)
        assertFalse(vm.state.value.changed)
        vm.edit { it.copy(name = "  Acordar ", times = listOf(TimeSlot(390)), description = "  ", link = " exemplo.com/a ") }
        assertTrue(vm.state.value.changed)
        vm.save()
        vm.state.awaitUntil { it.finished }
        assertEquals(
            DayActivity(id = 1, name = "Acordar", minuteOfDay = 390, days = EVERY_DAY, link = "https://exemplo.com/a", remind = true, createdAtMs = env.time.now().wallMs),
            env.repo.all().single(),
        )
    }

    @Test
    fun once_startsOnTheDayItWasOpenedFrom() = runBlocking {
        val thursday = env.today.plusDays(2)
        val vm = editor(ActivityEditorRoute(dateEpochDay = thursday.toEpochDay()))
        vm.edit { it.copy(name = "Dentista", weekly = false) }
        vm.save()
        vm.state.awaitUntil { it.finished }
        val saved = env.repo.all().single()
        assertEquals(thursday, saved.date)
        assertTrue(saved.days.isEmpty())
        assertEquals(env.today, editor().form.date) // from the Activities tab: today
    }

    @Test
    fun problems_areShownOnlyAfterARefusedSave_andGoAwayWhenFixed() = runBlocking {
        val vm = editor()
        vm.edit { it.copy(days = emptySet(), times = listOf(TimeSlot(480, 480)), link = "javascript:alert(1)") }
        assertTrue(vm.state.value.problems.isEmpty())
        vm.save()
        assertEquals(FormProblem.entries.toSet(), vm.state.value.problems)
        assertTrue(env.repo.all().isEmpty())

        vm.edit { it.copy(name = "Ler", days = setOf(DayOfWeek.MONDAY), times = listOf(TimeSlot(480, 479))) }
        assertEquals(setOf(FormProblem.LINK), vm.state.value.problems)
        vm.edit { it.copy(link = "") }
        vm.save()
        vm.state.awaitUntil { it.finished }
        assertEquals("Ler", env.repo.all().single().name)
        assertTrue(env.repo.all().single().endsNextDay)
    }

    @Test
    fun edit_loadsEveryField_andSavingUnchangedKeepsIt() = runBlocking {
        val original = activity("Treino", 420, setOf(DayOfWeek.TUESDAY), endMinute = 490).copy(description = "Peito", link = "https://example.com", imagePath = env.photo(), remind = false)
        val id = env.repo.save(original)
        val before = env.repo.get(id)
        val vm = editor(ActivityEditorRoute(activityId = id))
        assertFalse(vm.state.value.isNew)
        assertFalse(vm.state.value.changed)
        vm.save()
        vm.state.awaitUntil { it.finished }
        assertEquals(before, env.repo.get(id))
        vm.leave()
        assertTrue(env.images.file(before!!.imagePath!!).exists())
    }

    @Test
    fun end_canBeRemoved() = runBlocking {
        val id = env.repo.save(activity("Treino", 420, endMinute = 490))
        val vm = editor(ActivityEditorRoute(activityId = id))
        assertEquals(listOf(TimeSlot(420, 490)), vm.form.times)
        vm.edit { it.withTime(0, TimeSlot(420)) }
        assertTrue(vm.state.value.changed)
        vm.save()
        vm.state.awaitUntil { it.finished }
        assertNull(env.repo.get(id)!!.endMinute)
    }

    @Test
    fun edit_ofAnActivityThatIsGone_closes() = runBlocking {
        assertTrue(editor(ActivityEditorRoute(activityId = 42)).state.value.finished)
    }

    @Test
    fun delete_removesActivityAndPhoto() = runBlocking {
        val photo = env.photo()
        val id = env.repo.save(activity("Treino", 420).copy(imagePath = photo))
        val vm = editor(ActivityEditorRoute(activityId = id))
        vm.delete()
        vm.state.awaitUntil { it.finished }
        assertTrue(env.repo.all().isEmpty())
        assertFalse(env.images.file(photo).exists())
    }

    @Test
    fun photo_savedWithTheActivity_staysAfterLeaving() = runBlocking {
        val vm = editor()
        val first = vm.pick(env.picture("a"))
        val second = vm.pick(env.picture("b"))
        assertFalse("replaced draft", env.images.file(first).exists())
        vm.edit { it.copy(name = "Café") }
        vm.save()
        vm.state.awaitUntil { it.finished }
        vm.leave()
        assertEquals(second, env.repo.all().single().imagePath)
        assertTrue(env.images.file(second).exists())
    }

    @Test
    fun abandonedEditor_dropsTheNewPhoto_andKeepsTheSavedOne() = runBlocking {
        val saved = env.photo("saved")
        val id = env.repo.save(activity("Café", 1050).copy(imagePath = saved))
        val vm = editor(ActivityEditorRoute(activityId = id))
        val draft = vm.pick(env.picture("draft"))
        assertTrue(env.images.file(saved).exists())
        vm.leave()
        assertFalse(env.images.file(draft).exists())
        assertTrue(env.images.file(saved).exists())

        val removing = editor(ActivityEditorRoute(activityId = id))
        removing.removePhoto()
        assertNull(removing.form.imagePath)
        removing.leave()
        assertTrue(env.images.file(saved).exists())
    }

    @Test
    fun unreadablePhoto_isReported_andKeepsTheForm() = runBlocking {
        val vm = editor()
        vm.edit { it.copy(name = "Café") }
        vm.setPhoto(Uri.fromFile(File(env.context.cacheDir, "missing.jpg")))
        val state = vm.state.awaitUntil { it.photoFailed && !it.importing }
        assertNull(state.form!!.imagePath)
        assertEquals("Café", state.form.name)
        assertNotNull(vm.pick(env.picture()))
        assertFalse(vm.state.value.photoFailed)
    }

    @Test
    fun processDeath_keepsWhatWasTyped_andStillKnowsItChanged() = runBlocking {
        val id = env.repo.save(activity("Café", 1050))
        val handle = SavedStateHandle(ActivityEditorRoute(activityId = id))
        editor(handle = handle).edit { it.copy(name = "Café e leitura") }
        val restored = editor(handle = handle)
        assertEquals("Café e leitura", restored.form.name)
        assertTrue(restored.state.value.changed)
        restored.save()
        restored.state.awaitUntil { it.finished }
        assertEquals("Café e leitura", env.repo.get(id)!!.name)
    }

    @Test
    fun moreTimes_addChangeAndRemove() = runBlocking {
        val id = env.repo.save(activity("Treino", 1110, endMinute = 1155))
        val vm = editor(ActivityEditorRoute(activityId = id))
        vm.edit { it.plusTimeAt(420) } // as long as the last one
        assertEquals(listOf(TimeSlot(1110, 1155), TimeSlot(420, 465)), vm.form.times)
        vm.edit { it.plusTimeAt(420) }
        assertEquals(TimeProblem.REPEATED, vm.form.timeProblem(2))
        assertNull(vm.form.timeProblem(1))
        assertFalse(vm.validate())
        assertEquals(setOf(FormProblem.TIMES), vm.state.value.problems)
        vm.edit { it.withTime(2, TimeSlot(1380, 60)) }
        vm.save()
        vm.state.awaitUntil { it.finished }
        assertEquals(listOf(TimeSlot(420, 465), TimeSlot(1110, 1155), TimeSlot(1380, 60)), env.repo.get(id)!!.times)

        val again = editor(ActivityEditorRoute(activityId = id))
        again.edit { it.withoutTime(0) }
        again.save()
        again.state.awaitUntil { it.finished }
        assertEquals(1110, env.repo.get(id)!!.minuteOfDay)
        assertEquals(1, env.repo.get(id)!!.moreTimes.size)
    }

    @Test
    fun whatIsOffFromTodayOn_canBePutBack() = runBlocking {
        val id = env.repo.save(activity("Remédio", 840))
        val today = SkippedTime(env.today, 840)
        env.repo.skip(id, SkippedTime(env.today.minusDays(1), 840))
        env.repo.skip(id, today)
        val vm = editor(ActivityEditorRoute(activityId = id))
        assertEquals(listOf(today), vm.state.awaitUntil { it.skipped.isNotEmpty() }.skipped)
        vm.bringBack(today)
        vm.state.awaitUntil { it.skipped.isEmpty() }
        assertFalse(vm.state.value.changed)
        assertFalse(today in env.repo.get(id)!!.skipped)
    }
}
