package com.noticap_re.nipkilabs

import android.app.Application
import android.app.Notification
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.noticap_re.nipkilabs.data.AppCategory
import com.noticap_re.nipkilabs.data.AppMode
import com.noticap_re.nipkilabs.data.CapPreset
import com.noticap_re.nipkilabs.data.FestivalModeOverride
import com.noticap_re.nipkilabs.data.FestivalTheme
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.MainTab
import com.noticap_re.nipkilabs.data.RecurringFocusSchedule
import com.noticap_re.nipkilabs.data.SmartProtectionProfiles
import com.noticap_re.nipkilabs.data.db.FilterVerdict
import com.noticap_re.nipkilabs.util.SmartRuleEngine
import com.noticap_re.nipkilabs.data.db.NotiCapRepository
import com.noticap_re.nipkilabs.data.db.StoredPreferences
import com.noticap_re.nipkilabs.ui.theme.DesignTheme
import com.noticap_re.nipkilabs.ui.theme.AppFontStyle
import com.noticap_re.nipkilabs.ui.theme.ThemeMode
import com.noticap_re.nipkilabs.util.AppLanguage
import com.noticap_re.nipkilabs.util.FestivalEventManager
import com.noticap_re.nipkilabs.util.FocusAndStreakManager
import com.noticap_re.nipkilabs.util.QuotesManager
import com.noticap_re.nipkilabs.util.UpdateChecker
import com.noticap_re.nipkilabs.viewmodel.NotiCapViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ViewModelLaunchTest {

    @Test
    fun `instantiate NotiCapViewModel and verify NotiCap OG defaults`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            val vm = ViewModelProvider(store, factory)[NotiCapViewModel::class.java]
            val state = vm.uiState.value

            assertEquals(5, MainTab.entries.size)
            assertTrue(MainTab.entries.contains(MainTab.INSIGHTS))
            assertEquals(MainTab.HOME, state.currentTab)
            assertTrue("Master filtering should default ON", state.masterEnabled)
            assertFalse("Fun extras must default OFF", state.funExtrasEnabled)
            assertFalse("Online quotes & holiday sync must default OFF", state.onlineQuotesAndHolidaysEnabled)

            assertEquals(ThemeMode.SYSTEM, state.themeMode)
            assertTrue(ThemeMode.entries.contains(ThemeMode.AMOLED))
            assertEquals(DesignTheme.TACTILE_SYNTH, state.designTheme)
            assertEquals(6, DesignTheme.entries.size)
            assertEquals(DesignTheme.CLASSIC_OG, DesignTheme.fromStored("OCEAN"))
            assertEquals(8, AppFontStyle.entries.size)
            assertEquals(6, AppLanguage.entries.size)
            assertEquals(AppLanguage.ENGLISH, state.appLanguage)
            assertEquals(AppFontStyle.DEFAULT, state.appFontStyle)
            assertTrue(state.autoUpdateEnabled)
            assertTrue(state.inAppSoundsEnabled)
            assertTrue(state.floatingNavBarEnabled)
            assertTrue(state.navBarBlurEnabled)
        } finally {
            store.clear()
        }
    }

    @Test
    fun `update checker compares semantic versions accurately`() {
        assertTrue(UpdateChecker.isVersionNewer("0.9.1", "0.9.0"))
        assertTrue(UpdateChecker.isVersionNewer("1.0.0", "0.9.9"))
        assertFalse(UpdateChecker.isVersionNewer("0.9.0", "0.9.0"))
        assertFalse(UpdateChecker.isVersionNewer("0.8.9", "0.9.0"))
    }

    @Test
    fun `offline quotes and festival overrides work across all 6 languages`() {
        AppLanguage.entries.forEach { lang ->
            val q = QuotesManager.offlineQuote(lang)
            assertTrue("Expected non-blank quote for $lang", q.text.isNotBlank())
            assertFalse(q.isOnline)
        }

        val holiday = FestivalEventManager.resolveProfile(
            override = FestivalModeOverride.HOLIDAY,
            onlineHolidayName = null,
        )
        assertEquals(FestivalTheme.WINTER_HOLIDAY, holiday.theme)

        val earth = FestivalEventManager.resolveProfile(
            override = FestivalModeOverride.EARTH_DAY,
            onlineHolidayName = null,
        )
        assertEquals(FestivalTheme.EARTH_DAY, earth.theme)
    }

    @Test
    fun `overnight recurring focus schedule and streaks calculate cleanly`() = runBlocking {
        val mondayNight = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 2, 23, 15, 0) // Monday 23:15
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val tuesdayEarly = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 3, 5, 30, 0) // Tuesday 05:30
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val tuesdayNoon = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 3, 12, 0, 0) // Tuesday 12:00
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val overnight = RecurringFocusSchedule(
            id = "sleep",
            label = "Night Wind-Down",
            startHour = 22,
            startMinute = 0,
            endHour = 6,
            endMinute = 0,
            daysOfWeek = setOf(Calendar.MONDAY),
            enabled = true,
        )

        assertNotNull(FocusAndStreakManager.activeRecurringSchedule(listOf(overnight), mondayNight))
        assertNotNull(FocusAndStreakManager.activeRecurringSchedule(listOf(overnight), tuesdayEarly))
        assertNull(FocusAndStreakManager.activeRecurringSchedule(listOf(overnight), tuesdayNoon))

        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)
        val todayMs = System.currentTimeMillis()
        val yesterdayKey = StoredPreferences.todayKey(todayMs - 24L * 60L * 60L * 1000L)
        repo.preferences.update {
            it.setFocusStreak(
                dateKey = yesterdayKey,
                streakDays = 2,
                lastFocusDateKey = yesterdayKey,
                minutesToday = 25,
            )
        }
        val (streak, minsToday) = FocusAndStreakManager.recordCompletedFocusMinutes(
            preferences = repo.preferences,
            minutesCompleted = 30,
            nowMs = todayMs,
        )
        assertEquals(3, streak)
        assertEquals(30, minsToday)
    }

    @Test
    fun `presets apply caps cleanly while preserving banking unlimited and Android 15 OTP fail-open`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        repo.ensureRuleExists("com.instagram.android", 3, LimitWindow.DAY)
        repo.ensureRuleExists("com.noticap_re.nipkilabs.mybank", 3, LimitWindow.DAY)
        val smsRule = repo.ensureRuleExists("com.google.android.apps.messaging", 3, LimitWindow.DAY)

        repo.applyCapPreset(CapPreset.MINIMAL)
        val updatedSocial = repo.dao.getRule("com.instagram.android")!!
        val updatedBank = repo.dao.getRule("com.noticap_re.nipkilabs.mybank")!!
        assertEquals(1, updatedSocial.limitCount)
        assertEquals(AppMode.UNLIMITED.name, updatedBank.modeName)
        assertTrue(updatedBank.alwaysAllowAll)

        // Verify Work and Student OG presets
        repo.applyCapPreset(CapPreset.WORK)
        repo.applyCapPreset(CapPreset.STUDENT)

        // Force zero cap on Messages and verify redacted Android 15+ OTP, SMS OTP, and debit alert pass
        repo.dao.upsertRule(smsRule.copy(limitCount = 0, modeName = AppMode.MANUAL.name))
        val redactedDecision = repo.evaluateIncomingNotification(
            sbnKey = "sbn_redacted_1",
            packageName = "com.google.android.apps.messaging",
            sender = "Bank",
            preview = "Sensitive notification content hidden",
            category = Notification.CATEGORY_MESSAGE,
            isSensitiveRedacted = true,
            isDefaultSmsApp = true,
        )
        assertEquals(FilterVerdict.EXCEPTION, redactedDecision.verdict)

        val smsOtpDecision = repo.evaluateIncomingNotification(
            sbnKey = "sbn_sms_otp_2",
            packageName = "com.google.android.apps.messaging",
            sender = "Alert",
            preview = "Your verification code is 492811",
            category = Notification.CATEGORY_MESSAGE,
            isSensitiveRedacted = false,
            isDefaultSmsApp = true,
        )
        assertEquals(FilterVerdict.EXCEPTION, smsOtpDecision.verdict)

        val passkeyDecision = repo.evaluateIncomingNotification(
            sbnKey = "sbn_passkey_3",
            packageName = "com.google.android.apps.messaging",
            sender = "Security",
            preview = "2FA passkey sign-in request approved",
            category = Notification.CATEGORY_MESSAGE,
            isSensitiveRedacted = false,
            isDefaultSmsApp = true,
        )
        assertEquals(FilterVerdict.EXCEPTION, passkeyDecision.verdict)
    }

    @Test
    fun `first then hold mode allows initial alert and holds subsequent repeats`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val rule = repo.ensureRuleExists("com.whatsapp", 1, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(modeName = AppMode.FIRST_THEN_HOLD.name))

        val firstAlert = repo.evaluateIncomingNotification(
            sbnKey = "sbn_wa_1",
            packageName = "com.whatsapp",
            sender = "Alice",
            preview = "Hello there!",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.ALLOW, firstAlert.verdict)

        val secondAlert = repo.evaluateIncomingNotification(
            sbnKey = "sbn_wa_2",
            packageName = "com.whatsapp",
            sender = "Alice",
            preview = "Are you free today?",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.HOLD, secondAlert.verdict)
    }

    @Test
    fun `temporary pass bypasses cap while active and returns to cap after expiry`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.ubercab"
        val rule = repo.ensureRuleExists(pkg, 0, LimitWindow.DAY)
        repo.dao.upsertRule(
            rule.copy(
                modeName = AppMode.MANUAL.name,
                limitCount = 0,
                alwaysAllowAll = false,
                repeatBreakthroughEnabled = false,
            ),
        )

        val heldBefore = repo.evaluateIncomingNotification(
            sbnKey = "sbn_uber_1",
            packageName = pkg,
            sender = "Uber",
            preview = "Driver approaching",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, heldBefore.verdict)

        repo.grantTemporaryPass(pkg, System.currentTimeMillis() + 1_800_000L)
        val allowedDuringPass = repo.evaluateIncomingNotification(
            sbnKey = "sbn_uber_2",
            packageName = pkg,
            sender = "Uber",
            preview = "Driver has arrived!",
            category = null,
        )
        assertEquals(FilterVerdict.EXCEPTION, allowedDuringPass.verdict)
        assertEquals("Temporary Pass active", allowedDuringPass.exceptionReason)

        repo.grantTemporaryPass(pkg, 0L)
        val heldAfterPass = repo.evaluateIncomingNotification(
            sbnKey = "sbn_uber_3",
            packageName = pkg,
            sender = "Uber",
            preview = "Rate your ride",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, heldAfterPass.verdict)
    }

    @Test
    fun `channel cap targets noisy group chat while leaving global app untouched`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.slack"
        val rule = repo.ensureRuleExists(pkg, 10, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(limitCount = 10, modeName = AppMode.MANUAL.name))

        repo.upsertChannelCap(
            packageName = pkg,
            channelName = "#random",
            limitCount = 1,
            window = LimitWindow.DAY,
            mode = AppMode.MANUAL,
        )

        val firstRandom = repo.evaluateIncomingNotification(
            sbnKey = "sbn_slack_1",
            packageName = pkg,
            sender = "Bob",
            preview = "Look at this meme",
            category = Notification.CATEGORY_MESSAGE,
            channelTag = "#random",
        )
        assertEquals(FilterVerdict.ALLOW, firstRandom.verdict)

        val secondRandom = repo.evaluateIncomingNotification(
            sbnKey = "sbn_slack_2",
            packageName = pkg,
            sender = "Charlie",
            preview = "Haha nice meme",
            category = Notification.CATEGORY_MESSAGE,
            channelTag = "#random",
        )
        assertEquals(FilterVerdict.HOLD, secondRandom.verdict)

        val urgentWork = repo.evaluateIncomingNotification(
            sbnKey = "sbn_slack_3",
            packageName = pkg,
            sender = "Boss",
            preview = "Deployment ready for review",
            category = Notification.CATEGORY_MESSAGE,
            channelTag = "#urgent-work",
        )
        assertEquals(FilterVerdict.ALLOW, urgentWork.verdict)
    }

    @Test
    fun `repeat breakthrough lets 3 rapid messages within 10 minutes pass through cap`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.telegram.messenger"
        val rule = repo.ensureRuleExists(pkg, 0, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(limitCount = 0, modeName = AppMode.MANUAL.name, priorityKeywordsCsv = "", repeatBreakthroughEnabled = true))

        val m1 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_tg_1",
            packageName = pkg,
            sender = "Mom",
            preview = "Where are you right now?",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.HOLD, m1.verdict)

        val m2 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_tg_2",
            packageName = pkg,
            sender = "Mom",
            preview = "Are you at home?",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.HOLD, m2.verdict)

        val m3 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_tg_3",
            packageName = pkg,
            sender = "Mom",
            preview = "Please check your messages",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.EXCEPTION, m3.verdict)
        assertEquals("Repeat breakthrough (3+ in 10m)", m3.exceptionReason)
    }

    @Test
    fun `duplicate collapsing increments count for identical alerts on same day`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.food.delivery"
        val rule = repo.ensureRuleExists(pkg, 0, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(limitCount = 0, modeName = AppMode.MANUAL.name))

        val d1 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_food_1",
            packageName = pkg,
            sender = "FoodApp",
            preview = "Your order is being prepared",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, d1.verdict)

        val d2 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_food_2",
            packageName = pkg,
            sender = "FoodApp",
            preview = "Your order is being prepared",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, d2.verdict)

        val heldEvents = repo.dao.getHeldEventsOnce()
        val collapsed = heldEvents.firstOrNull { it.packageName == pkg }
        assertNotNull(collapsed)
        assertEquals(2, collapsed!!.duplicateCount)
    }

    @Test
    fun `smart rule engine shields music playback and navigation even when non-ongoing`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val profiles = SmartProtectionProfiles()
        assertEquals(6, profiles.activeShieldCount)

        // Non-ongoing Spotify notification must still be bypassed so playback never pauses
        val spotifyNotif = Notification.Builder(app, "default")
            .setContentTitle("Spotify")
            .setContentText("Now Playing — Track 1")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()
        assertEquals(
            "Media playback protected",
            SmartRuleEngine.listenerBypassReason(
                profiles = profiles,
                packageName = "com.spotify.music",
                notification = spotifyNotif,
                isOngoing = false,
                isClearable = true,
            ),
        )

        // Media transport notification from any unknown player must also be shielded
        val genericPlayer = Notification.Builder(app, "default")
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()
        assertEquals(
            "Media playback protected",
            SmartRuleEngine.listenerBypassReason(
                profiles = profiles,
                packageName = "org.example.customplayer",
                notification = genericPlayer,
                isOngoing = false,
                isClearable = true,
            ),
        )

        // Progress/download alert is shielded by live activities profile
        val progressNotif = Notification.Builder(app, "default")
            .setProgress(100, 42, false)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .build()
        assertEquals(
            "Live activity protected",
            SmartRuleEngine.listenerBypassReason(
                profiles = profiles,
                packageName = "org.example.downloader",
                notification = progressNotif,
                isOngoing = false,
                isClearable = true,
            ),
        )

        // When user turns off media shield, non-ongoing generic transport is no longer bypassed
        val mediaOff = profiles.copy(protectMediaPlayback = false)
        assertNull(
            SmartRuleEngine.listenerBypassReason(
                profiles = mediaOff,
                packageName = "com.spotify.music",
                notification = spotifyNotif,
                isOngoing = false,
                isClearable = true,
            ),
        )

        // Category inference accurately detects Media & Navigation apps
        assertEquals(AppCategory.MEDIA, SmartRuleEngine.inferCategory("com.spotify.music", "Spotify"))
        assertEquals(AppCategory.MEDIA, SmartRuleEngine.inferCategory("com.google.android.apps.youtube.music", "YT Music"))
        assertEquals(AppCategory.NAVIGATION, SmartRuleEngine.inferCategory("com.google.android.apps.maps", "Maps"))
        assertEquals(AppCategory.VIDEO, SmartRuleEngine.inferCategory("com.google.android.youtube", "YouTube"))
    }

    @Test
    fun `smart profiles protect media and live delivery while auto-bundling promo spam`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        // Simulate a previously misclassified Spotify rule
        val oldSpotify = repo.ensureRuleExists("com.spotify.music", 1, LimitWindow.DAY)
        repo.dao.upsertRule(
            oldSpotify.copy(
                categoryName = AppCategory.SOCIAL.name,
                modeName = AppMode.MANUAL.name,
                limitCount = 0,
                alwaysAllowAll = false,
            ),
        )
        val changed = repo.applySmartProfilesToInstalledApps(SmartProtectionProfiles())
        assertTrue(changed >= 1)
        val fixedSpotify = repo.dao.getRule("com.spotify.music")!!
        assertEquals(AppCategory.MEDIA.name, fixedSpotify.categoryName)
        assertEquals(AppMode.UNLIMITED.name, fixedSpotify.modeName)
        assertTrue(fixedSpotify.alwaysAllowAll)

        // Promo alert from shopping app should auto-bundle even if app still has quota
        val shopPkg = "com.noticap_re.nipkilabs.shopmart"
        val shopRule = repo.ensureRuleExists(shopPkg, 5, LimitWindow.DAY)
        repo.dao.upsertRule(shopRule.copy(limitCount = 5, modeName = AppMode.MANUAL.name))
        val promoVerdict = repo.evaluateIncomingNotification(
            sbnKey = "sbn_shop_promo_1",
            packageName = shopPkg,
            sender = "ShopMart",
            preview = "Flash Sale! 50% off everything for a limited time",
            category = Notification.CATEGORY_PROMO,
        )
        assertEquals(FilterVerdict.BUNDLE, promoVerdict.verdict)

        // Live delivery alert should break through automatically via live activity shield
        val deliveryVerdict = repo.evaluateIncomingNotification(
            sbnKey = "sbn_shop_live_2",
            packageName = shopPkg,
            sender = "ShopMart",
            preview = "Your package is out for delivery and arriving now",
            category = Notification.CATEGORY_STATUS,
        )
        assertEquals(FilterVerdict.ALLOW, deliveryVerdict.verdict)

        // Preset keeps Spotify & Maps Unlimited while capping Instagram
        repo.ensureRuleExists("com.google.android.apps.maps", 1, LimitWindow.DAY)
        repo.ensureRuleExists("com.instagram.android", 5, LimitWindow.DAY)
        repo.applyCapPreset(CapPreset.MINIMAL)
        assertEquals(AppMode.UNLIMITED.name, repo.dao.getRule("com.spotify.music")!!.modeName)
        assertEquals(AppMode.UNLIMITED.name, repo.dao.getRule("com.google.android.apps.maps")!!.modeName)
        assertEquals(1, repo.dao.getRule("com.instagram.android")!!.limitCount)
    }

    @Test
    fun `user presets round-trip JSON and apply limits while respecting smart shields`() = runBlocking {
        val custom = com.noticap_re.nipkilabs.data.UserPreset(
            id = "preset_deep_code",
            name = "Deep Coding",
            description = "Quiet social & games, keep Spotify safe",
            author = "Tester",
            messagingLimit = 4,
            emailLimit = 3,
            socialLimit = 0,
            videoLimit = 1,
            shoppingLimit = 0,
            gameLimitPerWeek = 0,
            globalDefaultLimit = 2,
            globalDefaultWindow = LimitWindow.DAY,
            smartProfiles = SmartProtectionProfiles(protectMediaPlayback = true, protectLiveActivities = true),
        )

        val encodedList = com.noticap_re.nipkilabs.util.PresetsManager.encodeList(listOf(custom))
        val decodedList = com.noticap_re.nipkilabs.util.PresetsManager.decodeList(encodedList)
        assertEquals(1, decodedList.size)
        assertEquals("Deep Coding", decodedList.first().name)
        assertEquals(4, decodedList.first().messagingLimit)

        val exported = com.noticap_re.nipkilabs.util.PresetsManager.exportPresetJson(custom)
        val imported = com.noticap_re.nipkilabs.util.PresetsManager.parseImportedPresets(exported)
        assertEquals(1, imported.size)
        assertEquals("Deep Coding", imported.first().name)
        assertEquals(0, imported.first().socialLimit)

        // Malformed JSON safely yields empty list
        assertTrue(com.noticap_re.nipkilabs.util.PresetsManager.parseImportedPresets("{invalid").isEmpty())

        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)
        repo.ensureRuleExists("com.spotify.music", 2, LimitWindow.DAY)
        repo.ensureRuleExists("com.instagram.android", 5, LimitWindow.DAY)
        repo.applyUserPreset(custom)
        assertEquals(AppMode.UNLIMITED.name, repo.dao.getRule("com.spotify.music")!!.modeName)
        assertEquals(0, repo.dao.getRule("com.instagram.android")!!.limitCount)
    }

    @Test
    fun `atomic duplicate counter increment accumulates accurately`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = com.noticap_re.nipkilabs.data.db.NotiCapPreferences(app)
        val before = prefs.getOnce().duplicatesSuppressedToday
        prefs.incrementDuplicatesSuppressed(3)
        prefs.incrementDuplicatesSuppressed(4)
        assertEquals(before + 7, prefs.getOnce().duplicatesSuppressedToday)
        // Non-positive delta is ignored
        prefs.incrementDuplicatesSuppressed(0)
        prefs.incrementDuplicatesSuppressed(-2)
        assertEquals(before + 7, prefs.getOnce().duplicatesSuppressedToday)
    }
}
