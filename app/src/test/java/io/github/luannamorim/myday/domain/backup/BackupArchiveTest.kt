package io.github.luannamorim.myday.domain.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.random.Random

class BackupArchiveTest {
    @get:Rule val tmp = TemporaryFolder()

    private val data = BackupDataV1(
        activities = listOf(
            DayActivityDto(1, "Acordar", 390, listOf(1, 2, 3, 4, 5, 6, 7), imagePath = "images/activities/a.jpg"),
            DayActivityDto(2, "Dentista", 900, dateEpochDay = 20_818, imagePath = "images/activities/b.jpg"),
        ),
    )
    private val meta = ManifestMeta("1.0.0", 10, 1_731_400_000_000, 1)

    private fun image(name: String, size: Int = 5_000) = tmp.newFile(name).apply { writeBytes(Random(name.hashCode()).nextBytes(size)) }

    private fun archive(images: Map<String, File> = mapOf("images/activities/a.jpg" to image("a.jpg"), "images/activities/b.jpg" to image("b.jpg"))): File {
        val file = tmp.newFile("backup.zip")
        file.outputStream().use { BackupArchive.write(it, data, """{"themeMode":"DARK"}""", images, meta) }
        return file
    }

    private fun staging() = File(tmp.root, "staging")

    private inline fun <reified T : BackupError> assertFails(block: () -> Unit) {
        try {
            block(); fail("expected ${T::class.simpleName}")
        } catch (e: BackupError) {
            assertTrue("got $e", e is T)
        }
    }

    /** Rewrites a zip, letting [transform] change or add entries. */
    private fun rewrite(source: File, transform: (String, ByteArray) -> Pair<String, ByteArray>?, extra: List<Pair<String, ByteArray>> = emptyList()): File {
        val out = tmp.newFile("rewritten-${Random.nextInt()}.zip")
        ZipFile(source).use { zip ->
            ZipOutputStream(out.outputStream()).use { zos ->
                zip.entries().asSequence().forEach { e ->
                    val bytes = zip.getInputStream(e).readBytes()
                    transform(e.name, bytes)?.let { (name, b) -> zos.putNextEntry(ZipEntry(name)); zos.write(b); zos.closeEntry() }
                }
                extra.forEach { (name, b) -> zos.putNextEntry(ZipEntry(name)); zos.write(b); zos.closeEntry() }
            }
        }
        return out
    }

    @Test
    fun writeRead_roundTrip_withImages() {
        val a = image("x.jpg", 70_000)
        val contents = BackupArchive.read(archive(mapOf("images/activities/a.jpg" to a, "images/activities/b.jpg" to image("b.jpg"))), staging())
        assertEquals(data, contents.data)
        assertEquals("""{"themeMode":"DARK"}""", contents.settingsJson)
        assertEquals(data.counts(), contents.manifest.counts)
        assertArrayEquals(a.readBytes(), File(staging(), "images/activities/a.jpg").readBytes())
        assertEquals(1, contents.manifest.formatVersion)
    }

    @Test
    fun hashMismatch_rejected() = assertFails<BackupError.Corrupted> {
        val bad = rewrite(archive(), { name, b -> if (name == "images/activities/b.jpg") name to b.copyOf().also { it[10] = (it[10] + 1).toByte() } else name to b })
        BackupArchive.read(bad, staging())
    }

    @Test
    fun zipSlipEntry_rejected() {
        assertFalse(BackupArchive.isSafeImagePath("images/../../evil.jpg"))
        assertFalse(BackupArchive.isSafeImagePath("/images/activities/a.jpg"))
        assertFalse(BackupArchive.isSafeImagePath("images/activities/sub/a.jpg"))
        assertTrue(BackupArchive.isSafeImagePath("images/activities/a.jpg"))
        assertFails<BackupError.Corrupted> {
            BackupArchive.read(rewrite(archive(), { n, b -> n to b }, listOf("images/../evil.jpg" to byteArrayOf(1))), staging())
        }
        assertFalse(File(tmp.root, "evil.jpg").exists())
    }

    @Test
    fun unsafeImagePathInData_rejected() = assertFails<BackupError.Corrupted> {
        val evil = data.copy(activities = listOf(DayActivityDto(1, "x", 0, imagePath = "images/../../databases/myday.db")))
        val file = tmp.newFile("evil.zip")
        file.outputStream().use { BackupArchive.write(it, evil, "{}", emptyMap(), meta) }
        BackupArchive.read(file, staging())
    }

