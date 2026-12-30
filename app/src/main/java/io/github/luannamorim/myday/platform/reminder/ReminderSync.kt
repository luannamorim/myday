package io.github.luannamorim.myday.platform.reminder

import io.github.luannamorim.myday.data.repository.ActivityRepository
import io.github.luannamorim.myday.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the alarms in step with the stored activities: re-arms all of them at app start and whenever they
 * change (editor, backup restore). Started from the Application.
 */
@Singleton
class ReminderSync @Inject constructor(
    private val repository: ActivityRepository,
    private val scheduler: ReminderScheduler,
    private val notifications: ReminderNotifications,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private var job: Job? = null

    @Synchronized
    fun start() {
        if (job != null) return
        job = scope.launch {
            notifications.ensureChannel()
            repository.activities.collect(scheduler::rescheduleAll)
        }
    }
}
