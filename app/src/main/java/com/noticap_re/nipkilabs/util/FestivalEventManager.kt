package com.noticap_re.nipkilabs.util

import androidx.compose.ui.graphics.Color
import com.noticap_re.nipkilabs.data.FestivalModeOverride
import com.noticap_re.nipkilabs.data.FestivalProfile
import com.noticap_re.nipkilabs.data.FestivalTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Resolves seasonal festival themes & localized greetings from the device calendar,
 * optional manual preview overrides, and optional online date.nager.at holiday sync
 * (strictly disabled by default until user enables Online Quotes & Holiday Sync).
 */
object FestivalEventManager {

    fun resolveProfile(
        override: FestivalModeOverride,
        onlineHolidayName: String? = null,
        nowMs: Long = System.currentTimeMillis(),
    ): FestivalProfile {
        val detectedTheme = when (override) {
            FestivalModeOverride.NORMAL -> FestivalTheme.CALM
            FestivalModeOverride.NEW_YEAR -> FestivalTheme.NEW_YEAR
            FestivalModeOverride.HOLIDAY -> FestivalTheme.WINTER_HOLIDAY
            FestivalModeOverride.EARTH_DAY -> FestivalTheme.EARTH_DAY
            FestivalModeOverride.AUTO -> detectCalendarTheme(nowMs)
        }

        val holidaySuffix = onlineHolidayName?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()

        return when (detectedTheme) {
            FestivalTheme.NEW_YEAR -> FestivalProfile(
                theme = FestivalTheme.NEW_YEAR,
                title = "New Year Glow",
                greeting = "Fresh year, calm focus$holidaySuffix",
                badgeLabel = "New Year",
                accentTint = Color(0xFFF59E0B),
                secondaryTint = Color(0xFF38BDF8),
                onlineHolidayName = onlineHolidayName,
            )
            FestivalTheme.VALENTINE -> FestivalProfile(
                theme = FestivalTheme.VALENTINE,
                title = "Kindness & Connection",
                greeting = "Keep VIPs close, quiet the rest$holidaySuffix",
                badgeLabel = "Warm Calm",
                accentTint = Color(0xFFEC4899),
                secondaryTint = Color(0xFFF43F5E),
                onlineHolidayName = onlineHolidayName,
            )
            FestivalTheme.WOMENS_DAY -> FestivalProfile(
                theme = FestivalTheme.WOMENS_DAY,
                title = "Celebrate & Focus",
                greeting = "Space for what matters$holidaySuffix",
                badgeLabel = "Spring Calm",
                accentTint = Color(0xFF8B5CF6),
                secondaryTint = Color(0xFFEC4899),
                onlineHolidayName = onlineHolidayName,
            )
            FestivalTheme.EARTH_DAY -> FestivalProfile(
                theme = FestivalTheme.EARTH_DAY,
                title = "Earth Day Quiet",
                greeting = "Lighter screen time, greener day$holidaySuffix",
                badgeLabel = "Earth Day",
                accentTint = Color(0xFF10B981),
                secondaryTint = Color(0xFF84CC16),
                onlineHolidayName = onlineHolidayName,
            )
            FestivalTheme.AUTUMN -> FestivalProfile(
                theme = FestivalTheme.AUTUMN,
                title = "Cozy Autumn",
                greeting = "Crisp evenings, quiet status bar$holidaySuffix",
                badgeLabel = "Autumn",
                accentTint = Color(0xFFEA580C),
                secondaryTint = Color(0xFFD97706),
                onlineHolidayName = onlineHolidayName,
            )
            FestivalTheme.WINTER_HOLIDAY -> FestivalProfile(
                theme = FestivalTheme.WINTER_HOLIDAY,
                title = "Winter & Holidays",
                greeting = "Festive quiet mode active$holidaySuffix",
                badgeLabel = "Holiday",
                accentTint = Color(0xFFEF4444),
                secondaryTint = Color(0xFF10B981),
                onlineHolidayName = onlineHolidayName,
            )
            FestivalTheme.CALM -> FestivalProfile(
                theme = FestivalTheme.CALM,
                title = onlineHolidayName ?: "Everyday Calm",
                greeting = if (onlineHolidayName != null) "Holiday today: $onlineHolidayName" else "Quiet focus, open status bar",
                badgeLabel = if (onlineHolidayName != null) "Holiday" else "Calm Mode",
                accentTint = Color(0xFF0284C7),
                secondaryTint = Color(0xFF0D9488),
                onlineHolidayName = onlineHolidayName,
            )
        }
    }

    private fun detectCalendarTheme(nowMs: Long): FestivalTheme {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val month = cal.get(Calendar.MONTH) + 1 // 1..12
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return when {
            (month == 1 && day <= 7) -> FestivalTheme.NEW_YEAR
            (month == 2 && day in 12..15) -> FestivalTheme.VALENTINE
            (month == 3 && day == 8) -> FestivalTheme.WOMENS_DAY
            (month == 4 && day in 20..24) -> FestivalTheme.EARTH_DAY
            (month == 10 && day >= 24) || (month == 11 && day <= 2) -> FestivalTheme.AUTUMN
            (month == 12 && day >= 18) -> FestivalTheme.WINTER_HOLIDAY
            else -> FestivalTheme.CALM
        }
    }

    suspend fun fetchTodaysPublicHoliday(
        countryCode: String,
        allowOnline: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): String? {
        if (!allowOnline || countryCode.equals("GLOBAL", ignoreCase = true) || countryCode.length != 2) {
            return null
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
                val year = cal.get(Calendar.YEAR)
                val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
                val url = URL("https://date.nager.at/api/v3/PublicHolidays/$year/${countryCode.uppercase(Locale.US)}")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4_500
                    readTimeout = 4_500
                    setRequestProperty("User-Agent", "NotiCapOG/0.9.1.0")
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val arr = JSONArray(body)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        if (obj.optString("date") == todayIso) {
                            return@runCatching obj.optString("localName").ifBlank { obj.optString("name") }
                        }
                    }
                    null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
    }
}
