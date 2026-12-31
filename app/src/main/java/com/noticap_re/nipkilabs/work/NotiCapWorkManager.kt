package com.noticap_re.nipkilabs.work

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.noticap_re.nipkilabs.MainActivity
import com.noticap_re.nipkilabs.R
import com.noticap_re.nipkilabs.data.DigestSlot
import com.noticap_re.nipkilabs.data.db.NotiCapDatabase
import com.noticap_re.nipkilabs.data.db.NotiCapPreferences
import com.noticap_re.nipkilabs.util.DeviceIntegration
import java.util.Calendar
import java.util.concurrent.TimeUnit

class DigestWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = NotiCapPreferences(applicationContext).getOnce()
        if (!prefs.smartDigestEnabled || !DeviceIntegration.isPostNotificationsGranted(applicationContext)) {
            NotiCapWorkManager.scheduleNextDigest(applicationContext, prefs.digestSlots)
            return Result.success()
        }

        val dao = NotiCapDatabase.getInstance(applicationContext).notiCapDao()
        val unreadHeld = dao.getHeldEventsOnce().filter { !it.isRead }
        if (unreadHeld.isNotEmpty()) {
            DeviceIntegration.createNotificationChannels(applicationContext)
            val topApps = unreadHeld.groupBy { it.appName }
                .entries
                .sortedByDescending { it.value.size }
                .take(3)
                .joinToString(", ") { "${it.key} (${it.value.size})" }

            val intent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                applicationContext,
                301,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notif = NotificationCompat.Builder(applicationContext, DeviceIntegration.DIGEST_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_noticap_stat)
                .setContentTitle("${unreadHeld.size} unread notifications held")
                .setContentText(topApps)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
            runCatching { NotificationManagerCompat.from(applicationContext).notify(3010, notif) }
        }

        NotiCapWorkManager.scheduleNextDigest(applicationContext, prefs.digestSlots)
        return Result.success()
    }
}

class SnoozeWakeupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val eventId = inputData.getLong(KEY_EVENT_ID, -1L)
        if (eventId <= 0L) return Result.success()

        val dao = NotiCapDatabase.getInstance(applicationContext).notiCapDao()
        val event = dao.getEventById(eventId) ?: return Result.success()
        if (!event.inHeldInbox) return Result.success()

        dao.setHeldSnoozedUntil(eventId, 0L)

        if (DeviceIntegration.isPostNotificationsGranted(applicationContext)) {
            DeviceIntegration.createNotificationChannels(applicationContext)
            val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                applicationContext,
                eventId.toInt(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notif = NotificationCompat.Builder(applicationContext, DeviceIntegration.DIGEST_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_noticap_stat)
                .setContentTitle("Snoozed reminder · ${event.appName}")
                .setContentText("${event.sender}: ${event.preview}")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
            runCatching {
                NotificationManagerCompat.from(applicationContext).notify(4000 + (eventId.toInt() % 500), notif)
            }
        }
        return Result.success()
    }

    companion object {
        const val KEY_EVENT_ID = "event_id"
    }
}

class AutoPurgeWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = NotiCapPreferences(applicationContext).getOnce()
        val dao = NotiCapDatabase.getInstance(applicationContext).notiCapDao()
        val now = System.currentTimeMillis()
        if (prefs.autoPurgeDays > 0) {
            val cutoff = now - prefs.autoPurgeDays.toLong() * 24L * 60L * 60L * 1000L
            dao.autoPurgeUnpinnedHeldOlderThan(cutoff)
        }
        dao.pruneOldEvents(now - 30L * 24L * 60L * 60L * 1000L)
        return Result.success()
    }
}

object NotiCapWorkManager {
    private const val DIGEST_WORK_NAME = "noticap_next_digest"
    private const val AUTO_PURGE_WORK_NAME = "noticap_auto_purge"

    fun scheduleAutoPurge(context: Context) {
        val request = PeriodicWorkRequestBuilder<AutoPurgeWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            AUTO_PURGE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun scheduleNextDigest(context: Context, slots: Set<DigestSlot>) {
        val wm = WorkManager.getInstance(context)
        if (slots.isEmpty()) {
            wm.cancelUniqueWork(DIGEST_WORK_NAME)
            return
        }
        val delayMs = computeNextSlotDelayMs(slots)
        val request = OneTimeWorkRequestBuilder<DigestWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        wm.enqueueUniqueWork(
            DIGEST_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelDigest(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(DIGEST_WORK_NAME)
    }

    fun scheduleSnoozeWakeup(context: Context, eventId: Long, delayMinutes: Long = 60L) {
        val request = OneTimeWorkRequestBuilder<SnoozeWakeupWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setInputData(workDataOf(SnoozeWakeupWorker.KEY_EVENT_ID to eventId))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "noticap_snooze_$eventId",
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelSnoozeWakeup(context: Context, eventId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork("noticap_snooze_$eventId")
    }

    private fun computeNextSlotDelayMs(slots: Set<DigestSlot>): Long {
        val now = System.currentTimeMillis()
        val delays = slots.map { slot ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, slot.hour)
                set(Calendar.MINUTE, slot.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now + 60_000L) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            cal.timeInMillis - now
        }
        return (delays.minOrNull() ?: TimeUnit.HOURS.toMillis(6)).coerceAtLeast(60_000L)
    }
}
