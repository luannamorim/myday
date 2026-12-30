package io.github.luannamorim.myday

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import io.github.luannamorim.myday.data.backup.BackupManager
import io.github.luannamorim.myday.di.ApplicationScope
import io.github.luannamorim.myday.platform.backup.BackupScheduler
import io.github.luannamorim.myday.platform.backup.ImageCleanupWorker
import io.github.luannamorim.myday.platform.reminder.ReminderSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MyDayApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var backupScheduler: Lazy<BackupScheduler>
    @Inject lateinit var backupManager: Lazy<BackupManager>
    @Inject lateinit var reminderSync: Lazy<ReminderSync>
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            backupManager.get().recoverInterruptedRestore()
            backupScheduler.get().ensurePeriodic()
            ImageCleanupWorker.schedule(this@MyDayApp)
        }
        // Re-arms the alarms now and whenever the activities change (including a backup restore).
        reminderSync.get().start()
    }
}
