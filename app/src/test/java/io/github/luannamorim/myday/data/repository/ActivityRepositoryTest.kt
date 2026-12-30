package io.github.luannamorim.myday.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.testutil.TestEnv
import io.github.luannamorim.myday.testutil.activity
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
import java.time.DayOfWeek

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
}
