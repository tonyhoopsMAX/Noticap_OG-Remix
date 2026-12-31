package com.noticap_re.nipkilabs.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.noticap_re.nipkilabs.BuildConfig
import com.noticap_re.nipkilabs.data.ActiveBanner
import com.noticap_re.nipkilabs.data.AmbientEffect
import com.noticap_re.nipkilabs.data.AnalyticsSummary
import com.noticap_re.nipkilabs.data.AppCategory
import com.noticap_re.nipkilabs.data.AppMode
import com.noticap_re.nipkilabs.data.AppShareEntry
import com.noticap_re.nipkilabs.data.AppsFilter
import com.noticap_re.nipkilabs.data.AutoSignals
import com.noticap_re.nipkilabs.data.BellHat
import com.noticap_re.nipkilabs.data.CapPreset
import com.noticap_re.nipkilabs.data.CapPreviewSummary
import com.noticap_re.nipkilabs.data.ChannelCap
import com.noticap_re.nipkilabs.data.CommunityPresetsState
import com.noticap_re.nipkilabs.data.ConfidenceLevel
import com.noticap_re.nipkilabs.data.DailyStat
import com.noticap_re.nipkilabs.data.DemoNotifType
import com.noticap_re.nipkilabs.data.DigestSlot
import com.noticap_re.nipkilabs.data.EnginePrecisionStats
import com.noticap_re.nipkilabs.data.FestivalModeOverride
import com.noticap_re.nipkilabs.data.HeldNotification
import com.noticap_re.nipkilabs.data.HyperOsProfile
import com.noticap_re.nipkilabs.data.KeepAliveChecklist
import com.noticap_re.nipkilabs.data.LeaderboardPeriod
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.MainTab
import com.noticap_re.nipkilabs.data.ManagedApp
import com.noticap_re.nipkilabs.data.NotiCapUiState
import com.noticap_re.nipkilabs.data.OverflowAction
import com.noticap_re.nipkilabs.data.QuietSchedule
import com.noticap_re.nipkilabs.data.RecurringFocusSchedule
import com.noticap_re.nipkilabs.data.SmartProtectionProfiles
import com.noticap_re.nipkilabs.data.SoundPack
import com.noticap_re.nipkilabs.data.SuggestionState
import com.noticap_re.nipkilabs.data.ToastMessage
import com.noticap_re.nipkilabs.data.UserPreset
import com.noticap_re.nipkilabs.util.PresetsManager
import com.noticap_re.nipkilabs.data.db.AppRuleEntity
import com.noticap_re.nipkilabs.data.db.ChannelCapEntity
import com.noticap_re.nipkilabs.data.db.FilterVerdict
import com.noticap_re.nipkilabs.data.db.NotiCapRepository
import com.noticap_re.nipkilabs.data.db.NotificationEventEntity
import com.noticap_re.nipkilabs.data.db.StoredPreferences
import com.noticap_re.nipkilabs.data.firebase.CloudBackupHelper
import com.noticap_re.nipkilabs.data.firebase.GoogleSignInHelper
import com.noticap_re.nipkilabs.data.firebase.LeaderboardRepository
import com.noticap_re.nipkilabs.service.NotiCapListenerService
import com.noticap_re.nipkilabs.ui.theme.DesignTheme
import com.noticap_re.nipkilabs.ui.theme.AppFontStyle
import com.noticap_re.nipkilabs.ui.theme.ThemeMode
import com.noticap_re.nipkilabs.util.AppLanguage
import com.noticap_re.nipkilabs.util.DeviceIntegration
import com.noticap_re.nipkilabs.util.FestivalEventManager
import com.noticap_re.nipkilabs.util.FocusAndStreakManager
import com.noticap_re.nipkilabs.util.HealthCheckHelper
import com.noticap_re.nipkilabs.util.HolidayChime
import com.noticap_re.nipkilabs.util.HolidaySoundEngine
import com.noticap_re.nipkilabs.util.NotiCapSoundPlayer
import com.noticap_re.nipkilabs.util.QuotesManager
import com.noticap_re.nipkilabs.util.UiSound
import com.noticap_re.nipkilabs.util.UpdateCheckResult
import com.noticap_re.nipkilabs.util.UpdateChecker
import com.noticap_re.nipkilabs.widget.NotiCapWidgetUpdater
import com.noticap_re.nipkilabs.work.NotiCapWorkManager
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class NotiCapViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = NotiCapRepository(appContext)
    private val leaderboardRepository = LeaderboardRepository(appContext)
    private val cloudBackupHelper = CloudBackupHelper(appContext)

    private val _uiState = MutableStateFlow(NotiCapUiState())
    val uiState: StateFlow<NotiCapUiState> = _uiState.asStateFlow()

    private var hasAutoCheckedUpdates = false
    private var hasLoadedInitialQuote = false
    private var activeOnlineHolidayName: String? = null

    private var focusJob: Job? = null
    private var bannerJob: Job? = null
    private var toastJob: Job? = null
    private var testSeq = 1
    private var focusSessionStartedMinutes = 0

    private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dayFormatter = SimpleDateFormat("EEE", Locale.getDefault())

    @Volatile private var cachedListenerPerm = false
    @Volatile private var cachedPostNotifPerm = false
    @Volatile private var cachedBatteryOk = false
    @Volatile private var lastWidgetFingerprint: String = ""

    private var firebaseAuth: FirebaseAuth? = null
    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val summary = GoogleSignInHelper.currentUserSummary(auth)
        _uiState.update { it.copy(signedInUser = summary) }
    }

    init {
        DeviceIntegration.createNotificationChannels(appContext)
        initAuthObserver()
        refreshDevicePermissions()
        viewModelScope.launch(Dispatchers.IO) {
            val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24L * 3_600_000L
            runCatching { repository.dao.pruneOldEvents(thirtyDaysAgo) }
            repository.syncInstalledApps()
            val prefs = repository.preferences.getOnce()
            runCatching { repository.applySmartProfilesToInstalledApps(prefs.smartProfiles) }
            runCatching { NotiCapWorkManager.scheduleAutoPurge(appContext) }
            if (prefs.smartDigestEnabled) {
                runCatching { NotiCapWorkManager.scheduleNextDigest(appContext, prefs.digestSlots) }
            }
        }
        observePersistedState()
        observeChannelCaps()
    }

    private fun initAuthObserver() {
        runCatching {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            Firebase.auth.also { auth ->
                firebaseAuth = auth
                auth.addAuthStateListener(authStateListener)
                _uiState.update { it.copy(signedInUser = GoogleSignInHelper.currentUserSummary(auth)) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        firebaseAuth?.removeAuthStateListener(authStateListener)
    }

    private fun observeChannelCaps() {
        viewModelScope.launch {
            repository.channelCapsFlow.collect { entities ->
                val mapped = entities.map { entity ->
                    ChannelCap(
                        id = entity.id,
                        packageName = entity.packageName,
                        channelName = entity.channelName,
                        limitCount = entity.limitCount,
                        window = LimitWindow.entries.firstOrNull { it.name == entity.windowName } ?: LimitWindow.DAY,
                        mode = AppMode.entries.firstOrNull { it.name == entity.modeName } ?: AppMode.MANUAL,
                    )
                }
                _uiState.update { it.copy(channelCaps = mapped) }
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun observePersistedState() {
        val sevenDaysAgo = System.currentTimeMillis() - 7L * 24L * 3_600_000L
        var lastRulesRef: List<AppRuleEntity>? = null
        var lastHeldRef: List<NotificationEventEntity>? = null
        var lastEventsRef: List<NotificationEventEntity>? = null
        var lastTodayStart: Long = -1L
        var lastMinuteBucket: Long = -1L
        var cachedApps: List<ManagedApp> = emptyList()
        var cachedHeld: List<HeldNotification> = emptyList()
        var cachedDailyStats: List<DailyStat> = emptyList()
        var cachedAnalytics: AnalyticsSummary = AnalyticsSummary()
        var cachedExactHeldToday = 0
        var cachedExactAllowedToday = 0
        var cachedExactHeldWeek = 0

        viewModelScope.launch {
            combine(
                repository.preferences.prefsFlow,
                repository.rulesFlow,
                repository.heldEventsFlow.debounce(220L),
                repository.dao.observeEventsSince(sevenDaysAgo).debounce(250L),
                NotiCapListenerService.isConnected,
            ) { prefs, rules, heldEvents, recentEvents, listenerConnected ->
                Quint(prefs, rules, heldEvents, recentEvents, listenerConnected)
            }.map { (prefs, rules, heldEvents, recentEvents, listenerConnected) ->
                val now = System.currentTimeMillis()
                val todayStart = repository.startOfTodayMillis(now)
                val weekStart = repository.windowStartMillis(LimitWindow.WEEK, now)
                val minuteBucket = now / 60_000L

                val eventsChanged = recentEvents !== lastEventsRef || todayStart != lastTodayStart
                val rulesChanged = rules !== lastRulesRef || eventsChanged
                val heldChanged = heldEvents !== lastHeldRef || minuteBucket != lastMinuteBucket

                if (eventsChanged) {
                    var hToday = 0
                    var aToday = 0
                    var hWeek = 0
                    recentEvents.forEach { ev ->
                        val isHeld = ev.status == "HELD" || ev.status == "BUNDLE"
                        val isAllowed = ev.status == "ALLOWED" || ev.status == "EXCEPTION"
                        if (ev.timestampMs >= weekStart && isHeld) hWeek++
                        if (ev.timestampMs >= todayStart) {
                            if (isHeld) hToday++
                            else if (isAllowed) aToday++
                        }
                    }
                    cachedExactHeldToday = hToday
                    cachedExactAllowedToday = aToday
                    cachedExactHeldWeek = hWeek
                    cachedDailyStats = computeSevenDayStats(recentEvents, now)
                }

                if (rulesChanged) {
                    val eventsByPkg = recentEvents.groupBy { it.packageName }
                    cachedApps = rules.map { entity ->
                        mapEntityToApp(entity, eventsByPkg[entity.packageName].orEmpty(), todayStart, now)
                    }
                    cachedAnalytics = computeAnalyticsSummary(recentEvents, cachedApps)
                }

                if (heldChanged) {
                    cachedHeld = heldEvents.map { ev ->
                        val minsAgo = ((now - ev.timestampMs) / 60_000L).toInt().coerceAtLeast(0)
                        val dupTimestamps = if (ev.duplicateCount <= 1 || ev.duplicateTimestampsCsv.isBlank()) {
                            listOf(ev.timestampMs)
                        } else {
                            ev.duplicateTimestampsCsv
                                .split(',')
                                .mapNotNull { it.trim().toLongOrNull() }
                                .ifEmpty { listOf(ev.timestampMs) }
                        }
                        HeldNotification(
                            id = ev.id.toString(),
                            appId = ev.packageName,
                            sender = ev.sender,
                            preview = ev.preview,
                            minutesAgo = minsAgo,
                            bundledCount = ev.bundledCount,
                            timestampLabel = synchronized(timeFormatter) { timeFormatter.format(Date(ev.timestampMs)) },
                            timestampMs = ev.timestampMs,
                            sbnKey = ev.sbnKey,
                            holdReason = ev.holdReason,
                            isPinned = ev.isPinned,
                            isRead = ev.isRead,
                            snoozedUntilMs = ev.snoozedUntilMs,
                            duplicateCount = ev.duplicateCount,
                            duplicateTimestamps = dupTimestamps,
                            channelTag = ev.channelTag,
                        )
                    }
                }

                lastRulesRef = rules
                lastHeldRef = heldEvents
                lastEventsRef = recentEvents
                lastTodayStart = todayStart
                lastMinuteBucket = minuteBucket

                val heldInboxCount = heldEvents.size
                val remainingFocus = ((prefs.focusEndTimeMs - now) / 1000L).toInt().coerceAtLeast(0)
                val wakeupsAvoided = cachedExactHeldToday + prefs.burstsCoalescedToday + prefs.duplicatesSuppressedToday
                val engineStats = EnginePrecisionStats(
                    duplicatesSuppressedToday = prefs.duplicatesSuppressedToday,
                    burstsCoalescedToday = prefs.burstsCoalescedToday,
                    otpFailOpensToday = prefs.otpFailOpensToday,
                    lastProbeLatencyMs = prefs.lastProbeLatencyMs.takeIf { it >= 0L },
                    estimatedWakeupsAvoidedToday = wakeupsAvoided,
                    estimatedMinutesSavedToday = (cachedExactHeldToday * 1.4f).toInt(),
                )
                val activeRecurring = FocusAndStreakManager.activeRecurringSchedule(
                    prefs.recurringFocusSchedules,
                    now,
                )

                ComputedSnapshot(
                    prefs = prefs,
                    listenerConnected = listenerConnected,
                    apps = cachedApps,
                    held = cachedHeld,
                    exactHeldToday = cachedExactHeldToday,
                    exactAllowedToday = cachedExactAllowedToday,
                    exactHeldWeek = cachedExactHeldWeek,
                    heldInboxCount = heldInboxCount,
                    remainingFocus = remainingFocus,
                    activeRecurringLabel = activeRecurring?.label,
                    dailyStats = cachedDailyStats,
                    analyticsSummary = cachedAnalytics,
                    engineStats = engineStats,
                )
            }.flowOn(Dispatchers.Default)
                .collect { snap ->
                    val prefs = snap.prefs
                    val previousState = _uiState.value
                    val festival = FestivalEventManager.resolveProfile(
                        override = prefs.festivalOverride,
                        onlineHolidayName = activeOnlineHolidayName,
                    )
                    val initialQuote = if (!hasLoadedInitialQuote) {
                        QuotesManager.offlineQuote(prefs.appLanguage)
                    } else {
                        previousState.dailyQuote
                    }

                    val nextUnlockedHeld = if (!previousState.isReady) {
                        !prefs.biometricLockEnabled
                    } else if (!prefs.biometricLockEnabled) {
                        true
                    } else {
                        previousState.isHeldUnlocked
                    }

                    _uiState.update { current ->
                        current.copy(
                            showOnboarding = !prefs.onboardingDone,
                            onboardingStep = prefs.onboardingStep,
                            masterEnabled = prefs.masterEnabled,
                            serviceRunning = cachedListenerPerm && snap.listenerConnected,
                            listenerPermissionGranted = cachedListenerPerm,
                            postNotifPermissionGranted = cachedPostNotifPerm,
                            batteryUnrestricted = cachedBatteryOk,
                            focusSecondsRemaining = snap.remainingFocus,
                            focusDurationMinutes = if (snap.remainingFocus > 0) prefs.focusDurationMinutes else 0,
                            activeRecurringFocusLabel = snap.activeRecurringLabel,
                            recurringFocusSchedules = prefs.recurringFocusSchedules,
                            focusStreakDays = prefs.focusStreakDays,
                            totalFocusMinutesToday = prefs.totalFocusMinutesToday,
                            globalDefaultLimit = prefs.globalDefaultLimit,
                            globalDefaultWindow = prefs.globalDefaultWindow,
                            hyperOsProfile = prefs.hyperOsProfile,
                            activePreset = prefs.activePreset,
                            apps = snap.apps,
                            heldNotifications = snap.held,
                            checklist = KeepAliveChecklist(
                                notificationAccess = cachedListenerPerm,
                                postNotifications = cachedPostNotifPerm,
                                autostartEnabled = prefs.autostartDone,
                                batteryNoRestrictions = cachedBatteryOk || prefs.batteryDone,
                                lockedInRecents = prefs.lockedRecentsDone,
                                pauseUnusedOff = prefs.pauseUnusedDone,
                                floatingOffForLimited = prefs.floatingOffDone,
                            ),
                            exactHeldToday = snap.exactHeldToday,
                            exactAllowedToday = snap.exactAllowedToday,
                            exactHeldWeek = snap.exactHeldWeek,
                            heldInboxCount = snap.heldInboxCount,
                            repeatBreakthroughEnabled = prefs.repeatBreakthroughEnabled,
                            autoPurgeDays = prefs.autoPurgeDays,
                            smartDigestEnabled = prefs.smartDigestEnabled,
                            smartProfiles = prefs.smartProfiles,
                            userPresets = prefs.userPresets,
                            activeUserPresetId = prefs.activeUserPresetId,
                            digestSlots = prefs.digestSlots,
                            biometricLockEnabled = prefs.biometricLockEnabled,
                            isHeldUnlocked = nextUnlockedHeld,
                            dailyStats = snap.dailyStats,
                            analyticsSummary = snap.analyticsSummary,
                            engineStats = snap.engineStats,
                            themeMode = prefs.themeMode,
                            designTheme = prefs.designTheme,
                            appLanguage = prefs.appLanguage,
                            countryCode = prefs.countryCode,
                            appFontStyle = prefs.appFontStyle,
                            inAppSoundsEnabled = prefs.inAppSoundsEnabled,
                            soundPack = prefs.soundPack,
                            introMelodyEnabled = prefs.introMelodyEnabled,
                            floatingNavBarEnabled = prefs.floatingNavBarEnabled,
                            navBarBlurEnabled = prefs.navBarBlurEnabled,
                            onlineQuotesAndHolidaysEnabled = prefs.onlineQuotesAndHolidaysEnabled,
                            dailyQuote = initialQuote,
                            festivalOverride = prefs.festivalOverride,
                            activeFestival = festival,
                            funExtrasEnabled = prefs.funExtrasEnabled,
                            calmCoins = prefs.calmCoins,
                            unlockedHats = prefs.unlockedHats,
                            equippedHat = prefs.equippedHat,
                            unlockedAmbients = prefs.unlockedAmbients,
                            equippedAmbient = prefs.equippedAmbient,
                            leaderboardNickname = prefs.leaderboardNickname,
                            leaderboardPublic = prefs.leaderboardPublic,
                            autoUpdateEnabled = prefs.autoUpdateEnabled,
                            lastSeenChangelogVersion = prefs.lastSeenChangelogVersion,
                            dismissedHomeWhatsNewVersion = prefs.dismissedHomeWhatsNewVersion,
                            isReady = true,
                        )
                    }
                    NotiCapSoundPlayer.enabled = prefs.inAppSoundsEnabled
                    NotiCapSoundPlayer.soundPack = prefs.soundPack
                    val widgetFingerprint = "${prefs.masterEnabled}|${snap.exactHeldToday}|${snap.exactAllowedToday}|${snap.remainingFocus > 0}"
                    if (widgetFingerprint != lastWidgetFingerprint) {
                        lastWidgetFingerprint = widgetFingerprint
                        NotiCapWidgetUpdater.refreshAll(appContext)
                    }
                    if (!hasLoadedInitialQuote) {
                        hasLoadedInitialQuote = true
                        refreshDailyQuoteAndHoliday(
                            language = prefs.appLanguage,
                            countryCode = prefs.countryCode,
                            allowOnline = prefs.onlineQuotesAndHolidaysEnabled,
                            override = prefs.festivalOverride,
                        )
                    }
                    if (snap.remainingFocus > 0 && focusJob?.isActive != true) {
                        focusSessionStartedMinutes = prefs.focusDurationMinutes
                        startFocusTicker(prefs.focusEndTimeMs)
                    }
                    if (prefs.onboardingDone && prefs.autoUpdateEnabled && !hasAutoCheckedUpdates) {
                        hasAutoCheckedUpdates = true
                        checkForUpdates(silentIfCurrent = true)
                    }
                }
        }
    }

    fun refreshDevicePermissions() {
        viewModelScope.launch(Dispatchers.IO) {
            val listenerPerm = DeviceIntegration.isNotificationListenerEnabled(appContext)
            val postNotifPerm = DeviceIntegration.isPostNotificationsGranted(appContext)
            val batteryOk = DeviceIntegration.isBatteryUnrestricted(appContext)
            cachedListenerPerm = listenerPerm
            cachedPostNotifPerm = postNotifPerm
            cachedBatteryOk = batteryOk
            val listenerConnected = NotiCapListenerService.isConnected.value
            if (listenerPerm && !listenerConnected) {
                NotiCapListenerService.requestServiceRebind(appContext)
            }
            _uiState.update { current ->
                current.copy(
                    listenerPermissionGranted = listenerPerm,
                    postNotifPermissionGranted = postNotifPerm,
                    batteryUnrestricted = batteryOk,
                    serviceRunning = listenerPerm && listenerConnected,
                    checklist = current.checklist.copy(
                        notificationAccess = listenerPerm,
                        postNotifications = postNotifPerm,
                        batteryNoRestrictions = batteryOk || current.checklist.batteryNoRestrictions,
                    ),
                )
            }
        }
    }

    fun resyncInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.syncInstalledApps()
            withContext(Dispatchers.Main) {
                showToast("App list synced")
            }
        }
    }

    fun selectTab(tab: MainTab) {
        if (_uiState.value.currentTab != tab) {
            NotiCapSoundPlayer.play(UiSound.TAP)
        }
        _uiState.update { it.copy(currentTab = tab, selectedAppId = null) }
    }

    fun onAppLifecycleChanged(inForeground: Boolean) {
        if (!inForeground && _uiState.value.biometricLockEnabled) {
            _uiState.update { it.copy(isHeldUnlocked = false) }
        }
    }

    fun openAppDetail(appId: String) {
        _uiState.update { it.copy(selectedAppId = appId) }
    }

    fun closeAppDetail() {
        _uiState.update { it.copy(selectedAppId = null) }
    }

    fun setOnboardingStep(step: Int) {
        val clamped = step.coerceIn(0, 3)
        _uiState.update { it.copy(onboardingStep = clamped) }
        viewModelScope.launch {
            repository.preferences.update { it.setOnboardingStep(clamped) }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.preferences.update {
                it.setOnboardingDone(true)
                it.setLastSeenChangelogVersion(BuildConfig.VERSION_NAME)
            }
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        currentTab = MainTab.HOME,
                        selectedAppId = null,
                        showPostSetupChangelog = true,
                        lastSeenChangelogVersion = BuildConfig.VERSION_NAME,
                    )
                }
            }
        }
    }

    fun dismissPostSetupChangelog() {
        _uiState.update { it.copy(showPostSetupChangelog = false) }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            repository.preferences.update {
                it.setOnboardingStep(0)
                it.setOnboardingDone(false)
            }
        }
    }

    // --- Languages, Countries, Palettes, Fonts, Sounds & Theme ---

    fun setAppLanguage(language: AppLanguage) {
        _uiState.update { it.copy(appLanguage = language) }
        viewModelScope.launch {
            repository.preferences.update { it.setAppLanguage(language) }
            refreshDailyQuoteAndHoliday(
                language = language,
                countryCode = _uiState.value.countryCode,
                allowOnline = _uiState.value.onlineQuotesAndHolidaysEnabled,
                override = _uiState.value.festivalOverride,
            )
            showToast("Language: ${language.nativeLabel}")
        }
    }

    fun setCountryCode(code: String) {
        val clean = code.trim().uppercase(Locale.US).ifBlank { "GLOBAL" }
        _uiState.update { it.copy(countryCode = clean) }
        viewModelScope.launch {
            repository.preferences.update { it.setCountryCode(clean) }
            refreshDailyQuoteAndHoliday(
                language = _uiState.value.appLanguage,
                countryCode = clean,
                allowOnline = _uiState.value.onlineQuotesAndHolidaysEnabled,
                override = _uiState.value.festivalOverride,
            )
        }
    }

    fun setAppFontStyle(style: AppFontStyle) {
        _uiState.update { it.copy(appFontStyle = style) }
        viewModelScope.launch {
            repository.preferences.update { it.setAppFontStyle(style) }
            showToast("Font: ${style.label}")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch { repository.preferences.update { it.setThemeMode(mode) } }
    }

    fun setDesignTheme(theme: DesignTheme) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        _uiState.update { it.copy(designTheme = theme) }
        viewModelScope.launch {
            repository.preferences.update { it.setDesignTheme(theme) }
            showToast("Theme: ${theme.label}")
        }
    }

    fun setFestivalOverride(override: FestivalModeOverride) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        val profile = FestivalEventManager.resolveProfile(
            override = override,
            onlineHolidayName = activeOnlineHolidayName,
        )
        _uiState.update { it.copy(festivalOverride = override, activeFestival = profile) }
        viewModelScope.launch { repository.preferences.update { it.setFestivalOverride(override) } }
    }

    fun setInAppSoundsEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.enabled = enabled
        if (enabled) NotiCapSoundPlayer.play(UiSound.TOGGLE_ON)
        _uiState.update { it.copy(inAppSoundsEnabled = enabled) }
        viewModelScope.launch { repository.preferences.update { it.setInAppSoundsEnabled(enabled) } }
    }

    fun setSoundPack(pack: SoundPack) {
        NotiCapSoundPlayer.soundPack = pack
        _uiState.update { it.copy(soundPack = pack) }
        NotiCapSoundPlayer.play(UiSound.TAP)
        viewModelScope.launch {
            repository.preferences.update { it.setSoundPack(pack) }
            showToast("Sound pack: ${pack.label}")
        }
    }

    fun setIntroMelodyEnabled(enabled: Boolean) {
        _uiState.update { it.copy(introMelodyEnabled = enabled) }
        if (enabled) HolidaySoundEngine.play(HolidayChime.INTRO_MELODY)
        viewModelScope.launch { repository.preferences.update { it.setIntroMelodyEnabled(enabled) } }
    }

    fun setFloatingNavBarEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        _uiState.update { it.copy(floatingNavBarEnabled = enabled) }
        viewModelScope.launch { repository.preferences.update { it.setFloatingNavBarEnabled(enabled) } }
    }

    fun setNavBarBlurEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        _uiState.update { it.copy(navBarBlurEnabled = enabled) }
        viewModelScope.launch { repository.preferences.update { it.setNavBarBlurEnabled(enabled) } }
    }

    // --- Online Quotes & Holidays (OFF by default) ---

    fun setOnlineQuotesAndHolidaysEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        _uiState.update { it.copy(onlineQuotesAndHolidaysEnabled = enabled) }
        viewModelScope.launch {
            repository.preferences.update { it.setOnlineQuotesAndHolidaysEnabled(enabled) }
            refreshDailyQuoteAndHoliday(
                language = _uiState.value.appLanguage,
                countryCode = _uiState.value.countryCode,
                allowOnline = enabled,
                override = _uiState.value.festivalOverride,
            )
            showToast(if (enabled) "Online quotes & holiday sync ON" else "Using offline quotes & local calendar")
        }
    }

    fun refreshDailyQuoteAndHoliday(
        language: AppLanguage = _uiState.value.appLanguage,
        countryCode: String = _uiState.value.countryCode,
        allowOnline: Boolean = _uiState.value.onlineQuotesAndHolidaysEnabled,
        override: FestivalModeOverride = _uiState.value.festivalOverride,
    ) {
        viewModelScope.launch {
            val quote = QuotesManager.loadDailyQuote(language = language, allowOnline = allowOnline)
            val holidayName = FestivalEventManager.fetchTodaysPublicHoliday(
                countryCode = countryCode,
                allowOnline = allowOnline,
            )
            activeOnlineHolidayName = holidayName
            val profile = FestivalEventManager.resolveProfile(
                override = override,
                onlineHolidayName = holidayName,
            )
            _uiState.update { it.copy(dailyQuote = quote, activeFestival = profile) }
        }
    }

    // --- Fun Extras, Calm Arcade & Bell Cosmetics (OFF by default) ---

    fun setFunExtrasEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        _uiState.update {
            it.copy(
                funExtrasEnabled = enabled,
                showArcadeSheet = if (!enabled) false else it.showArcadeSheet,
                showLeaderboardSheet = if (!enabled) false else it.showLeaderboardSheet,
            )
        }
        viewModelScope.launch {
            repository.preferences.update { it.setFunExtrasEnabled(enabled) }
            showToast(if (enabled) "Fun Extras enabled" else "Fun Extras hidden")
        }
    }

    fun setArcadeSheetOpen(open: Boolean) {
        if (open && !_uiState.value.funExtrasEnabled) {
            showToast("Enable Fun Extras in Settings first")
            return
        }
        _uiState.update { it.copy(showArcadeSheet = open) }
    }

    fun earnCalmCoins(delta: Int) {
        if (delta <= 0) return
        HolidaySoundEngine.play(HolidayChime.GAME_COIN)
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val updated = (prefs.calmCoins + delta).coerceAtMost(999_999)
            repository.preferences.update { it.setCalmCoins(updated) }
            showToast("+$delta Calm Coins earned")
        }
    }

    fun selectOrBuyHat(hat: BellHat) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            if (hat in prefs.unlockedHats) {
                HolidaySoundEngine.play(HolidayChime.COSMETIC_EQUIP)
                repository.preferences.update { it.setEquippedHat(hat) }
                showToast("Equipped ${hat.label}")
            } else if (prefs.calmCoins >= hat.coinCost) {
                HolidaySoundEngine.play(HolidayChime.GAME_WIN)
                val nextCoins = prefs.calmCoins - hat.coinCost
                val nextHats = prefs.unlockedHats + hat
                repository.preferences.update {
                    it.setCalmCoins(nextCoins)
                    it.setUnlockedHats(nextHats)
                    it.setEquippedHat(hat)
                }
                showToast("Unlocked & equipped ${hat.label}")
            } else {
                showToast("Need ${hat.coinCost - prefs.calmCoins} more coins")
            }
        }
    }

    fun selectOrBuyAmbient(ambient: AmbientEffect) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            if (ambient in prefs.unlockedAmbients) {
                HolidaySoundEngine.play(HolidayChime.COSMETIC_EQUIP)
                repository.preferences.update { it.setEquippedAmbient(ambient) }
                showToast("Ambient: ${ambient.label}")
            } else if (prefs.calmCoins >= ambient.coinCost) {
                HolidaySoundEngine.play(HolidayChime.GAME_WIN)
                val nextCoins = prefs.calmCoins - ambient.coinCost
                val nextAmbients = prefs.unlockedAmbients + ambient
                repository.preferences.update {
                    it.setCalmCoins(nextCoins)
                    it.setUnlockedAmbients(nextAmbients)
                    it.setEquippedAmbient(ambient)
                }
                showToast("Unlocked & set ${ambient.label}")
            } else {
                showToast("Need ${ambient.coinCost - prefs.calmCoins} more coins")
            }
        }
    }

    // --- Google Sign-In, Community Leaderboard & Cloud Backup ---

    fun signInWithGoogle(context: Context) {
        if (_uiState.value.isSigningIn) return
        _uiState.update { it.copy(isSigningIn = true, authError = null) }
        viewModelScope.launch {
            val result = GoogleSignInHelper.signInWithGoogle(context)
            result.onSuccess { user ->
                _uiState.update {
                    it.copy(
                        signedInUser = user,
                        isSigningIn = false,
                        authError = null,
                    )
                }
                showToast("Signed in as ${user.displayName}")
                if (_uiState.value.showLeaderboardSheet) {
                    loadLeaderboard(_uiState.value.leaderboardPeriod)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        authError = err.localizedMessage ?: "Google Sign-In failed.",
                    )
                }
            }
        }
    }

    fun signOutFromGoogle() {
        viewModelScope.launch {
            GoogleSignInHelper.signOut(appContext)
            _uiState.update {
                it.copy(
                    signedInUser = null,
                    authError = null,
                    leaderboardEntries = emptyList(),
                    leaderboardError = null,
                    cloudBackupStatus = null,
                )
            }
            showToast("Signed out")
        }
    }

    fun setLeaderboardSheetOpen(open: Boolean) {
        if (open && !_uiState.value.funExtrasEnabled) {
            showToast("Enable Fun Extras in Settings first")
            return
        }
        _uiState.update { it.copy(showLeaderboardSheet = open, leaderboardError = null, authError = null) }
        if (open && _uiState.value.signedInUser != null) {
            loadLeaderboard(_uiState.value.leaderboardPeriod)
        }
    }

    fun selectLeaderboardPeriod(period: LeaderboardPeriod) {
        _uiState.update { it.copy(leaderboardPeriod = period, leaderboardError = null) }
        if (_uiState.value.signedInUser != null) {
            loadLeaderboard(period)
        }
    }

    fun loadLeaderboard(period: LeaderboardPeriod = _uiState.value.leaderboardPeriod) {
        if (_uiState.value.signedInUser == null) return
        _uiState.update { it.copy(leaderboardLoading = true, leaderboardError = null) }
        viewModelScope.launch {
            val res = leaderboardRepository.fetchLeaderboard(period)
            res.onSuccess { entries ->
                _uiState.update {
                    it.copy(
                        leaderboardEntries = entries,
                        leaderboardLoading = false,
                        leaderboardError = null,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        leaderboardLoading = false,
                        leaderboardError = err.localizedMessage ?: "Couldn't load leaderboard.",
                    )
                }
            }
        }
    }

    fun syncLeaderboardScore(nickname: String, publicEntry: Boolean) {
        val state = _uiState.value
        val period = state.leaderboardPeriod
        _uiState.update {
            it.copy(
                leaderboardLoading = true,
                leaderboardError = null,
                leaderboardNickname = nickname.trim().take(30),
                leaderboardPublic = publicEntry,
            )
        }
        viewModelScope.launch {
            repository.preferences.update {
                it.setLeaderboardProfile(nickname, publicEntry)
            }
            val (heldCount, allowedCount, focusMinutes) = when (period) {
                LeaderboardPeriod.DAY -> Triple(
                    state.exactHeldToday,
                    state.exactAllowedToday,
                    state.totalFocusMinutesToday,
                )
                LeaderboardPeriod.WEEK -> Triple(
                    state.exactHeldWeek,
                    state.analyticsSummary.totalAllowed7d,
                    state.analyticsSummary.focusMinutesSaved7d,
                )
                LeaderboardPeriod.MONTH -> {
                    val monthAgo = System.currentTimeMillis() - 30L * 24L * 3_600_000L
                    val mHeld = withContext(Dispatchers.IO) { repository.dao.getHeldCountSinceOnce(monthAgo) }
                    val mAllowed = withContext(Dispatchers.IO) { repository.dao.getAllowedCountSinceOnce(monthAgo) }
                    Triple(mHeld, mAllowed, state.analyticsSummary.focusMinutesSaved7d)
                }
            }
            val res = leaderboardRepository.syncScore(
                period = period,
                nickname = nickname,
                countryCode = state.countryCode,
                heldCount = heldCount,
                allowedCount = allowedCount,
                focusMinutes = focusMinutes,
                streakDays = state.focusStreakDays,
                publicEntry = publicEntry,
            )
            res.onSuccess {
                NotiCapSoundPlayer.play(UiSound.SUCCESS)
                showToast("Synced ${period.label} stats")
                loadLeaderboard(period)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        leaderboardLoading = false,
                        leaderboardError = err.localizedMessage ?: "Couldn't sync leaderboard entry.",
                    )
                }
            }
        }
    }

    fun deleteOwnLeaderboardEntry() {
        val period = _uiState.value.leaderboardPeriod
        _uiState.update { it.copy(leaderboardLoading = true, leaderboardError = null) }
        viewModelScope.launch {
            val res = leaderboardRepository.deleteOwnEntry(period)
            res.onSuccess {
                showToast("Removed your ${period.label} entry")
                loadLeaderboard(period)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        leaderboardLoading = false,
                        leaderboardError = err.localizedMessage ?: "Couldn't delete entry.",
                    )
                }
            }
        }
    }

    fun setCloudBackupSheetOpen(open: Boolean) {
        _uiState.update { it.copy(showCloudBackupSheet = open, authError = null) }
    }

    fun uploadCloudBackup() {
        if (_uiState.value.cloudBackupBusy) return
        _uiState.update { it.copy(cloudBackupBusy = true, cloudBackupStatus = null) }
        viewModelScope.launch {
            val json = exportBackupJson()
            val appCount = _uiState.value.apps.size
            val res = cloudBackupHelper.uploadBackup(jsonPayload = json, appCount = appCount)
            res.onSuccess { summary ->
                NotiCapSoundPlayer.play(UiSound.SUCCESS)
                val msg = "Backed up ${summary.appCount} app rules from ${summary.deviceLabel}."
                _uiState.update { it.copy(cloudBackupBusy = false, cloudBackupStatus = msg) }
                showToast("Cloud backup saved")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        cloudBackupBusy = false,
                        cloudBackupStatus = err.localizedMessage ?: "Cloud backup failed.",
                    )
                }
            }
        }
    }

    fun restoreCloudBackup() {
        if (_uiState.value.cloudBackupBusy) return
        _uiState.update { it.copy(cloudBackupBusy = true, cloudBackupStatus = null) }
        viewModelScope.launch {
            val res = cloudBackupHelper.fetchLatestBackup()
            res.onSuccess { summary ->
                if (summary == null || summary.jsonPayload.isBlank()) {
                    _uiState.update {
                        it.copy(
                            cloudBackupBusy = false,
                            cloudBackupStatus = "No cloud backup found for this account yet.",
                        )
                    }
                } else {
                    val count = runCatching { importBackupJson(summary.jsonPayload) }.getOrDefault(-1)
                    if (count >= 0) {
                        NotiCapSoundPlayer.play(UiSound.SUCCESS)
                        val msg = "Restored $count app rules from ${summary.deviceLabel}."
                        _uiState.update { it.copy(cloudBackupBusy = false, cloudBackupStatus = msg) }
                        showToast("Restored $count rules from cloud")
                    } else {
                        _uiState.update {
                            it.copy(
                                cloudBackupBusy = false,
                                cloudBackupStatus = "Cloud backup payload was invalid.",
                            )
                        }
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        cloudBackupBusy = false,
                        cloudBackupStatus = err.localizedMessage ?: "Cloud restore failed.",
                    )
                }
            }
        }
    }

    // --- Classic Widget ---

    fun pinClassicWidget() {
        NotiCapWidgetUpdater.refreshAll(appContext)
        val message = NotiCapWidgetUpdater.pinClassicWidget(appContext)
        showToast(message)
    }

    // --- Focus Mode, Recurring Schedules, Streaks & Digests ---

    fun setFocusSchedulesSheetOpen(open: Boolean) {
        _uiState.update { it.copy(showFocusSchedulesSheet = open) }
    }

    fun addRecurringFocusSchedule(schedule: RecurringFocusSchedule) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val updated = prefs.recurringFocusSchedules + schedule
            repository.preferences.update { it.setRecurringFocusSchedules(updated) }
            showToast("Added schedule: ${schedule.label}")
        }
    }

    fun toggleRecurringFocusSchedule(scheduleId: String, enabled: Boolean) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val updated = prefs.recurringFocusSchedules.map {
                if (it.id == scheduleId) it.copy(enabled = enabled) else it
            }
            repository.preferences.update { it.setRecurringFocusSchedules(updated) }
        }
    }

    fun deleteRecurringFocusSchedule(scheduleId: String) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val updated = prefs.recurringFocusSchedules.filterNot { it.id == scheduleId }
            repository.preferences.update { it.setRecurringFocusSchedules(updated) }
            showToast("Schedule deleted")
        }
    }

    fun toggleDigestSlot(slot: DigestSlot) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val next = if (slot in prefs.digestSlots) {
                (prefs.digestSlots - slot).ifEmpty { setOf(slot) }
            } else {
                prefs.digestSlots + slot
            }
            repository.preferences.update { it.setDigestSlots(next) }
            if (prefs.smartDigestEnabled) {
                runCatching { NotiCapWorkManager.scheduleNextDigest(appContext, next) }
            }
        }
    }

    fun startFocus(minutes: Int) {
        val safeMinutes = minutes.coerceIn(5, 240)
        val endMs = System.currentTimeMillis() + safeMinutes * 60_000L
        focusSessionStartedMinutes = safeMinutes
        viewModelScope.launch {
            repository.preferences.update { it.setFocus(endMs, safeMinutes) }
            startFocusTicker(endMs)
            NotiCapWidgetUpdater.refreshAll(appContext)
            showToast("Focus on for $safeMinutes min")
        }
    }

    fun stopFocus() {
        focusJob?.cancel()
        focusJob = null
        val remainingSec = _uiState.value.focusSecondsRemaining
        val totalSec = (_uiState.value.focusDurationMinutes.coerceAtLeast(focusSessionStartedMinutes) * 60)
        val elapsedMin = ((totalSec - remainingSec) / 60).coerceAtLeast(0)
        focusSessionStartedMinutes = 0
        viewModelScope.launch {
            if (elapsedMin > 0) {
                FocusAndStreakManager.recordCompletedFocusMinutes(repository.preferences, elapsedMin)
            }
            repository.preferences.update { it.setFocus(0L, 0) }
            _uiState.update { it.copy(focusSecondsRemaining = 0, focusDurationMinutes = 0) }
            NotiCapWidgetUpdater.refreshAll(appContext)
            showToast("Focus ended")
        }
    }

    fun extendFocus(extraMinutes: Int = 15) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val base = maxOf(prefs.focusEndTimeMs, System.currentTimeMillis())
            val newEnd = base + extraMinutes * 60_000L
            val newDuration = prefs.focusDurationMinutes + extraMinutes
            focusSessionStartedMinutes = newDuration
            repository.preferences.update { it.setFocus(newEnd, newDuration) }
            startFocusTicker(newEnd)
            NotiCapWidgetUpdater.refreshAll(appContext)
            showToast("Extended Focus by $extraMinutes min")
        }
    }

    private fun startFocusTicker(endMs: Long) {
        focusJob?.cancel()
        focusJob = viewModelScope.launch {
            while (true) {
                val remaining = ((endMs - System.currentTimeMillis()) / 1000L).toInt()
                if (remaining <= 0) {
                    val completedMin = _uiState.value.focusDurationMinutes
                        .coerceAtLeast(focusSessionStartedMinutes)
                        .coerceAtLeast(1)
                    focusSessionStartedMinutes = 0
                    FocusAndStreakManager.recordCompletedFocusMinutes(repository.preferences, completedMin)
                    repository.preferences.update { it.setFocus(0L, 0) }
                    _uiState.update { it.copy(focusSecondsRemaining = 0, focusDurationMinutes = 0) }
                    HolidaySoundEngine.play(HolidayChime.FOCUS_JINGLE)
                    NotiCapWidgetUpdater.refreshAll(appContext)
                    showToast("Focus session finished (+$completedMin min)")
                    break
                }
                _uiState.update { it.copy(focusSecondsRemaining = remaining) }
                delay(1000L)
            }
        }
    }

    // --- Auto-Update Checks ---

    fun setAutoUpdateEnabled(enabled: Boolean) {
        _uiState.update { it.copy(autoUpdateEnabled = enabled) }
        viewModelScope.launch {
            repository.preferences.update { it.setAutoUpdateEnabled(enabled) }
            showToast(if (enabled) "Auto-update checks enabled" else "Auto-update checks disabled")
        }
    }

    fun setAppVersionScreenOpen(open: Boolean) {
        _uiState.update { it.copy(showAppVersionScreen = open) }
    }

    fun checkForUpdates(silentIfCurrent: Boolean = false) {
        if (_uiState.value.updateCheckResult is UpdateCheckResult.Checking) return
        viewModelScope.launch {
            _uiState.update { it.copy(updateCheckResult = UpdateCheckResult.Checking) }
            val result = UpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME)
            _uiState.update { it.copy(updateCheckResult = result) }
            when (result) {
                is UpdateCheckResult.UpdateAvailable ->
                    showToast("Update available: v${result.latestVersion}")
                is UpdateCheckResult.UpToDate -> if (!silentIfCurrent) {
                    showToast("You're up to date on v${result.currentVersion}")
                }
                is UpdateCheckResult.Error -> if (!silentIfCurrent) {
                    showToast(result.message)
                }
                else -> Unit
            }
        }
    }

    fun openExternalUrl(url: String) {
        val ok = DeviceIntegration.openUrl(appContext, url)
        if (!ok) showToast("Couldn't open link")
    }

    // --- Keep-Alive Checklist, Service Health & Master Filtering ---

    fun toggleChecklistItem(action: String) {
        when (action) {
            "notificationAccess" -> {
                DeviceIntegration.openNotificationListenerSettings(appContext)
                showToast("Enable NotiCap OG in Notification access")
            }
            "postNotifications" -> {
                DeviceIntegration.openAppNotificationSettings(appContext)
            }
            "battery" -> {
                val opened = DeviceIntegration.openBatteryOptimizationSettings(appContext)
                if (!opened) {
                    DeviceIntegration.openAppDetailsSettings(appContext)
                }
                viewModelScope.launch {
                    repository.preferences.update { it.setBatteryDone(true) }
                }
            }
            "autostart" -> {
                val opened = DeviceIntegration.openHyperOsAutostart(appContext)
                viewModelScope.launch {
                    repository.preferences.update { it.setAutostartDone(true) }
                }
                showToast(if (opened) "Turn ON Autostart for NotiCap OG" else "Opened app settings")
            }
            "lockedInRecents" -> {
                viewModelScope.launch {
                    val cur = repository.preferences.getOnce().lockedRecentsDone
                    repository.preferences.update { it.setLockedRecentsDone(!cur) }
                }
            }
            "pauseUnusedOff" -> {
                DeviceIntegration.openAppDetailsSettings(appContext)
                viewModelScope.launch {
                    repository.preferences.update { it.setPauseUnusedDone(true) }
                }
            }
            "floatingOffForLimited" -> {
                viewModelScope.launch {
                    val cur = repository.preferences.getOnce().floatingOffDone
                    repository.preferences.update { it.setFloatingOffDone(!cur) }
                }
            }
        }
    }

    fun onPostNotificationPermissionResult(granted: Boolean) {
        cachedPostNotifPerm = granted
        _uiState.update {
            it.copy(
                postNotifPermissionGranted = granted,
                checklist = it.checklist.copy(postNotifications = granted),
            )
        }
    }

    fun setHyperOsProfile(profile: HyperOsProfile) {
        viewModelScope.launch {
            repository.preferences.update { it.setHyperOsProfile(profile) }
        }
    }

    fun openOemBatterySaver() {
        val opened = DeviceIntegration.openOemBatterySaver(appContext)
        if (!opened) {
            DeviceIntegration.openBatteryOptimizationSettings(appContext)
        }
    }

    fun toggleMaster(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        viewModelScope.launch {
            repository.preferences.update { it.setMasterEnabled(enabled) }
            NotiCapWidgetUpdater.refreshAll(appContext)
            showToast(if (enabled) "Filtering resumed" else "Filtering paused")
        }
    }

    fun fixServiceHealth() {
        if (!DeviceIntegration.isNotificationListenerEnabled(appContext)) {
            DeviceIntegration.openNotificationListenerSettings(appContext)
            showToast("Turn ON Notification access for NotiCap OG")
            return
        }
        val restarted = NotiCapListenerService.forceRestartListener(appContext)
        refreshDevicePermissions()
        showToast(if (restarted) "Rebinding notification listener…" else "Checking listener status")
    }

    fun openNotificationAccessSettings() {
        DeviceIntegration.openNotificationListenerSettings(appContext)
    }

    fun runLiveHealthCheck() {
        if (_uiState.value.isTestingListener) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingListener = true) }
            val report = HealthCheckHelper.runLiveCheck(appContext)
            _uiState.update { it.copy(healthCheckReport = report, isTestingListener = false) }
            showToast(report.summary)
        }
    }

    // --- App Rules, Channels, VIPs & Auto-Learning ---

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setAppsFilter(filter: AppsFilter) {
        _uiState.update { it.copy(appsFilter = filter) }
    }

    fun toggleBulkSelect(appId: String) {
        _uiState.update { current ->
            val next = if (appId in current.selectedAppIdsForBulk) {
                current.selectedAppIdsForBulk - appId
            } else {
                current.selectedAppIdsForBulk + appId
            }
            current.copy(selectedAppIdsForBulk = next)
        }
    }

    fun clearBulkSelection() {
        _uiState.update { it.copy(selectedAppIdsForBulk = emptySet()) }
    }

    fun applyBulkRule(mode: AppMode, limit: Int, window: LimitWindow) {
        val ids = _uiState.value.selectedAppIdsForBulk.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            ids.forEach { pkg ->
                repository.dao.getRule(pkg)?.let { rule ->
                    repository.dao.upsertRule(
                        rule.copy(
                            modeName = mode.name,
                            limitCount = limit.coerceIn(0, 100),
                            windowName = window.name,
                        ),
                    )
                }
            }
            withContext(Dispatchers.Main) {
                clearBulkSelection()
                showToast("Updated ${ids.size} apps")
            }
        }
    }

    private fun mutateRule(appId: String, transform: (AppRuleEntity) -> AppRuleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = repository.dao.getRule(appId) ?: return@launch
            repository.dao.upsertRule(transform(current))
        }
    }

    fun updateAppMode(appId: String, mode: AppMode) {
        mutateRule(appId) { it.copy(modeName = mode.name) }
    }

    fun updateAppLimit(appId: String, newLimit: Int) =
        mutateRule(appId) { it.copy(limitCount = newLimit.coerceIn(0, 100)) }

    fun updateAppWindow(appId: String, window: LimitWindow) =
        mutateRule(appId) { it.copy(windowName = window.name) }

    fun updateAppOverflow(appId: String, action: OverflowAction) =
        mutateRule(appId) { it.copy(overflowActionName = action.name) }

    fun addVipContact(appId: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        mutateRule(appId) { rule ->
            val updated = (NotiCapRepository.splitCsv(rule.vipContactsCsv) + trimmed).distinct()
            rule.copy(vipContactsCsv = updated.joinToString(","))
        }
    }

    fun removeVipContact(appId: String, name: String) = mutateRule(appId) { rule ->
        val updated = NotiCapRepository.splitCsv(rule.vipContactsCsv).filterNot { it.equals(name, true) }
        rule.copy(vipContactsCsv = updated.joinToString(","))
    }

    fun addPriorityKeyword(appId: String, keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        mutateRule(appId) { rule ->
            val updated = (NotiCapRepository.splitCsv(rule.priorityKeywordsCsv) + trimmed).distinct()
            rule.copy(priorityKeywordsCsv = updated.joinToString(","))
        }
    }

    fun removePriorityKeyword(appId: String, keyword: String) = mutateRule(appId) { rule ->
        val updated = NotiCapRepository.splitCsv(rule.priorityKeywordsCsv).filterNot { it.equals(keyword, true) }
        rule.copy(priorityKeywordsCsv = updated.joinToString(","))
    }

    fun toggleQuietSchedule(appId: String, enabled: Boolean) =
        mutateRule(appId) { it.copy(quietEnabled = enabled) }

    fun updateQuietScheduleHours(appId: String, startHour: Int, endHour: Int) = mutateRule(appId) {
        it.copy(quietStartHour = startHour.coerceIn(0, 23), quietEndHour = endHour.coerceIn(0, 23))
    }

    fun grantTemporaryPass(packageName: String, untilMs: Long) {
        mutateRule(packageName) { it.copy(tempPassUntilMs = untilMs) }
        showToast(if (untilMs > System.currentTimeMillis()) "Temporary pass granted" else "Pass cleared")
    }

    fun upsertChannelCap(
        packageName: String,
        channelName: String,
        limit: Int,
        window: LimitWindow,
        mode: AppMode,
    ) {
        val cleanName = channelName.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.upsertChannelCap(
                ChannelCapEntity(
                    packageName = packageName,
                    channelName = cleanName,
                    limitCount = limit.coerceIn(0, 100),
                    windowName = window.name,
                    modeName = mode.name,
                ),
            )
        }
    }

    fun deleteChannelCap(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.deleteChannelCap(id)
        }
    }

    fun toggleAppRepeatBreakthrough(appId: String, enabled: Boolean) =
        mutateRule(appId) { it.copy(repeatBreakthroughEnabled = enabled) }

    fun acceptAutoSuggestion(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.acceptAutoSuggestion(packageName)
            withContext(Dispatchers.Main) {
                NotiCapSoundPlayer.play(UiSound.SUCCESS)
                showToast("Updated limit from Smart Auto suggestion")
            }
        }
    }

    fun rejectAutoSuggestion(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.rejectAutoSuggestion(packageName)
            withContext(Dispatchers.Main) {
                showToast("Suggestion dismissed")
            }
        }
    }

    fun resetAutoLearning(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetAutoLearning(packageName)
            withContext(Dispatchers.Main) {
                showToast("Learning counters reset")
            }
        }
    }

    suspend fun computeCapPreview(
        packageName: String,
        mode: AppMode,
        limit: Int,
        window: LimitWindow,
    ): CapPreviewSummary = withContext(Dispatchers.IO) {
        repository.computeCapPreview(packageName, mode, limit, window)
    }

    suspend fun getRecentSendersForApp(packageName: String): List<String> = withContext(Dispatchers.IO) {
        val sinceMs = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000L
        repository.dao.getEventsForAppSince(packageName, sinceMs)
            .map { it.sender.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(12)
    }

    // --- Held Inbox, Biometric Lock & WorkManager ---

    fun setBiometricLockEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        _uiState.update {
            it.copy(
                biometricLockEnabled = enabled,
                isHeldUnlocked = true,
            )
        }
        viewModelScope.launch {
            repository.preferences.update { it.setBiometricLockEnabled(enabled) }
            showToast(if (enabled) "Biometric Held lock enabled" else "Biometric Held lock off")
        }
    }

    fun setHeldUnlocked(unlocked: Boolean) {
        _uiState.update { it.copy(isHeldUnlocked = unlocked) }
    }

    fun openHeldNotification(
        id: String,
        preferExactIntent: Boolean = true,
        removeFromHeld: Boolean = true,
        launcherContext: Context? = null,
    ) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            val ctx = launcherContext ?: appContext
            val cachedPi = if (preferExactIntent) {
                NotiCapListenerService.getCachedIntent(
                    eventId = ev.id,
                    sbnKey = ev.sbnKey,
                    packageName = ev.packageName,
                    sender = ev.sender,
                )
            } else {
                null
            }
            var openedAppOrIntent = false
            var openedSettingsFallback = false
            withContext(Dispatchers.Main) {
                if (cachedPi != null) {
                    openedAppOrIntent = DeviceIntegration.launchPendingIntent(ctx, cachedPi)
                }
                if (!openedAppOrIntent) {
                    openedAppOrIntent = DeviceIntegration.launchApp(ctx, ev.packageName)
                }
                if (!openedAppOrIntent) {
                    openedSettingsFallback = DeviceIntegration.openAppDetailsSettings(ctx, ev.packageName)
                }
            }
            if (removeFromHeld && openedAppOrIntent) {
                repository.dao.removeFromHeldInbox(ev.id)
                NotiCapListenerService.removeCachedIntent(ev.id, ev.sbnKey, ev.packageName, ev.sender)
            }
            withContext(Dispatchers.Main) {
                when {
                    openedAppOrIntent && cachedPi == null -> showToast("Opened ${ev.appName}")
                    openedSettingsFallback -> showToast("Opened ${ev.appName} info (no direct launch)")
                    !openedAppOrIntent -> showToast("Couldn't open ${ev.appName} — app may be uninstalled")
                }
            }
        }
    }

    fun openHeldNotificationUrl(url: String) {
        DeviceIntegration.openUrl(appContext, url)
    }

    fun notifyCopiedNotificationText() {
        showToast("Copied text")
    }

    fun openOriginatingAppSettings(packageName: String, appName: String) {
        DeviceIntegration.openAppNotificationSettings(appContext, packageName)
        showToast("Opened $appName notification settings")
    }

    fun deleteHeldNotification(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.removeFromHeldInbox(numericId)
            runCatching { NotiCapWorkManager.cancelSnoozeWakeup(appContext, numericId) }
            withContext(Dispatchers.Main) {
                showToast("Removed from Held inbox")
            }
        }
    }

    fun alwaysAllowSender(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            repository.dao.getRule(ev.packageName)?.let { rule ->
                val updated = (NotiCapRepository.splitCsv(rule.vipContactsCsv) + ev.sender).distinct()
                repository.dao.upsertRule(rule.copy(vipContactsCsv = updated.joinToString(",")))
            }
            repository.dao.removeFromHeldInbox(numericId)
            withContext(Dispatchers.Main) {
                showToast("${ev.sender} added as VIP")
            }
        }
    }

    fun allowHeldOnce(id: String, launcherContext: Context? = null) {
        openHeldNotification(id, preferExactIntent = true, removeFromHeld = true, launcherContext = launcherContext)
    }

    fun resumeAppFor30Min(packageName: String) {
        grantTemporaryPass(packageName, System.currentTimeMillis() + 30L * 60_000L)
    }

    fun raiseAppCapPlusOne(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val rule = repository.dao.getRule(packageName) ?: return@launch
            val next = (rule.limitCount + 1).coerceAtMost(100)
            repository.dao.upsertRule(rule.copy(limitCount = next))
            withContext(Dispatchers.Main) {
                showToast("${rule.appName} cap raised to $next")
            }
        }
    }

    fun toggleHeldPin(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            repository.dao.setHeldPinned(numericId, !ev.isPinned)
        }
    }

    fun snoozeHeldOneHour(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            val now = System.currentTimeMillis()
            val next = if (ev.snoozedUntilMs > now) 0L else now + 60L * 60_000L
            repository.dao.setHeldSnoozedUntil(numericId, next)
            if (next > 0L) {
                runCatching { NotiCapWorkManager.scheduleSnoozeWakeup(appContext, numericId, 60L) }
            } else {
                runCatching { NotiCapWorkManager.cancelSnoozeWakeup(appContext, numericId) }
            }
            withContext(Dispatchers.Main) {
                showToast(if (next > 0L) "Snoozed for 1 hour" else "Snooze cleared")
            }
        }
    }

    fun toggleHeldRead(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            repository.dao.setHeldRead(numericId, !ev.isRead)
        }
    }

    fun markAllHeldRead() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.markAllHeldRead()
            withContext(Dispatchers.Main) { showToast("All marked read") }
        }
    }

    fun clearAllHeld() {
        viewModelScope.launch(Dispatchers.IO) {
            val currentIds = repository.dao.getHeldEventsOnce().map { it.id }
            if (currentIds.isEmpty()) return@launch
            repository.dao.clearHeldInbox()
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(recentlyClearedHeldIds = currentIds) }
                showToast("Cleared ${currentIds.size} held alerts", actionLabel = "Undo", isUndoClearHeld = true)
            }
        }
    }

    fun clearHeldForApp(appId: String, appName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = repository.dao.getHeldEventsOnce().filter { it.packageName == appId }.map { it.id }
            if (ids.isEmpty()) return@launch
            repository.dao.clearHeldInboxForApp(appId)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(recentlyClearedHeldIds = ids) }
                showToast("Cleared $appName alerts", actionLabel = "Undo", isUndoClearHeld = true)
            }
        }
    }

    fun undoClearHeld() {
        val ids = _uiState.value.recentlyClearedHeldIds
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.restoreToHeldInbox(ids)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(recentlyClearedHeldIds = emptyList()) }
                showToast("Restored ${ids.size} alerts")
            }
        }
    }

    // --- Global Protection Defaults, Presets, Digests & Purge ---

    fun updateGlobalDefault(limit: Int, window: LimitWindow) {
        viewModelScope.launch {
            repository.preferences.update { it.setGlobalDefault(limit.coerceIn(0, 100), window) }
        }
    }

    fun applyGlobalDefaultToManualApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = repository.preferences.getOnce()
            repository.dao.getAllRulesOnce()
                .filter { it.modeName == AppMode.MANUAL.name }
                .forEach { rule ->
                    repository.dao.upsertRule(
                        rule.copy(
                            limitCount = prefs.globalDefaultLimit,
                            windowName = prefs.globalDefaultWindow.name,
                        ),
                    )
                }
            withContext(Dispatchers.Main) {
                showToast("Applied default rule to capped apps")
            }
        }
    }

    fun applyCapPreset(preset: CapPreset) {
        viewModelScope.launch(Dispatchers.IO) {
            val count = repository.applyCapPreset(preset)
            withContext(Dispatchers.Main) {
                showToast("${preset.label} preset applied to $count apps")
            }
        }
    }

    fun setGlobalRepeatBreakthrough(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.update { it.setRepeatBreakthroughEnabled(enabled) }
        }
    }

    fun setAutoPurgeDays(days: Int) {
        viewModelScope.launch {
            repository.preferences.update { it.setAutoPurgeDays(days) }
        }
    }

    fun setSmartDigestEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.update { it.setSmartDigestEnabled(enabled) }
            val slots = _uiState.value.digestSlots
            if (enabled) {
                runCatching { NotiCapWorkManager.scheduleNextDigest(appContext, slots) }
            } else {
                runCatching { NotiCapWorkManager.cancelDigest(appContext) }
            }
        }
    }

    fun updateSmartProfiles(transform: (SmartProtectionProfiles) -> SmartProtectionProfiles) {
        viewModelScope.launch {
            val current = repository.preferences.getOnce().smartProfiles
            val next = transform(current)
            repository.preferences.update { it.setSmartProfiles(next) }
            val updatedCount = runCatching {
                repository.applySmartProfilesToInstalledApps(next)
            }.getOrDefault(0)
            NotiCapSoundPlayer.play(UiSound.TAP)
            if (updatedCount > 0) {
                showToast("Updated $updatedCount protected app rules")
            }
        }
    }

    fun applySmartProfilesNow() {
        viewModelScope.launch {
            val profiles = repository.preferences.getOnce().smartProfiles
            val updatedCount = repository.applySmartProfilesToInstalledApps(profiles)
            NotiCapSoundPlayer.play(UiSound.SUCCESS)
            showToast(
                if (updatedCount > 0) {
                    "Protected $updatedCount media, live & security apps"
                } else {
                    "All media, live & security apps are already shielded"
                },
            )
        }
    }

    // --- User Presets, JSON Import/Export & GitHub Community Hub ---

    fun setPresetsSheetOpen(open: Boolean) {
        _uiState.update { it.copy(showPresetsSheet = open) }
    }

    fun saveUserPreset(preset: UserPreset) {
        viewModelScope.launch {
            val current = repository.preferences.getOnce().userPresets
            val filtered = current.filterNot { it.id == preset.id }
            val next = (listOf(preset) + filtered).take(40)
            repository.preferences.update { it.setUserPresets(next) }
            NotiCapSoundPlayer.play(UiSound.SUCCESS)
            showToast("Saved preset \"${preset.name}\"")
        }
    }

    fun deleteUserPreset(presetId: String) {
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val next = prefs.userPresets.filterNot { it.id == presetId }
            repository.preferences.update {
                it.setUserPresets(next)
                if (prefs.activeUserPresetId == presetId) it.setActiveUserPresetId(null)
            }
            showToast("Preset removed")
        }
    }

    fun applyUserPreset(preset: UserPreset) {
        viewModelScope.launch(Dispatchers.IO) {
            val count = repository.applyUserPreset(preset)
            withContext(Dispatchers.Main) {
                NotiCapSoundPlayer.play(UiSound.SUCCESS)
                showToast("\"${preset.name}\" applied to $count apps")
            }
        }
    }

    fun importPresetsFromJson(rawJson: String): Int {
        val parsed = PresetsManager.parseImportedPresets(rawJson)
        if (parsed.isEmpty()) {
            showToast("No valid preset found in JSON")
            return 0
        }
        viewModelScope.launch {
            val current = repository.preferences.getOnce().userPresets
            val next = (parsed + current).take(40)
            repository.preferences.update { it.setUserPresets(next) }
            NotiCapSoundPlayer.play(UiSound.SUCCESS)
            showToast("Imported ${parsed.size} preset${if (parsed.size == 1) "" else "s"}")
        }
        return parsed.size
    }

    fun fetchCommunityPresets() {
        _uiState.update { it.copy(communityPresetsState = CommunityPresetsState.Loading) }
        viewModelScope.launch {
            val result = PresetsManager.fetchCommunityPresetsFromGitHub()
            _uiState.update { it.copy(communityPresetsState = result) }
        }
    }

    fun dismissHomeWhatsNewCard() {
        _uiState.update { it.copy(dismissedHomeWhatsNewVersion = BuildConfig.VERSION_NAME) }
        viewModelScope.launch {
            repository.preferences.update {
                it.setDismissedHomeWhatsNewVersion(BuildConfig.VERSION_NAME)
            }
        }
    }

    // --- Local Backup, Rule Tester & UI Feedback ---

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    suspend fun importBackupJson(json: String): Int = repository.importBackupJson(json)

    fun setDemoSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isDemoSheetOpen = open) }
    }

    fun dismissBanner() {
        bannerJob?.cancel()
        _uiState.update { it.copy(activeBanner = null) }
    }

    fun interactWithBanner(opened: Boolean) {
        val b = _uiState.value.activeBanner ?: return
        dismissBanner()
        simulateUserSignal(b.appId, opened = opened)
    }

    fun sendTestNotifications(appId: String, count: Int, type: DemoNotifType = DemoNotifType.NORMAL) {
        val app = _uiState.value.apps.find { it.id == appId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            var held = 0
            var allowed = 0
            repeat(count.coerceIn(1, 10)) { idx ->
                val seq = testSeq++
                val sender = when (type) {
                    DemoNotifType.OTP_OR_BANK -> "Security Code"
                    DemoNotifType.CALL_OR_ALARM -> "Incoming Call"
                    DemoNotifType.NORMAL -> "${app.name} Test"
                }
                val preview = when (type) {
                    DemoNotifType.OTP_OR_BANK -> "Your verification code is ${482100 + seq}"
                    DemoNotifType.CALL_OR_ALARM -> "Missed call from Mom"
                    DemoNotifType.NORMAL -> "Sample alert #$seq for rule testing"
                }
                val category = when (type) {
                    DemoNotifType.CALL_OR_ALARM -> android.app.Notification.CATEGORY_CALL
                    else -> android.app.Notification.CATEGORY_MESSAGE
                }
                val decision = repository.evaluateIncomingNotification(
                    sbnKey = "local_test_${now}_$seq",
                    packageName = app.id,
                    sender = sender,
                    preview = preview,
                    category = category,
                    timestampMs = now + idx * 10L,
                )
                if (decision.verdict == FilterVerdict.ALLOW || decision.verdict == FilterVerdict.EXCEPTION) {
                    allowed++
                    if (idx == 0) {
                        withContext(Dispatchers.Main) {
                            showBanner(
                                ActiveBanner(
                                    id = "banner_$seq",
                                    appId = app.id,
                                    appName = app.name,
                                    appColor = app.color,
                                    appIconKey = app.iconKey,
                                    sender = sender,
                                    preview = preview,
                                    exceptionReason = decision.exceptionReason,
                                ),
                            )
                        }
                    }
                } else {
                    held++
                }
            }
            withContext(Dispatchers.Main) {
                showToast("Rule test: $allowed allowed, $held held")
            }
        }
    }

    private fun showBanner(banner: ActiveBanner) {
        bannerJob?.cancel()
        _uiState.update { it.copy(activeBanner = banner) }
        bannerJob = viewModelScope.launch {
            delay(4500L)
            _uiState.update { it.copy(activeBanner = null) }
        }
    }

    fun simulateUserSignal(appId: String, opened: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.recordUserSignal(
                packageName = appId,
                openedDelta = if (opened) 1 else 0,
                dismissedDelta = if (!opened) 1 else 0,
            )
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _uiState.update { it.copy(toast = null) }
    }

    fun showToast(text: String, actionLabel: String? = null, isUndoClearHeld: Boolean = false) {
        toastJob?.cancel()
        val msg = ToastMessage(
            id = System.currentTimeMillis(),
            text = text,
            actionLabel = actionLabel,
            isUndoClearHeld = isUndoClearHeld,
        )
        _uiState.update { it.copy(toast = msg) }
        toastJob = viewModelScope.launch {
            delay(if (isUndoClearHeld) 5500L else 2800L)
            _uiState.update { it.copy(toast = null) }
        }
    }

    fun formatFocusCountdown(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return "%02d:%02d".format(m, s)
    }

    private fun mapEntityToApp(
        entity: AppRuleEntity,
        recentEvents: List<NotificationEventEntity>,
        todayStart: Long,
        nowMs: Long,
    ): ManagedApp {
        val window = LimitWindow.entries.firstOrNull { it.name == entity.windowName } ?: LimitWindow.DAY
        val windowStart = repository.windowStartMillis(window, nowMs)
        val appEvents = recentEvents.filter { it.packageName == entity.packageName }
        val usedInWindow = appEvents.count { it.timestampMs >= windowStart && it.status == "ALLOWED" }
        val allowedToday = appEvents.count {
            it.timestampMs >= todayStart && (it.status == "ALLOWED" || it.status == "EXCEPTION")
        }
        val heldToday = appEvents.count {
            it.timestampMs >= todayStart && (it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED")
        }
        val daysElapsed = ((nowMs - entity.firstSeenMs) / (24L * 60L * 60L * 1000L)).toInt().coerceAtLeast(0)

        return ManagedApp(
            id = entity.packageName,
            name = entity.appName,
            category = AppCategory.entries.firstOrNull { it.name == entity.categoryName } ?: AppCategory.SOCIAL,
            iconKey = entity.iconKey,
            color = Color(entity.colorArgb),
            mode = AppMode.entries.firstOrNull { it.name == entity.modeName } ?: AppMode.MANUAL,
            limit = entity.limitCount,
            window = window,
            overflowAction = OverflowAction.entries.firstOrNull { it.name == entity.overflowActionName } ?: OverflowAction.HOLD,
            usedInWindow = usedInWindow,
            allowedToday = allowedToday,
            heldToday = heldToday,
            vipContacts = NotiCapRepository.splitCsv(entity.vipContactsCsv),
            priorityKeywords = NotiCapRepository.splitCsv(entity.priorityKeywordsCsv),
            quietSchedule = QuietSchedule(entity.quietEnabled, entity.quietStartHour, entity.quietEndHour),
            alwaysAllowAll = entity.alwaysAllowAll,
            tempPassUntilMs = entity.tempPassUntilMs,
            repeatBreakthroughEnabled = entity.repeatBreakthroughEnabled,
            signals = AutoSignals(
                opened = entity.openedCount,
                dismissed = entity.dismissedCount,
                ignored = entity.ignoredCount,
                peakHourLabel = entity.peakHourBucket,
                learningDaysElapsed = daysElapsed,
                suggestedLimit = entity.suggestedLimit,
                confidence = ConfidenceLevel.entries.firstOrNull { it.name == entity.confidenceName } ?: ConfidenceLevel.LOW,
                reason = entity.suggestionReason,
                suggestionState = SuggestionState.entries.firstOrNull { it.name == entity.suggestionStateName } ?: SuggestionState.PENDING,
            ),
        )
    }

    private fun computeSevenDayStats(events: List<NotificationEventEntity>, nowMs: Long): List<DailyStat> {
        val cal = Calendar.getInstance()
        return (6 downTo 0).map { daysAgo ->
            cal.timeInMillis = nowMs - daysAgo * 24L * 3_600_000L
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val start = cal.timeInMillis
            val end = start + 24L * 3_600_000L
            val dayEvents = events.filter { it.timestampMs in start until end }
            val allowed = dayEvents.count { it.status == "ALLOWED" || it.status == "EXCEPTION" }
            val held = dayEvents.count { it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED" }
            val label = synchronized(dayFormatter) { dayFormatter.format(Date(start)) }
            DailyStat(dayLabel = label, allowed = allowed, held = held)
        }
    }

    private fun computeAnalyticsSummary(
        events: List<NotificationEventEntity>,
        apps: List<ManagedApp>,
    ): AnalyticsSummary {
        val held = events.count { it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED" }
        val allowed = events.count { it.status == "ALLOWED" }
        val exceptions = events.count { it.status == "EXCEPTION" }
        val total = (held + allowed + exceptions).coerceAtLeast(1)
        val quietRate = if (held + allowed + exceptions == 0) 0 else ((held * 100f) / total.toFloat()).toInt()
        val appMap = apps.associateBy { it.id }
        val topNoisy = events
            .groupBy { it.packageName }
            .map { (pkg, list) ->
                AppShareEntry(
                    packageName = pkg,
                    appName = appMap[pkg]?.name ?: list.firstOrNull()?.appName ?: pkg,
                    heldCount = list.count { it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED" },
                    allowedCount = list.count { it.status == "ALLOWED" || it.status == "EXCEPTION" },
                )
            }
            .sortedByDescending { it.total }
            .take(5)

        return AnalyticsSummary(
            totalHeld7d = held,
            totalAllowed7d = allowed,
            totalExceptions7d = exceptions,
            quietRatePercent = quietRate,
            avgHeldPerDay = held / 7f,
            focusMinutesSaved7d = (held * 1.4f).toInt(),
            topNoisyApps = topNoisy,
        )
    }

    private data class ComputedSnapshot(
        val prefs: StoredPreferences,
        val listenerConnected: Boolean,
        val apps: List<ManagedApp>,
        val held: List<HeldNotification>,
        val exactHeldToday: Int,
        val exactAllowedToday: Int,
        val exactHeldWeek: Int,
        val heldInboxCount: Int,
        val remainingFocus: Int,
        val activeRecurringLabel: String?,
        val dailyStats: List<DailyStat>,
        val analyticsSummary: AnalyticsSummary,
        val engineStats: EnginePrecisionStats,
    )

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E,
    )
}
