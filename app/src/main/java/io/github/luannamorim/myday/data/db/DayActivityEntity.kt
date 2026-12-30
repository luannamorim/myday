package io.github.luannamorim.myday.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Relation
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.SkippedTime
import io.github.luannamorim.myday.domain.model.TimeSlot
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
    /** Since schema 3: the times after the first (see [TimesText]), null when there is only one. */
    val moreTimes: String? = null,
)

/** Since schema 3: a time that is off on a single day. */
@Entity(
    tableName = "skipped_time",
    primaryKeys = ["activityId", "dateEpochDay", "minuteOfDay"],
    foreignKeys = [ForeignKey(entity = DayActivityEntity::class, parentColumns = ["id"], childColumns = ["activityId"], onDelete = ForeignKey.CASCADE)],
)
data class SkippedTimeEntity(
    val activityId: Long,
    val dateEpochDay: Long,
    val minuteOfDay: Int,
)

data class ActivityWithSkips(
    @Embedded val activity: DayActivityEntity,
    @Relation(parentColumn = "id", entityColumn = "activityId") val skipped: List<SkippedTimeEntity>,
)

object DaysMask {
    fun of(days: Set<DayOfWeek>): Int = days.fold(0) { mask, day -> mask or (1 shl day.ordinal) }

    fun toDays(mask: Int): Set<DayOfWeek> = DayOfWeek.entries.filter { mask and (1 shl it.ordinal) != 0 }.toSet()
}

/** "1110-1155;1200": from 18:30 to 19:15, and at 20:00. */
object TimesText {
    fun of(times: List<TimeSlot>): String? =
        times.joinToString(";") { if (it.end == null) "${it.start}" else "${it.start}-${it.end}" }.ifEmpty { null }

    fun toTimes(text: String?): List<TimeSlot> = text?.split(';').orEmpty().map { item ->
        val (start, end) = item.split('-').let { it[0].toInt() to it.getOrNull(1)?.toInt() }
        TimeSlot(start, end)
    }
}

fun ActivityWithSkips.toModel() = activity.toModel().copy(skipped = skipped.map { SkippedTime(LocalDate.ofEpochDay(it.dateEpochDay), it.minuteOfDay) }.toSet())

fun DayActivityEntity.toModel() = DayActivity(
    id = id, name = name, minuteOfDay = minuteOfDay, days = DaysMask.toDays(daysMask), date = dateEpochDay?.let(LocalDate::ofEpochDay),
    description = description, link = link, imagePath = imagePath, remind = remind, createdAtMs = createdAtMs, endMinute = endMinute,
    moreTimes = TimesText.toTimes(moreTimes),
)

fun DayActivity.toEntity() = times.let { times ->
    DayActivityEntity(
        id = id, name = name, minuteOfDay = times.first().start, daysMask = DaysMask.of(days), dateEpochDay = date?.toEpochDay(),
        description = description, link = link, imagePath = imagePath, remind = remind, createdAtMs = createdAtMs, endMinute = times.first().end,
        moreTimes = TimesText.of(times.drop(1)),
    )
}
