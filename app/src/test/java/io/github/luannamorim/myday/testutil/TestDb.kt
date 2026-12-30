package io.github.luannamorim.myday.testutil

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.luannamorim.myday.core.time.FakeTimeSource
import io.github.luannamorim.myday.core.time.Mark
import io.github.luannamorim.myday.data.db.MyDayDatabase
import io.github.luannamorim.myday.data.images.ImageKind
import io.github.luannamorim.myday.data.images.ImageStore
import io.github.luannamorim.myday.data.repository.ActivityRepository
import io.github.luannamorim.myday.data.repository.BackupTrigger
import io.github.luannamorim.myday.data.repository.PhraseRepository
import io.github.luannamorim.myday.domain.model.DayActivity
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

fun inMemoryDb(): MyDayDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), MyDayDatabase::class.java).allowMainThreadQueries().build()

/** A clock on Tuesday, 2026-12-29, 06:45 in Sao Paulo, an in-memory database and the real repository and image store. */
class TestEnv(now: String = "2026-12-29T06:45") {
    val context: Context = ApplicationProvider.getApplicationContext()
    val zone: ZoneId = ZoneId.of("America/Sao_Paulo")
    val time = FakeTimeSource(Mark(wallMs = ms(now), elapsedMs = 10_000_000, bootCount = 1), zone)
    val db = inMemoryDb()
    val settings = testSettings()
    val images = ImageStore(context, Dispatchers.Unconfined)
    var changes = 0
    val repo = ActivityRepository(db.activityDao(), images, BackupTrigger { changes++ }, time)
    val phrases = PhraseRepository(db.phraseDao(), BackupTrigger { changes++ })
    val today: LocalDate = LocalDate.parse(now.substringBefore('T'))

    fun ms(text: String): Long = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()

    fun setNow(text: String) {
        time.current = time.current.copy(wallMs = ms(text))
    }

    /** A picture outside the app, as the gallery would hand it over. */
    fun picture(name: String = "picture", color: Int = android.graphics.Color.CYAN): Uri {
        val file = File(context.cacheDir, "$name.jpg")
        file.outputStream().use { Bitmap.createBitmap(40, 60, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return Uri.fromFile(file)
    }

    suspend fun photo(name: String = "photo"): String = images.import(picture(name), ImageKind.ACTIVITY)

    fun close() = db.close()
}

val EVERY_DAY: Set<DayOfWeek> = DayOfWeek.entries.toSet()

fun activity(name: String, minuteOfDay: Int, days: Set<DayOfWeek> = EVERY_DAY, id: Long = 0, endMinute: Int? = null) =
    DayActivity(id = id, name = name, minuteOfDay = minuteOfDay, days = days, endMinute = endMinute)
