package com.noticap_re.nipkilabs.service

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.noticap_re.nipkilabs.MainActivity
import com.noticap_re.nipkilabs.R
import com.noticap_re.nipkilabs.data.SmartProtectionProfiles
import com.noticap_re.nipkilabs.data.db.FilterVerdict
import com.noticap_re.nipkilabs.data.db.NotiCapRepository
import com.noticap_re.nipkilabs.util.DeviceIntegration
import com.noticap_re.nipkilabs.util.HealthCheckHelper
import com.noticap_re.nipkilabs.util.SmartRuleEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class NotiCapListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: NotiCapRepository
    @Volatile private var cachedProfiles: SmartProtectionProfiles = SmartProtectionProfiles()
    @Volatile private var cachedDefaultSmsPkg: String? = null
    @Volatile private var defaultSmsCacheExpiresAtMs: Long = 0L
    @Volatile private var lastActiveScanAtMs: Long = 0L
    private val pendingDuplicates = AtomicInteger(0)
    private val flushScheduled = AtomicBoolean(false)

    override fun onCreate() {
        super.onCreate()
        repository = NotiCapRepository(applicationContext)
        DeviceIntegration.createNotificationChannels(applicationContext)
        scope.launch {
            repository.preferences.prefsFlow.collect { prefs ->
                cachedProfiles = prefs.smartProfiles
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        requestServiceRebind(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        val notification = sbn.notification ?: return
        val extras = notification.extras

        // Intercept one-tap Health Check probe before skipping own package
        if (pkg == packageName && extras?.getBoolean(EXTRA_HEALTH_PROBE, false) == true) {
            val sentAt = extras.getLong(EXTRA_HEALTH_SENT_AT_MS, sbn.postTime)
            val latencyMs = (System.currentTimeMillis() - sentAt).coerceAtLeast(1L)
            runCatching { cancelNotification(sbn.key) }
            HealthCheckHelper.notifyProbeReceived(latencyMs)
            scope.launch {
                repository.preferences.update { it.setLastProbeLatencyMs(latencyMs) }
            }
            return
        }

        if (pkg == packageName) return

        val profiles = cachedProfiles
        val bypassReason = SmartRuleEngine.listenerBypassReason(
            profiles = profiles,
            packageName = pkg,
            notification = notification,
            isOngoing = sbn.isOngoing,
            isClearable = sbn.isClearable,
        )
        // Always bypass group summaries, media playback controls, live timers/navigation,
        // ongoing/foreground services, and protected calls/alarms BEFORE duplicate counting
        // or cancellation so music players never pause and live updates stay intact.
        if (bypassReason != null) {
            if (bypassReason == "Call or alarm protected") {
                Log.d(TAG, "Protected call/alarm allowed from $pkg")
            }
            return
        }

        val conversationTitle = extras?.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()
        val rawTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()
        val sender = rawTitle?.takeIf { it.isNotEmpty() }
            ?: conversationTitle?.takeIf { it.isNotEmpty() }
            ?: "Notification"
        val channelTag = conversationTitle?.takeIf { it.isNotEmpty() }
            ?: subText?.takeIf { it.isNotEmpty() }
            ?: ""

        val messagesText = extractMessagingStyleText(extras)
        val textLines = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            ?.takeLast(4)
            ?.joinToString("\n")
            ?.takeIf { it.isNotEmpty() }
        val rawText = (
            messagesText
                ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
                ?: extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                ?: textLines
                ?: subText
                ?: ""
            ).take(600)

        val bestIntent = extractBestPendingIntent(notification)
        if (bestIntent != null) {
            cachePendingIntent(sbnKey = sbn.key, packageName = pkg, sender = sender, pi = bestIntent)
        }

        val contentHash = "$sender|$channelTag|$rawText".hashCode()
        synchronized(lastPostedHashByKey) {
            val prev = lastPostedHashByKey[sbn.key]
            if (prev == contentHash) {
                pendingDuplicates.incrementAndGet()
                scheduleDuplicateFlush()
                return
            }
            lastPostedHashByKey[sbn.key] = contentHash
        }

        val key = sbn.key
        val cat = notification.category
        val postTime = sbn.postTime
        val isSensitiveRedacted = isLikelySensitiveRedacted(notification, sender, rawText)
        val isDefaultSmsApp = isDefaultSmsPackage(applicationContext, pkg)
        val payloadSize = (sender.length + rawText.length) * 2
        val estimatedRam = (48 * 1024) + payloadSize

        scope.launch {
            val decision = repository.evaluateIncomingNotification(
                sbnKey = key,
                packageName = pkg,
                sender = sender,
                preview = rawText.ifBlank {
                    if (isSensitiveRedacted) "Protected sensitive alert" else "New alert"
                },
                category = cat,
                timestampMs = postTime,
                isSensitiveRedacted = isSensitiveRedacted,
                isDefaultSmsApp = isDefaultSmsApp,
                channelTag = channelTag,
                payloadBytes = payloadSize,
                bitmapBytes = 0,
                estimatedRamBytes = estimatedRam,
                wakeWeight = 1,
                uidNetDeltaBytes = -1L,
            )

            if (bestIntent != null && decision.heldEventId > 0L) {
                synchronized(pendingIntentsByEventId) {
                    pendingIntentsByEventId[decision.heldEventId] = bestIntent
                }
            }

            when (decision.verdict) {
                FilterVerdict.ALLOW, FilterVerdict.EXCEPTION -> Unit
                FilterVerdict.HOLD -> cancelNotificationWithRetry(key)
                FilterVerdict.DISMISS -> {
                    removeCachedIntent(decision.heldEventId, key, pkg, sender)
                    cancelNotificationWithRetry(key)
                }
                FilterVerdict.BUNDLE -> {
                    cancelNotificationWithRetry(key)
                    if (decision.bundledCount >= 2 &&
                        DeviceIntegration.isPostNotificationsGranted(applicationContext)
                    ) {
                        postQuietDigestNotification(pkg, decision.appName, decision.bundledCount)
                    }
                }
            }
        }
    }

    private fun extractBestPendingIntent(notification: Notification): PendingIntent? {
        notification.contentIntent?.let { return it }
        notification.actions?.firstOrNull { it.actionIntent != null }?.actionIntent?.let { return it }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            notification.bubbleMetadata?.intent?.let { return it }
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun extractMessagingStyleText(extras: android.os.Bundle?): String? {
        extras ?: return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null
        val parcelables = extras.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return null
        val lines = parcelables.mapNotNull { item ->
            val bundle = item as? android.os.Bundle ?: return@mapNotNull null
            val msgText = bundle.getCharSequence("text")?.toString()?.trim().orEmpty()
            if (msgText.isEmpty()) return@mapNotNull null
            val senderName = bundle.getCharSequence("sender")?.toString()?.trim()
            if (!senderName.isNullOrEmpty()) "$senderName: $msgText" else msgText
        }
        return lines.takeLast(3).joinToString("\n").takeIf { it.isNotBlank() }
    }

    private fun isLikelySensitiveRedacted(
        notification: Notification,
        title: String,
        rawText: String,
    ): Boolean {
        val combined = "$title $rawText".lowercase(Locale.US)
        if (combined.contains("sensitive notification") ||
            combined.contains("content hidden") ||
            combined.contains("hidden content") ||
            combined.contains("protected content")
        ) {
            return true
        }
        val isAndroid15Plus = Build.VERSION.SDK_INT >= 35
        val isMessageOrSystem = notification.category == Notification.CATEGORY_MESSAGE ||
            notification.category == Notification.CATEGORY_EMAIL ||
            notification.category == Notification.CATEGORY_SYSTEM
        return isAndroid15Plus &&
            rawText.isBlank() &&
            isMessageOrSystem &&
            notification.visibility == Notification.VISIBILITY_PRIVATE
    }

    private fun isDefaultSmsPackage(context: Context, packageName: String): Boolean {
        val now = System.currentTimeMillis()
        val cached = cachedDefaultSmsPkg
        val defaultPkg = if (cached != null && now < defaultSmsCacheExpiresAtMs) {
            cached
        } else {
            runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull().also {
                cachedDefaultSmsPkg = it
                defaultSmsCacheExpiresAtMs = now + 5L * 60_000L
            }
        }
        return defaultPkg == packageName
    }

    override fun onNotificationRemoved(
        sbn: StatusBarNotification?,
        rankingMap: RankingMap?,
        reason: Int,
    ) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        synchronized(lastPostedHashByKey) { lastPostedHashByKey.remove(sbn.key) }
        val canceledByUs = synchronized(recentlyCanceledKeys) { recentlyCanceledKeys.remove(sbn.key) != null }
        if (canceledByUs) return

        scope.launch {
            when (reason) {
                REASON_CLICK -> repository.recordUserSignal(pkg, openedDelta = 1)
                REASON_CANCEL -> repository.recordUserSignal(pkg, dismissedDelta = 1)
                REASON_TIMEOUT -> repository.recordUserSignal(pkg, ignoredDelta = 1)
            }
        }
    }

    private fun scheduleDuplicateFlush() {
        if (!flushScheduled.compareAndSet(false, true)) return
        scope.launch {
            delay(6_000L)
            flushPendingDuplicates()
        }
    }

    private suspend fun flushPendingDuplicates() {
        flushScheduled.set(false)
        val delta = pendingDuplicates.getAndSet(0)
        if (delta <= 0) return
        repository.preferences.incrementDuplicatesSuppressed(delta)
    }

    private suspend fun cancelNotificationWithRetry(key: String) {
        val now = System.currentTimeMillis()
        val recentlyAttempted = synchronized(recentlyCanceledKeys) {
            val prev = recentlyCanceledKeys[key]
            recentlyCanceledKeys[key] = now
            prev != null && (now - prev) < 300L
        }
        runCatching { cancelNotification(key) }
        if (recentlyAttempted) return
        delay(180L)
        // Throttle full activeNotifications Binder IPC scans to protect battery during notification bursts
        val checkNow = System.currentTimeMillis()
        if (checkNow - lastActiveScanAtMs < 1_500L) return
        lastActiveScanAtMs = checkNow
        val stillActive = runCatching {
            activeNotifications?.any { it.key == key } == true
        }.getOrDefault(false)
        if (stillActive) {
            synchronized(recentlyCanceledKeys) { recentlyCanceledKeys[key] = checkNow }
            runCatching { cancelNotification(key) }
        }
    }

    private fun postQuietDigestNotification(pkg: String, appName: String, count: Int) {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            pkg.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(this, DeviceIntegration.DIGEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_noticap_stat)
            .setContentTitle("$appName · $count held alerts")
            .setContentText("Tap to review quietly in NotiCap")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(pkg.hashCode(), notif)
        }
    }

    override fun onDestroy() {
        val remaining = pendingDuplicates.getAndSet(0)
        if (remaining > 0) {
            // Use an independent scope so scope.cancel() below does not abort the final flush write
            val prefs = repository.preferences
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { prefs.incrementDuplicatesSuppressed(remaining) }
            }
        }
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        private const val TAG = "NotiCapListener"
        const val EXTRA_HEALTH_PROBE = "com.noticap_re.nipkilabs.NOTICAP_HEALTH_PROBE"
        const val EXTRA_HEALTH_SENT_AT_MS = "com.noticap_re.nipkilabs.NOTICAP_HEALTH_SENT_AT_MS"
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val pendingIntentsBySbnKey = object : LinkedHashMap<String, PendingIntent>(180, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PendingIntent>?): Boolean =
                size > 160
        }
        private val pendingIntentsByThread = object : LinkedHashMap<String, PendingIntent>(180, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PendingIntent>?): Boolean =
                size > 160
        }
        private val pendingIntentsByEventId = object : LinkedHashMap<Long, PendingIntent>(180, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, PendingIntent>?): Boolean =
                size > 160
        }
        private val lastPostedHashByKey = object : LinkedHashMap<String, Int>(180, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Int>?): Boolean =
                size > 160
        }
        private val recentlyCanceledKeys = object : LinkedHashMap<String, Long>(140, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean =
                size > 120
        }

        private fun threadKey(packageName: String, sender: String): String =
            "${packageName.trim()}|${sender.trim()}"

        private fun cachePendingIntent(sbnKey: String, packageName: String, sender: String, pi: PendingIntent) {
            synchronized(pendingIntentsBySbnKey) { pendingIntentsBySbnKey[sbnKey] = pi }
            synchronized(pendingIntentsByThread) { pendingIntentsByThread[threadKey(packageName, sender)] = pi }
        }

        fun getCachedIntent(
            eventId: Long? = null,
            sbnKey: String = "",
            packageName: String = "",
            sender: String = "",
        ): PendingIntent? {
            if (eventId != null && eventId > 0L) {
                synchronized(pendingIntentsByEventId) { pendingIntentsByEventId[eventId] }?.let { return it }
            }
            if (sbnKey.isNotBlank()) {
                synchronized(pendingIntentsBySbnKey) { pendingIntentsBySbnKey[sbnKey] }?.let { return it }
            }
            if (packageName.isNotBlank() && sender.isNotBlank()) {
                synchronized(pendingIntentsByThread) {
                    pendingIntentsByThread[threadKey(packageName, sender)]
                }?.let { return it }
            }
            return null
        }

        fun removeCachedIntent(
            eventId: Long? = null,
            sbnKey: String = "",
            packageName: String = "",
            sender: String = "",
        ) {
            if (eventId != null && eventId > 0L) {
                synchronized(pendingIntentsByEventId) { pendingIntentsByEventId.remove(eventId) }
            }
            if (sbnKey.isNotBlank()) {
                synchronized(pendingIntentsBySbnKey) { pendingIntentsBySbnKey.remove(sbnKey) }
            }
            if (packageName.isNotBlank() && sender.isNotBlank()) {
                synchronized(pendingIntentsByThread) {
                    pendingIntentsByThread.remove(threadKey(packageName, sender))
                }
            }
        }

        fun requestServiceRebind(context: Context): Boolean {
            val component = ComponentName(context, NotiCapListenerService::class.java)
            runCatching {
                val pm = context.packageManager
                if (pm.getComponentEnabledSetting(component) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    requestRebind(component)
                    true
                }.getOrDefault(false)
            } else {
                false
            }
        }

        fun forceRestartListener(context: Context): Boolean {
            val appCtx = context.applicationContext
            val component = ComponentName(appCtx, NotiCapListenerService::class.java)
            val toggled = runCatching {
                val pm = appCtx.packageManager
                pm.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
                pm.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
                true
            }.getOrDefault(false)
            val rebound = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    requestRebind(component)
                    true
                }.getOrDefault(false)
            } else {
                false
            }
            return toggled || rebound
        }
    }
}
