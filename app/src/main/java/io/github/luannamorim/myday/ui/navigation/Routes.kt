package io.github.luannamorim.myday.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object TodayRoute
@Serializable data object ActivitiesRoute

/** [activityId] null creates a new one; [dateEpochDay] is the day it was started from (the date offered for "Only once"). */
@Serializable data class ActivityEditorRoute(val activityId: Long? = null, val dateEpochDay: Long? = null)
@Serializable data object SettingsRoute
@Serializable data object BackupRoute
