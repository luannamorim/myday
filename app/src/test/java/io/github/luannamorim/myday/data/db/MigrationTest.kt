package io.github.luannamorim.myday.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** The database as 1.0.0 created it (app/schemas/…/1.json), with a row. */
    @Test
    fun from1_0_0_keepsTheActivities() = runBlocking {
        val file = context.getDatabasePath("old.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            old.execSQL(
                "CREATE TABLE IF NOT EXISTS `day_activity` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `minuteOfDay` INTEGER NOT NULL, " +
                    "`daysMask` INTEGER NOT NULL, `dateEpochDay` INTEGER, `description` TEXT, `link` TEXT, `imagePath` TEXT, `remind` INTEGER NOT NULL, `createdAtMs` INTEGER NOT NULL)",
            )
            old.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            old.execSQL("INSERT INTO day_activity VALUES (7, 'Treino', 420, 2, NULL, 'Peito', NULL, 'images/activities/a.jpg', 1, 99)")
            old.version = 1
        }
        val db = Room.databaseBuilder(context, MyDayDatabase::class.java, "old.db").build()
        val before = DayActivityEntity(7, "Treino", 420, 2, null, "Peito", null, "images/activities/a.jpg", true, 99)
        assertEquals(listOf(before), db.activityDao().getAll().map { it.activity })
        db.activityDao().update(before.copy(endMinute = 490))
        assertEquals(490, db.activityDao().get(7)!!.activity.endMinute)
        db.close()
    }

    /** The database as 1.1.0 created it (app/schemas/…/2.json). */
    @Test
    fun from1_1_0_keepsTheActivities_andTheNewTablesWork() = runBlocking {
        val file = context.getDatabasePath("old2.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            old.execSQL(
                "CREATE TABLE IF NOT EXISTS `day_activity` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `minuteOfDay` INTEGER NOT NULL, " +
                    "`daysMask` INTEGER NOT NULL, `dateEpochDay` INTEGER, `description` TEXT, `link` TEXT, `imagePath` TEXT, `remind` INTEGER NOT NULL, `createdAtMs` INTEGER NOT NULL, `endMinute` INTEGER)",
            )
            old.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            old.execSQL("INSERT INTO day_activity VALUES (7, 'Treino', 420, 127, NULL, 'Peito', NULL, NULL, 1, 99, 490)")
            old.version = 2
        }
        val db = Room.databaseBuilder(context, MyDayDatabase::class.java, "old2.db").build()
        val before = DayActivityEntity(7, "Treino", 420, 127, null, "Peito", null, null, true, 99, 490)
        assertEquals(listOf(ActivityWithSkips(before, emptyList())), db.activityDao().getAll())
        val skipped = SkippedTimeEntity(7, 20_000, 420)
        db.activityDao().skip(skipped)
        assertEquals(listOf(skipped), db.activityDao().get(7)!!.skipped)
        db.phraseDao().insert(PhraseEntity(text = "Um dia de cada vez"))
        assertEquals(1, db.phraseDao().getAll().size)
        db.close()
    }
}
