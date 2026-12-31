package com.noticap_re.nipkilabs.util

import android.app.Notification
import android.os.Build
import com.noticap_re.nipkilabs.data.AppCategory
import com.noticap_re.nipkilabs.data.SmartProtectionProfiles
import java.util.Locale

/**
 * Pure, testable intelligence engine for classifying apps and notifications so
 * NotiCap OG shields music/media playback, live activities, calls, alarms, and
 * OTP/banking alerts automatically without tedious per-app configuration.
 */
object SmartRuleEngine {

    private val mediaKeywords = listOf(
        "spotify", "music", "podcast", "audio", "radio", "soundcloud", "deezer",
        "tidal", "pandora", "audible", "pocketcasts", "pocket casts", "overcast",
        "castbox", "antenna", "vlc", "poweramp", "neutron", "foobar", "aimp",
        "musicolet", "symfonium", "plexamp", "shazam", "tunein", "iheart",
        "anghami", "gaana", "jiosaavn", "wynk", "audiobook", "libro", "bandcamp",
        "mixcloud", "last.fm", "ytmusic", "youtube music", "apple music",
        "media", "player", "mp3", "equalizer", "fmradio", "fm radio", "speaker",
        "chromecast", "sonos", "bose", "jbl", "headphones", "earbuds",
    )

    private val navigationAndLiveKeywords = listOf(
        "maps", "waze", "moovit", "citymapper", "transit", "osmand", "organicmaps",
        "komoot", "strava", "garmin", "alltrails", "nike run", "runkeeper",
        "fitbit", "workout", "timer", "stopwatch", "clock", "alarm", "compass",
        "flightradar", "flightaware", "uber", "lyft", "bolt", "grab", "careem",
        "pathao", "doordash", "ubereats", "grubhub", "deliveroo", "foodpanda",
        "zomato", "swiggy", "instacart", "navigation", "gps",
    )

    private val authenticatorKeywords = listOf(
        "authenticator", "authy", "duo", "okta", "bitwarden", "1password",
        "lastpass", "keepass", "ente.auth", "aegis", "totp",
    )

    private val bankingKeywords = listOf(
        "bank", "pay", "wallet", "bkash", "nagad", "rocket", "upay",
        "paypal", "venmo", "cashapp", "revolut", "wise", "monzo", "chase",
        "citibank", "hsbc", "amex", "stripe", "coinbase", "kraken", "robinhood",
        "finance", "upi", "paytm", "phonepe", "gpay",
    )

    private val socialKeywords = listOf(
        "insta", "facebook", "fb.", "katana", "orca", "snap", "twitter", "x.com",
        "reddit", "threads", "bluesky", "discord", "barcelona", "pinterest",
        "tumblr", "mastodon", "linkedin", "quora", "tiktok", "musically",
        "triller", "likee", "tinder", "bumble", "hinge",
    )

    private val videoKeywords = listOf(
        "youtube", "netflix", "twitch", "hulu", "disney", "primevideo",
        "prime video", "hbomax", "max.", "crunchyroll", "vimeo", "dailymotion",
        "hotstar", "jio cinema", "mxplayer", "bilibili", "video",
    )

    private val shoppingKeywords = listOf(
        "shop", "amazon", "daraz", "store", "aliexpress", "alibaba", "ebay",
        "etsy", "walmart", "target", "bestbuy", "flipkart", "myntra", "shein",
        "temu", "mercado", "lazada", "shopee", "zalando", "asos", "ikea",
    )

    private val gameKeywords = listOf(
        "game", "clash", "pubg", "cod", "minecraft", "roblox", "supercell",
        "genshin", "honkai", "valorant", "brawl", "fortnite", "candy", "subway",
        "duolingo", "chess", "lichess", "steam", "epicgames", "playstation",
        "xbox", "nintendo",
    )

    private val otpRegex = Regex("\\b\\d{4,8}\\b")

    private val bankOtpKeywords = listOf(
        "otp", "one-time", "one time", "verification code", "verification", "security code",
        "passcode", "passkey", "login code", "signin code", "sign-in code", "confirm code",
        "pin is", "debited", "credited", "transaction", "bank alert", "2fa", "auth code",
        "wire transfer", "card ending", "withdrawal", "payment received", "fraud alert",
        "suspicious activity", "approved sign-in", "sign-in request", "delivery pin",
    )

    private val liveTransitDeliveryKeywords = listOf(
        "arriving now", "has arrived", "driver is", "driver approaching", "ride is here",
        "out for delivery", "at your doorstep", "doorstep", "flight gate", "boarding now",
        "boarding starts", "gate changed", "order ready for pickup", "eta ", "min away",
        "minutes away", "prescription ready", "emergency", "amber alert", "tornado warning",
        "severe weather", "earthquakes",
    )

