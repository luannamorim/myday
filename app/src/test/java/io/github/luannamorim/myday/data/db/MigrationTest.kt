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
    fun from1_0_0_keepsTheActivities_withoutAnEnd() = runBlocking {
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
        assertEquals(listOf(before), db.activityDao().getAll())
        db.activityDao().update(before.copy(endMinute = 490))
        assertEquals(490, db.activityDao().get(7)!!.endMinute)
        db.close()
    }
}
