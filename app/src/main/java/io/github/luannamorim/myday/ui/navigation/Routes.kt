package io.github.luannamorim.myday.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object TodayRoute
@Serializable data object ActivitiesRoute

/** [activityId] null creates a new one; [dateEpochDay] is the day it was started from (the date offered for "Only once"). */
@Serializable data class ActivityEditorRoute(val activityId: Long? = null, val dateEpochDay: Long? = null)
/** [add] opens it already writing a new one. */
@Serializable data class PhrasesRoute(val add: Boolean = false)
@Serializable data object SettingsRoute
@Serializable data object BackupRoute
