package com.noticap_re.nipkilabs.data.db

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.noticap_re.nipkilabs.data.AppCategory
import com.noticap_re.nipkilabs.data.AppMode
import com.noticap_re.nipkilabs.data.CapPreset
import com.noticap_re.nipkilabs.data.CapPreviewSummary
import com.noticap_re.nipkilabs.data.ConfidenceLevel
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.OverflowAction
import com.noticap_re.nipkilabs.data.SmartProtectionProfiles
import com.noticap_re.nipkilabs.data.SuggestionState
import com.noticap_re.nipkilabs.data.UserPreset
import com.noticap_re.nipkilabs.ui.theme.DesignTheme
import com.noticap_re.nipkilabs.ui.theme.ThemeMode
import com.noticap_re.nipkilabs.util.FocusAndStreakManager
import com.noticap_re.nipkilabs.util.SmartRuleEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class FilterVerdict {
    ALLOW,
    EXCEPTION,
    HOLD,
    BUNDLE,
    DISMISS,
}

data class DecisionResult(
    val verdict: FilterVerdict,
    val exceptionReason: String? = null,
    val holdReason: String? = null,
    val appName: String,
    val bundledCount: Int = 1,
    val heldEventId: Long = 0L,
)

class NotiCapRepository(private val context: Context) {

    private val db = NotiCapDatabase.getInstance(context)
    val dao: NotiCapDao = db.notiCapDao()
    val preferences = NotiCapPreferences(context)

    val rulesFlow: Flow<List<AppRuleEntity>> = dao.observeAllRules()
    val heldEventsFlow: Flow<List<NotificationEventEntity>> = dao.observeHeldEvents()
    val heldCountFlow: Flow<Int> = dao.observeHeldCount()
    val channelCapsFlow: Flow<List<ChannelCapEntity>> = dao.observeAllChannelCaps()

    private val otpRegex = Regex("\\b\\d{4,8}\\b")
    private val bankOtpKeywords = listOf(
        "otp", "one-time", "one time", "verification code", "verification", "security code",
        "passcode", "login code", "signin code", "sign-in code", "confirm code", "pin is",
        "debited", "credited", "transaction", "bank alert", "2fa", "auth code",
        "wire transfer", "card ending", "withdrawal", "payment received", "fraud alert",
        "delivery pin", "doorstep", "arriving now", "has arrived", "flight gate", "boarding",
        "emergency", "amber alert", "prescription ready",
    )
    private val authenticatorKeywords = listOf(
        "authenticator", "authy", "duo", "okta", "bitwarden", "1password",
        "lastpass", "keepass", "ente.auth", "aegis", "totp",
    )
    private val lastBurstKeyAtMs = mutableMapOf<String, Long>()

    private val palettePool = listOf(
        0xFF1E9E56L, 0xFFD63E7AL, 0xFFD93025L, 0xFFC53929L,
        0xFF1E88E5L, 0xFFC9A600L, 0xFF1867C0L, 0xFFE06620L,
        0xFF6B42C7L, 0xFF0F6B7EL,
    )

