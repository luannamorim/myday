package io.github.luannamorim.myday.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [DayActivityEntity::class], version = MyDayDatabase.VERSION, exportSchema = true)
abstract class MyDayDatabase : RoomDatabase() {
    abstract fun activityDao(): ActivityDao

    companion object {
        const val VERSION = 1
        const val NAME = "myday.db"
    }
}
