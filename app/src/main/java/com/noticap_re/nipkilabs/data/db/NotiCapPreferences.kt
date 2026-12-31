package com.noticap_re.nipkilabs.data.db

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.noticap_re.nipkilabs.data.AmbientEffect
import com.noticap_re.nipkilabs.data.BellHat
import com.noticap_re.nipkilabs.data.CapPreset
import com.noticap_re.nipkilabs.data.DigestSlot
import com.noticap_re.nipkilabs.data.FestivalModeOverride
import com.noticap_re.nipkilabs.data.HyperOsProfile
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.RecurringFocusSchedule
import com.noticap_re.nipkilabs.data.SmartProtectionProfiles
import com.noticap_re.nipkilabs.data.SoundPack
import com.noticap_re.nipkilabs.data.UserPreset
import com.noticap_re.nipkilabs.util.PresetsManager
import com.noticap_re.nipkilabs.ui.theme.DesignTheme
import com.noticap_re.nipkilabs.ui.theme.AppFontStyle
import com.noticap_re.nipkilabs.ui.theme.ThemeMode
import com.noticap_re.nipkilabs.util.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.notiCapDataStore: DataStore<Preferences> by preferencesDataStore(name = "noticap_prefs")

data class StoredPreferences(
    val onboardingDone: Boolean = false,
    val onboardingStep: Int = 0,
    val masterEnabled: Boolean = true,
    val focusEndTimeMs: Long = 0L,
    val focusDurationMinutes: Int = 0,
    val globalDefaultLimit: Int = 3,
    val globalDefaultWindow: LimitWindow = LimitWindow.DAY,
    val hyperOsProfile: HyperOsProfile = HyperOsProfile.UNIVERSAL,
    val autostartDone: Boolean = false,
    val batteryDone: Boolean = false,
    val lockedRecentsDone: Boolean = false,
    val pauseUnusedDone: Boolean = false,
    val floatingOffDone: Boolean = false,
    val activePreset: CapPreset? = null,
    val repeatBreakthroughEnabled: Boolean = true,
    val autoPurgeDays: Int = 30,
    val smartDigestEnabled: Boolean = true,
    val smartProfiles: SmartProtectionProfiles = SmartProtectionProfiles(),
    val userPresets: List<UserPreset> = emptyList(),
    val activeUserPresetId: String? = null,
    val digestSlots: Set<DigestSlot> = setOf(DigestSlot.MORNING, DigestSlot.EVENING),
    val biometricLockEnabled: Boolean = false,
    val usageDateKey: String = todayKey(),
    val duplicatesSuppressedToday: Int = 0,
    val burstsCoalescedToday: Int = 0,
    val otpFailOpensToday: Int = 0,
    val lastProbeLatencyMs: Long = -1L,
    // Appearance, Language, Country, Fonts & Sounds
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
    // Focus Schedules & Streaks
    val recurringFocusSchedules: List<RecurringFocusSchedule> = emptyList(),
    val focusStreakDays: Int = 0,
    val lastFocusDateKey: String = "",
    val totalFocusMinutesToday: Int = 0,
    // Online Quotes / Holidays (OFF by default) & Festival Override
    val onlineQuotesAndHolidaysEnabled: Boolean = false,
    val festivalOverride: FestivalModeOverride = FestivalModeOverride.AUTO,
    // Fun Extras (hidden by default)
    val funExtrasEnabled: Boolean = false,
    val calmCoins: Int = 15,
    val unlockedHats: Set<BellHat> = setOf(BellHat.NONE),
    val equippedHat: BellHat = BellHat.NONE,
    val unlockedAmbients: Set<AmbientEffect> = setOf(AmbientEffect.OFF),
    val equippedAmbient: AmbientEffect = AmbientEffect.OFF,
    // Leaderboard & Updates
    val leaderboardNickname: String = "",
    val leaderboardPublic: Boolean = true,
    val autoUpdateEnabled: Boolean = true,
    val lastSeenChangelogVersion: String = "",
    val dismissedHomeWhatsNewVersion: String = "",
) {
    companion object {
        fun todayKey(nowMs: Long = System.currentTimeMillis()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    }
}

class NotiCapPreferences(private val context: Context) {

    @Volatile private var lastPresetsRaw: String? = null
    @Volatile private var lastPresetsParsed: List<UserPreset> = emptyList()
    @Volatile private var lastSchedulesRaw: String? = null
    @Volatile private var lastSchedulesParsed: List<RecurringFocusSchedule> = emptyList()

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val ONBOARDING_STEP = intPreferencesKey("onboarding_step")
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val FOCUS_END_MS = longPreferencesKey("focus_end_ms")
        val FOCUS_DURATION_MIN = intPreferencesKey("focus_duration_min")
        val GLOBAL_LIMIT = intPreferencesKey("global_limit")
        val GLOBAL_WINDOW = stringPreferencesKey("global_window")
        val HYPEROS_PROFILE = stringPreferencesKey("hyperos_profile")
        val AUTOSTART_DONE = booleanPreferencesKey("autostart_done")
        val BATTERY_DONE = booleanPreferencesKey("battery_done")
        val LOCKED_RECENTS_DONE = booleanPreferencesKey("locked_recents_done")
        val PAUSE_UNUSED_DONE = booleanPreferencesKey("pause_unused_done")
        val FLOATING_OFF_DONE = booleanPreferencesKey("floating_off_done")
        val ACTIVE_PRESET = stringPreferencesKey("active_preset")
        val REPEAT_BREAKTHROUGH_ENABLED = booleanPreferencesKey("repeat_breakthrough_enabled")
        val AUTO_PURGE_DAYS = intPreferencesKey("auto_purge_days")
        val SMART_DIGEST_ENABLED = booleanPreferencesKey("smart_digest_enabled")
        val PROTECT_MEDIA_PLAYBACK = booleanPreferencesKey("protect_media_playback")
        val PROTECT_LIVE_ACTIVITIES = booleanPreferencesKey("protect_live_activities")
        val PROTECT_ONGOING_SERVICES = booleanPreferencesKey("protect_ongoing_services")
        val PROTECT_CALLS_ALARMS = booleanPreferencesKey("protect_calls_alarms")
        val PROTECT_OTP_BANKING = booleanPreferencesKey("protect_otp_banking")
        val AUTO_CAP_NOISY = booleanPreferencesKey("auto_cap_noisy_categories")
        val USER_PRESETS_JSON = stringPreferencesKey("user_presets_json")
        val ACTIVE_USER_PRESET_ID = stringPreferencesKey("active_user_preset_id")
        val DIGEST_SLOTS_CSV = stringPreferencesKey("digest_slots_csv")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val USAGE_DATE_KEY = stringPreferencesKey("usage_date_key")
        val DUP_SUPPRESSED_TODAY = intPreferencesKey("dup_suppressed_today")
        val BURSTS_COALESCED_TODAY = intPreferencesKey("bursts_coalesced_today")
        val OTP_FAILOPENS_TODAY = intPreferencesKey("otp_failopens_today")
        val LAST_PROBE_LATENCY_MS = longPreferencesKey("last_probe_latency_ms")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val COUNTRY_CODE = stringPreferencesKey("country_code")
        val APP_FONT_STYLE = stringPreferencesKey("app_font_style")
        val IN_APP_SOUNDS_ENABLED = booleanPreferencesKey("in_app_sounds_enabled")
        val SOUND_PACK = stringPreferencesKey("sound_pack")
        val INTRO_MELODY_ENABLED = booleanPreferencesKey("intro_melody_enabled")
        val FLOATING_NAV_BAR_ENABLED = booleanPreferencesKey("floating_nav_bar_enabled")
        val NAV_BAR_BLUR_ENABLED = booleanPreferencesKey("nav_bar_blur_enabled")
        val RECURRING_FOCUS_JSON = stringPreferencesKey("recurring_focus_json")
        val FOCUS_STREAK_DAYS = intPreferencesKey("focus_streak_days")
        val LAST_FOCUS_DATE_KEY = stringPreferencesKey("last_focus_date_key")
        val TOTAL_FOCUS_MINUTES_TODAY = intPreferencesKey("total_focus_minutes_today")
        val ONLINE_QUOTES_ENABLED = booleanPreferencesKey("online_quotes_enabled")
        val FESTIVAL_OVERRIDE = stringPreferencesKey("festival_override")
        val FUN_EXTRAS_ENABLED = booleanPreferencesKey("fun_extras_enabled")
        val CALM_COINS = intPreferencesKey("calm_coins")
        val UNLOCKED_HATS_CSV = stringPreferencesKey("unlocked_hats_csv")
        val EQUIPPED_HAT = stringPreferencesKey("equipped_hat")
        val UNLOCKED_AMBIENTS_CSV = stringPreferencesKey("unlocked_ambients_csv")
        val EQUIPPED_AMBIENT = stringPreferencesKey("equipped_ambient")
        val LEADERBOARD_NICKNAME = stringPreferencesKey("leaderboard_nickname")
        val LEADERBOARD_PUBLIC = booleanPreferencesKey("leaderboard_public")
        val AUTO_UPDATE_ENABLED = booleanPreferencesKey("auto_update_enabled")
        val LAST_SEEN_CHANGELOG_VERSION = stringPreferencesKey("last_seen_changelog_version")
        val DISMISSED_WHATS_NEW_VERSION = stringPreferencesKey("dismissed_whats_new_version")
    }

    val prefsFlow: Flow<StoredPreferences> = context.notiCapDataStore.data.map { p ->
        val today = StoredPreferences.todayKey()
        val savedDate = p[Keys.USAGE_DATE_KEY] ?: today
        val isSameDay = savedDate == today

        val digestSlots = p[Keys.DIGEST_SLOTS_CSV]
            ?.split(',')
            ?.mapNotNull { name -> DigestSlot.entries.firstOrNull { it.name == name.trim() } }
            ?.toSet()
            ?.ifEmpty { setOf(DigestSlot.MORNING, DigestSlot.EVENING) }
            ?: setOf(DigestSlot.MORNING, DigestSlot.EVENING)

        val unlockedHats = (
            p[Keys.UNLOCKED_HATS_CSV]
                ?.split(',')
                ?.mapNotNull { name -> BellHat.entries.firstOrNull { it.name == name.trim() } }
                ?.toSet()
                ?: emptySet()
            ) + BellHat.NONE

        val unlockedAmbients = (
            p[Keys.UNLOCKED_AMBIENTS_CSV]
                ?.split(',')
                ?.mapNotNull { name -> AmbientEffect.entries.firstOrNull { it.name == name.trim() } }
                ?.toSet()
                ?: emptySet()
            ) + AmbientEffect.OFF

        StoredPreferences(
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            onboardingStep = p[Keys.ONBOARDING_STEP] ?: 0,
            masterEnabled = p[Keys.MASTER_ENABLED] ?: true,
            focusEndTimeMs = p[Keys.FOCUS_END_MS] ?: 0L,
            focusDurationMinutes = p[Keys.FOCUS_DURATION_MIN] ?: 0,
            globalDefaultLimit = p[Keys.GLOBAL_LIMIT] ?: 3,
            globalDefaultWindow = p[Keys.GLOBAL_WINDOW]?.let { name ->
                LimitWindow.entries.firstOrNull { it.name == name }
            } ?: LimitWindow.DAY,
            hyperOsProfile = p[Keys.HYPEROS_PROFILE]?.let { name ->
                HyperOsProfile.entries.firstOrNull { it.name == name }
            } ?: com.noticap_re.nipkilabs.util.DeviceIntegration.detectDeviceProfile(),
            autostartDone = p[Keys.AUTOSTART_DONE] ?: false,
            batteryDone = p[Keys.BATTERY_DONE] ?: false,
            lockedRecentsDone = p[Keys.LOCKED_RECENTS_DONE] ?: false,
            pauseUnusedDone = p[Keys.PAUSE_UNUSED_DONE] ?: false,
            floatingOffDone = p[Keys.FLOATING_OFF_DONE] ?: false,
            activePreset = p[Keys.ACTIVE_PRESET]?.let { name ->
                CapPreset.entries.firstOrNull { it.name == name }
            },
            repeatBreakthroughEnabled = p[Keys.REPEAT_BREAKTHROUGH_ENABLED] ?: true,
            autoPurgeDays = p[Keys.AUTO_PURGE_DAYS] ?: 30,
            smartDigestEnabled = p[Keys.SMART_DIGEST_ENABLED] ?: true,
            smartProfiles = SmartProtectionProfiles(
                protectMediaPlayback = p[Keys.PROTECT_MEDIA_PLAYBACK] ?: true,
                protectLiveActivities = p[Keys.PROTECT_LIVE_ACTIVITIES] ?: true,
                protectOngoingServices = p[Keys.PROTECT_ONGOING_SERVICES] ?: true,
                protectCallsAlarms = p[Keys.PROTECT_CALLS_ALARMS] ?: true,
                protectOtpBanking = p[Keys.PROTECT_OTP_BANKING] ?: true,
                autoCapNoisyCategories = p[Keys.AUTO_CAP_NOISY] ?: true,
            ),
            userPresets = run {
                val raw = p[Keys.USER_PRESETS_JSON].orEmpty()
                if (raw === lastPresetsRaw || raw == lastPresetsRaw) {
                    lastPresetsParsed
                } else {
                    PresetsManager.decodeList(raw).also {
                        lastPresetsRaw = raw
                        lastPresetsParsed = it
                    }
                }
            },
            activeUserPresetId = p[Keys.ACTIVE_USER_PRESET_ID]?.takeIf { it.isNotBlank() },
            digestSlots = digestSlots,
            biometricLockEnabled = p[Keys.BIOMETRIC_LOCK_ENABLED] ?: false,
            usageDateKey = if (isSameDay) savedDate else today,
            duplicatesSuppressedToday = if (isSameDay) (p[Keys.DUP_SUPPRESSED_TODAY] ?: 0) else 0,
            burstsCoalescedToday = if (isSameDay) (p[Keys.BURSTS_COALESCED_TODAY] ?: 0) else 0,
            otpFailOpensToday = if (isSameDay) (p[Keys.OTP_FAILOPENS_TODAY] ?: 0) else 0,
            lastProbeLatencyMs = p[Keys.LAST_PROBE_LATENCY_MS] ?: -1L,
            themeMode = p[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.SYSTEM,
            designTheme = DesignTheme.fromStored(p[Keys.ACCENT_PALETTE]),
            appLanguage = p[Keys.APP_LANGUAGE]?.let { code ->
                AppLanguage.entries.firstOrNull { it.code == code }
            } ?: AppLanguage.ENGLISH,
            countryCode = p[Keys.COUNTRY_CODE] ?: "GLOBAL",
            appFontStyle = p[Keys.APP_FONT_STYLE]?.let { name ->
                AppFontStyle.entries.firstOrNull { it.name == name }
            } ?: AppFontStyle.DEFAULT,
            inAppSoundsEnabled = p[Keys.IN_APP_SOUNDS_ENABLED] ?: true,
            soundPack = p[Keys.SOUND_PACK]?.let { name ->
                SoundPack.entries.firstOrNull { it.name == name }
            } ?: SoundPack.CLASSIC_BELL,
            introMelodyEnabled = p[Keys.INTRO_MELODY_ENABLED] ?: true,
            floatingNavBarEnabled = p[Keys.FLOATING_NAV_BAR_ENABLED] ?: true,
            navBarBlurEnabled = p[Keys.NAV_BAR_BLUR_ENABLED] ?: true,
            recurringFocusSchedules = run {
                val raw = p[Keys.RECURRING_FOCUS_JSON].orEmpty()
                if (raw === lastSchedulesRaw || raw == lastSchedulesRaw) {
                    lastSchedulesParsed
                } else {
                    parseRecurringFocusJson(raw).also {
                        lastSchedulesRaw = raw
                        lastSchedulesParsed = it
                    }
                }
            },
            focusStreakDays = p[Keys.FOCUS_STREAK_DAYS] ?: 0,
            lastFocusDateKey = p[Keys.LAST_FOCUS_DATE_KEY] ?: "",
            totalFocusMinutesToday = if (isSameDay) (p[Keys.TOTAL_FOCUS_MINUTES_TODAY] ?: 0) else 0,
            onlineQuotesAndHolidaysEnabled = p[Keys.ONLINE_QUOTES_ENABLED] ?: false,
            festivalOverride = p[Keys.FESTIVAL_OVERRIDE]?.let { name ->
                FestivalModeOverride.entries.firstOrNull { it.name == name }
            } ?: FestivalModeOverride.AUTO,
            funExtrasEnabled = p[Keys.FUN_EXTRAS_ENABLED] ?: false,
            calmCoins = p[Keys.CALM_COINS] ?: 15,
            unlockedHats = unlockedHats,
            equippedHat = p[Keys.EQUIPPED_HAT]?.let { name ->
                BellHat.entries.firstOrNull { it.name == name && it in unlockedHats }
            } ?: BellHat.NONE,
            unlockedAmbients = unlockedAmbients,
            equippedAmbient = p[Keys.EQUIPPED_AMBIENT]?.let { name ->
                AmbientEffect.entries.firstOrNull { it.name == name && it in unlockedAmbients }
            } ?: AmbientEffect.OFF,
            leaderboardNickname = p[Keys.LEADERBOARD_NICKNAME] ?: "",
            leaderboardPublic = p[Keys.LEADERBOARD_PUBLIC] ?: true,
            autoUpdateEnabled = p[Keys.AUTO_UPDATE_ENABLED] ?: true,
            lastSeenChangelogVersion = p[Keys.LAST_SEEN_CHANGELOG_VERSION] ?: "",
            dismissedHomeWhatsNewVersion = p[Keys.DISMISSED_WHATS_NEW_VERSION] ?: "",
        )
    }

    suspend fun getOnce(): StoredPreferences = withContext(Dispatchers.IO) { prefsFlow.first() }

    suspend fun update(transform: (MutablePrefsEditor) -> Unit) {
        withContext(Dispatchers.IO) {
            context.notiCapDataStore.edit { prefs ->
                transform(MutablePrefsEditor(prefs))
            }
        }
    }

    /** Atomically increments duplicate suppression count inside a single DataStore edit. */
    suspend fun incrementDuplicatesSuppressed(delta: Int) {
        if (delta <= 0) return
        withContext(Dispatchers.IO) {
            val today = StoredPreferences.todayKey()
            context.notiCapDataStore.edit { prefs ->
                val savedDate = prefs[Keys.USAGE_DATE_KEY]
                val current = if (savedDate == today) (prefs[Keys.DUP_SUPPRESSED_TODAY] ?: 0) else 0
                if (savedDate != today) {
                    prefs[Keys.USAGE_DATE_KEY] = today
                    prefs[Keys.BURSTS_COALESCED_TODAY] = 0
                    prefs[Keys.OTP_FAILOPENS_TODAY] = 0
                }
                prefs[Keys.DUP_SUPPRESSED_TODAY] = (current + delta).coerceAtLeast(0)
            }
        }
    }

    class MutablePrefsEditor(private val prefs: MutablePreferences) {
        fun setOnboardingDone(value: Boolean) { prefs[Keys.ONBOARDING_DONE] = value }
        fun setOnboardingStep(value: Int) { prefs[Keys.ONBOARDING_STEP] = value }
        fun setMasterEnabled(value: Boolean) { prefs[Keys.MASTER_ENABLED] = value }
        fun setFocus(endTimeMs: Long, durationMin: Int) {
            prefs[Keys.FOCUS_END_MS] = endTimeMs
            prefs[Keys.FOCUS_DURATION_MIN] = durationMin
        }
        fun setGlobalDefault(limit: Int, window: LimitWindow) {
            prefs[Keys.GLOBAL_LIMIT] = limit
            prefs[Keys.GLOBAL_WINDOW] = window.name
        }
        fun setHyperOsProfile(profile: HyperOsProfile) { prefs[Keys.HYPEROS_PROFILE] = profile.name }
        fun setAutostartDone(done: Boolean) { prefs[Keys.AUTOSTART_DONE] = done }
        fun setBatteryDone(done: Boolean) { prefs[Keys.BATTERY_DONE] = done }
        fun setLockedRecentsDone(done: Boolean) { prefs[Keys.LOCKED_RECENTS_DONE] = done }
        fun setPauseUnusedDone(done: Boolean) { prefs[Keys.PAUSE_UNUSED_DONE] = done }
        fun setFloatingOffDone(done: Boolean) { prefs[Keys.FLOATING_OFF_DONE] = done }
        fun setActivePreset(preset: CapPreset?) {
            if (preset == null) prefs.remove(Keys.ACTIVE_PRESET) else prefs[Keys.ACTIVE_PRESET] = preset.name
        }
        fun setRepeatBreakthroughEnabled(enabled: Boolean) { prefs[Keys.REPEAT_BREAKTHROUGH_ENABLED] = enabled }
        fun setAutoPurgeDays(days: Int) { prefs[Keys.AUTO_PURGE_DAYS] = days.coerceIn(0, 90) }
        fun setSmartDigestEnabled(enabled: Boolean) { prefs[Keys.SMART_DIGEST_ENABLED] = enabled }
        fun setSmartProfiles(profiles: SmartProtectionProfiles) {
            prefs[Keys.PROTECT_MEDIA_PLAYBACK] = profiles.protectMediaPlayback
            prefs[Keys.PROTECT_LIVE_ACTIVITIES] = profiles.protectLiveActivities
            prefs[Keys.PROTECT_ONGOING_SERVICES] = profiles.protectOngoingServices
            prefs[Keys.PROTECT_CALLS_ALARMS] = profiles.protectCallsAlarms
            prefs[Keys.PROTECT_OTP_BANKING] = profiles.protectOtpBanking
            prefs[Keys.AUTO_CAP_NOISY] = profiles.autoCapNoisyCategories
        }
        fun setUserPresets(presets: List<UserPreset>) {
            prefs[Keys.USER_PRESETS_JSON] = PresetsManager.encodeList(presets)
        }
        fun setActiveUserPresetId(id: String?) {
            if (id.isNullOrBlank()) prefs.remove(Keys.ACTIVE_USER_PRESET_ID)
            else prefs[Keys.ACTIVE_USER_PRESET_ID] = id
        }
        fun setDigestSlots(slots: Set<DigestSlot>) {
            prefs[Keys.DIGEST_SLOTS_CSV] = slots.joinToString(",") { it.name }
        }
        fun setBiometricLockEnabled(enabled: Boolean) { prefs[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
        fun setEngineCounters(dateKey: String, dup: Int, bursts: Int, otp: Int) {
            prefs[Keys.USAGE_DATE_KEY] = dateKey
            prefs[Keys.DUP_SUPPRESSED_TODAY] = dup.coerceAtLeast(0)
            prefs[Keys.BURSTS_COALESCED_TODAY] = bursts.coerceAtLeast(0)
            prefs[Keys.OTP_FAILOPENS_TODAY] = otp.coerceAtLeast(0)
        }
        fun setLastProbeLatencyMs(latencyMs: Long) { prefs[Keys.LAST_PROBE_LATENCY_MS] = latencyMs }
        fun setThemeMode(mode: ThemeMode) { prefs[Keys.THEME_MODE] = mode.name }
        fun setDesignTheme(theme: DesignTheme) { prefs[Keys.ACCENT_PALETTE] = theme.name }
        fun setAppLanguage(language: AppLanguage) { prefs[Keys.APP_LANGUAGE] = language.code }
        fun setCountryCode(code: String) { prefs[Keys.COUNTRY_CODE] = code.ifBlank { "GLOBAL" } }
        fun setAppFontStyle(style: AppFontStyle) { prefs[Keys.APP_FONT_STYLE] = style.name }
        fun setInAppSoundsEnabled(enabled: Boolean) { prefs[Keys.IN_APP_SOUNDS_ENABLED] = enabled }
        fun setSoundPack(pack: SoundPack) { prefs[Keys.SOUND_PACK] = pack.name }
        fun setIntroMelodyEnabled(enabled: Boolean) { prefs[Keys.INTRO_MELODY_ENABLED] = enabled }
        fun setFloatingNavBarEnabled(enabled: Boolean) { prefs[Keys.FLOATING_NAV_BAR_ENABLED] = enabled }
        fun setNavBarBlurEnabled(enabled: Boolean) { prefs[Keys.NAV_BAR_BLUR_ENABLED] = enabled }
        fun setRecurringFocusSchedules(schedules: List<RecurringFocusSchedule>) {
            prefs[Keys.RECURRING_FOCUS_JSON] = encodeRecurringFocusJson(schedules)
        }
        fun setFocusStreak(dateKey: String, streakDays: Int, lastFocusDateKey: String, minutesToday: Int) {
            prefs[Keys.USAGE_DATE_KEY] = dateKey
            prefs[Keys.FOCUS_STREAK_DAYS] = streakDays.coerceAtLeast(0)
            prefs[Keys.LAST_FOCUS_DATE_KEY] = lastFocusDateKey
            prefs[Keys.TOTAL_FOCUS_MINUTES_TODAY] = minutesToday.coerceAtLeast(0)
        }
        fun setOnlineQuotesAndHolidaysEnabled(enabled: Boolean) { prefs[Keys.ONLINE_QUOTES_ENABLED] = enabled }
        fun setFestivalOverride(override: FestivalModeOverride) { prefs[Keys.FESTIVAL_OVERRIDE] = override.name }
        fun setFunExtrasEnabled(enabled: Boolean) { prefs[Keys.FUN_EXTRAS_ENABLED] = enabled }
        fun setCalmCoins(coins: Int) { prefs[Keys.CALM_COINS] = coins.coerceAtLeast(0) }
        fun setUnlockedHats(hats: Set<BellHat>) {
            prefs[Keys.UNLOCKED_HATS_CSV] = (hats + BellHat.NONE).joinToString(",") { it.name }
        }
        fun setEquippedHat(hat: BellHat) { prefs[Keys.EQUIPPED_HAT] = hat.name }
        fun setUnlockedAmbients(ambients: Set<AmbientEffect>) {
            prefs[Keys.UNLOCKED_AMBIENTS_CSV] = (ambients + AmbientEffect.OFF).joinToString(",") { it.name }
        }
        fun setEquippedAmbient(ambient: AmbientEffect) { prefs[Keys.EQUIPPED_AMBIENT] = ambient.name }
        fun setLeaderboardProfile(nickname: String, publicEntry: Boolean) {
            prefs[Keys.LEADERBOARD_NICKNAME] = nickname.trim().take(30)
            prefs[Keys.LEADERBOARD_PUBLIC] = publicEntry
        }
        fun setAutoUpdateEnabled(enabled: Boolean) { prefs[Keys.AUTO_UPDATE_ENABLED] = enabled }
        fun setLastSeenChangelogVersion(version: String) { prefs[Keys.LAST_SEEN_CHANGELOG_VERSION] = version }
        fun setDismissedHomeWhatsNewVersion(version: String) { prefs[Keys.DISMISSED_WHATS_NEW_VERSION] = version }
    }

    companion object {
        fun encodeRecurringFocusJson(list: List<RecurringFocusSchedule>): String {
            val arr = JSONArray()
            list.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("label", s.label)
                        put("startHour", s.startHour)
                        put("startMinute", s.startMinute)
                        put("endHour", s.endHour)
                        put("endMinute", s.endMinute)
                        put("days", JSONArray(s.daysOfWeek.toList()))
                        put("enabled", s.enabled)
                    },
                )
            }
            return arr.toString()
        }

        fun parseRecurringFocusJson(raw: String): List<RecurringFocusSchedule> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val daysArr = obj.optJSONArray("days")
                        val days = buildSet {
                            if (daysArr != null) {
                                for (d in 0 until daysArr.length()) {
                                    add(daysArr.getInt(d))
                                }
                            }
                        }
                        add(
                            RecurringFocusSchedule(
                                id = obj.optString("id", "sched_$i"),
                                label = obj.optString("label", "Quiet block"),
                                startHour = obj.optInt("startHour", 22).coerceIn(0, 23),
                                startMinute = obj.optInt("startMinute", 0).coerceIn(0, 59),
                                endHour = obj.optInt("endHour", 6).coerceIn(0, 23),
                                endMinute = obj.optInt("endMinute", 0).coerceIn(0, 59),
                                daysOfWeek = days,
                                enabled = obj.optBoolean("enabled", true),
                            ),
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
