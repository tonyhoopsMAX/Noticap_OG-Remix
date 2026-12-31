package com.noticap_re.nipkilabs.util

import android.content.Context
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.noticap_re.nipkilabs.R
import com.noticap_re.nipkilabs.service.NotiCapListenerService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

data class HealthCheckReport(
    val checkedAtMs: Long = 0L,
    val listenerConnected: Boolean = false,
    val postAlertsGranted: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val probeSucceeded: Boolean = false,
    val probeLatencyMs: Long? = null,
    val summary: String = "Tap Run check to test listener delivery.",
)

object HealthCheckHelper {

    private const val PROBE_NOTIF_ID = 9802

    @Volatile
    private var activeProbe: CompletableDeferred<Long>? = null

    fun notifyProbeReceived(latencyMs: Long) {
        activeProbe?.complete(latencyMs)
    }

    suspend fun runLiveCheck(context: Context): HealthCheckReport {
        val listenerGranted = DeviceIntegration.isNotificationListenerEnabled(context)
        val postGranted = DeviceIntegration.isPostNotificationsGranted(context)
        val batteryOk = DeviceIntegration.isBatteryUnrestricted(context)
        val serviceBound = NotiCapListenerService.isConnected.value

        if (!listenerGranted) {
            return HealthCheckReport(
                listenerConnected = false,
                postAlertsGranted = postGranted,
                batteryUnrestricted = batteryOk,
                probeSucceeded = false,
                summary = "Notification access is OFF — turn on NotiCap access first.",
            )
        }
        if (!postGranted) {
            return HealthCheckReport(
                listenerConnected = serviceBound,
                postAlertsGranted = false,
                batteryUnrestricted = batteryOk,
                probeSucceeded = false,
                summary = "Post notifications permission is OFF — needed to run a live test alert.",
            )
        }

        val probeDeferred = CompletableDeferred<Long>()
        activeProbe = probeDeferred
        val sentAt = System.currentTimeMillis()
        val extras = Bundle().apply {
            putBoolean(NotiCapListenerService.EXTRA_HEALTH_PROBE, true)
            putLong(NotiCapListenerService.EXTRA_HEALTH_SENT_AT_MS, sentAt)
        }

        DeviceIntegration.createNotificationChannels(context)
        val notif = NotificationCompat.Builder(context, DeviceIntegration.DIGEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_noticap_stat)
            .setContentTitle("NotiCap live listener probe")
            .setContentText("Testing OS listener round-trip…")
            .setExtras(extras)
            .setSilent(true)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        val posted = runCatching {
            NotificationManagerCompat.from(context).notify(PROBE_NOTIF_ID, notif)
            true
        }.getOrDefault(false)

        if (!posted) {
            activeProbe = null
            return HealthCheckReport(
                listenerConnected = serviceBound,
                postAlertsGranted = false,
                batteryUnrestricted = batteryOk,
                probeSucceeded = false,
                summary = "Could not post test notification on this device.",
            )
        }

        val latencyMs = withTimeoutOrNull(2500L) { probeDeferred.await() }
        activeProbe = null
        runCatching { NotificationManagerCompat.from(context).cancel(PROBE_NOTIF_ID) }

        val finalConnected = latencyMs != null || serviceBound
        val summary = when {
            latencyMs != null && batteryOk ->
                "Healthy: listener intercepted & cleared probe in ${latencyMs}ms. Battery unrestricted."
            latencyMs != null && !batteryOk ->
                "Listener responded in ${latencyMs}ms, but Battery isn't Unrestricted yet (OEM may sleep NotiCap)."
            else ->
                "No listener response within 2.5s. Tap Restart listener or toggle Notification access."
        }

        return HealthCheckReport(
            checkedAtMs = System.currentTimeMillis(),
            listenerConnected = finalConnected,
            postAlertsGranted = postGranted,
            batteryUnrestricted = batteryOk,
            probeSucceeded = latencyMs != null,
            probeLatencyMs = latencyMs,
            summary = summary,
        )
    }
}
