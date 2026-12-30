package io.github.luannamorim.myday.domain.backup

import kotlinx.serialization.Serializable

/**
 * Backup data, format version 1. Field names are part of the file format: never rename them;
 * add new optional fields with defaults instead.
 */
@Serializable
data class BackupDataV1(
    val activities: List<DayActivityDto> = emptyList(),
    /** Since 1.2.0. */
    val skippedTimes: List<SkippedTimeDto> = emptyList(),
    /** Since 1.2.0. */
    val phrases: List<PhraseDto> = emptyList(),
) {
    /** Compared with the manifest on restore, by every version: a new key here would make the older files look corrupted. */
    fun counts(): Map<String, Int> = mapOf("activities" to activities.size)

    /** Refuses values the app could not have written, before anything on the device is replaced. */
    fun requireValid() {
        val ids = activities.map { it.id }.toSet()
        require(ids.size == activities.size) { "repeated ids" }
        activities.forEach { a ->
            require(a.id > 0 && validTime(a.minuteOfDay, a.endMinute)) { "invalid activity ${a.id}" }
            require(a.moreTimes.all { validTime(it.start, it.end) }) { "invalid time in ${a.id}" }
            require((a.moreTimes.map { it.start } + a.minuteOfDay).toSet().size == a.moreTimes.size + 1) { "repeated time in ${a.id}" }
            require(a.days.all { it in 1..7 }) { "invalid weekday in ${a.id}" }
            require(a.days.isNotEmpty() || a.dateEpochDay != null) { "activity ${a.id} has no day" }
            require(a.dateEpochDay == null || a.dateEpochDay in DATE_RANGE) { "invalid date in ${a.id}" }
        }
        require(skippedTimes.all { it.activityId in ids && it.dateEpochDay in DATE_RANGE && it.minuteOfDay in 0..1439 }) { "invalid skipped time" }
        require(skippedTimes.toSet().size == skippedTimes.size) { "repeated skipped time" }
        require(phrases.map { it.id }.toSet().size == phrases.size && phrases.all { it.id > 0 && it.shownOrder >= 0 }) { "invalid phrase" }
    }

    /** Every image path referenced by the data (relative to filesDir). */
    fun referencedImages(): Set<String> = activities.mapNotNull { it.imagePath }.toSet()

    private fun validTime(start: Int, end: Int?) = start in 0..1439 && (end == null || (end in 0..1439 && end != start))
}

@Serializable
data class DayActivityDto(
    val id: Long,
    val name: String,
    val minuteOfDay: Int,
    /** ISO weekday numbers, Monday = 1 … Sunday = 7; empty = single date. */
    val days: List<Int> = emptyList(),
    val dateEpochDay: Long? = null,
    val description: String? = null,
    val link: String? = null,
    val imagePath: String? = null,
    val remind: Boolean = true,
    val createdAtMs: Long = 0,
    /** Since 1.1.0; before [minuteOfDay] = on the next day. */
    val endMinute: Int? = null,
    /** Since 1.2.0: the times after the first. */
    val moreTimes: List<TimeDto> = emptyList(),
)

@Serializable
data class TimeDto(val start: Int, val end: Int? = null)

/** The time [minuteOfDay] of an activity is off on that day only. */
@Serializable
data class SkippedTimeDto(val activityId: Long, val dateEpochDay: Long, val minuteOfDay: Int)

@Serializable
data class PhraseDto(val id: Long, val text: String, val shownOrder: Long = 0)

/** 1970-01-01 to 9999-12-31, in epoch days. */
private val DATE_RANGE = 0L..2_932_896L
