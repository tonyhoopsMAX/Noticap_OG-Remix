package com.noticap_re.nipkilabs.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.noticap_re.nipkilabs.MainActivity
import com.noticap_re.nipkilabs.R
import com.noticap_re.nipkilabs.data.db.NotiCapDatabase
import com.noticap_re.nipkilabs.data.db.NotiCapPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

class NotiCapWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_MASTER -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val prefsStore = NotiCapPreferences(context.applicationContext)
                        val prefs = prefsStore.getOnce()
                        prefsStore.update { it.setMasterEnabled(!prefs.masterEnabled) }
                        NotiCapWidgetUpdater.refreshAll(context.applicationContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            ACTION_TOGGLE_FOCUS -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val prefsStore = NotiCapPreferences(context.applicationContext)
                        val prefs = prefsStore.getOnce()
                        val now = System.currentTimeMillis()
                        if (prefs.focusEndTimeMs > now) {
                            prefsStore.update { it.setFocus(0L, 0) }
                        } else {
                            prefsStore.update {
                                it.setMasterEnabled(true)
                                it.setFocus(now + 30L * 60_000L, 30)
                            }
                        }
                        NotiCapWidgetUpdater.refreshAll(context.applicationContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateWidgetsNow(context.applicationContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_MASTER = "com.noticap_re.nipkilabs.widget.ACTION_TOGGLE_MASTER"
        const val ACTION_TOGGLE_FOCUS = "com.noticap_re.nipkilabs.widget.ACTION_TOGGLE_FOCUS"

        internal suspend fun updateWidgetsNow(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val prefs = NotiCapPreferences(context).getOnce()
            val todayStart = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val heldToday = runCatching {
                NotiCapDatabase.getInstance(context).notiCapDao().getHeldCountSinceOnce(todayStart)
            }.getOrDefault(0)

            val now = System.currentTimeMillis()
            val focusRemainingMin = ((prefs.focusEndTimeMs - now) / 60_000L).toInt().coerceAtLeast(0)
            val focusActive = prefs.focusEndTimeMs > now

            val titleText = when {
                focusActive -> "NotiCap · Focus ${focusRemainingMin.coerceAtLeast(1)}m"
                prefs.masterEnabled -> "NotiCap · Filtering on"
                else -> "NotiCap · Paused"
            }
            val subtitleText = "$heldToday held today · ${prefs.focusStreakDays}d streak"
            val pauseLabel = if (prefs.masterEnabled) "Pause" else "Resume"
            val focusLabel = if (focusActive) "Stop Focus" else "30m Focus"

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPi = PendingIntent.getActivity(
                context,
                10,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val pauseIntent = Intent(context, NotiCapWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_MASTER
            }
            val pausePi = PendingIntent.getBroadcast(
                context,
                11,
                pauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val focusIntent = Intent(context, NotiCapWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_FOCUS
            }
            val focusPi = PendingIntent.getBroadcast(
                context,
                12,
                focusIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_noticap).apply {
                    setTextViewText(R.id.widget_status_title, titleText)
                    setTextViewText(R.id.widget_status_subtitle, subtitleText)
                    setTextViewText(R.id.widget_btn_pause, pauseLabel)
                    setTextViewText(R.id.widget_btn_focus, focusLabel)
                    setOnClickPendingIntent(R.id.widget_open_area, launchPi)
                    setOnClickPendingIntent(R.id.widget_btn_pause, pausePi)
                    setOnClickPendingIntent(R.id.widget_btn_focus, focusPi)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}

object NotiCapWidgetUpdater {
    fun refreshAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context) ?: return
        val component = ComponentName(context, NotiCapWidgetProvider::class.java)
        val ids = mgr.getAppWidgetIds(component) ?: return
        if (ids.isEmpty()) return
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                NotiCapWidgetProvider.updateWidgetsNow(context.applicationContext, mgr, ids)
            }
        }
    }

    fun pinClassicWidget(context: Context): String {
        val mgr = AppWidgetManager.getInstance(context)
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O || !mgr.isRequestPinAppWidgetSupported) {
            return "Long-press your Home screen and choose Widgets → NotiCap OG."
        }
        val component = ComponentName(context, NotiCapWidgetProvider::class.java)
        val ok = runCatching { mgr.requestPinAppWidget(component, null, null) }.getOrDefault(false)
        return if (ok) {
            "Confirm the NotiCap widget on your Home screen."
        } else {
            "Long-press your Home screen and pick NotiCap OG under Widgets."
        }
    }
}
