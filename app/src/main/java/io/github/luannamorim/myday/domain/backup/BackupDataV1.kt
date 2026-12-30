package io.github.luannamorim.myday.domain.backup

import kotlinx.serialization.Serializable

/**
 * Backup data, format version 1. Field names are part of the file format: never rename them;
 * add new optional fields with defaults instead.
 */
@Serializable
data class BackupDataV1(val activities: List<DayActivityDto> = emptyList()) {
    fun counts(): Map<String, Int> = mapOf("activities" to activities.size)

    /** Refuses values the app could not have written, before anything on the device is replaced. */
    fun requireValid() {
        require(activities.map { it.id }.toSet().size == activities.size) { "repeated ids" }
        activities.forEach { a ->
            require(a.id > 0 && a.minuteOfDay in 0..1439) { "invalid activity ${a.id}" }
            require(a.endMinute == null || (a.endMinute in 0..1439 && a.endMinute != a.minuteOfDay)) { "invalid end in ${a.id}" }
            require(a.days.all { it in 1..7 }) { "invalid weekday in ${a.id}" }
            require(a.days.isNotEmpty() || a.dateEpochDay != null) { "activity ${a.id} has no day" }
            require(a.dateEpochDay == null || a.dateEpochDay in DATE_RANGE) { "invalid date in ${a.id}" }
        }
    }

    /** Every image path referenced by the data (relative to filesDir). */
    fun referencedImages(): Set<String> = activities.mapNotNull { it.imagePath }.toSet()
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
)

/** 1970-01-01 to 9999-12-31, in epoch days. */
private val DATE_RANGE = 0L..2_932_896L
