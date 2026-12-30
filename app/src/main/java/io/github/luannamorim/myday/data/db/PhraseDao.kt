package io.github.luannamorim.myday.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PhraseDao {
    @Query("SELECT * FROM phrase ORDER BY id") fun observeAll(): Flow<List<PhraseEntity>>
    @Query("SELECT * FROM phrase ORDER BY id") suspend fun getAll(): List<PhraseEntity>
    @Insert suspend fun insert(item: PhraseEntity): Long
    @Query("UPDATE phrase SET text = :text WHERE id = :id") suspend fun setText(id: Long, text: String)
    @Query("UPDATE phrase SET shownOrder = :order WHERE id = :id") suspend fun setShownOrder(id: Long, order: Long)
    @Query("DELETE FROM phrase WHERE id = :id") suspend fun delete(id: Long)

    /** Puts another phrase on screen: any of those that waited the longest. */
    @Transaction
    suspend fun showNext() {
        val all = getAll()
        val current = all.maxByOrNull { it.shownOrder } ?: return
        val waiting = (all - current).ifEmpty { return }
        val last = current.shownOrder.coerceAtLeast(1)
        if (current.shownOrder == 0L) setShownOrder(current.id, last)
        val longest = waiting.minOf { it.shownOrder }
        setShownOrder(waiting.filter { it.shownOrder == longest }.random().id, last + 1)
    }

    // Backup restore only, inside a transaction.
    @Query("DELETE FROM phrase") suspend fun clear()
    @Insert suspend fun insertAll(items: List<PhraseEntity>)
}
