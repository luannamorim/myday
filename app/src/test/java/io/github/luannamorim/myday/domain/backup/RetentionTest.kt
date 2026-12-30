package io.github.luannamorim.myday.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class RetentionTest {
    private val zone = ZoneId.of("America/Sao_Paulo")

    private fun file(day: Int, time: String = "120000") = "myday-backup-202611${"%02d".format(day)}-$time.myday".let { BackupFileInfo(it, it, 100, 0) }

    @Test
    fun fileName_roundTripsTimestamp() {
        val ms = LocalDateTime.of(2026, 11, 12, 14, 32, 5).atZone(zone).toInstant().toEpochMilli()
        val name = Retention.fileName(ms, zone)
        assertEquals("myday-backup-20261112-143205.myday", name)
        assertEquals(ms, Retention.parseCreatedAt(name, zone))
        assertNull(Retention.parseCreatedAt("foto.jpg", zone))
    }

    @Test
    fun toDelete_keepsNewest7() {
        val files = (1..9).map { file(it) }.shuffled()
        assertEquals(listOf(file(2), file(1)), Retention.toDelete(files))
    }

    @Test
    fun toDelete_ignoresForeignFiles() {
        val foreign = BackupFileInfo("x", "notas.txt", 1, 0)
        val partial = BackupFileInfo("y", "myday-backup-20261101-120000.myday.partial", 1, 0)
        val files = (1..8).map { file(it) } + foreign + partial
        assertEquals(listOf(file(1)), Retention.toDelete(files))
    }
}
