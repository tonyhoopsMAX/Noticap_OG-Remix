package com.noticap_re.nipkilabs

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.noticap_re.nipkilabs.data.CapPreviewSummary
import com.noticap_re.nipkilabs.data.MainTab
import com.noticap_re.nipkilabs.data.UserPreset
import com.noticap_re.nipkilabs.data.firebase.findActivity
import com.noticap_re.nipkilabs.ui.components.AppQuickEditSheet
import com.noticap_re.nipkilabs.ui.components.ArcadeSheet
import com.noticap_re.nipkilabs.ui.components.CloudBackupSheet
import com.noticap_re.nipkilabs.ui.components.FloatingToastPill
import com.noticap_re.nipkilabs.ui.components.FocusSchedulesSheet
import com.noticap_re.nipkilabs.ui.components.GuideHandbookSheet
import com.noticap_re.nipkilabs.ui.components.HeadsUpNotificationBanner
import com.noticap_re.nipkilabs.ui.components.IndieTermsSheet
import com.noticap_re.nipkilabs.ui.components.LeaderboardSheet
import com.noticap_re.nipkilabs.ui.components.NotiCapBottomBar
import com.noticap_re.nipkilabs.ui.components.PostSetupChangelogWindow
import com.noticap_re.nipkilabs.ui.components.RuleTestSheet
import com.noticap_re.nipkilabs.ui.components.SplashIntroScreen
import com.noticap_re.nipkilabs.ui.components.TemporaryPassSheet
import com.noticap_re.nipkilabs.ui.components.UserPresetsSheet
import com.noticap_re.nipkilabs.ui.screens.AppDetailScreen
import com.noticap_re.nipkilabs.ui.screens.AppVersionScreen
import com.noticap_re.nipkilabs.ui.screens.AppsScreen
import com.noticap_re.nipkilabs.ui.screens.HeldScreen
import com.noticap_re.nipkilabs.ui.screens.HomeScreen
import com.noticap_re.nipkilabs.ui.screens.InsightsScreen
import com.noticap_re.nipkilabs.ui.screens.OnboardingScreen
import com.noticap_re.nipkilabs.ui.screens.SettingsScreen
import com.noticap_re.nipkilabs.ui.theme.NotiCapTheme
import com.noticap_re.nipkilabs.util.BiometricLockHelper
import com.noticap_re.nipkilabs.util.PresetsManager
import com.noticap_re.nipkilabs.viewmodel.NotiCapViewModel
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: NotiCapViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            NotiCapTheme(
                themeMode = state.themeMode,
                designTheme = state.designTheme,
                appLanguage = state.appLanguage,
                fontStyle = state.appFontStyle,
            ) {
                NotiCapOgRoot(viewModel = viewModel, state = state)
            }
        }
    }
}

