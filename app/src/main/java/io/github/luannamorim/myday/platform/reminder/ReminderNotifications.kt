package io.github.luannamorim.myday.platform.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.luannamorim.myday.MainActivity
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.core.format.Dates
import io.github.luannamorim.myday.domain.model.DayActivity
import javax.inject.Inject
import javax.inject.Singleton

/** "It's time" notifications: the activity's name, and its description or time. */
@Singleton
class ReminderNotifications @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)

    /** Creates (or renames, after a language change) the reminders channel: high importance, default sound. */
    fun ensureChannel() {
        val channel = NotificationChannel(CHANNEL_REMINDERS, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH).apply {
            description = context.getString(R.string.channel_reminders_desc)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Posts the reminder; false when the user turned notifications off for the app. */
    fun post(activity: DayActivity, whenMs: Long): Boolean {
        if (!manager.areNotificationsEnabled()) return false
        ensureChannel()
        val text = activity.description ?: Dates.time(activity.minuteOfDay, DateFormat.is24HourFormat(context))
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_myday)
            .setContentTitle(activity.name)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openTodayIntent())
            .setAutoCancel(true)
            .setWhen(whenMs)
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        @Suppress("MissingPermission")
        manager.notify(TAG, activity.id.hashCode(), notification)
        return true
    }

    private fun openTodayIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        REQ_OPEN_TODAY,
        Intent(context, MainActivity::class.java)
            .setAction(MainActivity.ACTION_OPEN_TODAY)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val CHANNEL_REMINDERS = "reminders"

        /** Notification tag: keeps activity ids apart from the backup notification id. */
        const val TAG = "reminder"
        private const val REQ_OPEN_TODAY = 40
    }
}
