package com.noticap_re.nipkilabs.data

import androidx.compose.ui.graphics.Color
import com.noticap_re.nipkilabs.ui.theme.DesignTheme
import com.noticap_re.nipkilabs.ui.theme.AppFontStyle
import com.noticap_re.nipkilabs.ui.theme.ThemeMode
import com.noticap_re.nipkilabs.util.AppLanguage
import com.noticap_re.nipkilabs.util.HealthCheckReport
import com.noticap_re.nipkilabs.util.UpdateCheckResult
import java.util.Calendar

enum class MainTab(val label: String) {
    HOME("Home"),
    APPS("Apps"),
    HELD("Held"),
    INSIGHTS("Insights"),
    SETTINGS("Settings"),
}

enum class LimitWindow(val label: String, val shortLabel: String) {
    MINUTE("Minute", "min"),
    HOUR("Hour", "hr"),
    DAY("Day", "day"),
    WEEK("Week", "wk"),
}

enum class AppMode(val label: String) {
    MANUAL("Manual"),
    AUTO("Auto"),
    FIRST_THEN_HOLD("1st Only"),
    UNLIMITED("Unlimited"),
}

enum class OverflowAction(val label: String, val description: String) {
    HOLD("Hold silently", "Save in Held inbox with no sound or popup"),
    BUNDLE("Bundle into summary", "Group extra alerts into one quiet summary"),
    DISMISS("Dismiss", "Drop extra alerts permanently"),
}

enum class ConfidenceLevel(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
}

enum class AppsFilter(val label: String) {
    ALL("All"),
    LIMITED("Capped"),
    AUTO("Auto"),
    UNLIMITED("Unlimited"),
}

enum class HeldFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    UNREAD("Unread"),
    SNOOZED("Snoozed"),
}

enum class AppCategory(val label: String) {
    MESSAGING("Messaging"),
    SOCIAL("Social"),
    VIDEO("Video"),
    MEDIA("Media & Music"),
    NAVIGATION("Maps & Live"),
    EMAIL("Email"),
    SHOPPING("Shopping"),
    GAME("Game"),
    BANKING("Banking"),
}

data class SmartProtectionProfiles(
    val protectMediaPlayback: Boolean = true,
    val protectLiveActivities: Boolean = true,
    val protectOngoingServices: Boolean = true,
    val protectCallsAlarms: Boolean = true,
    val protectOtpBanking: Boolean = true,
    val autoCapNoisyCategories: Boolean = true,
) {
    val activeShieldCount: Int
        get() = listOf(
            protectMediaPlayback,
            protectLiveActivities,
            protectOngoingServices,
            protectCallsAlarms,
            protectOtpBanking,
            autoCapNoisyCategories,
        ).count { it }
}

enum class DemoNotifType(val label: String) {
    NORMAL("Normal"),
    OTP_OR_BANK("OTP / Bank"),
    CALL_OR_ALARM("Call / Alarm"),
}

enum class CapPreset(
    val label: String,
    val tagline: String,
    val summary: String,
) {
    WORK(
        label = "Work",
        tagline = "Messaging & Email open · Social capped",
        summary = "Messaging & Email 8/day · Social & Video 2/day · Shopping & Games 1/day · Banking Unlimited",
    ),
    STUDENT(
        label = "Student",
        tagline = "Focus-first for study & classes",
        summary = "Messaging 5/day · Email 6/day · Social & Video 1/day · Games 1/wk · Banking Unlimited",
    ),
    MINIMAL(
        label = "Minimal",
        tagline = "Ultra-calm · 1/day for noisy apps",
        summary = "Messaging & Email 3/day · Social, Video & Shopping 1/day · Games 1/wk · Banking Unlimited",
    ),
}

