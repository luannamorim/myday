package io.github.luannamorim.myday.domain.backup

import kotlinx.serialization.Serializable

/**
 * Backup data, format version 1. Field names are part of the file format: never rename them;
 * add new optional fields with defaults instead.
 */
@Serializable
data class BackupDataV1(val activities: List<DayActivityDto> = emptyList()) {
    fun counts(): Map<String, Int> = mapOf("activities" to activities.size)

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
)
