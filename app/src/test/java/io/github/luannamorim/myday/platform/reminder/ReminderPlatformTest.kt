package io.github.luannamorim.myday.platform.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.luannamorim.myday.MainActivity
import io.github.luannamorim.myday.data.backup.SnapshotMapper
import io.github.luannamorim.myday.domain.backup.BackupDataV1
import io.github.luannamorim.myday.domain.backup.DayActivityDto
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.SkippedTime
import io.github.luannamorim.myday.domain.model.TimeSlot
import io.github.luannamorim.myday.testutil.TestEnv
import io.github.luannamorim.myday.testutil.activity
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ReminderPlatformTest {
    private val env = TestEnv() // Tuesday, 2026-12-29, 06:45
    private val context = env.context
    private val scheduler = ReminderScheduler(context, env.time)
    private val notifications = ReminderNotifications(context)
    private val handler = ReminderAlarmHandler(env.repo, notifications, scheduler, env.time)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val alarmShadow get() = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val notificationManager get() = context.getSystemService(NotificationManager::class.java)
    private val notificationShadow get() = shadowOf(notificationManager)

    private val weekly = activity("Treino", 7 * 60, setOf(TUESDAY, THURSDAY), id = 1)
    private val once = DayActivity(id = 2, name = "Dentista", minuteOfDay = 15 * 60, date = LocalDate.parse("2026-12-30"), description = "Levar o exame")

    @Before
    fun setUp() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun tearDown() {
        scope.cancel()
        env.close()
    }

    /** The alarm's PendingIntent (Robolectric only exposes it as a deprecated field). */
    @Suppress("DEPRECATION")
    private val ShadowAlarmManager.ScheduledAlarm.pendingIntent: PendingIntent get() = operation!!

    private val ShadowAlarmManager.ScheduledAlarm.activityId: Long
        get() = shadowOf(pendingIntent).savedIntent.getLongExtra(ReminderReceiver.EXTRA_ID, -1)

    private fun alarmFor(id: Long): ShadowAlarmManager.ScheduledAlarm? = alarmShadow.scheduledAlarms.singleOrNull { it.activityId == id }

    /** Stores [activity] with a new id. */
    private suspend fun stored(activity: DayActivity): Long = env.repo.save(activity.copy(id = 0))

    @Test
    fun rescheduleAll_armsOneExactAlarmPerReminder() {
        val silent = weekly.copy(id = 3, remind = false)
        val past = once.copy(id = 4, date = LocalDate.parse("2026-12-28"))
        scheduler.rescheduleAll(listOf(weekly, once, silent, past))

        assertEquals(2, alarmShadow.scheduledAlarms.size)
        val alarm = alarmFor(1)!!
        assertEquals(env.ms("2026-12-29T07:00"), alarm.triggerAtMs)
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.getType())
        assertTrue(alarm.isAllowWhileIdle)
        assertEquals(ShadowAlarmManager.WINDOW_EXACT, alarm.windowLengthMs)
        assertEquals(env.ms("2026-12-30T15:00"), alarmFor(2)!!.triggerAtMs)

        val operation = shadowOf(alarm.pendingIntent)
        assertTrue(operation.isBroadcast)
        assertTrue(operation.flags and PendingIntent.FLAG_IMMUTABLE != 0)
        assertEquals(ReminderReceiver::class.java.name, operation.savedIntent.component!!.className)
        assertNotEquals(alarm.pendingIntent, alarmFor(2)!!.pendingIntent)
    }

    @Test
    fun rescheduleAll_cancelsRemovedAndSilenced_andMovesChangedOnes() {
        scheduler.rescheduleAll(listOf(weekly, once))
        scheduler.rescheduleAll(listOf(weekly.copy(minuteOfDay = 8 * 60)))
        assertEquals(listOf(env.ms("2026-12-29T08:00")), alarmShadow.scheduledAlarms.map { it.triggerAtMs })
        scheduler.rescheduleAll(listOf(weekly.copy(remind = false)))
        assertTrue(alarmShadow.scheduledAlarms.isEmpty())
    }

    @Test
    fun withoutExactAlarmAccess_armsAnInexactAlarm() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        scheduler.rescheduleAll(listOf(weekly))
        val alarm = alarmShadow.scheduledAlarms.single()
        assertEquals(env.ms("2026-12-29T07:00"), alarm.triggerAtMs)
        assertTrue(alarm.isAllowWhileIdle)
        assertNotEquals(ShadowAlarmManager.WINDOW_EXACT, alarm.windowLengthMs)
    }

    @Test
    fun alarm_weekly_notifiesWithTheName_andArmsTheNextDay() = runBlocking {
        val id = stored(weekly)
        env.setNow("2026-12-29T07:00:01")
        handler.onAlarm(id, env.ms("2026-12-29T07:00"))

        val posted = notificationShadow.allNotifications.single()
        assertEquals(ReminderNotifications.CHANNEL_REMINDERS, posted.channelId)
        assertEquals("Treino", shadowOf(posted).contentTitle)
        assertEquals(MainActivity.ACTION_OPEN_TODAY, shadowOf(posted.contentIntent).savedIntent.action)
        val channel = notificationManager.getNotificationChannel(ReminderNotifications.CHANNEL_REMINDERS)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertEquals("Lembretes", channel.name)
        assertEquals(env.ms("2026-12-31T07:00"), alarmFor(id)!!.triggerAtMs)
    }

    @Test
    fun alarm_deliveredEarly_doesNotRearmTheSameOccurrence() = runBlocking {
        val id = stored(weekly)
        env.setNow("2026-12-29T06:59:58")
        handler.onAlarm(id, env.ms("2026-12-29T07:00"))
        assertEquals(env.ms("2026-12-31T07:00"), alarmFor(id)!!.triggerAtMs)
    }

    @Test
    fun alarm_singleDate_showsTheDescription_andNeverComesBack() = runBlocking {
        val id = stored(once)
        env.setNow("2026-12-30T15:00:01")
        handler.onAlarm(id, env.ms("2026-12-30T15:00"))
        assertEquals("Levar o exame", shadowOf(notificationShadow.allNotifications.single()).contentText)
        assertNull(alarmFor(id))
    }

    @Test
    fun twoActivitiesAtTheSameMinute_bothNotify() = runBlocking {
        val a = stored(weekly)
        val b = stored(weekly.copy(name = "Remédio"))
        handler.rescheduleAll()
        assertEquals(2, alarmShadow.scheduledAlarms.size)
        env.setNow("2026-12-29T07:00:01")
        handler.onAlarm(a, env.ms("2026-12-29T07:00"))
        handler.onAlarm(b, env.ms("2026-12-29T07:00"))
        assertEquals(setOf("Treino", "Remédio"), notificationShadow.allNotifications.map { shadowOf(it).contentTitle }.toSet())
    }

    @Test
    fun alarm_ofDeletedOrSilencedActivity_isIgnored() = runBlocking {
        val id = stored(weekly.copy(remind = false))
        handler.onAlarm(id, env.ms("2026-12-29T07:00"))
        handler.onAlarm(99, env.ms("2026-12-29T07:00"))
        assertTrue(notificationShadow.allNotifications.isEmpty())
        assertTrue(alarmShadow.scheduledAlarms.isEmpty())
    }

    @Test
    fun alarm_withNotificationsOff_postsNothing_butKeepsTheSchedule() = runBlocking {
        notificationShadow.setNotificationsEnabled(false)
        val id = stored(weekly)
        env.setNow("2026-12-29T07:00:01")
        handler.onAlarm(id, env.ms("2026-12-29T07:00"))
        assertTrue(notificationShadow.allNotifications.isEmpty())
        assertEquals(env.ms("2026-12-31T07:00"), alarmFor(id)!!.triggerAtMs)
    }

    @Test
    fun sync_armsAtStart_followsEdits_andBackupRestore() = runBlocking {
        val id = stored(weekly)
        ReminderSync(env.repo, scheduler, notifications, scope).start()
        awaitAlarms { it.size == 1 }
        assertNotNull(notificationManager.getNotificationChannel(ReminderNotifications.CHANNEL_REMINDERS))

        val other = stored(once)
        awaitAlarms { it.size == 2 }
        env.repo.delete(id)
        awaitAlarms { it.size == 1 && alarmFor(other) != null }

        // Restoring a backup replaces every activity: the old alarms go, the new ones are armed.
        SnapshotMapper.replaceAll(env.db, BackupDataV1(listOf(DayActivityDto(id = 7, name = "Dormir", minuteOfDay = 22 * 60, days = listOf(2)))))
        awaitAlarms { it.size == 1 && alarmFor(7)?.triggerAtMs == env.ms("2026-12-29T22:00") }
    }

    @Test
    fun rescheduleReceiver_isRegisteredForBootClockAndUpdateBroadcasts() {
        ReminderRescheduleReceiver.ACTIONS.forEach { action ->
            val receivers = context.packageManager.queryBroadcastReceivers(Intent(action).setPackage(context.packageName), 0)
            assertTrue(action, receivers.any { it.activityInfo.name == ReminderRescheduleReceiver::class.java.name })
        }
    }

    private suspend fun awaitAlarms(predicate: (List<ShadowAlarmManager.ScheduledAlarm>) -> Boolean) {
        withTimeout(5_000) {
            while (!predicate(alarmShadow.scheduledAlarms)) delay(10)
        }
    }

    @Test
    fun severalTimes_notifyEachAtItsOwnTime() = runBlocking {
        val id = stored(weekly.copy(moreTimes = listOf(TimeSlot(18 * 60 + 30))))
        handler.rescheduleAll()
        assertEquals(env.ms("2026-12-29T07:00"), alarmFor(id)!!.triggerAtMs)
        env.setNow("2026-12-29T07:00:01")
        handler.onAlarm(id, env.ms("2026-12-29T07:00"))
        assertEquals(env.ms("2026-12-29T18:30"), alarmFor(id)!!.triggerAtMs)
        env.setNow("2026-12-29T18:30:01")
        handler.onAlarm(id, env.ms("2026-12-29T18:30"))
        val text = shadowOf(notificationShadow.allNotifications.last()).contentText.toString()
        assertTrue(text, text.contains("30") && !text.contains("7:00"))
        assertEquals(env.ms("2026-12-31T07:00"), alarmFor(id)!!.triggerAtMs)
    }

    @Test
    fun takenOffToday_doesNotRing_andUndoingArmsItAgain() = runBlocking {
        val id = stored(weekly)
        ReminderSync(env.repo, scheduler, notifications, scope).start()
        awaitAlarms { alarmFor(id)?.triggerAtMs == env.ms("2026-12-29T07:00") }
        val today = SkippedTime(env.today, 7 * 60)
        env.repo.skip(id, today)
        awaitAlarms { alarmFor(id)?.triggerAtMs == env.ms("2026-12-31T07:00") }
        env.repo.bringBack(id, today)
        awaitAlarms { alarmFor(id)?.triggerAtMs == env.ms("2026-12-29T07:00") }
    }
}