data class UserPreset(
    val id: String,
    val name: String,
    val description: String = "",
    val author: String = "You",
    val isCommunity: Boolean = false,
    val messagingLimit: Int = 6,
    val emailLimit: Int = 6,
    val socialLimit: Int = 2,
    val videoLimit: Int = 2,
    val shoppingLimit: Int = 1,
    val gameLimitPerWeek: Int = 1,
    val globalDefaultLimit: Int = 3,
    val globalDefaultWindow: LimitWindow = LimitWindow.DAY,
    val smartProfiles: SmartProtectionProfiles = SmartProtectionProfiles(),
) {
    val summary: String
        get() = "Chat $messagingLimit/d · Mail $emailLimit/d · Social $socialLimit/d · Video $videoLimit/d · Shop $shoppingLimit/d · Games $gameLimitPerWeek/wk"
}

sealed interface CommunityPresetsState {
    data object Idle : CommunityPresetsState
    data object Loading : CommunityPresetsState
    data class Loaded(val presets: List<UserPreset>) : CommunityPresetsState
    data class Empty(val message: String) : CommunityPresetsState
    data class Error(val message: String) : CommunityPresetsState
}

enum class SoundPack(val label: String, val subtitle: String) {
    CLASSIC_BELL("Classic Bell", "Warm crystal bell chimes"),
    CALM_ZEN("Calm Zen", "Soft resonant singing bowl"),
    RETRO_ARCADE("Retro Arcade", "Crisp 8-bit chiptune tones"),
    HOLIDAY_BOX("Holiday Box", "Music-box celesta sparkles"),
}

enum class BellHat(val label: String, val coinCost: Int) {
    NONE("None", 0),
    SANTA_CAP("Santa Cap", 15),
    GOLD_STAR("Gold Star", 25),
    PINE_WREATH("Pine Wreath", 35),
    FROST_CROWN("Frost Crown", 50),
    NEW_YEAR_HALO("New Year Halo", 75),
}

enum class AmbientEffect(val label: String, val coinCost: Int) {
    OFF("Off", 0),
    GENTLE_SNOW("Gentle Snow", 20),
    GOLD_SPARKLES("Gold Sparkles", 40),
}

enum class FestivalModeOverride(val label: String) {
    AUTO("Auto"),
    NORMAL("Normal"),
    NEW_YEAR("New Year"),
    HOLIDAY("Holiday"),
    EARTH_DAY("Earth Day"),
}

enum class FestivalTheme {
    CALM,
    NEW_YEAR,
    VALENTINE,
    WOMENS_DAY,
    EARTH_DAY,
    AUTUMN,
    WINTER_HOLIDAY,
}

enum class DigestSlot(
    val label: String,
    val hour: Int,
    val minute: Int,
) {
    MORNING("Morning 08:30", 8, 30),
    MIDDAY("Midday 13:00", 13, 0),
    EVENING("Evening 20:00", 20, 0),
    NIGHT("Night 22:00", 22, 0),
}

enum class LeaderboardPeriod(val label: String, val firestorePeriodType: String) {
    DAY("Daily", "DAY"),
    WEEK("Weekly", "WEEK"),
    MONTH("Monthly", "MONTH"),
}

data class RecurringFocusSchedule(
    val id: String,
    val label: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysOfWeek: Set<Int> = setOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY,
    ),
    val enabled: Boolean = true,
) {
    fun formatWindow(): String =
        "%02d:%02d – %02d:%02d".format(startHour, startMinute, endHour, endMinute)
}

data class DailyQuote(
    val text: String,
    val author: String,
    val isOnline: Boolean = false,
)

data class FestivalProfile(
    val theme: FestivalTheme,
    val title: String,
    val greeting: String,
    val badgeLabel: String,
    val accentTint: Color,
    val secondaryTint: Color,
    val onlineHolidayName: String? = null,
)

data class LeaderboardEntry(
    val id: String,
    val userId: String,
    val displayName: String,
    val countryCode: String,
    val periodType: String,
    val periodKey: String,
    val heldCount: Int,
    val allowedCount: Int,
    val focusMinutes: Int,
    val streakDays: Int,
    val publicEntry: Boolean,
    val updatedAtMs: Long,
)

data class AuthUserSummary(
    val uid: String,
    val displayName: String,
    val email: String?,
    val photoUrl: String?,
)

data class AppShareEntry(
    val packageName: String,
    val appName: String,
    val heldCount: Int,
    val allowedCount: Int,
) {
    val total: Int get() = heldCount + allowedCount
}

