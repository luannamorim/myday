package io.github.luannamorim.myday.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [DayActivityEntity::class, SkippedTimeEntity::class, PhraseEntity::class],
    version = MyDayDatabase.VERSION,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), // day_activity.endMinute
        AutoMigration(from = 2, to = 3), // day_activity.moreTimes, skipped_time, phrase
    ],
)
abstract class MyDayDatabase : RoomDatabase() {
    abstract fun activityDao(): ActivityDao
    abstract fun phraseDao(): PhraseDao

    companion object {
        const val VERSION = 3
        const val NAME = "myday.db"
    }
}
