package io.github.luannamorim.myday.ui.feature.activities

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.luannamorim.myday.core.time.TimeSource
import io.github.luannamorim.myday.data.repository.ActivityRepository
import io.github.luannamorim.myday.domain.day.DaySchedule
import io.github.luannamorim.myday.domain.model.DayActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/** [activities] by time, single dates already gone at the end. */
data class ActivitiesUiState(val today: LocalDate, val activities: List<DayActivity>, val notificationsEnabled: Boolean = true) {
    /** Reminders were asked for but the system won't show them. */
    val remindersBlocked: Boolean get() = !notificationsEnabled && activities.any { it.remind && !isOver(it) }

    fun isOver(activity: DayActivity): Boolean = DaySchedule.isOver(activity, today)
}

@HiltViewModel
class ActivitiesViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    repository: ActivityRepository,
    private val time: TimeSource,
) : ViewModel() {
    private data class Outside(val today: LocalDate, val notificationsEnabled: Boolean)

    private val outside = MutableStateFlow(readOutside())

    /** Null until loaded. */
    val state: StateFlow<ActivitiesUiState?> = combine(repository.activities, outside) { activities, now ->
        ActivitiesUiState(
            today = now.today,
            activities = activities.sortedWith(compareBy<DayActivity> { DaySchedule.isOver(it, now.today) }.then(DaySchedule.ORDER)),
            notificationsEnabled = now.notificationsEnabled,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Re-read the date and the notification permission (call on resume). */
    fun refresh() {
        outside.value = readOutside()
    }

    private fun readOutside() = Outside(
        today = Instant.ofEpochMilli(time.now().wallMs).atZone(time.zone()).toLocalDate(),
        notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
    )
}
