package com.noticap_re.nipkilabs.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.noticap_re.nipkilabs.data.db.NotiCapPreferences
import com.noticap_re.nipkilabs.widget.NotiCapWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Quick Settings Tile that toggles a 30-minute calm Focus session right from Android's shade.
 */
class NotiCapQuickTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val prefs = NotiCapPreferences(applicationContext).getOnce()
            val focusActive = prefs.focusEndTimeMs > System.currentTimeMillis()
            updateTileState(focusActive = focusActive, masterEnabled = prefs.masterEnabled)
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val prefsStore = NotiCapPreferences(applicationContext)
            val prefs = prefsStore.getOnce()
            val now = System.currentTimeMillis()
            val isFocusActive = prefs.focusEndTimeMs > now
            if (isFocusActive) {
                prefsStore.update { it.setFocus(0L, 0) }
                updateTileState(focusActive = false, masterEnabled = prefs.masterEnabled)
            } else {
                val durationMin = 30
                val endMs = now + durationMin * 60_000L
                prefsStore.update {
                    it.setMasterEnabled(true)
                    it.setFocus(endMs, durationMin)
                }
                updateTileState(focusActive = true, masterEnabled = true)
            }
            NotiCapWidgetUpdater.refreshAll(applicationContext)
        }
    }

    private fun updateTileState(focusActive: Boolean, masterEnabled: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (focusActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (focusActive) "Focus On" else "NotiCap Focus"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                focusActive -> "30m calm"
                masterEnabled -> "Tap for 30m"
                else -> "Filtering paused"
            }
        }
        tile.updateTile()
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
