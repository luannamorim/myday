package io.github.luannamorim.myday.data.backup

import androidx.room.withTransaction
import io.github.luannamorim.myday.data.db.DayActivityEntity
import io.github.luannamorim.myday.data.db.DaysMask
import io.github.luannamorim.myday.data.db.MyDayDatabase
import io.github.luannamorim.myday.data.db.PhraseEntity
import io.github.luannamorim.myday.data.db.SkippedTimeEntity
import io.github.luannamorim.myday.data.db.TimesText
import io.github.luannamorim.myday.domain.backup.BackupDataV1
import io.github.luannamorim.myday.domain.backup.DayActivityDto
import io.github.luannamorim.myday.domain.backup.PhraseDto
import io.github.luannamorim.myday.domain.backup.SkippedTimeDto
import io.github.luannamorim.myday.domain.backup.TimeDto
import io.github.luannamorim.myday.domain.day.LinkInput
import io.github.luannamorim.myday.domain.model.TimeSlot
import java.time.DayOfWeek

/** Converts the whole database to/from the versioned backup DTOs. */
object SnapshotMapper {

    suspend fun export(db: MyDayDatabase): BackupDataV1 = db.withTransaction {
        val rows = db.activityDao().getAll()
        BackupDataV1(
            activities = rows.map { it.activity.toDto() },
            skippedTimes = rows.flatMap { row -> row.skipped.map { SkippedTimeDto(it.activityId, it.dateEpochDay, it.minuteOfDay) } },
            phrases = db.phraseDao().getAll().map { PhraseDto(it.id, it.text, it.shownOrder) },
        )
    }

    /** Replaces every row with [data] in a single transaction, preserving ids. */
    suspend fun replaceAll(db: MyDayDatabase, data: BackupDataV1) {
        val rows = data.activities.map { it.toEntity() }
        db.withTransaction {
            db.activityDao().clear()
            db.activityDao().insertAll(rows)
            db.activityDao().insertAllSkipped(data.skippedTimes.map { SkippedTimeEntity(it.activityId, it.dateEpochDay, it.minuteOfDay) })
            db.phraseDao().clear()
            db.phraseDao().insertAll(data.phrases.map { PhraseEntity(it.id, it.text, it.shownOrder) })
        }
    }

    private fun DayActivityEntity.toDto() = DayActivityDto(
        id, name, minuteOfDay, DaysMask.toDays(daysMask).map { it.value }, dateEpochDay, description, link, imagePath, remind, createdAtMs, endMinute,
        TimesText.toTimes(moreTimes).map { TimeDto(it.start, it.end) },
    )

    private fun DayActivityDto.toEntity(): DayActivityEntity {
        require(minuteOfDay in 0..1439) { "invalid time: $minuteOfDay" }
        return DayActivityEntity(
            id, name, minuteOfDay, DaysMask.of(days.map { DayOfWeek.of(it) }.toSet()), dateEpochDay, description,
            // The same rule as in the editor: a link that can't be opened safely is dropped.
            link?.let(LinkInput::normalize), imagePath, remind, createdAtMs, endMinute, TimesText.of(moreTimes.map { TimeSlot(it.start, it.end) }),
        )
    }
}