data class AnalyticsSummary(
    val totalHeld7d: Int = 0,
    val totalAllowed7d: Int = 0,
    val totalExceptions7d: Int = 0,
    val quietRatePercent: Int = 0,
    val avgHeldPerDay: Float = 0f,
    val focusMinutesSaved7d: Int = 0,
    val topNoisyApps: List<AppShareEntry> = emptyList(),
)

data class EnginePrecisionStats(
    val duplicatesSuppressedToday: Int = 0,
    val burstsCoalescedToday: Int = 0,
    val otpFailOpensToday: Int = 0,
    val lastProbeLatencyMs: Long? = null,
    val estimatedWakeupsAvoidedToday: Int = 0,
    val estimatedMinutesSavedToday: Int = 0,
)

data class AutoSignals(
    val opened: Int,
    val dismissed: Int,
    val ignored: Int,
    val peakHourLabel: String,
    val learningDaysElapsed: Int,
    val suggestedLimit: Int,
    val confidence: ConfidenceLevel,
    val reason: String,
    val suggestionState: SuggestionState = SuggestionState.PENDING,
) {
    val total: Int get() = (opened + dismissed + ignored).coerceAtLeast(1)
    val openRate: Float get() = opened.toFloat() / total.toFloat()
}

enum class SuggestionState {
    PENDING,
    ACCEPTED,
    REJECTED,
}

data class QuietSchedule(
    val enabled: Boolean = false,
    val startHour: Int = 22,
    val endHour: Int = 7,
) {
    fun format(): String {
        val s = "%02d:00".format(startHour)
        val e = "%02d:00".format(endHour)
        return "$s – $e"
    }
}

data class ChannelCap(
    val id: Long,
    val packageName: String,
    val channelName: String,
    val limitCount: Int,
    val window: LimitWindow,
    val mode: AppMode,
) {
    val ruleLabel: String
        get() = when (mode) {
            AppMode.UNLIMITED -> "Unlimited"
            AppMode.FIRST_THEN_HOLD -> "1st Only / ${window.shortLabel}"
            AppMode.MANUAL, AppMode.AUTO -> "$limitCount / ${window.shortLabel}"
        }
}

data class CapPreviewSummary(
    val hasHistory: Boolean,
    val yesterdayTotal: Int,
    val yesterdayWouldHold: Int,
    val sevenDayTotal: Int,
    val sevenDayWouldHold: Int,
    val headline: String,
)

