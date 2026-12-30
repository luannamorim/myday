package io.github.luannamorim.myday.data.backup

import androidx.room.withTransaction
import io.github.luannamorim.myday.data.db.DayActivityEntity
import io.github.luannamorim.myday.data.db.DaysMask
import io.github.luannamorim.myday.data.db.MyDayDatabase
import io.github.luannamorim.myday.domain.backup.BackupDataV1
import io.github.luannamorim.myday.domain.backup.DayActivityDto
import io.github.luannamorim.myday.domain.day.LinkInput
import java.time.DayOfWeek

/** Converts the whole database to/from the versioned backup DTOs. */
object SnapshotMapper {

    suspend fun export(db: MyDayDatabase): BackupDataV1 = BackupDataV1(activities = db.activityDao().getAll().map { it.toDto() })

    /** Replaces every row with [data] in a single transaction, preserving ids. */
    suspend fun replaceAll(db: MyDayDatabase, data: BackupDataV1) {
        val rows = data.activities.map { it.toEntity() }
        db.withTransaction {
            db.activityDao().clear()
            db.activityDao().insertAll(rows)
        }
    }

    private fun DayActivityEntity.toDto() = DayActivityDto(
        id, name, minuteOfDay, DaysMask.toDays(daysMask).map { it.value }, dateEpochDay, description, link, imagePath, remind, createdAtMs, endMinute,
    )

    private fun DayActivityDto.toEntity(): DayActivityEntity {
        require(minuteOfDay in 0..1439) { "invalid time: $minuteOfDay" }
        return DayActivityEntity(
            id, name, minuteOfDay, DaysMask.of(days.map { DayOfWeek.of(it) }.toSet()), dateEpochDay, description,
            // The same rule as in the editor: a link that can't be opened safely is dropped.
            link?.let(LinkInput::normalize), imagePath, remind, createdAtMs, endMinute,
        )
    }
}
