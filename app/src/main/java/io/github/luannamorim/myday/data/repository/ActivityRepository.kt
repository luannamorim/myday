package io.github.luannamorim.myday.data.repository

import io.github.luannamorim.myday.core.time.TimeSource
import io.github.luannamorim.myday.data.db.ActivityDao
import io.github.luannamorim.myday.data.db.toEntity
import io.github.luannamorim.myday.data.db.toModel
import io.github.luannamorim.myday.data.images.ImageStore
import io.github.luannamorim.myday.domain.model.DayActivity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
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
        val previous = if (activity.id == 0L) null else dao.get(activity.id)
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

    suspend fun delete(id: Long) {
        val row = dao.get(id) ?: return
        dao.delete(id)
        images.delete(row.imagePath)
        backup.onDataChanged()
    }
}