    private val promoNoiseKeywords = listOf(
        "% off", "flash sale", "mega sale", "limited time", "limited-time",
        "promo code", "coupon", "voucher", "cashback", "deal of the day",
        "buy 1 get", "free shipping", "exclusive offer", "ending soon",
        "don't miss out", "biggest sale", "shop now", "claim your reward",
        "claim bonus", "new arrival", "trending now", "recommended for you",
        "people you may know", "suggested for you", "we miss you", "come back",
        "daily streak", "lives are full", "energy is full", "chest unlocked",
    )

    private val exactMediaPackages = setOf(
        "com.spotify.music",
        "com.google.android.apps.youtube.music",
        "com.apple.android.music",
        "com.soundcloud.android",
        "com.aspiro.tidal",
        "deezer.android.app",
        "com.pandora.android",
        "org.videolan.vlc",
        "com.maxmpz.audioplayer",
        "au.com.shiftyjelly.pocketcasts",
        "com.audible.application",
        "com.amazon.mp3",
        "com.google.android.apps.podcasts",
        "tunein.player",
        "com.clearchannel.iheartradio.controller",
        "com.anghami",
        "com.gaana",
        "com.jio.media.jiobeats",
        "com.bsbportal.music",
        "com.bandcamp.android",
        "com.mixcloud.player",
        "in.krosbits.musicolet",
        "app.symfonik.music.player",
        "tv.plex.labs.plexamp",
        "com.shazam.android",
        "com.bose.monet",
        "com.sonos.acr2",
        "com.google.android.apps.chromecast.app",
        "com.sec.android.app.music",
        "com.miui.player",
        "com.heytap.music",
        "com.sonyericsson.music",
        "com.transsion.boomplay",
    )

    private val exactNavigationPackages = setOf(
        "com.google.android.apps.maps",
        "com.waze",
        "com.tranzmate",
        "com.citymapper.app.release",
        "com.ubercab",
        "me.lyft.android",
        "com.grabtaxi.passenger",
        "com.dd.doordash",
        "com.ubercab.eats",
        "com.global.foodpanda.android",
        "com.application.zomato",
        "in.swiggy.android",
        "com.strava",
        "com.google.android.deskclock",
        "com.sec.android.app.clockpackage",
        "com.android.deskclock",
        "com.miui.clock",
        "com.oneplus.deskclock",
    )

    fun isAuthenticatorApp(packageName: String, appName: String): Boolean {
        val key = "$packageName $appName".lowercase(Locale.US)
        return authenticatorKeywords.any { key.contains(it) }
    }

    fun isMediaApp(packageName: String, appName: String): Boolean {
        val pkgLower = packageName.lowercase(Locale.US)
        if (pkgLower in exactMediaPackages) return true
        // Exclude pure video apps unless explicitly YouTube Music
        if (pkgLower == "com.google.android.youtube" || pkgLower == "com.netflix.mediaclient") return false
        val key = "$pkgLower ${appName.lowercase(Locale.US)}"
        return mediaKeywords.any { key.contains(it) }
    }

    fun isNavigationOrLiveApp(packageName: String, appName: String): Boolean {
        val pkgLower = packageName.lowercase(Locale.US)
        if (pkgLower in exactNavigationPackages) return true
        val key = "$pkgLower ${appName.lowercase(Locale.US)}"
        return navigationAndLiveKeywords.any { key.contains(it) }
    }

    fun isBankingOrSecurityApp(packageName: String, appName: String): Boolean {
        val key = "$packageName $appName".lowercase(Locale.US)
        return authenticatorKeywords.any { key.contains(it) } ||
            bankingKeywords.any { key.contains(it) }
    }

    fun inferCategory(packageName: String, appName: String): AppCategory {
        val pkgLower = packageName.lowercase(Locale.US)
        val key = "$pkgLower ${appName.lowercase(Locale.US)}"
        return when {
            isBankingOrSecurityApp(packageName, appName) -> AppCategory.BANKING
            isMediaApp(packageName, appName) -> AppCategory.MEDIA
            isNavigationOrLiveApp(packageName, appName) -> AppCategory.NAVIGATION
            key.contains("whatsapp") || key.contains("telegram") || key.contains("signal") ||
                key.contains("message") || key.contains("sms") || key.contains("viber") ||
                key.contains("wechat") || key.contains("line.android") || key.contains("kakaotalk") ||
                key.contains("slack") || key.contains("teams") -> AppCategory.MESSAGING
            key.contains("mail") || key.contains("gmail") || key.contains("outlook") ||
                key.contains("proton") || key.contains("spark") || key.contains("thunderbird") -> AppCategory.EMAIL
            videoKeywords.any { key.contains(it) } -> AppCategory.VIDEO
            socialKeywords.any { key.contains(it) } -> AppCategory.SOCIAL
            shoppingKeywords.any { key.contains(it) } -> AppCategory.SHOPPING
            gameKeywords.any { key.contains(it) } -> AppCategory.GAME
            else -> AppCategory.SOCIAL
        }
    }

