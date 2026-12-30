package io.github.luannamorim.myday.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.SkippedTime
import io.github.luannamorim.myday.domain.model.TimeSlot
import io.github.luannamorim.myday.testutil.TestEnv
import io.github.luannamorim.myday.testutil.activity
import java.time.DayOfWeek
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ActivityRepositoryTest {
    private val env = TestEnv()

    @After fun tearDown() = env.close()

    @Test
    fun save_keepsEveryField_weeklyAndSingleDate() = runBlocking {
        val weekly = DayActivity(
            name = "Treino", minuteOfDay = 420, days = setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY),
            description = "Peito", link = "https://example.com", imagePath = env.photo(), remind = false, endMinute = 490,
        )
        val once = DayActivity(name = "Dentista", minuteOfDay = 0, date = env.today)
        val a = env.repo.save(weekly)
        val b = env.repo.save(once)
        assertEquals(weekly.copy(id = a, createdAtMs = env.time.now().wallMs), env.repo.get(a))
        assertEquals(once.copy(id = b, createdAtMs = env.time.now().wallMs), env.repo.get(b))
        assertEquals(listOf(a, b).toSet(), env.repo.activities.first().map { it.id }.toSet())
        assertEquals(2, env.changes)
    }

    @Test
    fun update_replacesThePhotoFile_andKeepsTheCreationTime() = runBlocking {
        val old = env.photo("old")
        val id = env.repo.save(activity("Acordar", 390).copy(imagePath = old))
        val created = env.repo.get(id)!!.createdAtMs
        env.time.advance(60_000)
        val new = env.photo("new")
        env.repo.save(env.repo.get(id)!!.copy(imagePath = new))
        assertFalse(env.images.file(old).exists())
        assertTrue(env.images.file(new).exists())
        assertEquals(created, env.repo.get(id)!!.createdAtMs)

        env.repo.save(env.repo.get(id)!!.copy(name = "Levantar")) // same photo: stays
        assertTrue(env.images.file(new).exists())
        assertEquals(1, env.repo.all().size)
    }

    @Test
    fun delete_removesTheRowAndThePhoto() = runBlocking {
        val photo = env.photo()
        val id = env.repo.save(activity("Acordar", 390).copy(imagePath = photo))
        env.repo.delete(id)
        assertNull(env.repo.get(id))
        assertFalse(env.images.file(photo).exists())
        assertEquals(2, env.changes)
        env.repo.delete(id) // already gone
        assertEquals(2, env.changes)
    }

    @Test
    fun moreTimes_areStoredInOrder_withTheEarliestFirst() = runBlocking {
        val id = env.repo.save(activity("Treino", 1110, endMinute = 1155).copy(moreTimes = listOf(TimeSlot(1200), TimeSlot(420, 490))))
        val saved = env.repo.get(id)!!
        assertEquals(420 to 490, saved.minuteOfDay to saved.endMinute)
        assertEquals(listOf(TimeSlot(1110, 1155), TimeSlot(1200)), saved.moreTimes)
    }

    @Test
    fun skip_andBringBack_changeOnlyThatDay_andSurviveAnEdit() = runBlocking {
        val id = env.repo.save(activity("Treino", 420))
        val today = SkippedTime(env.today, 420)
        env.repo.skip(id, today)
        env.repo.skip(id, today) // twice is once
        assertEquals(setOf(today), env.repo.activities.first().single().skipped)
        env.repo.save(env.repo.get(id)!!.copy(name = "Academia", skipped = emptySet()))
        assertEquals(setOf(today), env.repo.get(id)!!.skipped)
        env.repo.bringBack(id, today)
        assertTrue(env.repo.get(id)!!.skipped.isEmpty())

        env.repo.skip(99, today) // no such activity
        env.repo.skip(id, today)
        env.repo.delete(id)
        assertTrue(env.repo.all().isEmpty())
    }

    @Test
    fun skippedTimes_areForgottenAfterTheDay() = runBlocking {
        val id = env.repo.save(activity("Treino", 420))
        env.repo.skip(id, SkippedTime(env.today, 420))
        env.setNow("2027-01-02T08:00")
        env.repo.skip(id, SkippedTime(env.today.plusDays(4), 420))
        assertEquals(setOf(SkippedTime(env.today.plusDays(4), 420)), env.repo.get(id)!!.skipped)
    }
}
