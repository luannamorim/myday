package io.github.luannamorim.myday.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {
    @Query("SELECT * FROM day_activity ORDER BY minuteOfDay, id") fun observeAll(): Flow<List<DayActivityEntity>>
    @Query("SELECT * FROM day_activity ORDER BY id") suspend fun getAll(): List<DayActivityEntity>
    @Query("SELECT * FROM day_activity WHERE id = :id") suspend fun get(id: Long): DayActivityEntity?
    @Insert suspend fun insert(item: DayActivityEntity): Long
    @Update suspend fun update(item: DayActivityEntity): Int
    @Query("DELETE FROM day_activity WHERE id = :id") suspend fun delete(id: Long)

    // Backup restore only, inside a transaction.
    @Query("DELETE FROM day_activity") suspend fun clear()
    @Insert suspend fun insertAll(items: List<DayActivityEntity>)
}
