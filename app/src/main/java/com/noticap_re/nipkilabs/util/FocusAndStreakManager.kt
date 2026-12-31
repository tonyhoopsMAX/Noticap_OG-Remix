package com.noticap_re.nipkilabs.util

import com.noticap_re.nipkilabs.data.RecurringFocusSchedule
import com.noticap_re.nipkilabs.data.db.NotiCapPreferences
import com.noticap_re.nipkilabs.data.db.StoredPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Evaluates active Focus timers + recurring focus schedules (including overnight ranges
 * like 22:00 – 06:00) and manages daily Focus minutes & consecutive focus streaks.
 */
object FocusAndStreakManager {

    fun activeRecurringSchedule(
        schedules: List<RecurringFocusSchedule>,
        nowMs: Long = System.currentTimeMillis(),
    ): RecurringFocusSchedule? {
        if (schedules.isEmpty()) return null
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val todayDow = cal.get(Calendar.DAY_OF_WEEK)
        val prevCal = Calendar.getInstance().apply {
            timeInMillis = nowMs - 24L * 60L * 60L * 1000L
        }
        val yesterdayDow = prevCal.get(Calendar.DAY_OF_WEEK)
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        return schedules.firstOrNull { schedule ->
            if (!schedule.enabled || schedule.daysOfWeek.isEmpty()) return@firstOrNull false
            val startMin = schedule.startHour * 60 + schedule.startMinute
            val endMin = schedule.endHour * 60 + schedule.endMinute
            when {
                startMin == endMin -> todayDow in schedule.daysOfWeek
                startMin < endMin -> {
                    todayDow in schedule.daysOfWeek && nowMinutes in startMin until endMin
                }
                else -> {
                    // Overnight schedule (e.g., 22:00 -> 06:00):
                    // Active after startMin on a scheduled day OR before endMin if yesterday was scheduled.
                    (todayDow in schedule.daysOfWeek && nowMinutes >= startMin) ||
                        (yesterdayDow in schedule.daysOfWeek && nowMinutes < endMin)
                }
            }
        }
    }

    fun isFocusActive(prefs: StoredPreferences, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (prefs.focusEndTimeMs > nowMs) return true
        return activeRecurringSchedule(prefs.recurringFocusSchedules, nowMs) != null
    }

    suspend fun recordCompletedFocusMinutes(
        preferences: NotiCapPreferences,
        minutesCompleted: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<Int, Int> {
        if (minutesCompleted <= 0) {
            val prefs = preferences.getOnce()
            return prefs.focusStreakDays to prefs.totalFocusMinutesToday
        }
        val prefs = preferences.getOnce()
        val todayKey = StoredPreferences.todayKey(nowMs)
        val yesterdayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .format(Date(nowMs - 24L * 60L * 60L * 1000L))

        val prevMinutesToday = if (prefs.usageDateKey == todayKey) prefs.totalFocusMinutesToday else 0
        val newMinutesToday = prevMinutesToday + minutesCompleted
        val nextStreak = when (prefs.lastFocusDateKey) {
            todayKey -> prefs.focusStreakDays.coerceAtLeast(1)
            yesterdayKey -> prefs.focusStreakDays + 1
            else -> 1
        }

        preferences.update { ed ->
            ed.setFocusStreak(
                dateKey = todayKey,
                streakDays = nextStreak,
                lastFocusDateKey = todayKey,
                minutesToday = newMinutesToday,
            )
        }
        return nextStreak to newMinutesToday
    }
}