    @Test
    fun missingManifest_rejected() = assertFails<BackupError.Corrupted> {
        BackupArchive.read(rewrite(archive(), { n, b -> if (n == BackupArchive.MANIFEST) null else n to b }), staging())
    }

    @Test
    fun newerFormatVersion_rejected() = assertFails<BackupError.UnsupportedVersion> {
        BackupArchive.read(
            rewrite(archive(), { n, b -> if (n == BackupArchive.MANIFEST) n to b.decodeToString().replace("\"formatVersion\":1", "\"formatVersion\":2").toByteArray() else n to b }),
            staging(),
        )
    }

    @Test
    fun entryNotInManifest_rejected() = assertFails<BackupError.Corrupted> {
        BackupArchive.read(rewrite(archive(), { n, b -> n to b }, listOf("images/activities/extra.jpg" to byteArrayOf(1, 2))), staging())
    }

    @Test
    fun notAZip_rejected() = assertFails<BackupError.Corrupted> {
        BackupArchive.read(tmp.newFile("junk.zip").apply { writeBytes(Random.nextBytes(1000)) }, staging())
    }

    @Test
    fun impossibleValues_rejected() {
        val ok = data.activities[0]
        val all = listOf(
            ok.copy(minuteOfDay = 1440),
            ok.copy(endMinute = 1440),
            ok.copy(endMinute = -1),
            ok.copy(endMinute = ok.minuteOfDay),
            ok.copy(days = listOf(8)),
            ok.copy(days = emptyList(), dateEpochDay = null),
            ok.copy(dateEpochDay = Long.MAX_VALUE),
            ok.copy(id = 2), // repeated
            ok.copy(moreTimes = listOf(TimeDto(1440))),
            ok.copy(moreTimes = listOf(TimeDto(600, 600))),
            ok.copy(moreTimes = listOf(TimeDto(ok.minuteOfDay))),
        ).map { data.copy(activities = listOf(it, data.activities[1])) } + listOf(
            data.copy(skippedTimes = listOf(SkippedTimeDto(99, 20_000, 390))),
            data.copy(skippedTimes = listOf(SkippedTimeDto(ok.id, 20_000, -1))),
            data.copy(skippedTimes = List(2) { SkippedTimeDto(ok.id, 20_000, 390) }),
            data.copy(phrases = List(2) { PhraseDto(1, "a") }),
            data.copy(phrases = listOf(PhraseDto(0, "a"))),
        )
        all.forEachIndexed { i, bad ->
            assertFails<BackupError.Corrupted> {
                val file = tmp.newFile("bad$i.zip")
                val images = mapOf("images/activities/a.jpg" to image("a$i.jpg"), "images/activities/b.jpg" to image("b$i.jpg"))
                file.outputStream().use { BackupArchive.write(it, bad, "{}", images, meta) }
                BackupArchive.read(file, staging())
            }
        }
    }

    @Test
    fun activityFrom1_0_0_hasNoEnd() {
        val old = """{"id":1,"name":"Acordar","minuteOfDay":390,"days":[1,2],"dateEpochDay":null,"description":null,"link":null,"imagePath":null,"remind":true,"createdAtMs":5}"""
        assertEquals(DayActivityDto(1, "Acordar", 390, listOf(1, 2), createdAtMs = 5), BackupArchive.json.decodeFromString<DayActivityDto>(old))
    }

    /** The manifest's counts are compared by every version: files from 1.0.0 and 1.1.0 list only the activities. */
    @Test
    fun olderBackup_withoutTheNewFields_isAccepted() {
        val old = """{"activities":[{"id":1,"name":"Acordar","minuteOfDay":390,"days":[1,2],"remind":true,"createdAtMs":5}]}"""
        val read = BackupArchive.json.decodeFromString<BackupDataV1>(old)
        read.requireValid()
        assertEquals(mapOf("activities" to 1), read.counts())
        assertEquals(mapOf("activities" to 1), read.copy(phrases = listOf(PhraseDto(1, "a")), skippedTimes = listOf(SkippedTimeDto(1, 20_000, 390))).counts())
    }

    @Test
    fun jsonLargerThanTheLimit_rejected_withoutReadingItAll() = assertFails<BackupError.Corrupted> {
        BackupArchive.read(archive(), staging(), ArchiveLimits(maxJsonBytes = 64))
    }
}
