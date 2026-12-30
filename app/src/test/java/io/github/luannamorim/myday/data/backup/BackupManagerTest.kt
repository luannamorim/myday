package io.github.luannamorim.myday.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.data.repository.BackupTrigger
import io.github.luannamorim.myday.domain.backup.BackupDataV1
import io.github.luannamorim.myday.domain.backup.BackupError
import io.github.luannamorim.myday.domain.backup.DayActivityDto
import io.github.luannamorim.myday.domain.backup.KeyDerivation
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.SkippedTime
import io.github.luannamorim.myday.domain.model.ThemeMode
import io.github.luannamorim.myday.domain.model.TimeSlot
import io.github.luannamorim.myday.testutil.TestEnv
import io.github.luannamorim.myday.testutil.TEST_ITERATIONS
import io.github.luannamorim.myday.testutil.activity
import io.github.luannamorim.myday.testutil.testKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.DayOfWeek

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class BackupManagerTest {
    private val env = TestEnv()
    private val images = env.images
    private val keyStore = testKeyStore()
    private var cancelled = 0
    private val trigger = object : BackupTrigger {
        override fun onDataChanged() {}
        override fun cancelPending() { cancelled++ }
    }
    private val manager = BackupManager(env.context, env.db, env.settings, keyStore, images, trigger, env.time, Dispatchers.Unconfined)

    @After fun tearDown() = env.close()

    private suspend fun populate(photo: String? = null) {
        env.repo.save(activity("Acordar", 390, endMinute = 400).copy(description = "Copo de água", imagePath = photo))
        env.repo.save(activity("Treino", 420, setOf(DayOfWeek.TUESDAY, DayOfWeek.SUNDAY)).copy(link = "https://example.com/treino", remind = false))
        env.repo.save(DayActivity(name = "Dentista", minuteOfDay = 1439, date = env.today.plusDays(2)))
        val pill = env.repo.save(activity("Remédio", 480).copy(moreTimes = listOf(TimeSlot(840, 845), TimeSlot(1200))))
        env.repo.skip(pill, SkippedTime(env.today, 840))
        env.phrases.save(0, "Um dia de cada vez")
        env.phrases.save(0, "Começa pequeno")
        env.phrases.showNext()
    }

    private suspend fun backupBytes(): ByteArray {
        keyStore.key() ?: keyStore.setPassword("minha senha".toCharArray(), TEST_ITERATIONS)
        return ByteArrayOutputStream().also { manager.create(it) }.toByteArray()
    }

    @Test
    fun createRestore_roundTrip_restoresDbImagesAndSettings() = runBlocking {
        val path = env.photo("p")
        val photoBytes = images.file(path).readBytes()
        populate(path)
        env.settings.update { it.copy(themeMode = ThemeMode.LIGHT) }
        val before = SnapshotMapper.export(env.db)
        assertEquals(4, before.activities.size)
        assertEquals(1, before.skippedTimes.size)
        assertEquals(listOf(1L, 2L), before.phrases.map { it.shownOrder })
        val backup = backupBytes()

        // Wipe local state.
        SnapshotMapper.replaceAll(env.db, BackupDataV1())
        images.delete(path)
        env.settings.update { it.copy(themeMode = ThemeMode.DARK) }
        val orphan = env.photo("orphan")

        val result = manager.restore(ByteArrayInputStream(backup), password = null)
        assertTrue("$result", result is RestoreResult.Success)
        assertEquals(before, SnapshotMapper.export(env.db))
        assertArrayEquals(photoBytes, images.file(path).readBytes())
        assertFalse("orphan image removed", images.file(orphan).exists())
        assertEquals(ThemeMode.LIGHT, env.settings.current().themeMode)
        assertEquals(1, cancelled)
    }

    @Test
    fun restore_wrongPassword_leavesLocalDataUntouched() = runBlocking {
        populate()
        val backup = backupBytes()
        val before = SnapshotMapper.export(env.db)
        assertEquals(RestoreResult.WrongPassword, manager.restore(ByteArrayInputStream(backup), "errada".toCharArray()))
        assertEquals(before, SnapshotMapper.export(env.db))
    }

    @Test
    fun restore_corrupted_leavesLocalDataUntouched() = runBlocking {
        populate()
        val backup = backupBytes()
        backup[backup.size / 2] = (backup[backup.size / 2].toInt() xor 0xFF).toByte()
        val before = SnapshotMapper.export(env.db)
        assertTrue(manager.restore(ByteArrayInputStream(backup), null) is RestoreResult.Corrupted)
        assertEquals(before, SnapshotMapper.export(env.db))
        assertFalse(File(env.context.filesDir, "restore_staging").exists())
    }

    @Test
    fun restore_onADeviceWithoutPassword_requiresIt_thenStoresIt() = runBlocking {
        val backup = backupBytes() // weak test KDF parameters
        val fresh = testKeyStore()
        val newPhone = BackupManager(env.context, env.db, env.settings, fresh, images, trigger, env.time, Dispatchers.Unconfined)
        assertEquals(RestoreResult.PasswordRequired, newPhone.restore(ByteArrayInputStream(backup), null))
        assertTrue(newPhone.restore(ByteArrayInputStream(backup), "minha senha".toCharArray()) is RestoreResult.Success)
        // Weak parameters from a file are never adopted: the password is re-derived with the defaults.
        assertEquals(KeyDerivation.DEFAULT_ITERATIONS, fresh.key()!!.iterations)
        assertTrue(fresh.unlock("minha senha".toCharArray()))
    }

    @Test
    fun restore_withAnotherPassword_keepsTheOneSetOnThisDevice() = runBlocking {
        val backup = backupBytes()
        keyStore.setPassword("nova senha".toCharArray(), TEST_ITERATIONS)
        val mine = keyStore.key()!!
        assertEquals(RestoreResult.PasswordRequired, manager.restore(ByteArrayInputStream(backup), null))
        assertTrue(manager.restore(ByteArrayInputStream(backup), "minha senha".toCharArray()) is RestoreResult.Success)
        assertArrayEquals(mine.salt, keyStore.key()!!.salt)
        assertArrayEquals(mine.key, keyStore.key()!!.key)
    }

    @Test
    fun restoredLinks_followTheEditorsRule() = runBlocking {
        val good = DayActivityDto(1, "a", 0, listOf(1), link = "https://example.com/x")
        SnapshotMapper.replaceAll(env.db, BackupDataV1(listOf(good, good.copy(id = 2, link = "intent://x#Intent;end"), good.copy(id = 3, link = "file:///sdcard/x"))))
        assertEquals(listOf("https://example.com/x", null, null), env.repo.all().sortedBy { it.id }.map { it.link })
    }

    @Test
    fun create_withoutPassword_throwsNoPassword() = runBlocking {
        try {
            manager.create(ByteArrayOutputStream())
            fail("expected NoPassword")
        } catch (e: BackupError.NoPassword) {
        }
    }

    @Test
    fun recoverInterruptedRestore_cleansLeftovers() = runBlocking {
        val staging = File(env.context.filesDir, "restore_staging/images/activities").apply { mkdirs() }
        File(staging, "x.jpg").writeText("x")
        val orphan = env.photo("leftover")
        manager.recoverInterruptedRestore()
        assertFalse(File(env.context.filesDir, "restore_staging").exists())
        assertFalse(images.file(orphan).exists())
    }
}