data class ManagedApp(
    val id: String,
    val name: String,
    val category: AppCategory,
    val iconKey: String,
    val color: Color,
    val mode: AppMode,
    val limit: Int,
    val window: LimitWindow,
    val overflowAction: OverflowAction = OverflowAction.HOLD,
    val usedInWindow: Int = 0,
    val allowedToday: Int = 0,
    val heldToday: Int = 0,
    val vipContacts: List<String> = emptyList(),
    val priorityKeywords: List<String> = emptyList(),
    val quietSchedule: QuietSchedule = QuietSchedule(),
    val alwaysAllowAll: Boolean = false,
    val tempPassUntilMs: Long = 0L,
    val repeatBreakthroughEnabled: Boolean = true,
    val signals: AutoSignals,
) {
    val isTempPassActive: Boolean
        get() = tempPassUntilMs > System.currentTimeMillis()

    val effectiveLimit: Int
        get() = when (mode) {
            AppMode.UNLIMITED -> Int.MAX_VALUE
            AppMode.FIRST_THEN_HOLD -> 1
            AppMode.AUTO, AppMode.MANUAL -> limit
        }

    val ruleLabel: String
        get() = when (mode) {
            AppMode.UNLIMITED -> "Unlimited"
            AppMode.FIRST_THEN_HOLD -> "1st Only / ${window.shortLabel}"
            AppMode.AUTO -> "Auto · $limit / ${window.shortLabel}"
            AppMode.MANUAL -> "$limit / ${window.shortLabel}"
        }

    val usageProgress: Float
        get() = when {
            mode == AppMode.UNLIMITED -> 0.15f
            mode == AppMode.FIRST_THEN_HOLD -> if (usedInWindow > 0) 1f else 0f
            limit <= 0 -> 1f
            else -> (usedInWindow.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
        }
}

data class HeldNotification(
    val id: String,
    val appId: String,
    val sender: String,
    val preview: String,
    val minutesAgo: Int,
    val bundledCount: Int = 1,
    val timestampLabel: String,
    val timestampMs: Long = 0L,
    val sbnKey: String = "",
    val holdReason: String? = null,
    val isPinned: Boolean = false,
    val isRead: Boolean = false,
    val snoozedUntilMs: Long = 0L,
    val duplicateCount: Int = 1,
    val duplicateTimestamps: List<Long> = emptyList(),
    val channelTag: String = "",
) {
    val isSnoozed: Boolean
        get() = snoozedUntilMs > System.currentTimeMillis()
}

data class ActiveBanner(
    val id: String,
    val appId: String,
    val appName: String,
    val appColor: Color,
    val appIconKey: String,
    val sender: String,
    val preview: String,
    val exceptionReason: String? = null,
)

data class DailyStat(
    val dayLabel: String,
    val allowed: Int,
    val held: Int,
)

enum class HyperOsProfile(
    val label: String,
    val subtitle: String,
    val supportsRecentsLock: Boolean = false,
    val supportsAutostartSetting: Boolean = true,
    val supportsFloatingWindowStep: Boolean = true,
    val autostartTitle: String = "Enable background autostart",
    val autostartSubtitle: String = "Allows NotiCap to resume automatically after reboot",
    val batterySubtitle: String = "Prevents Android from putting NotiCap to sleep",
    val note: String? = null,
) {
    UNIVERSAL(
        label = "Standard Android",
        subtitle = "Pixel, Motorola, Nothing, Sony & stock Android devices",
        supportsRecentsLock = false,
        supportsAutostartSetting = false,
        supportsFloatingWindowStep = false,
        batterySubtitle = "Set Battery usage to Unrestricted so NotiCap stays active",
        note = "Stock Android doesn't need vendor autostart or Recents lock. Just allow unrestricted battery & turn off Pause unused activity.",
    ),
    SAMSUNG(
        label = "Samsung One UI",
        subtitle = "Galaxy devices with Sleeping apps & Battery limits",
        supportsRecentsLock = true,
        supportsAutostartSetting = false,
        supportsFloatingWindowStep = true,
        batterySubtitle = "Set to Unrestricted and exclude NotiCap from Sleeping apps",
        note = "On Galaxy phones, add NotiCap to Never sleeping apps under Battery settings.",
    ),
    ONEPLUS_OPPO(
        label = "OnePlus / Oppo / Realme",
        subtitle = "OxygenOS, ColorOS & Realme UI background launch rules",
        supportsRecentsLock = true,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = true,
        autostartTitle = "Allow Auto-launch",
        autostartSubtitle = "Allows NotiCap to stay active after closing apps",
        batterySubtitle = "Allow background activity and disable battery optimization",
    ),
    VIVO_HONOR(
        label = "Vivo / iQOO / Honor",
        subtitle = "Funtouch OS, OriginOS & MagicOS power guards",
        supportsRecentsLock = true,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = true,
        autostartTitle = "Enable Auto-start",
        autostartSubtitle = "Required so the system doesn't kill the listener",
        batterySubtitle = "Allow high background power usage / manual launch",
    ),
    STANDARD(
        label = "Xiaomi / HyperOS",
        subtitle = "Full MIUI / HyperOS with Recents lock & floating windows",
        supportsRecentsLock = true,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = true,
        autostartTitle = "Enable Autostart",
        autostartSubtitle = "Allows NotiCap to resume after a phone reboot",
        batterySubtitle = "Set Battery Saver to No restrictions",
    ),
    BUDGET_GLOBAL(
        label = "Budget / Global HyperOS",
        subtitle = "Stripped builds without Split screen, Recents lock, or floating windows",
        supportsRecentsLock = false,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = false,
        autostartTitle = "Enable Autostart",
        autostartSubtitle = "Allows NotiCap to resume after a phone reboot",
        batterySubtitle = "Set Battery Saver to No restrictions",
        note = "Split screen, Recents lock, and Floating windows are often stripped on global/budget HyperOS phones and are skipped automatically.",
    ),
}

data class KeepAliveChecklist(
    val notificationAccess: Boolean = false,
    val postNotifications: Boolean = false,
    val autostartEnabled: Boolean = false,
    val batteryNoRestrictions: Boolean = false,
    val lockedInRecents: Boolean = false,
    val pauseUnusedOff: Boolean = false,
    val floatingOffForLimited: Boolean = false,
) {
    fun completedCount(profile: HyperOsProfile): Int {
        var count = 0
        if (notificationAccess) count++
        if (postNotifications) count++
        if (batteryNoRestrictions) count++
        if (profile.supportsAutostartSetting && autostartEnabled) count++
        if (profile.supportsRecentsLock && lockedInRecents) count++ else if (!profile.supportsRecentsLock && pauseUnusedOff) count++
        if (profile.supportsFloatingWindowStep && floatingOffForLimited) count++
        return count
    }

    fun totalCount(profile: HyperOsProfile): Int {
        var total = 4
        if (profile.supportsAutostartSetting) total++
        if (profile.supportsFloatingWindowStep) total++
        return total
    }
}

data class ToastMessage(
    val id: Long,
    val text: String,
    val actionLabel: String? = null,
    val isUndoClearHeld: Boolean = false,
)

data class NotiCapUiState(
    val showOnboarding: Boolean = true,
    val onboardingStep: Int = 0,
    val currentTab: MainTab = MainTab.HOME,
    val selectedAppId: String? = null,
    val masterEnabled: Boolean = true,
    val serviceRunning: Boolean = false,
    val listenerPermissionGranted: Boolean = false,
    val postNotifPermissionGranted: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val focusSecondsRemaining: Int = 0,
    val focusDurationMinutes: Int = 0,
    val activeRecurringFocusLabel: String? = null,
    val recurringFocusSchedules: List<RecurringFocusSchedule> = emptyList(),
    val focusStreakDays: Int = 0,
    val totalFocusMinutesToday: Int = 0,
    val globalDefaultLimit: Int = 3,
    val globalDefaultWindow: LimitWindow = LimitWindow.DAY,
    val hyperOsProfile: HyperOsProfile = HyperOsProfile.UNIVERSAL,
    val activePreset: CapPreset? = null,
    val apps: List<ManagedApp> = emptyList(),
    val channelCaps: List<ChannelCap> = emptyList(),
    val heldNotifications: List<HeldNotification> = emptyList(),
    val checklist: KeepAliveChecklist = KeepAliveChecklist(),
    val activeBanner: ActiveBanner? = null,
    val searchQuery: String = "",
    val appsFilter: AppsFilter = AppsFilter.ALL,
    val selectedAppIdsForBulk: Set<String> = emptySet(),
    val isDemoSheetOpen: Boolean = false,
    val toast: ToastMessage? = null,
    val recentlyClearedHeldIds: List<Long> = emptyList(),
    val exactHeldToday: Int = 0,
    val exactAllowedToday: Int = 0,
    val exactHeldWeek: Int = 0,
    val heldInboxCount: Int = 0,
    val healthCheckReport: HealthCheckReport = HealthCheckReport(),
    val isTestingListener: Boolean = false,
    val repeatBreakthroughEnabled: Boolean = true,
    val autoPurgeDays: Int = 30,
    val smartDigestEnabled: Boolean = true,
    val smartProfiles: SmartProtectionProfiles = SmartProtectionProfiles(),
    val userPresets: List<UserPreset> = emptyList(),
    val activeUserPresetId: String? = null,
    val showPresetsSheet: Boolean = false,
    val communityPresetsState: CommunityPresetsState = CommunityPresetsState.Idle,
    val digestSlots: Set<DigestSlot> = setOf(DigestSlot.MORNING, DigestSlot.EVENING),
    val biometricLockEnabled: Boolean = false,
    val isHeldUnlocked: Boolean = true,
    val dailyStats: List<DailyStat> = emptyList(),
    val analyticsSummary: AnalyticsSummary = AnalyticsSummary(),
    val engineStats: EnginePrecisionStats = EnginePrecisionStats(),
    // Themes, Palettes, Languages, Fonts, Sounds
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val designTheme: DesignTheme = DesignTheme.TACTILE_SYNTH,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val countryCode: String = "GLOBAL",
    val appFontStyle: AppFontStyle = AppFontStyle.DEFAULT,
    val inAppSoundsEnabled: Boolean = true,
    val soundPack: SoundPack = SoundPack.CLASSIC_BELL,
    val introMelodyEnabled: Boolean = true,
    val floatingNavBarEnabled: Boolean = true,
    val navBarBlurEnabled: Boolean = true,
    // Quotes & Festivals (online sync off by default)
    val onlineQuotesAndHolidaysEnabled: Boolean = false,
    val dailyQuote: DailyQuote = DailyQuote(
        text = "Peace begins the moment you choose what gets your attention.",
        author = "NotiCap",
        isOnline = false,
    ),
    val festivalOverride: FestivalModeOverride = FestivalModeOverride.AUTO,
    val activeFestival: FestivalProfile = FestivalProfile(
        theme = FestivalTheme.CALM,
        title = "Everyday Calm",
        greeting = "Quiet focus, open status bar",
        badgeLabel = "Calm Mode",
        accentTint = Color(0xFF026AA7),
        secondaryTint = Color(0xFF0F766E),
    ),
    // Fun & Delight Extras (hidden by default via Settings toggle)
    val funExtrasEnabled: Boolean = false,
    val calmCoins: Int = 15,
    val unlockedHats: Set<BellHat> = setOf(BellHat.NONE),
    val equippedHat: BellHat = BellHat.NONE,
    val unlockedAmbients: Set<AmbientEffect> = setOf(AmbientEffect.OFF),
    val equippedAmbient: AmbientEffect = AmbientEffect.OFF,
    val showArcadeSheet: Boolean = false,
    val showFocusSchedulesSheet: Boolean = false,
    // Optional Firebase Leaderboard & Cloud Backup (Sign-In gated inside sheets)
    val signedInUser: AuthUserSummary? = null,
    val isSigningIn: Boolean = false,
    val authError: String? = null,
    val showLeaderboardSheet: Boolean = false,
    val leaderboardPeriod: LeaderboardPeriod = LeaderboardPeriod.DAY,
    val leaderboardEntries: List<LeaderboardEntry> = emptyList(),
    val leaderboardLoading: Boolean = false,
    val leaderboardError: String? = null,
    val leaderboardNickname: String = "",
    val leaderboardPublic: Boolean = true,
    val showCloudBackupSheet: Boolean = false,
    val cloudBackupBusy: Boolean = false,
    val cloudBackupStatus: String? = null,
    // App Version & Changelog
    val autoUpdateEnabled: Boolean = true,
    val updateCheckResult: UpdateCheckResult = UpdateCheckResult.Idle,
    val showAppVersionScreen: Boolean = false,
    val showPostSetupChangelog: Boolean = false,
    val lastSeenChangelogVersion: String = "",
    val dismissedHomeWhatsNewVersion: String = "",
    val isReady: Boolean = false,
) {
    val totalAllowedToday: Int get() = maxOf(exactAllowedToday, apps.sumOf { it.allowedToday })
    val totalHeldToday: Int get() = maxOf(heldInboxCount, heldNotifications.size)
    val totalHeldRecordedToday: Int get() = maxOf(exactHeldToday, apps.sumOf { it.heldToday })
    val cappedAppsCount: Int get() = apps.count { it.mode != AppMode.UNLIMITED && !it.alwaysAllowAll }
    val isFocusActive: Boolean get() = focusSecondsRemaining > 0 || activeRecurringFocusLabel != null
    val hasMissingRequiredPermission: Boolean
        get() = !listenerPermissionGranted
}