    fun isMediaNotification(
        notification: Notification,
        packageName: String,
        appName: String = "",
    ): Boolean {
        val cat = notification.category
        if (cat == Notification.CATEGORY_TRANSPORT) return true

        val extras = notification.extras
        if (extras != null) {
            if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return true
            val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
            if (template.contains("MediaStyle", ignoreCase = true) ||
                template.contains("MediaSession", ignoreCase = true)
            ) {
                return true
            }
        }
        // Extra safety: known music/podcast/audio apps should never have playback controls canceled
        // when the notification looks active or lacks a pure promo category.
        val isPromo = cat == Notification.CATEGORY_PROMO || cat == Notification.CATEGORY_RECOMMENDATION
        return !isPromo && isMediaApp(packageName, appName)
    }

    fun isLiveActivityNotification(notification: Notification): Boolean {
        val cat = notification.category
        val isLiveCategory = cat == Notification.CATEGORY_NAVIGATION ||
            cat == Notification.CATEGORY_PROGRESS ||
            cat == Notification.CATEGORY_LOCATION_SHARING ||
            cat == Notification.CATEGORY_SERVICE ||
            cat == Notification.CATEGORY_STATUS ||
            cat == Notification.CATEGORY_SYSTEM ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && cat == Notification.CATEGORY_STOPWATCH) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && cat == Notification.CATEGORY_WORKOUT)

        if (isLiveCategory) return true

        val extras = notification.extras ?: return false
        val maxProgress = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val indeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val chronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        return maxProgress > 0 || indeterminate || chronometer
    }

    fun isOngoingOrForeground(
        isOngoing: Boolean,
        isClearable: Boolean,
        flags: Int,
    ): Boolean {
        if (isOngoing || !isClearable) return true
        val ongoingMask = Notification.FLAG_ONGOING_EVENT or
            Notification.FLAG_FOREGROUND_SERVICE or
            Notification.FLAG_NO_CLEAR
        return (flags and ongoingMask) != 0
    }

    /**
     * Returns a non-null human-readable bypass reason if the notification must NOT be
     * canceled by NotiCapListenerService so playback, timers, calls, and system jobs stay intact.
     */
    fun listenerBypassReason(
        profiles: SmartProtectionProfiles,
        packageName: String,
        notification: Notification,
        isOngoing: Boolean,
        isClearable: Boolean,
    ): String? {
        val flags = notification.flags
        val cat = notification.category

        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return "Group summary"

        val isCallOrAlarm = cat == Notification.CATEGORY_CALL ||
            cat == Notification.CATEGORY_ALARM ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && cat == Notification.CATEGORY_MISSED_CALL)
        if (isCallOrAlarm && profiles.protectCallsAlarms) return "Call or alarm protected"

        if (profiles.protectMediaPlayback && isMediaNotification(notification, packageName)) {
            return "Media playback protected"
        }

        if (profiles.protectLiveActivities && isLiveActivityNotification(notification)) {
            return "Live activity protected"
        }

        if (profiles.protectOngoingServices && isOngoingOrForeground(isOngoing, isClearable, flags)) {
            return "Ongoing service protected"
        }

        return null
    }

    fun isOtpOrBankingText(combinedLower: String): Boolean =
        otpRegex.containsMatchIn(combinedLower) && bankOtpKeywords.any { combinedLower.contains(it) }

    fun isLiveDeliveryOrTransitText(combinedLower: String): Boolean =
        liveTransitDeliveryKeywords.any { combinedLower.contains(it) }

    fun isPromoNoiseNotification(
        category: String?,
        combinedLower: String,
    ): Boolean {
        if (category == Notification.CATEGORY_PROMO || category == Notification.CATEGORY_RECOMMENDATION) {
            return true
        }
        if (isOtpOrBankingText(combinedLower) || isLiveDeliveryOrTransitText(combinedLower)) {
            return false
        }
        return promoNoiseKeywords.any { combinedLower.contains(it) }
    }
}
