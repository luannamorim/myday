package io.github.luannamorim.myday.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.luannamorim.myday.domain.model.DayActivity
import java.time.DayOfWeek
import java.time.LocalDate

@Entity(tableName = "day_activity")
data class DayActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val minuteOfDay: Int,
    /** Weekdays as bits (Monday = 1, Tuesday = 2, Wednesday = 4…); 0 = single date. */
    val daysMask: Int,
    val dateEpochDay: Long?,
    val description: String?,
    val link: String?,
    val imagePath: String?,
    val remind: Boolean,
    val createdAtMs: Long,
    /** Since schema 2. */
    val endMinute: Int? = null,
)

object DaysMask {
    fun of(days: Set<DayOfWeek>): Int = days.fold(0) { mask, day -> mask or (1 shl day.ordinal) }

    fun toDays(mask: Int): Set<DayOfWeek> = DayOfWeek.entries.filter { mask and (1 shl it.ordinal) != 0 }.toSet()
}

fun DayActivityEntity.toModel() = DayActivity(
    id = id, name = name, minuteOfDay = minuteOfDay, days = DaysMask.toDays(daysMask), date = dateEpochDay?.let(LocalDate::ofEpochDay),
    description = description, link = link, imagePath = imagePath, remind = remind, createdAtMs = createdAtMs, endMinute = endMinute,
)

fun DayActivity.toEntity() = DayActivityEntity(
    id = id, name = name, minuteOfDay = minuteOfDay, daysMask = DaysMask.of(days), dateEpochDay = date?.toEpochDay(),
    description = description, link = link, imagePath = imagePath, remind = remind, createdAtMs = createdAtMs, endMinute = endMinute,
)