    suspend fun syncInstalledApps() = withContext(Dispatchers.IO) {
        val prefs = preferences.getOnce()
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val now = System.currentTimeMillis()
        val discovered = resolved
            .mapNotNull { it.activityInfo?.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .map { info ->
                val label = pm.getApplicationLabel(info).toString().ifBlank { info.packageName }
                val inferred = inferCategoryAndDefaults(info.packageName, label, prefs.globalDefaultLimit, prefs.globalDefaultWindow)
                AppRuleEntity(
                    packageName = info.packageName,
                    appName = label,
                    categoryName = inferred.category.name,
                    iconKey = inferred.iconKey,
                    colorArgb = palettePool[abs(info.packageName.hashCode()) % palettePool.size],
                    modeName = inferred.mode.name,
                    limitCount = inferred.limit,
                    windowName = inferred.window.name,
                    overflowActionName = OverflowAction.HOLD.name,
                    vipContactsCsv = "",
                    priorityKeywordsCsv = inferred.keywordsCsv,
                    quietEnabled = false,
                    quietStartHour = 22,
                    quietEndHour = 7,
                    alwaysAllowAll = inferred.alwaysAllow,
                    openedCount = 0,
                    dismissedCount = 0,
                    ignoredCount = 0,
                    peakHourBucket = "—",
                    firstSeenMs = now,
                    suggestedLimit = inferred.limit,
                    confidenceName = ConfidenceLevel.LOW.name,
                    suggestionReason = "Gathering signals on this device",
                    suggestionStateName = SuggestionState.PENDING.name,
                    updatedAtMs = now,
                )
            }

        if (discovered.isNotEmpty()) {
            dao.insertRulesIfMissing(discovered)
        }

        // Auto-purge unpinned held items when user configured autoPurgeDays > 0
        if (prefs.autoPurgeDays > 0) {
            val purgeCutoff = now - prefs.autoPurgeDays.toLong() * 24L * 60L * 60L * 1000L
            dao.autoPurgeUnpinnedHeldOlderThan(purgeCutoff)
        }

        // Retain non-inbox history for 30 days on device
        dao.pruneOldEvents(now - 30L * 24L * 60L * 60L * 1000L)
    }

    suspend fun evaluateIncomingNotification(
        sbnKey: String,
        packageName: String,
        sender: String,
        preview: String,
        category: String?,
        timestampMs: Long = System.currentTimeMillis(),
        forceExceptionReason: String? = null,
        isSensitiveRedacted: Boolean = false,
        isDefaultSmsApp: Boolean = false,
        channelTag: String = "",
        payloadBytes: Int = (sender.length + preview.length) * 2,
        bitmapBytes: Int = 0,
        estimatedRamBytes: Int = (48 * 1024) + (sender.length + preview.length) * 2,
        wakeWeight: Int = 1,
        uidNetDeltaBytes: Long = -1L,
    ): DecisionResult = withContext(Dispatchers.IO) {
        capMutex.withLock {
            val prefs = preferences.getOnce()
            val rule = ensureRuleExists(packageName, prefs.globalDefaultLimit, prefs.globalDefaultWindow)
            val combinedText = "$sender $preview".lowercase(Locale.getDefault())
            val isAuthPkg = isAuthenticatorPackage(packageName, rule.appName)
            val normalizedChannel = channelTag.trim()

            // Auto-expire temporary pass if past its deadline
            val inTempPass = rule.tempPassUntilMs > timestampMs
            if (rule.tempPassUntilMs in 1L..timestampMs) {
                dao.setTempPass(packageName, 0L, timestampMs)
            }

            // Per-chat / per-channel cap matching
            val channelCaps = dao.getChannelCapsForApp(packageName)
            val matchedChannelCap = channelCaps.firstOrNull { cap ->
                val capKey = cap.channelName.trim()
                capKey.isNotEmpty() && listOf(normalizedChannel, sender).any { tag ->
                    tag.isNotBlank() && (tag.equals(capKey, ignoreCase = true) || tag.contains(capKey, ignoreCase = true))
                }
            }

            // Repeat breakthrough: 3+ alerts from the same sender within 10 minutes
            // (suppressed if a specific per-chat/group cap explicitly targets this chat)
            val repeatBreakthroughApplies = prefs.repeatBreakthroughEnabled &&
                rule.repeatBreakthroughEnabled &&
                matchedChannelCap == null &&
                sender.isNotBlank() &&
                !sender.equals(rule.appName, ignoreCase = true) &&
                !sender.equals("Notification", ignoreCase = true) &&
                dao.countRecentEventsForSender(packageName, sender, timestampMs - 10L * 60_000L) >= 2

            val profiles = prefs.smartProfiles
            val isMediaPkg = SmartRuleEngine.isMediaApp(packageName, rule.appName)
            val isNavPkg = SmartRuleEngine.isNavigationOrLiveApp(packageName, rule.appName)
            val explicitlyMuted = !rule.alwaysAllowAll &&
                rule.modeName == AppMode.MANUAL.name &&
                rule.limitCount == 0
            val isPromoNoise = profiles.autoCapNoisyCategories &&
                SmartRuleEngine.isPromoNoiseNotification(category, combinedText)
            val isLiveTransitText = profiles.protectLiveActivities &&
                !explicitlyMuted &&
                SmartRuleEngine.isLiveDeliveryOrTransitText(combinedText)
            val isOtpMatch = isSensitiveRedacted ||
                SmartRuleEngine.isOtpOrBankingText(combinedText) ||
                (isDefaultSmsApp && (
                    otpRegex.containsMatchIn(combinedText) ||
                        bankOtpKeywords.any { combinedText.contains(it) } ||
                        preview.isBlank() ||
                        preview == "New alert"
                    ))
            val isOtpOrRedacted = profiles.protectOtpBanking && isOtpMatch
            if (isOtpOrRedacted) {
                val todayKey = StoredPreferences.todayKey(timestampMs)
                preferences.update { ed ->
                    ed.setEngineCounters(
                        dateKey = todayKey,
                        dup = prefs.duplicatesSuppressedToday,
                        bursts = prefs.burstsCoalescedToday,
                        otp = prefs.otpFailOpensToday + 1,
                    )
                }
            }

            // Enhanced capping core: 3-second sender/channel burst coalescer
            val burstKey = "$packageName|${normalizedChannel.ifBlank { sender }}".lowercase(Locale.US)
            val prevBurstTs = lastBurstKeyAtMs[burstKey]
            val isBurstStorm = prevBurstTs != null && (timestampMs - prevBurstTs) in 1L..3_000L
            lastBurstKeyAtMs[burstKey] = timestampMs

            val vipList = splitCsv(rule.vipContactsCsv)
            val keywordList = splitCsv(rule.priorityKeywordsCsv)
            val isLiveCategory = category == Notification.CATEGORY_NAVIGATION ||
                category == Notification.CATEGORY_PROGRESS ||
                category == Notification.CATEGORY_LOCATION_SHARING ||
                category == Notification.CATEGORY_SERVICE ||
                category == Notification.CATEGORY_STATUS ||
                category == Notification.CATEGORY_SYSTEM ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && category == Notification.CATEGORY_STOPWATCH) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && category == Notification.CATEGORY_WORKOUT)

            val exceptionReason: String? = when {
                forceExceptionReason != null -> forceExceptionReason
                profiles.protectCallsAlarms && category == Notification.CATEGORY_CALL -> "Incoming call"
                profiles.protectCallsAlarms && category == Notification.CATEGORY_ALARM -> "Alarm"
                profiles.protectCallsAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    category == Notification.CATEGORY_MISSED_CALL -> "Missed call"
                profiles.protectMediaPlayback && (category == Notification.CATEGORY_TRANSPORT || (isMediaPkg && !isPromoNoise)) ->
                    "Media / music playback shield"
                profiles.protectLiveActivities && (isLiveCategory || (isNavPkg && !explicitlyMuted && !isPromoNoise) || isLiveTransitText) ->
                    "Navigation / live activity shield"
                profiles.protectOtpBanking && isSensitiveRedacted -> "Protected sensitive / OTP alert"
                profiles.protectOtpBanking && isAuthPkg -> "Authenticator always allowed"
                rule.alwaysAllowAll && !isPromoNoise -> "Always allowed"
                inTempPass -> "Temporary Pass active"
                vipList.any { sender.equals(it, ignoreCase = true) || sender.contains(it, ignoreCase = true) } -> "VIP contact"
                keywordList.any { combinedText.contains(it.lowercase(Locale.getDefault())) } -> "Priority keyword"
                profiles.protectOtpBanking && SmartRuleEngine.isOtpOrBankingText(combinedText) -> "OTP / Banking"
                profiles.protectOtpBanking && isDefaultSmsApp && (
                    otpRegex.containsMatchIn(combinedText) ||
                        bankOtpKeywords.any { combinedText.contains(it) } ||
                        preview.isBlank() ||
                        preview == "New alert"
                    ) -> "SMS / OTP protection"
                profiles.protectCallsAlarms &&
                    (category == Notification.CATEGORY_MESSAGE || category == Notification.CATEGORY_SOCIAL) &&
                    (combinedText.contains("incoming call") || combinedText.contains("missed call")) -> "Incoming call"
                repeatBreakthroughApplies && !isPromoNoise -> "Repeat breakthrough (3+ in 10m)"
                !prefs.masterEnabled -> "NotiCap paused"
                else -> null
            }

            val appMode = AppMode.entries.firstOrNull { it.name == rule.modeName } ?: AppMode.MANUAL
            val appWindow = LimitWindow.entries.firstOrNull { it.name == rule.windowName } ?: LimitWindow.DAY
            val overflow = OverflowAction.entries.firstOrNull { it.name == rule.overflowActionName } ?: OverflowAction.HOLD

            val nowCal = Calendar.getInstance().apply { timeInMillis = timestampMs }
            val hour = nowCal.get(Calendar.HOUR_OF_DAY)
            val inQuiet = rule.quietEnabled && isHourInQuiet(hour, rule.quietStartHour, rule.quietEndHour)
            val inManualFocus = prefs.focusEndTimeMs > timestampMs
            val activeRecurring = FocusAndStreakManager.activeRecurringSchedule(prefs.recurringFocusSchedules, timestampMs)
            val inFocus = inManualFocus || activeRecurring != null

            val withinCap: Boolean
            val resolvedReasonIfHeld: String
            val formattedTime = formatClockTime(timestampMs)

            if (matchedChannelCap != null) {
                val chanMode = AppMode.entries.firstOrNull { it.name == matchedChannelCap.modeName } ?: AppMode.MANUAL
                val chanWindow = LimitWindow.entries.firstOrNull { it.name == matchedChannelCap.windowName } ?: LimitWindow.DAY
                val chanWinStart = windowStartMillis(chanWindow, timestampMs)
                val matchKey = normalizedChannel.ifBlank { sender }
                val usedInChannel = if (matchKey.isNotBlank()) {
                    dao.countAllowedSinceForTarget(packageName, matchKey, chanWinStart)
                } else {
                    dao.countAllowedSince(packageName, chanWinStart)
                }
                withinCap = when (chanMode) {
                    AppMode.UNLIMITED -> true
                    AppMode.FIRST_THEN_HOLD -> usedInChannel < 1
                    AppMode.MANUAL, AppMode.AUTO -> usedInChannel < matchedChannelCap.limitCount
                }
                resolvedReasonIfHeld = when {
                    inManualFocus -> "Held because Focus Mode was active at $formattedTime"
                    activeRecurring != null -> "Held because scheduled Focus (${activeRecurring.label}) was active at $formattedTime"
                    inQuiet -> "Held because ${rule.appName} was in Quiet Hours (${rule.quietStartHour}:00–${rule.quietEndHour}:00) at $formattedTime"
                    chanMode == AppMode.FIRST_THEN_HOLD ->
                        "Held repeat from '${matchedChannelCap.channelName}' in ${rule.appName} (1st Only / ${chanWindow.shortLabel}) at $formattedTime"
                    else ->
                        "Held because '${matchedChannelCap.channelName}' in ${rule.appName} hit your ${matchedChannelCap.limitCount}/${chanWindow.shortLabel} chat cap at $formattedTime"
                }
            } else {
                val windowStart = windowStartMillis(appWindow, timestampMs)
                val targetKey = normalizedChannel.ifBlank { sender }
                val usedForMode = if (appMode == AppMode.FIRST_THEN_HOLD && targetKey.isNotBlank()) {
                    dao.countAllowedSinceForTarget(packageName, targetKey, windowStart)
                } else {
                    dao.countAllowedSince(packageName, windowStart)
                }
                withinCap = when (appMode) {
                    AppMode.UNLIMITED -> true
                    AppMode.FIRST_THEN_HOLD -> usedForMode < 1
                    AppMode.MANUAL, AppMode.AUTO -> usedForMode < rule.limitCount
                }
                resolvedReasonIfHeld = when {
                    inManualFocus -> "Held because Focus Mode was active at $formattedTime"
                    activeRecurring != null -> "Held because scheduled Focus (${activeRecurring.label}) was active at $formattedTime"
                    inQuiet -> "Held because ${rule.appName} was in Quiet Hours (${rule.quietStartHour}:00–${rule.quietEndHour}:00) at $formattedTime"
                    appMode == AppMode.FIRST_THEN_HOLD ->
                        "Held repeat from '${targetKey.ifBlank { rule.appName }}' after the 1st alert passed at $formattedTime"
                    else ->
                        "Held because ${rule.appName} hit your ${rule.limitCount}/${appWindow.shortLabel} cap at $formattedTime"
                }
            }

            val effectiveOverflow = if (overflow == OverflowAction.BUNDLE && !prefs.smartDigestEnabled) {
                OverflowAction.HOLD
            } else {
                overflow
            }
            val verdict = when {
                exceptionReason != null -> if (inFocus || !withinCap || inQuiet) FilterVerdict.EXCEPTION else FilterVerdict.ALLOW
                isPromoNoise && effectiveOverflow == OverflowAction.HOLD -> FilterVerdict.BUNDLE
                isPromoNoise -> verdictForOverflow(effectiveOverflow)
                inFocus -> verdictForOverflow(effectiveOverflow)
                inQuiet -> verdictForOverflow(effectiveOverflow)
                withinCap -> FilterVerdict.ALLOW
                isBurstStorm && effectiveOverflow == OverflowAction.HOLD -> FilterVerdict.HOLD
                else -> verdictForOverflow(effectiveOverflow)
            }
            val effectiveHoldReason = if (isPromoNoise && exceptionReason == null) {
                "Auto-bundled promo / marketing alert at $formattedTime"
            } else {
                resolvedReasonIfHeld
            }
            if (isBurstStorm && verdict != FilterVerdict.ALLOW && verdict != FilterVerdict.EXCEPTION) {
                val todayKey = StoredPreferences.todayKey(timestampMs)
                preferences.update { ed ->
                    ed.setEngineCounters(
                        dateKey = todayKey,
                        dup = prefs.duplicatesSuppressedToday,
                        bursts = prefs.burstsCoalescedToday + 1,
                        otp = prefs.otpFailOpensToday,
                    )
                }
            }

            when (verdict) {
                FilterVerdict.ALLOW, FilterVerdict.EXCEPTION -> {
                    val id = dao.insertEvent(
                        NotificationEventEntity(
                            sbnKey = sbnKey,
                            packageName = packageName,
                            appName = rule.appName,
                            sender = sender,
                            preview = preview,
                            timestampMs = timestampMs,
                            status = if (verdict == FilterVerdict.EXCEPTION) "EXCEPTION" else "ALLOWED",
                            exceptionReason = exceptionReason,
                            inHeldInbox = false,
                            channelTag = normalizedChannel,
                            payloadBytes = payloadBytes,
                            bitmapBytes = bitmapBytes,
                            estimatedRamBytes = estimatedRamBytes,
                            wakeWeight = wakeWeight,
                            uidNetDeltaBytes = uidNetDeltaBytes,
                        ),
                    )
                    DecisionResult(verdict, exceptionReason = exceptionReason, appName = rule.appName, heldEventId = id)
                }
                FilterVerdict.DISMISS -> {
                    val id = dao.insertEvent(
                        NotificationEventEntity(
                            sbnKey = sbnKey,
                            packageName = packageName,
                            appName = rule.appName,
                            sender = sender,
                            preview = preview,
                            timestampMs = timestampMs,
                            status = "DISMISSED",
                            inHeldInbox = false,
                            holdReason = effectiveHoldReason,
                            channelTag = normalizedChannel,
                            payloadBytes = payloadBytes,
                            bitmapBytes = bitmapBytes,
                            estimatedRamBytes = estimatedRamBytes,
                            wakeWeight = wakeWeight,
                            uidNetDeltaBytes = uidNetDeltaBytes,
                        ),
                    )
                    DecisionResult(FilterVerdict.DISMISS, holdReason = effectiveHoldReason, appName = rule.appName, heldEventId = id)
                }
                FilterVerdict.BUNDLE -> {
                    val existing = dao.getLatestHeldForApp(packageName)
                    if (existing != null && timestampMs - existing.timestampMs <= 6 * 60 * 60 * 1000L) {
                        val nextCount = existing.bundledCount + 1
                        dao.updateBundledHeldEvent(
                            id = existing.id,
                            sbnKey = sbnKey,
                            count = nextCount,
                            preview = "$nextCount bundled alerts · latest from $sender: $preview",
                            ts = timestampMs,
                            holdReason = effectiveHoldReason,
                            payloadDelta = payloadBytes,
                            bitmapDelta = bitmapBytes,
                            ramDelta = estimatedRamBytes,
                            wakeDelta = wakeWeight,
                            netDelta = uidNetDeltaBytes,
                        )
                        DecisionResult(
                            FilterVerdict.BUNDLE,
                            holdReason = effectiveHoldReason,
                            appName = rule.appName,
                            bundledCount = nextCount,
                            heldEventId = existing.id,
                        )
                    } else {
                        val id = dao.insertEvent(
                            NotificationEventEntity(
                                sbnKey = sbnKey,
                                packageName = packageName,
                                appName = rule.appName,
                                sender = sender,
                                preview = preview,
                                timestampMs = timestampMs,
                                status = "HELD",
                                bundledCount = 1,
                                inHeldInbox = true,
                                holdReason = effectiveHoldReason,
                                duplicateCount = 1,
                                duplicateTimestampsCsv = timestampMs.toString(),
                                channelTag = normalizedChannel,
                                payloadBytes = payloadBytes,
                                bitmapBytes = bitmapBytes,
                                estimatedRamBytes = estimatedRamBytes,
                                wakeWeight = wakeWeight,
                                uidNetDeltaBytes = uidNetDeltaBytes,
                            ),
                        )
                        DecisionResult(FilterVerdict.BUNDLE, holdReason = effectiveHoldReason, appName = rule.appName, bundledCount = 1, heldEventId = id)
                    }
                }
                FilterVerdict.HOLD -> {
                    // Duplicate collapsing within the same day for identical sender + preview
                    val dayStart = startOfTodayMillis(timestampMs)
                    val collapsible = dao.findCollapsibleHeldEvent(packageName, sender, preview, dayStart)
                    if (collapsible != null && sender.isNotBlank() && preview.isNotBlank()) {
                        val existingTs = collapsible.duplicateTimestampsCsv
                            .split(',')
                            .mapNotNull { it.trim().toLongOrNull() }
                            .ifEmpty { listOf(collapsible.timestampMs) }
                        val updatedTs = (existingTs + timestampMs).takeLast(30)
                        val nextDupCount = collapsible.duplicateCount + 1
                        dao.incrementDuplicateHeldEvent(
                            id = collapsible.id,
                            sbnKey = sbnKey,
                            dupCount = nextDupCount,
                            timestampsCsv = updatedTs.joinToString(","),
                            ts = timestampMs,
                            holdReason = effectiveHoldReason,
                            payloadDelta = payloadBytes,
                            bitmapDelta = bitmapBytes,
                            ramDelta = estimatedRamBytes,
                            wakeDelta = wakeWeight,
                            netDelta = uidNetDeltaBytes,
                        )
                        DecisionResult(
                            FilterVerdict.HOLD,
                            holdReason = effectiveHoldReason,
                            appName = rule.appName,
                            bundledCount = nextDupCount,
                            heldEventId = collapsible.id,
                        )
                    } else {
                        val id = dao.insertEvent(
                            NotificationEventEntity(
                                sbnKey = sbnKey,
                                packageName = packageName,
                                appName = rule.appName,
                                sender = sender,
                                preview = preview,
                                timestampMs = timestampMs,
                                status = "HELD",
                                bundledCount = 1,
                                inHeldInbox = true,
                                holdReason = effectiveHoldReason,
                                duplicateCount = 1,
                                duplicateTimestampsCsv = timestampMs.toString(),
                                channelTag = normalizedChannel,
                                payloadBytes = payloadBytes,
                                bitmapBytes = bitmapBytes,
                                estimatedRamBytes = estimatedRamBytes,
                                wakeWeight = wakeWeight,
                                uidNetDeltaBytes = uidNetDeltaBytes,
                            ),
                        )
                        DecisionResult(
                            FilterVerdict.HOLD,
                            holdReason = effectiveHoldReason,
                            appName = rule.appName,
                            bundledCount = 1,
                            heldEventId = id,
                        )
                    }
                }
            }
        }
    }

    suspend fun computeCapPreview(
        packageName: String,
        mode: AppMode,
        limit: Int,
        window: LimitWindow,
        nowMs: Long = System.currentTimeMillis(),
    ): CapPreviewSummary = withContext(Dispatchers.IO) {
        val sevenDaysAgo = nowMs - 7L * 24L * 60L * 60L * 1000L
        val events = dao.getEventsForAppSince(packageName, sevenDaysAgo)
            .sortedBy { it.timestampMs }

        if (events.isEmpty()) {
            return@withContext CapPreviewSummary(
                hasHistory = false,
                yesterdayTotal = 0,
                yesterdayWouldHold = 0,
                sevenDayTotal = 0,
                sevenDayWouldHold = 0,
                headline = "No alerts recorded for this app yet — cap preview populates once alerts arrive.",
            )
        }

        val todayStart = startOfTodayMillis(nowMs)
        val yesterdayStart = todayStart - 24L * 60L * 60L * 1000L

        var yesterdayTotal = 0
        var yesterdayHeld = 0
        var sevenDayHeld = 0

        val windowMs = when (window) {
            LimitWindow.MINUTE -> 60_000L
            LimitWindow.HOUR -> 3_600_000L
            LimitWindow.DAY -> 24L * 3_600_000L
            LimitWindow.WEEK -> 7L * 24L * 3_600_000L
        }

        val allowedTimestamps = ArrayDeque<Long>()
        val firstPerTargetTimestamps = mutableMapOf<String, Long>()

        events.forEach { ev ->
            val inYesterday = ev.timestampMs in yesterdayStart until todayStart
            if (inYesterday) yesterdayTotal++

            while (allowedTimestamps.isNotEmpty() && ev.timestampMs - allowedTimestamps.first() > windowMs) {
                allowedTimestamps.removeFirst()
            }

            val allowed = when (mode) {
                AppMode.UNLIMITED -> true
                AppMode.FIRST_THEN_HOLD -> {
                    val target = ev.channelTag.ifBlank { ev.sender }.ifBlank { ev.packageName }.lowercase(Locale.getDefault())
                    val lastSeen = firstPerTargetTimestamps[target]
                    val canAllow = lastSeen == null || (ev.timestampMs - lastSeen > windowMs)
                    if (canAllow) {
                        firstPerTargetTimestamps[target] = ev.timestampMs
                    }
                    canAllow
                }
                AppMode.MANUAL, AppMode.AUTO -> {
                    if (allowedTimestamps.size < limit) {
                        allowedTimestamps.addLast(ev.timestampMs)
                        true
                    } else {
                        false
                    }
                }
            }

            if (!allowed) {
                sevenDayHeld++
                if (inYesterday) yesterdayHeld++
            }
        }

        val ruleLabel = when (mode) {
            AppMode.UNLIMITED -> "Unlimited"
            AppMode.FIRST_THEN_HOLD -> "1st Only / ${window.shortLabel}"
            AppMode.MANUAL, AppMode.AUTO -> "$limit/${window.shortLabel}"
        }
        val headline = if (yesterdayTotal > 0) {
            "At $ruleLabel, you would have held ~$yesterdayHeld of $yesterdayTotal alerts yesterday ($sevenDayHeld in last 7 days)."
        } else {
            val avgPerDay = (sevenDayHeld / 7.0).let { if (it > 0 && it < 1.0) 1 else it.toInt() }
            "At $ruleLabel, you would hold ~$avgPerDay/day based on ${events.size} alerts over the last 7 days."
        }

        CapPreviewSummary(
            hasHistory = true,
            yesterdayTotal = yesterdayTotal,
            yesterdayWouldHold = yesterdayHeld,
            sevenDayTotal = events.size,
            sevenDayWouldHold = sevenDayHeld,
            headline = headline,
        )
    }

    suspend fun grantTemporaryPass(packageName: String, untilMs: Long) = withContext(Dispatchers.IO) {
        dao.setTempPass(packageName, untilMs, System.currentTimeMillis())
    }

    suspend fun upsertChannelCap(
        id: Long = 0L,
        packageName: String,
        channelName: String,
        limitCount: Int,
        window: LimitWindow,
        mode: AppMode = AppMode.MANUAL,
    ) = withContext(Dispatchers.IO) {
        val clean = channelName.trim()
        if (clean.isEmpty()) return@withContext
        dao.upsertChannelCap(
            ChannelCapEntity(
                id = id,
                packageName = packageName,
                channelName = clean,
                limitCount = limitCount.coerceIn(0, 100),
                windowName = window.name,
                modeName = mode.name,
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteChannelCap(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteChannelCap(id)
    }

    suspend fun recordUserSignal(
        packageName: String,
        openedDelta: Int = 0,
        dismissedDelta: Int = 0,
        ignoredDelta: Int = 0,
    ) = withContext(Dispatchers.IO) {
        signalMutex.withLock {
            val prefs = preferences.getOnce()
            val rule = dao.getRule(packageName) ?: return@withLock
            val updated = recomputeAutoRule(
                rule.copy(
                    openedCount = (rule.openedCount + openedDelta).coerceAtLeast(0),
                    dismissedCount = (rule.dismissedCount + dismissedDelta).coerceAtLeast(0),
                    ignoredCount = (rule.ignoredCount + ignoredDelta).coerceAtLeast(0),
                    peakHourBucket = currentHourBucketLabel(),
                    updatedAtMs = System.currentTimeMillis(),
                ),
                autoLearningEnabled = true,
                learningPeriodDays = 7,
            )
            dao.updateRule(updated)
        }
    }

    suspend fun getExactHeldCountToday(nowMs: Long = System.currentTimeMillis()): Int =
        withContext(Dispatchers.IO) { dao.getHeldCountSinceOnce(startOfTodayMillis(nowMs)) }

    suspend fun getExactAllowedCountToday(nowMs: Long = System.currentTimeMillis()): Int =
        withContext(Dispatchers.IO) { dao.getAllowedCountSinceOnce(startOfTodayMillis(nowMs)) }

    suspend fun getExactHeldCountThisWeek(nowMs: Long = System.currentTimeMillis()): Int =
        withContext(Dispatchers.IO) { dao.getHeldCountSinceOnce(windowStartMillis(LimitWindow.WEEK, nowMs)) }

    suspend fun getExactAllowedCountThisWeek(nowMs: Long = System.currentTimeMillis()): Int =
        withContext(Dispatchers.IO) { dao.getAllowedCountSinceOnce(windowStartMillis(LimitWindow.WEEK, nowMs)) }

    suspend fun applyCapPreset(preset: CapPreset): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val profiles = preferences.getOnce().smartProfiles
        val rules = dao.getAllRulesOnce()
        val updated = rules.map { rule ->
            val category = SmartRuleEngine.inferCategory(rule.packageName, rule.appName)
            val isAuth = isAuthenticatorPackage(rule.packageName, rule.appName)
            val autoShield = (profiles.protectOtpBanking && (category == AppCategory.BANKING || isAuth)) ||
                (profiles.protectMediaPlayback && category == AppCategory.MEDIA) ||
                (profiles.protectLiveActivities && category == AppCategory.NAVIGATION)

            if (autoShield) {
                rule.copy(
                    categoryName = category.name,
                    modeName = AppMode.UNLIMITED.name,
                    alwaysAllowAll = true,
                    updatedAtMs = now,
                )
            } else {
                val (mode, limit, window) = when (preset) {
                    CapPreset.WORK -> when (category) {
                        AppCategory.MESSAGING -> Triple(AppMode.MANUAL, 8, LimitWindow.DAY)
                        AppCategory.EMAIL -> Triple(AppMode.MANUAL, 8, LimitWindow.DAY)
                        AppCategory.SOCIAL -> Triple(AppMode.MANUAL, 2, LimitWindow.DAY)
                        AppCategory.VIDEO -> Triple(AppMode.MANUAL, 2, LimitWindow.DAY)
                        AppCategory.SHOPPING -> Triple(AppMode.MANUAL, 1, LimitWindow.DAY)
                        AppCategory.GAME -> Triple(AppMode.MANUAL, 1, LimitWindow.WEEK)
                        AppCategory.MEDIA, AppCategory.NAVIGATION, AppCategory.BANKING ->
                            Triple(AppMode.UNLIMITED, 20, LimitWindow.DAY)
                    }
                    CapPreset.STUDENT -> when (category) {
                        AppCategory.MESSAGING -> Triple(AppMode.MANUAL, 5, LimitWindow.DAY)
                        AppCategory.EMAIL -> Triple(AppMode.MANUAL, 6, LimitWindow.DAY)
                        AppCategory.SOCIAL -> Triple(AppMode.MANUAL, 1, LimitWindow.DAY)
                        AppCategory.VIDEO -> Triple(AppMode.MANUAL, 1, LimitWindow.DAY)
                        AppCategory.SHOPPING -> Triple(AppMode.MANUAL, 1, LimitWindow.DAY)
                        AppCategory.GAME -> Triple(AppMode.MANUAL, 1, LimitWindow.WEEK)
                        AppCategory.MEDIA, AppCategory.NAVIGATION, AppCategory.BANKING ->
                            Triple(AppMode.UNLIMITED, 20, LimitWindow.DAY)
                    }
                    CapPreset.MINIMAL -> when (category) {
                        AppCategory.MESSAGING -> Triple(AppMode.MANUAL, 3, LimitWindow.DAY)
                        AppCategory.EMAIL -> Triple(AppMode.MANUAL, 3, LimitWindow.DAY)
                        AppCategory.SOCIAL -> Triple(AppMode.MANUAL, 1, LimitWindow.DAY)
                        AppCategory.VIDEO -> Triple(AppMode.MANUAL, 1, LimitWindow.DAY)
                        AppCategory.SHOPPING -> Triple(AppMode.MANUAL, 1, LimitWindow.DAY)
                        AppCategory.GAME -> Triple(AppMode.MANUAL, 1, LimitWindow.WEEK)
                        AppCategory.MEDIA, AppCategory.NAVIGATION, AppCategory.BANKING ->
                            Triple(AppMode.UNLIMITED, 20, LimitWindow.DAY)
                    }
                }
                rule.copy(
                    categoryName = category.name,
                    modeName = mode.name,
                    limitCount = limit,
                    windowName = window.name,
                    overflowActionName = OverflowAction.HOLD.name,
                    updatedAtMs = now,
                )
            }
        }
        val (defLimit, defWin) = when (preset) {
            CapPreset.WORK -> 3 to LimitWindow.DAY
            CapPreset.STUDENT -> 2 to LimitWindow.DAY
            CapPreset.MINIMAL -> 1 to LimitWindow.DAY
        }
        preferences.update {
            it.setActivePreset(preset)
            it.setActiveUserPresetId(null)
            it.setGlobalDefault(defLimit, defWin)
        }
        if (updated.isNotEmpty()) {
            dao.upsertRules(updated)
        }
        updated.size
    }

    suspend fun applyUserPreset(preset: UserPreset): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val profiles = preset.smartProfiles
        val rules = dao.getAllRulesOnce()
        val updated = rules.map { rule ->
            val category = SmartRuleEngine.inferCategory(rule.packageName, rule.appName)
            val isAuth = isAuthenticatorPackage(rule.packageName, rule.appName)
            val autoShield = (profiles.protectOtpBanking && (category == AppCategory.BANKING || isAuth)) ||
                (profiles.protectMediaPlayback && category == AppCategory.MEDIA) ||
                (profiles.protectLiveActivities && category == AppCategory.NAVIGATION)

            if (autoShield) {
                rule.copy(
                    categoryName = category.name,
                    modeName = AppMode.UNLIMITED.name,
                    alwaysAllowAll = true,
                    updatedAtMs = now,
                )
            } else {
                val (limit, window) = when (category) {
                    AppCategory.MESSAGING -> preset.messagingLimit to LimitWindow.DAY
                    AppCategory.EMAIL -> preset.emailLimit to LimitWindow.DAY
                    AppCategory.SOCIAL -> preset.socialLimit to LimitWindow.DAY
                    AppCategory.VIDEO -> preset.videoLimit to LimitWindow.DAY
                    AppCategory.SHOPPING -> preset.shoppingLimit to LimitWindow.DAY
                    AppCategory.GAME -> preset.gameLimitPerWeek to LimitWindow.WEEK
                    AppCategory.MEDIA, AppCategory.NAVIGATION, AppCategory.BANKING -> 20 to LimitWindow.DAY
                }
                rule.copy(
                    categoryName = category.name,
                    modeName = AppMode.MANUAL.name,
                    limitCount = limit.coerceIn(0, 50),
                    windowName = window.name,
                    overflowActionName = OverflowAction.HOLD.name,
                    alwaysAllowAll = false,
                    updatedAtMs = now,
                )
            }
        }
        preferences.update {
            it.setActivePreset(null)
            it.setActiveUserPresetId(preset.id)
            it.setSmartProfiles(profiles)
            it.setGlobalDefault(preset.globalDefaultLimit.coerceIn(0, 50), preset.globalDefaultWindow)
        }
        if (updated.isNotEmpty()) {
            dao.upsertRules(updated)
        }
        updated.size
    }

    /**
     * Re-evaluates installed apps against SmartProtectionProfiles so music, podcast,
     * navigation, timer, and banking apps are shielded automatically without per-app editing.
     */
    suspend fun applySmartProfilesToInstalledApps(profiles: SmartProtectionProfiles): Int =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val rules = dao.getAllRulesOnce()
            val changed = mutableListOf<AppRuleEntity>()
            rules.forEach { rule ->
                val cat = SmartRuleEngine.inferCategory(rule.packageName, rule.appName)
                val shouldShield = (profiles.protectMediaPlayback && cat == AppCategory.MEDIA) ||
                    (profiles.protectLiveActivities && cat == AppCategory.NAVIGATION) ||
                    (profiles.protectOtpBanking && cat == AppCategory.BANKING)
                if (shouldShield && (!rule.alwaysAllowAll || rule.modeName != AppMode.UNLIMITED.name || rule.categoryName != cat.name)) {
                    changed.add(
                        rule.copy(
                            categoryName = cat.name,
                            modeName = AppMode.UNLIMITED.name,
                            alwaysAllowAll = true,
                            updatedAtMs = now,
                        ),
                    )
                } else if (rule.categoryName != cat.name && (cat == AppCategory.MEDIA || cat == AppCategory.NAVIGATION)) {
                    changed.add(rule.copy(categoryName = cat.name, updatedAtMs = now))
                }
            }
            if (changed.isNotEmpty()) {
                dao.upsertRules(changed)
            }
            changed.size
        }

    private fun isAuthenticatorPackage(pkg: String, appName: String): Boolean =
        SmartRuleEngine.isAuthenticatorApp(pkg, appName)

    suspend fun recomputeAutoRule(
        rule: AppRuleEntity,
        autoLearningEnabled: Boolean,
        learningPeriodDays: Int,
    ): AppRuleEntity {
        val total = rule.openedCount + rule.dismissedCount + rule.ignoredCount
        val openRate = if (total == 0) 0.5f else rule.openedCount.toFloat() / total.toFloat()
        val dismissRate = if (total == 0) 0f else rule.dismissedCount.toFloat() / total.toFloat()

        val rawSuggested = when {
            openRate >= 0.7f -> (rule.limitCount + 3).coerceAtMost(20)
            openRate >= 0.45f -> (rule.limitCount + 1).coerceAtMost(20)
            dismissRate >= 0.5f -> (rule.limitCount - 2).coerceAtLeast(1)
            else -> (rule.limitCount - 1).coerceAtLeast(1)
        }.coerceIn(1, 20)

        val confidence = when {
            total >= 14 -> ConfidenceLevel.HIGH
            total >= 6 -> ConfidenceLevel.MEDIUM
            else -> ConfidenceLevel.LOW
        }
        val daysElapsed = ((System.currentTimeMillis() - rule.firstSeenMs) / (24L * 60L * 60L * 1000L))
            .toInt()
            .coerceAtLeast(0)
        val reason = if (total == 0) {
            "Gathering signals — day $daysElapsed of $learningPeriodDays"
        } else {
            "You opened ${rule.openedCount} of $total ${rule.appName} alerts"
        }
        val mode = AppMode.entries.firstOrNull { it.name == rule.modeName } ?: AppMode.MANUAL
        val canAutoApply = autoLearningEnabled && mode == AppMode.AUTO && daysElapsed >= learningPeriodDays

        return rule.copy(
            limitCount = if (canAutoApply) rawSuggested else rule.limitCount,
            suggestedLimit = rawSuggested,
            confidenceName = confidence.name,
            suggestionReason = reason,
            suggestionStateName = if (rawSuggested != rule.limitCount) SuggestionState.PENDING.name else rule.suggestionStateName,
        )
    }

    suspend fun acceptAutoSuggestion(packageName: String) = withContext(Dispatchers.IO) {
        val rule = dao.getRule(packageName) ?: return@withContext
        dao.upsertRule(
            rule.copy(
                limitCount = rule.suggestedLimit.coerceIn(1, 50),
                suggestionStateName = SuggestionState.ACCEPTED.name,
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun rejectAutoSuggestion(packageName: String) = withContext(Dispatchers.IO) {
        val rule = dao.getRule(packageName) ?: return@withContext
        dao.upsertRule(
            rule.copy(
                suggestionStateName = SuggestionState.REJECTED.name,
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun resetAutoLearning(packageName: String) = withContext(Dispatchers.IO) {
        val rule = dao.getRule(packageName) ?: return@withContext
        dao.upsertRule(
            rule.copy(
                openedCount = 0,
                dismissedCount = 0,
                ignoredCount = 0,
                firstSeenMs = System.currentTimeMillis(),
                suggestedLimit = rule.limitCount,
                confidenceName = ConfidenceLevel.LOW.name,
                suggestionReason = "Gathering signals on this device",
                suggestionStateName = SuggestionState.PENDING.name,
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun ensureRuleExists(
        packageName: String,
        defaultLimit: Int,
        defaultWindow: LimitWindow,
    ): AppRuleEntity {
        dao.getRule(packageName)?.let { return it }
        val appName = runCatching {
            val ai = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() })

        val inferred = inferCategoryAndDefaults(packageName, appName, defaultLimit, defaultWindow)
        val rule = AppRuleEntity(
            packageName = packageName,
            appName = appName,
            categoryName = inferred.category.name,
            iconKey = inferred.iconKey,
            colorArgb = palettePool[abs(packageName.hashCode()) % palettePool.size],
            modeName = inferred.mode.name,
            limitCount = inferred.limit,
            windowName = inferred.window.name,
            overflowActionName = OverflowAction.HOLD.name,
            vipContactsCsv = "",
            priorityKeywordsCsv = inferred.keywordsCsv,
            quietEnabled = false,
            quietStartHour = 22,
            quietEndHour = 7,
            alwaysAllowAll = inferred.alwaysAllow,
            openedCount = 0,
            dismissedCount = 0,
            ignoredCount = 0,
            peakHourBucket = "—",
            firstSeenMs = System.currentTimeMillis(),
            suggestedLimit = inferred.limit,
            confidenceName = ConfidenceLevel.LOW.name,
            suggestionReason = "Gathering signals on this device",
            suggestionStateName = SuggestionState.PENDING.name,
        )
        dao.upsertRule(rule)
        return rule
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val prefs = preferences.getOnce()
        val rules = dao.getAllRulesOnce()
        val channelCaps = dao.getAllChannelCapsOnce()
        val root = JSONObject()
        root.put("version", 3)
        root.put("app", "NotiCap OG 0.9.1.0")
        root.put("exportedAtMs", System.currentTimeMillis())
        root.put(
            "settings",
            JSONObject().apply {
                put("globalDefaultLimit", prefs.globalDefaultLimit)
                put("globalDefaultWindow", prefs.globalDefaultWindow.name)
                put("hyperOsProfile", prefs.hyperOsProfile.name)
                put("autoPurgeDays", prefs.autoPurgeDays)
                put("repeatBreakthroughEnabled", prefs.repeatBreakthroughEnabled)
                put("smartDigestEnabled", prefs.smartDigestEnabled)
                put("protectMediaPlayback", prefs.smartProfiles.protectMediaPlayback)
                put("protectLiveActivities", prefs.smartProfiles.protectLiveActivities)
                put("protectOngoingServices", prefs.smartProfiles.protectOngoingServices)
                put("protectCallsAlarms", prefs.smartProfiles.protectCallsAlarms)
                put("protectOtpBanking", prefs.smartProfiles.protectOtpBanking)
                put("autoCapNoisyCategories", prefs.smartProfiles.autoCapNoisyCategories)
                put("biometricLockEnabled", prefs.biometricLockEnabled)
                put("funExtrasEnabled", prefs.funExtrasEnabled)
                put("onlineQuotesAndHolidaysEnabled", prefs.onlineQuotesAndHolidaysEnabled)
                put("themeMode", prefs.themeMode.name)
                put("designTheme", prefs.designTheme.name)
                put("accentPalette", prefs.designTheme.name)
                put("appFontStyle", prefs.appFontStyle.name)
                put("appLanguage", prefs.appLanguage.code)
                put("countryCode", prefs.countryCode)
                put("soundPack", prefs.soundPack.name)
                put("recurringFocusJson", NotiCapPreferences.encodeRecurringFocusJson(prefs.recurringFocusSchedules))
                put("focusStreakDays", prefs.focusStreakDays)
                put("calmCoins", prefs.calmCoins)
            },
        )
        val rulesArr = JSONArray()
        rules.forEach { r ->
            rulesArr.put(
                JSONObject().apply {
                    put("packageName", r.packageName)
                    put("appName", r.appName)
                    put("categoryName", r.categoryName)
                    put("iconKey", r.iconKey)
                    put("colorArgb", r.colorArgb)
                    put("modeName", r.modeName)
                    put("limitCount", r.limitCount)
                    put("windowName", r.windowName)
                    put("overflowActionName", r.overflowActionName)
                    put("vipContactsCsv", r.vipContactsCsv)
                    put("priorityKeywordsCsv", r.priorityKeywordsCsv)
                    put("quietEnabled", r.quietEnabled)
                    put("quietStartHour", r.quietStartHour)
                    put("quietEndHour", r.quietEndHour)
                    put("alwaysAllowAll", r.alwaysAllowAll)
                    put("repeatBreakthroughEnabled", r.repeatBreakthroughEnabled)
                },
            )
        }
        root.put("rules", rulesArr)
        val channelsArr = JSONArray()
        channelCaps.forEach { c ->
            channelsArr.put(
                JSONObject().apply {
                    put("packageName", c.packageName)
                    put("channelName", c.channelName)
                    put("limitCount", c.limitCount)
                    put("windowName", c.windowName)
                    put("modeName", c.modeName)
                },
            )
        }
        root.put("channelCaps", channelsArr)
        root.toString(2)
    }

    suspend fun importBackupJson(json: String): Int = withContext(Dispatchers.IO) {
        val root = JSONObject(json)
        root.optJSONObject("settings")?.let { s ->
            preferences.update { ed ->
                ed.setGlobalDefault(
                    s.optInt("globalDefaultLimit", 3).coerceIn(0, 100),
                    LimitWindow.entries.firstOrNull { it.name == s.optString("globalDefaultWindow") } ?: LimitWindow.DAY,
                )
                if (s.has("autoPurgeDays")) {
                    ed.setAutoPurgeDays(s.optInt("autoPurgeDays", 30))
                }
                if (s.has("repeatBreakthroughEnabled")) {
                    ed.setRepeatBreakthroughEnabled(s.optBoolean("repeatBreakthroughEnabled", true))
                }
                if (s.has("smartDigestEnabled")) {
                    ed.setSmartDigestEnabled(s.optBoolean("smartDigestEnabled", true))
                }
                ed.setSmartProfiles(
                    SmartProtectionProfiles(
                        protectMediaPlayback = s.optBoolean("protectMediaPlayback", true),
                        protectLiveActivities = s.optBoolean("protectLiveActivities", true),
                        protectOngoingServices = s.optBoolean("protectOngoingServices", true),
                        protectCallsAlarms = s.optBoolean("protectCallsAlarms", true),
                        protectOtpBanking = s.optBoolean("protectOtpBanking", true),
                        autoCapNoisyCategories = s.optBoolean("autoCapNoisyCategories", true),
                    ),
                )
                if (s.has("biometricLockEnabled")) {
                    ed.setBiometricLockEnabled(s.optBoolean("biometricLockEnabled", false))
                }
                if (s.has("funExtrasEnabled")) {
                    ed.setFunExtrasEnabled(s.optBoolean("funExtrasEnabled", false))
                }
                if (s.has("onlineQuotesAndHolidaysEnabled")) {
                    ed.setOnlineQuotesAndHolidaysEnabled(s.optBoolean("onlineQuotesAndHolidaysEnabled", false))
                }
                if (s.has("countryCode")) {
                    ed.setCountryCode(s.optString("countryCode", "GLOBAL"))
                }
                if (s.has("recurringFocusJson")) {
                    ed.setRecurringFocusSchedules(
                        NotiCapPreferences.parseRecurringFocusJson(s.optString("recurringFocusJson", "")),
                    )
                }
                if (s.has("calmCoins")) {
                    ed.setCalmCoins(s.optInt("calmCoins", 15))
                }
                if (s.has("themeMode")) {
                    ThemeMode.entries.firstOrNull { it.name == s.optString("themeMode") }?.let { ed.setThemeMode(it) }
                }
                if (s.has("designTheme")) {
                    ed.setDesignTheme(DesignTheme.fromStored(s.optString("designTheme")))
                } else if (s.has("accentPalette")) {
                    ed.setDesignTheme(DesignTheme.fromStored(s.optString("accentPalette")))
                }
            }
        }
        val arr = root.optJSONArray("rules") ?: return@withContext 0
        val imported = mutableListOf<AppRuleEntity>()
        val now = System.currentTimeMillis()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val pkg = o.getString("packageName")
            val existing = dao.getRule(pkg)
            imported.add(
                AppRuleEntity(
                    packageName = pkg,
                    appName = o.optString("appName", pkg),
                    categoryName = o.optString("categoryName", AppCategory.SOCIAL.name),
                    iconKey = o.optString("iconKey", "chat"),
                    colorArgb = o.optLong("colorArgb", 0xFF0F6B7EL),
                    modeName = o.optString("modeName", AppMode.MANUAL.name),
                    limitCount = o.optInt("limitCount", 3).coerceIn(0, 100),
                    windowName = o.optString("windowName", LimitWindow.DAY.name),
                    overflowActionName = o.optString("overflowActionName", OverflowAction.HOLD.name),
                    vipContactsCsv = o.optString("vipContactsCsv", ""),
                    priorityKeywordsCsv = o.optString("priorityKeywordsCsv", ""),
                    quietEnabled = o.optBoolean("quietEnabled", false),
                    quietStartHour = o.optInt("quietStartHour", 22),
                    quietEndHour = o.optInt("quietEndHour", 7),
                    alwaysAllowAll = o.optBoolean("alwaysAllowAll", false),
                    openedCount = existing?.openedCount ?: 0,
                    dismissedCount = existing?.dismissedCount ?: 0,
                    ignoredCount = existing?.ignoredCount ?: 0,
                    peakHourBucket = existing?.peakHourBucket ?: "—",
                    firstSeenMs = existing?.firstSeenMs ?: now,
                    suggestedLimit = o.optInt("limitCount", 3),
                    confidenceName = existing?.confidenceName ?: ConfidenceLevel.LOW.name,
                    suggestionReason = existing?.suggestionReason ?: "Restored from local backup",
                    suggestionStateName = existing?.suggestionStateName ?: SuggestionState.PENDING.name,
                    updatedAtMs = now,
                    tempPassUntilMs = existing?.tempPassUntilMs ?: 0L,
                    repeatBreakthroughEnabled = o.optBoolean("repeatBreakthroughEnabled", existing?.repeatBreakthroughEnabled ?: true),
                ),
            )
        }
        if (imported.isNotEmpty()) {
            dao.upsertRules(imported)
        }

        val chArr = root.optJSONArray("channelCaps")
        if (chArr != null) {
            val importedChannels = mutableListOf<ChannelCapEntity>()
            for (i in 0 until chArr.length()) {
                val c = chArr.getJSONObject(i)
                importedChannels.add(
                    ChannelCapEntity(
                        packageName = c.optString("packageName"),
                        channelName = c.optString("channelName"),
                        limitCount = c.optInt("limitCount", 2).coerceIn(0, 100),
                        windowName = c.optString("windowName", LimitWindow.DAY.name),
                        modeName = c.optString("modeName", AppMode.MANUAL.name),
                        updatedAtMs = now,
                    ),
                )
            }
            if (importedChannels.isNotEmpty()) {
                dao.upsertChannelCaps(importedChannels)
            }
        }
        imported.size
    }

    private fun verdictForOverflow(overflow: OverflowAction): FilterVerdict = when (overflow) {
        OverflowAction.HOLD -> FilterVerdict.HOLD
        OverflowAction.BUNDLE -> FilterVerdict.BUNDLE
        OverflowAction.DISMISS -> FilterVerdict.DISMISS
    }

    fun windowStartMillis(window: LimitWindow, nowMs: Long = System.currentTimeMillis()): Long {
        return when (window) {
            LimitWindow.MINUTE -> nowMs - 60_000L
            LimitWindow.HOUR -> nowMs - 3_600_000L
            LimitWindow.DAY -> Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            LimitWindow.WEEK -> nowMs - 7L * 24L * 3_600_000L
        }
    }

    fun startOfTodayMillis(nowMs: Long = System.currentTimeMillis()): Long =
        windowStartMillis(LimitWindow.DAY, nowMs)

    private fun formatClockTime(timestampMs: Long): String =
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestampMs))

    private fun isHourInQuiet(hour: Int, start: Int, end: Int): Boolean {
        return if (start <= end) hour in start until end else hour >= start || hour < end
    }

    private fun currentHourBucketLabel(): String {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val end = (h + 2) % 24
        return "%02d–%02d".format(h, end)
    }

    private data class InferredAppDefaults(
        val category: AppCategory,
        val iconKey: String,
        val mode: AppMode,
        val limit: Int,
        val window: LimitWindow,
        val keywordsCsv: String,
        val alwaysAllow: Boolean,
    )

    private fun inferCategoryAndDefaults(
        pkg: String,
        label: String,
        defaultLimit: Int,
        defaultWindow: LimitWindow,
    ): InferredAppDefaults {
        return when (SmartRuleEngine.inferCategory(pkg, label)) {
            AppCategory.BANKING ->
                InferredAppDefaults(AppCategory.BANKING, "bank", AppMode.UNLIMITED, 20, defaultWindow, "OTP,debited,security", true)
            AppCategory.MEDIA ->
                InferredAppDefaults(AppCategory.MEDIA, "play", AppMode.UNLIMITED, 20, defaultWindow, "", true)
            AppCategory.NAVIGATION ->
                InferredAppDefaults(AppCategory.NAVIGATION, "pin", AppMode.UNLIMITED, 20, defaultWindow, "arriving,eta,timer", true)
            AppCategory.MESSAGING ->
                InferredAppDefaults(AppCategory.MESSAGING, "chat", AppMode.MANUAL, maxOf(defaultLimit, 5), defaultWindow, "urgent,OTP,call me", false)
            AppCategory.EMAIL ->
                InferredAppDefaults(AppCategory.EMAIL, "mail", AppMode.MANUAL, maxOf(defaultLimit, 4), defaultWindow, "invoice,flight,verification", false)
            AppCategory.VIDEO ->
                InferredAppDefaults(AppCategory.VIDEO, "play", AppMode.AUTO, defaultLimit, defaultWindow, "", false)
            AppCategory.SOCIAL ->
                InferredAppDefaults(AppCategory.SOCIAL, "photo", AppMode.MANUAL, defaultLimit, defaultWindow, "", false)
            AppCategory.SHOPPING ->
                InferredAppDefaults(AppCategory.SHOPPING, "bag", AppMode.MANUAL, 1, LimitWindow.DAY, "delivered,out for delivery", false)
            AppCategory.GAME ->
                InferredAppDefaults(AppCategory.GAME, "game", AppMode.MANUAL, 1, LimitWindow.WEEK, "", false)
        }
    }

    companion object {
        private val capMutex = Mutex()
        private val signalMutex = Mutex()

        fun splitCsv(csv: String): List<String> =
            csv.split(',').map { it.trim() }.filter { it.isNotEmpty() }

        fun joinCsv(list: List<String>): String =
            list.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(",")
    }
}
