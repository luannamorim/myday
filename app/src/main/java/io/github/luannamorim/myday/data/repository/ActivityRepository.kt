package io.github.luannamorim.myday.data.repository

import io.github.luannamorim.myday.core.time.TimeSource
import io.github.luannamorim.myday.data.db.ActivityDao
import io.github.luannamorim.myday.data.db.SkippedTimeEntity
import io.github.luannamorim.myday.data.db.toEntity
import io.github.luannamorim.myday.data.db.toModel
import io.github.luannamorim.myday.data.images.ImageStore
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.SkippedTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** The user's activities. Photos no longer used are deleted together with the row that pointed to them. */
@Singleton
class ActivityRepository @Inject constructor(
    private val dao: ActivityDao,
    private val images: ImageStore,
    private val backup: BackupTrigger,
    private val time: TimeSource,
) {
    val activities: Flow<List<DayActivity>> = dao.observeAll().map { rows -> rows.map { it.toModel() } }.distinctUntilChanged()

    suspend fun all(): List<DayActivity> = dao.getAll().map { it.toModel() }

    suspend fun get(id: Long): DayActivity? = dao.get(id)?.toModel()

    /** Inserts ([DayActivity.id] == 0) or updates. Returns the id. */
    suspend fun save(activity: DayActivity): Long {
        val previous = if (activity.id == 0L) null else dao.get(activity.id)?.activity
        val id = if (previous == null) {
            dao.insert(activity.copy(id = 0, createdAtMs = time.now().wallMs).toEntity())
        } else {
            dao.update(activity.copy(createdAtMs = previous.createdAtMs).toEntity())
            activity.id
        }
        if (previous?.imagePath != null && previous.imagePath != activity.imagePath) images.delete(previous.imagePath)
        backup.onDataChanged()
        return id
    }

    /** Takes one time off a single day: it leaves that day's line and doesn't notify. */
    suspend fun skip(id: Long, time: SkippedTime) {
        if (dao.get(id) == null) return
        // Past days are never shown again; one day of margin for a trip to the west.
        dao.deleteSkippedBefore(Instant.ofEpochMilli(this.time.now().wallMs).atZone(this.time.zone()).toLocalDate().toEpochDay() - 1)
        dao.skip(SkippedTimeEntity(id, time.date.toEpochDay(), time.minuteOfDay))
        backup.onDataChanged()
    }

    /** Undoes [skip]. */
    suspend fun bringBack(id: Long, time: SkippedTime) {
        dao.bringBack(id, time.date.toEpochDay(), time.minuteOfDay)
        backup.onDataChanged()
    }

    suspend fun delete(id: Long) {
        val row = dao.get(id)?.activity ?: return
        dao.delete(id)
        images.delete(row.imagePath)
        backup.onDataChanged()
    }
}
