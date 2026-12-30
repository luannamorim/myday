package io.github.luannamorim.myday.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [DayActivityEntity::class],
    version = MyDayDatabase.VERSION,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)], // day_activity.endMinute
)
abstract class MyDayDatabase : RoomDatabase() {
    abstract fun activityDao(): ActivityDao

    companion object {
        const val VERSION = 2
        const val NAME = "myday.db"
    }
}