@Composable
private fun NotiCapOgRoot(
    viewModel: NotiCapViewModel,
    state: com.noticap_re.nipkilabs.data.NotiCapUiState,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val activityContext = LocalContext.current
    val selectedApp = state.selectedAppId?.let { id -> state.apps.find { it.id == id } }
    var quickEditAppId by rememberSaveable { mutableStateOf<String?>(null) }
    var tempPassAppId by rememberSaveable { mutableStateOf<String?>(null) }
    var showGuideSheet by rememberSaveable { mutableStateOf(false) }
    var showTermsSheet by rememberSaveable { mutableStateOf(false) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var splashReplayKey by rememberSaveable { mutableStateOf(0) }
    var splashRestartLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var openThemeStudioToken by rememberSaveable { mutableStateOf(0) }
    var pendingExportPreset by androidx.compose.runtime.remember { mutableStateOf<UserPreset?>(null) }

    val applyThemeAndRestart: (com.noticap_re.nipkilabs.ui.theme.DesignTheme) -> Unit = { theme ->
        val changed = theme != state.designTheme
        viewModel.setDesignTheme(theme)
        if (changed) {
            splashRestartLabel = "Applying ${theme.label}…"
            splashReplayKey += 1
            showSplash = true
        }
    }

    val quickEditApp = quickEditAppId?.let { id -> state.apps.find { it.id == id } }
    val tempPassApp = tempPassAppId?.let { id -> state.apps.find { it.id == id } }

    val scope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshDevicePermissions()
                    viewModel.onAppLifecycleChanged(true)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.onAppLifecycleChanged(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackupJson()
                val ok = runCatching {
                    activityContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    true
                }.getOrDefault(false)
                viewModel.showToast(if (ok) "Backup saved locally" else "Could not write backup file")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    activityContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (text.isNullOrBlank()) {
                    viewModel.showToast("Could not read backup file")
                } else {
                    val count = runCatching { viewModel.importBackupJson(text) }.getOrDefault(-1)
                    viewModel.showToast(if (count >= 0) "Restored $count app rules" else "Invalid backup file")
                }
            }
        }
    }

    val exportPresetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val target = pendingExportPreset
        pendingExportPreset = null
        if (uri != null && target != null) {
            scope.launch {
                val json = PresetsManager.exportPresetJson(target)
                val ok = runCatching {
                    activityContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    true
                }.getOrDefault(false)
                viewModel.showToast(if (ok) "Exported \"${target.name}\"" else "Could not write preset file")
            }
        }
    }

    val importPresetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    activityContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (text.isNullOrBlank()) {
                    viewModel.showToast("Could not read preset file")
                } else {
                    viewModel.importPresetsFromJson(text)
                }
            }
        }
    }

    val postNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onPostNotificationPermissionResult(granted)
    }

    val requestBiometricUnlock: () -> Unit = {
        val fragmentActivity = activityContext.findActivity() as? FragmentActivity
        if (fragmentActivity == null) {
            viewModel.showToast("Biometric unlock requires an active screen")
        } else {
            BiometricLockHelper.authenticate(
                activity = fragmentActivity,
                onSuccess = { viewModel.setHeldUnlocked(true) },
                onError = { msg -> viewModel.showToast(msg) },
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.showOnboarding) {
            OnboardingScreen(
                step = state.onboardingStep,
                selectedLanguage = state.appLanguage,
                selectedCountryCode = state.countryCode,
                selectedTheme = state.designTheme,
                checklist = state.checklist,
                hyperOsProfile = state.hyperOsProfile,
                activePreset = state.activePreset,
                smartProfiles = state.smartProfiles,
                onSelectLanguage = viewModel::setAppLanguage,
                onSelectCountry = viewModel::setCountryCode,
                onSelectDesignTheme = viewModel::setDesignTheme,
                onApplyPreset = viewModel::applyCapPreset,
                onUpdateSmartProfiles = viewModel::updateSmartProfiles,
                onOpenGuide = { showGuideSheet = true },
                onOpenTerms = { showTermsSheet = true },
                onSetStep = viewModel::setOnboardingStep,
                onToggleChecklist = viewModel::toggleChecklistItem,
                onSetHyperOsProfile = viewModel::setHyperOsProfile,
                onRequestPostNotifPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.toggleChecklistItem("postNotifications")
                    }
                },
                onFinish = viewModel::completeOnboarding,
            )
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (selectedApp == null && !state.showAppVersionScreen) {
                        NotiCapBottomBar(
                            currentTab = state.currentTab,
                            heldCount = state.totalHeldToday,
                            hasMissingPermission = state.hasMissingRequiredPermission || !state.serviceRunning,
                            floating = state.floatingNavBarEnabled,
                            blurEnabled = state.navBarBlurEnabled,
                            onSelectTab = viewModel::selectTab,
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (state.showAppVersionScreen) {
                        AppVersionScreen(
                            autoUpdateEnabled = state.autoUpdateEnabled,
                            updateResult = state.updateCheckResult,
                            onBack = { viewModel.setAppVersionScreenOpen(false) },
                            onCheckForUpdates = { viewModel.checkForUpdates(silentIfCurrent = false) },
                            onToggleAutoUpdate = viewModel::setAutoUpdateEnabled,
                            onOpenUrl = viewModel::openExternalUrl,
                        )
                    } else {
                        AnimatedContent(
                            targetState = selectedApp,
                            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                            contentKey = { it?.id },
                            label = "app_detail_nav",
                        ) { activeDetailApp ->
                            if (activeDetailApp != null) {
                                val capPreview by produceState<CapPreviewSummary?>(
                                    initialValue = null,
                                    activeDetailApp.id,
                                    activeDetailApp.mode,
                                    activeDetailApp.limit,
                                    activeDetailApp.window,
                                ) {
                                    value = viewModel.computeCapPreview(
                                        activeDetailApp.id,
                                        activeDetailApp.mode,
                                        activeDetailApp.limit,
                                        activeDetailApp.window,
                                    )
                                }
                                val recentSenders by produceState<List<String>>(
                                    initialValue = emptyList(),
                                    activeDetailApp.id,
                                ) {
                                    value = viewModel.getRecentSendersForApp(activeDetailApp.id)
                                }

                                AppDetailScreen(
                                    app = activeDetailApp,
                                    learningPeriodDays = 7,
                                    channelCaps = state.channelCaps.filter { it.packageName == activeDetailApp.id },
                                    recentSenders = recentSenders,
                                    capPreview = capPreview,
                                    onBack = viewModel::closeAppDetail,
                                    onModeChange = { viewModel.updateAppMode(activeDetailApp.id, it) },
                                    onLimitChange = { viewModel.updateAppLimit(activeDetailApp.id, it) },
                                    onWindowChange = { viewModel.updateAppWindow(activeDetailApp.id, it) },
                                    onOverflowChange = { viewModel.updateAppOverflow(activeDetailApp.id, it) },
                                    onGrantTempPass = { untilMs -> viewModel.grantTemporaryPass(activeDetailApp.id, untilMs) },
                                    onUpsertChannelCap = { channelName, limit, window, mode ->
                                        viewModel.upsertChannelCap(activeDetailApp.id, channelName, limit, window, mode)
                                    },
                                    onDeleteChannelCap = viewModel::deleteChannelCap,
                                    onToggleRepeatBreakthrough = { viewModel.toggleAppRepeatBreakthrough(activeDetailApp.id, it) },
                                    onAddVip = { viewModel.addVipContact(activeDetailApp.id, it) },
                                    onRemoveVip = { viewModel.removeVipContact(activeDetailApp.id, it) },
                                    onAddKeyword = { viewModel.addPriorityKeyword(activeDetailApp.id, it) },
                                    onRemoveKeyword = { viewModel.removePriorityKeyword(activeDetailApp.id, it) },
                                    onToggleQuiet = { viewModel.toggleQuietSchedule(activeDetailApp.id, it) },
                                    onUpdateQuietHours = { start, end ->
                                        viewModel.updateQuietScheduleHours(activeDetailApp.id, start, end)
                                    },
                                    onAcceptSuggestion = { viewModel.acceptAutoSuggestion(activeDetailApp.id) },
                                    onRejectSuggestion = { viewModel.rejectAutoSuggestion(activeDetailApp.id) },
                                    onResetLearning = { viewModel.resetAutoLearning(activeDetailApp.id) },
                                )
                            } else {
                                AnimatedContent(
                                    targetState = state.currentTab,
                                    transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
                                    label = "main_tab",
                                ) { tab ->
                                    when (tab) {
                                        MainTab.HOME -> HomeScreen(
                                            state = state,
                                            countdownText = viewModel.formatFocusCountdown(state.focusSecondsRemaining),
                                            onToggleMaster = viewModel::toggleMaster,
                                            onStartFocus = viewModel::startFocus,
                                            onStopFocus = viewModel::stopFocus,
                                            onFixService = viewModel::fixServiceHealth,
                                            onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                                            onRequestPostNotifPermission = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    viewModel.toggleChecklistItem("postNotifications")
                                                }
                                            },
                                            onOpenBatterySettings = { viewModel.toggleChecklistItem("battery") },
                                            onOpenAppDetail = viewModel::openAppDetail,
                                            onQuickEditApp = { quickEditAppId = it },
                                            onViewHeld = { viewModel.selectTab(MainTab.HELD) },
                                            onViewAllApps = { viewModel.selectTab(MainTab.APPS) },
                                            onRunHealthCheck = viewModel::runLiveHealthCheck,
                                            onExtendFocus = { viewModel.extendFocus(15) },
                                            onRefreshQuote = { viewModel.refreshDailyQuoteAndHoliday() },
                                            onOpenFocusSchedules = { viewModel.setFocusSchedulesSheetOpen(true) },
                                            onPinClassicWidget = viewModel::pinClassicWidget,
                                            onOpenArcade = { viewModel.setArcadeSheetOpen(true) },
                                            onOpenLeaderboard = { viewModel.setLeaderboardSheetOpen(true) },
                                            onOpenPresets = { viewModel.setPresetsSheetOpen(true) },
                                            onOpenThemeStudio = {
                                                openThemeStudioToken += 1
                                                viewModel.selectTab(MainTab.SETTINGS)
                                            },
                                            onDismissWhatsNew = viewModel::dismissHomeWhatsNewCard,
                                        )
                                        MainTab.APPS -> AppsScreen(
                                            state = state,
                                            onSearchChange = viewModel::updateSearchQuery,
                                            onFilterChange = viewModel::setAppsFilter,
                                            onOpenAppDetail = viewModel::openAppDetail,
                                            onToggleBulkSelect = viewModel::toggleBulkSelect,
                                            onClearBulkSelection = viewModel::clearBulkSelection,
                                            onApplyBulkRule = viewModel::applyBulkRule,
                                            onGrantTempPass = viewModel::grantTemporaryPass,
                                            onApplyPreset = viewModel::applyCapPreset,
                                            onSyncApps = viewModel::resyncInstalledApps,
                                            onFixService = viewModel::fixServiceHealth,
                                            onUpdateAppMode = viewModel::updateAppMode,
                                            onUpdateAppLimit = viewModel::updateAppLimit,
                                            onUpdateAppWindow = viewModel::updateAppWindow,
                                            onUpdateAppOverflow = viewModel::updateAppOverflow,
                                            onToggleAppQuiet = viewModel::toggleQuietSchedule,
                                        )
                                        MainTab.HELD -> HeldScreen(
                                            state = state,
                                            onOpen = { notifId ->
                                                viewModel.openHeldNotification(
                                                    id = notifId,
                                                    preferExactIntent = true,
                                                    removeFromHeld = true,
                                                    launcherContext = activityContext,
                                                )
                                            },
                                            onDelete = viewModel::deleteHeldNotification,
                                            onAlwaysAllowSender = viewModel::alwaysAllowSender,
                                            onClearAll = viewModel::clearAllHeld,
                                            onClearApp = viewModel::clearHeldForApp,
                                            onFixService = viewModel::fixServiceHealth,
                                            onOpenWithApp = { id, preferExact, removeAfter, ctx ->
                                                viewModel.openHeldNotification(
                                                    id = id,
                                                    preferExactIntent = preferExact,
                                                    removeFromHeld = removeAfter,
                                                    launcherContext = ctx,
                                                )
                                            },
                                            onOpenAppSettings = viewModel::openOriginatingAppSettings,
                                            onOpenAppRules = viewModel::openAppDetail,
                                            onOpenPresets = { viewModel.setPresetsSheetOpen(true) },
                                            onOpenUrl = viewModel::openHeldNotificationUrl,
                                            onCopiedText = viewModel::notifyCopiedNotificationText,
                                            onTogglePin = viewModel::toggleHeldPin,
                                            onSnooze1h = viewModel::snoozeHeldOneHour,
                                            onToggleRead = viewModel::toggleHeldRead,
                                            onMarkAllRead = viewModel::markAllHeldRead,
                                            onAllowOnce = { id -> viewModel.allowHeldOnce(id, activityContext) },
                                            onResume30mForApp = viewModel::resumeAppFor30Min,
                                            onRaiseCapForApp = viewModel::raiseAppCapPlusOne,
                                            onCapChannel = { pkg, channelName, limit, window, mode ->
                                                viewModel.upsertChannelCap(pkg, channelName, limit, window, mode)
                                            },
                                            onRequestBiometricUnlock = requestBiometricUnlock,
                                        )
                                        MainTab.INSIGHTS -> InsightsScreen(
                                            state = state,
                                            onOpenAppDetail = viewModel::openAppDetail,
                                            onAcceptAutoSuggestion = viewModel::acceptAutoSuggestion,
                                            onRejectAutoSuggestion = viewModel::rejectAutoSuggestion,
                                            onResetAutoLearning = viewModel::resetAutoLearning,
                                        )
                                        MainTab.SETTINGS -> SettingsScreen(
                                            state = state,
                                            onUpdateGlobalDefault = viewModel::updateGlobalDefault,
                                            onApplyGlobalToManual = viewModel::applyGlobalDefaultToManualApps,
                                            onApplyPreset = viewModel::applyCapPreset,
                                            onUpdateSmartProfiles = viewModel::updateSmartProfiles,
                                            onApplySmartProfilesNow = viewModel::applySmartProfilesNow,
                                            onSetRepeatBreakthrough = viewModel::setGlobalRepeatBreakthrough,
                                            onSetAutoPurgeDays = viewModel::setAutoPurgeDays,
                                            onSetHyperOsProfile = viewModel::setHyperOsProfile,
                                            onToggleChecklist = viewModel::toggleChecklistItem,
                                            onRequestPostNotifPermission = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    viewModel.toggleChecklistItem("postNotifications")
                                                }
                                            },
                                            onOpenOemBatterySaver = viewModel::openOemBatterySaver,
                                            onOpenRuleTester = { viewModel.setDemoSheetOpen(true) },
                                            onReplayOnboarding = viewModel::replayOnboarding,
                                            onOpenGuide = { showGuideSheet = true },
                                            onOpenTerms = { showTermsSheet = true },
                                            onSetSmartDigest = viewModel::setSmartDigestEnabled,
                                            onOpenFocusSchedules = { viewModel.setFocusSchedulesSheetOpen(true) },
                                            onSetBiometricLock = viewModel::setBiometricLockEnabled,
                                            onSelectLanguage = viewModel::setAppLanguage,
                                            onSelectCountry = viewModel::setCountryCode,
                                            onSelectFontStyle = viewModel::setAppFontStyle,
                                            onSelectThemeMode = viewModel::setThemeMode,
                                            onSelectDesignTheme = applyThemeAndRestart,
                                            onSelectFestivalOverride = viewModel::setFestivalOverride,
                                            onSetInAppSounds = viewModel::setInAppSoundsEnabled,
                                            onSelectSoundPack = viewModel::setSoundPack,
                                            onSetIntroMelody = viewModel::setIntroMelodyEnabled,
                                            onSetFloatingNavBar = viewModel::setFloatingNavBarEnabled,
                                            onSetNavBarBlur = viewModel::setNavBarBlurEnabled,
                                            onSetFunExtras = viewModel::setFunExtrasEnabled,
                                            onSetOnlineQuotesAndHolidays = viewModel::setOnlineQuotesAndHolidaysEnabled,
                                            onOpenArcade = { viewModel.setArcadeSheetOpen(true) },
                                            onOpenLeaderboard = { viewModel.setLeaderboardSheetOpen(true) },
                                            onPinClassicWidget = viewModel::pinClassicWidget,
                                            onOpenCloudBackup = { viewModel.setCloudBackupSheetOpen(true) },
                                            onOpenAppVersion = { viewModel.setAppVersionScreenOpen(true) },
                                            onOpenPresetsHub = { viewModel.setPresetsSheetOpen(true) },
                                            openThemeStudioToken = openThemeStudioToken,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HeadsUpNotificationBanner(
            banner = state.activeBanner,
            onOpen = { viewModel.interactWithBanner(opened = true) },
            onDismiss = { viewModel.interactWithBanner(opened = false) },
            onClose = viewModel::dismissBanner,
        )

        FloatingToastPill(
            toast = state.toast,
            onAction = {
                if (state.toast?.isUndoClearHeld == true) {
                    viewModel.undoClearHeld()
                } else {
                    viewModel.dismissToast()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (state.showOnboarding || selectedApp != null) 28.dp else 104.dp),
        )

        if (quickEditApp != null) {
            AppQuickEditSheet(
                app = quickEditApp,
                onDismiss = { quickEditAppId = null },
                onModeChange = { viewModel.updateAppMode(quickEditApp.id, it) },
                onLimitChange = { viewModel.updateAppLimit(quickEditApp.id, it) },
                onWindowChange = { viewModel.updateAppWindow(quickEditApp.id, it) },
                onOverflowChange = { viewModel.updateAppOverflow(quickEditApp.id, it) },
                onToggleQuiet = { viewModel.toggleQuietSchedule(quickEditApp.id, it) },
                onOpenTempPass = {
                    val targetId = quickEditApp.id
                    quickEditAppId = null
                    tempPassAppId = targetId
                },
                onOpenFullDetail = {
                    val targetId = quickEditApp.id
                    quickEditAppId = null
                    viewModel.openAppDetail(targetId)
                },
            )
        }

        if (tempPassApp != null) {
            TemporaryPassSheet(
                app = tempPassApp,
                onDismiss = { tempPassAppId = null },
                onGrantPassUntil = { untilMs ->
                    viewModel.grantTemporaryPass(tempPassApp.id, untilMs)
                    tempPassAppId = null
                },
            )
        }

        if (state.isDemoSheetOpen) {
            RuleTestSheet(
                apps = state.apps,
                onDismiss = { viewModel.setDemoSheetOpen(false) },
                onSendTestNotifications = viewModel::sendTestNotifications,
                onRecordSignal = viewModel::simulateUserSignal,
            )
        }

        if (state.showFocusSchedulesSheet) {
            FocusSchedulesSheet(
                schedules = state.recurringFocusSchedules,
                digestSlots = state.digestSlots,
                smartDigestEnabled = state.smartDigestEnabled,
                onAddSchedule = viewModel::addRecurringFocusSchedule,
                onToggleSchedule = viewModel::toggleRecurringFocusSchedule,
                onDeleteSchedule = viewModel::deleteRecurringFocusSchedule,
                onToggleDigestSlot = viewModel::toggleDigestSlot,
                onDismiss = { viewModel.setFocusSchedulesSheetOpen(false) },
            )
        }

        if (state.showArcadeSheet) {
            ArcadeSheet(
                calmCoins = state.calmCoins,
                unlockedHats = state.unlockedHats,
                equippedHat = state.equippedHat,
                unlockedAmbients = state.unlockedAmbients,
                equippedAmbient = state.equippedAmbient,
                onEarnCoins = viewModel::earnCalmCoins,
                onSelectHat = viewModel::selectOrBuyHat,
                onSelectAmbient = viewModel::selectOrBuyAmbient,
                onDismiss = { viewModel.setArcadeSheetOpen(false) },
            )
        }

        if (state.showLeaderboardSheet) {
            LeaderboardSheet(
                signedInUser = state.signedInUser,
                isSigningIn = state.isSigningIn,
                authError = state.authError,
                period = state.leaderboardPeriod,
                entries = state.leaderboardEntries,
                isLoading = state.leaderboardLoading,
                error = state.leaderboardError,
                nickname = state.leaderboardNickname,
                countryCode = state.countryCode,
                publicEntry = state.leaderboardPublic,
                onSignInWithGoogle = { viewModel.signInWithGoogle(activityContext) },
                onSignOut = viewModel::signOutFromGoogle,
                onSelectPeriod = viewModel::selectLeaderboardPeriod,
                onSelectCountry = viewModel::setCountryCode,
                onSyncScore = viewModel::syncLeaderboardScore,
                onDeleteOwnEntry = viewModel::deleteOwnLeaderboardEntry,
                onDismiss = { viewModel.setLeaderboardSheetOpen(false) },
            )
        }

        if (state.showCloudBackupSheet) {
            CloudBackupSheet(
                signedInUser = state.signedInUser,
                isSigningIn = state.isSigningIn,
                authError = state.authError,
                cloudBackupBusy = state.cloudBackupBusy,
                cloudBackupStatus = state.cloudBackupStatus,
                onSignInWithGoogle = { viewModel.signInWithGoogle(activityContext) },
                onSignOut = viewModel::signOutFromGoogle,
                onUploadCloudBackup = viewModel::uploadCloudBackup,
                onRestoreCloudBackup = viewModel::restoreCloudBackup,
                onExportLocalJson = { exportBackupLauncher.launch("noticap_og_backup.json") },
                onImportLocalJson = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                onDismiss = { viewModel.setCloudBackupSheetOpen(false) },
            )
        }

        if (state.showPresetsSheet) {
            UserPresetsSheet(
                activeCapPreset = state.activePreset,
                activeUserPresetId = state.activeUserPresetId,
                userPresets = state.userPresets,
                currentSmartProfiles = state.smartProfiles,
                communityState = state.communityPresetsState,
                onApplyCapPreset = viewModel::applyCapPreset,
                onApplyUserPreset = viewModel::applyUserPreset,
                onSaveUserPreset = viewModel::saveUserPreset,
                onDeleteUserPreset = viewModel::deleteUserPreset,
                onExportPreset = { preset ->
                    pendingExportPreset = preset
                    val safeName = preset.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "preset" }
                    exportPresetLauncher.launch("noticap_preset_$safeName.json")
                },
                onImportFromFile = {
                    importPresetLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onImportFromJson = viewModel::importPresetsFromJson,
                onFetchCommunity = viewModel::fetchCommunityPresets,
                onOpenGitHubUrl = viewModel::openExternalUrl,
                onDismiss = { viewModel.setPresetsSheetOpen(false) },
            )
        }

        if (showGuideSheet) {
            GuideHandbookSheet(
                onDismiss = { showGuideSheet = false },
                onOpenTerms = {
                    showGuideSheet = false
                    showTermsSheet = true
                },
            )
        }

        if (showTermsSheet) {
            IndieTermsSheet(
                onDismiss = { showTermsSheet = false },
                showAcceptAction = false,
                onAccept = { showTermsSheet = false },
            )
        }

        PostSetupChangelogWindow(
            visible = state.showPostSetupChangelog && !showSplash,
            onDismiss = viewModel::dismissPostSetupChangelog,
        )

        SplashIntroScreen(
            visible = showSplash,
            equippedHat = state.equippedHat,
            equippedAmbient = state.equippedAmbient,
            funExtrasEnabled = state.funExtrasEnabled,
            introMelodyEnabled = state.introMelodyEnabled,
            dailyQuote = state.dailyQuote,
            activeFestival = state.activeFestival,
            durationMs = if (splashRestartLabel != null) 1800L else 2600L,
            replayKey = splashReplayKey,
            restartLabel = splashRestartLabel,
            onFinished = {
                showSplash = false
                splashRestartLabel = null
            },
        )
    }
}
