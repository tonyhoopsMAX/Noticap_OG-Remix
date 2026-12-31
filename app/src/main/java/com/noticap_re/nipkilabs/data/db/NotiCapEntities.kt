package com.noticap_re.nipkilabs.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val categoryName: String,
    val iconKey: String,
    val colorArgb: Long,
    val modeName: String,
    val limitCount: Int,
    val windowName: String,
    val overflowActionName: String,
    val vipContactsCsv: String,
    val priorityKeywordsCsv: String,
    val quietEnabled: Boolean,
    val quietStartHour: Int,
    val quietEndHour: Int,
    val alwaysAllowAll: Boolean,
    val openedCount: Int,
    val dismissedCount: Int,
    val ignoredCount: Int,
    val peakHourBucket: String,
    val firstSeenMs: Long,
    val suggestedLimit: Int,
    val confidenceName: String,
    val suggestionReason: String,
    val suggestionStateName: String,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val tempPassUntilMs: Long = 0L,
    val repeatBreakthroughEnabled: Boolean = true,
)

@Entity(
    tableName = "notification_events",
    indices = [Index(value = ["packageName"]), Index(value = ["timestampMs"]), Index(value = ["status"])],
)
data class NotificationEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sbnKey: String = "",
    val packageName: String,
    val appName: String,
    val sender: String,
    val preview: String,
    val timestampMs: Long,
    /** ALLOWED, HELD, DISMISSED, EXCEPTION */
    val status: String,
    val exceptionReason: String? = null,
    val bundledCount: Int = 1,
    val inHeldInbox: Boolean = false,
    val holdReason: String? = null,
    val isPinned: Boolean = false,
    val isRead: Boolean = false,
    val snoozedUntilMs: Long = 0L,
    val duplicateCount: Int = 1,
    val duplicateTimestampsCsv: String = "",
    val channelTag: String = "",
    // Per-notification status-bar resource telemetry
    val payloadBytes: Int = 0,
    val bitmapBytes: Int = 0,
    val estimatedRamBytes: Int = 0,
    val wakeWeight: Int = 1,
    val uidNetDeltaBytes: Long = -1L,
)

@Entity(
    tableName = "channel_caps",
    indices = [Index(value = ["packageName"])],
)
data class ChannelCapEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val channelName: String,
    val limitCount: Int,
    val windowName: String,
    val modeName: String = "MANUAL",
    val updatedAtMs: Long = System.currentTimeMillis(),
)
