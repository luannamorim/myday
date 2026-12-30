package io.github.luannamorim.myday.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {
    @Transaction @Query("SELECT * FROM day_activity ORDER BY minuteOfDay, id") fun observeAll(): Flow<List<ActivityWithSkips>>
    @Transaction @Query("SELECT * FROM day_activity ORDER BY id") suspend fun getAll(): List<ActivityWithSkips>
    @Transaction @Query("SELECT * FROM day_activity WHERE id = :id") suspend fun get(id: Long): ActivityWithSkips?
    @Insert suspend fun insert(item: DayActivityEntity): Long
    @Update suspend fun update(item: DayActivityEntity): Int
    @Query("DELETE FROM day_activity WHERE id = :id") suspend fun delete(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun skip(item: SkippedTimeEntity)
    @Query("DELETE FROM skipped_time WHERE activityId = :activityId AND dateEpochDay = :dateEpochDay AND minuteOfDay = :minuteOfDay")
    suspend fun bringBack(activityId: Long, dateEpochDay: Long, minuteOfDay: Int)
    @Query("DELETE FROM skipped_time WHERE dateEpochDay < :epochDay") suspend fun deleteSkippedBefore(epochDay: Long)

    // Backup restore only, inside a transaction. Clearing the activities clears what is skipped too.
    @Query("DELETE FROM day_activity") suspend fun clear()
    @Insert suspend fun insertAll(items: List<DayActivityEntity>)
    @Insert suspend fun insertAllSkipped(items: List<SkippedTimeEntity>)
}
