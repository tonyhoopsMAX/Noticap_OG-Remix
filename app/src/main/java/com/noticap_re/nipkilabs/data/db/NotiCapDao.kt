package com.noticap_re.nipkilabs.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NotiCapDao {

    @Query("SELECT * FROM app_rules ORDER BY appName COLLATE NOCASE ASC")
    fun observeAllRules(): Flow<List<AppRuleEntity>>

    @Query("SELECT * FROM app_rules ORDER BY appName COLLATE NOCASE ASC")
    suspend fun getAllRulesOnce(): List<AppRuleEntity>

    @Query("SELECT * FROM app_rules WHERE packageName = :pkg LIMIT 1")
    suspend fun getRule(pkg: String): AppRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AppRuleEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRulesIfMissing(rules: List<AppRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(rules: List<AppRuleEntity>)

    @Update
    suspend fun updateRule(rule: AppRuleEntity)

    @Query("UPDATE app_rules SET tempPassUntilMs = :untilMs, updatedAtMs = :nowMs WHERE packageName = :pkg")
    suspend fun setTempPass(pkg: String, untilMs: Long, nowMs: Long = System.currentTimeMillis())

    @Query("DELETE FROM app_rules")
    suspend fun clearAllRules()

    // Per-Chat / Per-Channel caps
    @Query("SELECT * FROM channel_caps ORDER BY updatedAtMs DESC")
    fun observeAllChannelCaps(): Flow<List<ChannelCapEntity>>

    @Query("SELECT * FROM channel_caps WHERE packageName = :pkg ORDER BY channelName COLLATE NOCASE ASC")
    suspend fun getChannelCapsForApp(pkg: String): List<ChannelCapEntity>

    @Query("SELECT * FROM channel_caps ORDER BY updatedAtMs DESC")
    suspend fun getAllChannelCapsOnce(): List<ChannelCapEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannelCap(cap: ChannelCapEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannelCaps(caps: List<ChannelCapEntity>)

    @Query("DELETE FROM channel_caps WHERE id = :id")
    suspend fun deleteChannelCap(id: Long)

    // Notification events (pinned first, then newest)
    @Query("SELECT * FROM notification_events WHERE inHeldInbox = 1 ORDER BY isPinned DESC, timestampMs DESC LIMIT 250")
    fun observeHeldEvents(): Flow<List<NotificationEventEntity>>

    @Query("SELECT COUNT(*) FROM notification_events WHERE inHeldInbox = 1")
    fun observeHeldCount(): Flow<Int>

    @Query("SELECT * FROM notification_events WHERE inHeldInbox = 1 ORDER BY isPinned DESC, timestampMs DESC")
    suspend fun getHeldEventsOnce(): List<NotificationEventEntity>

    @Query("SELECT * FROM notification_events WHERE id = :id LIMIT 1")
    suspend fun getEventById(id: Long): NotificationEventEntity?

    @Query("SELECT * FROM notification_events WHERE timestampMs >= :sinceMs ORDER BY timestampMs DESC LIMIT 1200")
    fun observeEventsSince(sinceMs: Long): Flow<List<NotificationEventEntity>>

    @Query("SELECT * FROM notification_events WHERE timestampMs >= :sinceMs ORDER BY timestampMs DESC LIMIT 1200")
    suspend fun getEventsSinceOnce(sinceMs: Long): List<NotificationEventEntity>

    @Query(
        "SELECT * FROM notification_events " +
            "WHERE packageName = :pkg AND timestampMs >= :sinceMs " +
            "ORDER BY timestampMs ASC LIMIT 1200",
    )
    suspend fun getEventsForAppSince(pkg: String, sinceMs: Long): List<NotificationEventEntity>

    @Query(
        "SELECT COUNT(*) FROM notification_events " +
            "WHERE packageName = :pkg AND timestampMs >= :sinceMs " +
            "AND status = 'ALLOWED'",
    )
    suspend fun countAllowedSince(pkg: String, sinceMs: Long): Int

    @Query(
        "SELECT COUNT(*) FROM notification_events " +
            "WHERE packageName = :pkg AND timestampMs >= :sinceMs " +
            "AND status = 'ALLOWED' " +
            "AND (LOWER(sender) = LOWER(:target) OR LOWER(channelTag) = LOWER(:target))",
    )
    suspend fun countAllowedSinceForTarget(pkg: String, target: String, sinceMs: Long): Int

    @Query(
        "SELECT COUNT(*) FROM notification_events " +
            "WHERE packageName = :pkg AND timestampMs >= :sinceMs " +
            "AND LOWER(sender) = LOWER(:sender)",
    )
    suspend fun countRecentEventsForSender(pkg: String, sender: String, sinceMs: Long): Int

    @Query(
        "SELECT COUNT(*) FROM notification_events " +
            "WHERE timestampMs >= :sinceMs AND status IN ('HELD', 'BUNDLE')",
    )
    fun observeHeldCountSince(sinceMs: Long): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM notification_events " +
            "WHERE timestampMs >= :sinceMs AND status IN ('HELD', 'BUNDLE')",
    )
    suspend fun getHeldCountSinceOnce(sinceMs: Long): Int

    @Query(
        "SELECT COUNT(*) FROM notification_events " +
            "WHERE timestampMs >= :sinceMs AND status IN ('ALLOWED', 'EXCEPTION')",
    )
    suspend fun getAllowedCountSinceOnce(sinceMs: Long): Int

    @Query(
        "SELECT COUNT(*) FROM notification_events " +
            "WHERE timestampMs >= :sinceMs AND status IN ('ALLOWED', 'EXCEPTION')",
    )
    fun observeAllowedCountSince(sinceMs: Long): Flow<Int>

    @Query(
        "SELECT * FROM notification_events " +
            "WHERE packageName = :pkg AND inHeldInbox = 1 " +
            "ORDER BY timestampMs DESC LIMIT 1",
    )
    suspend fun getLatestHeldForApp(pkg: String): NotificationEventEntity?

    @Query(
        "SELECT * FROM notification_events " +
            "WHERE packageName = :pkg AND inHeldInbox = 1 AND timestampMs >= :sinceMs " +
            "AND LOWER(TRIM(sender)) = LOWER(TRIM(:sender)) " +
            "AND LOWER(TRIM(preview)) = LOWER(TRIM(:preview)) " +
            "ORDER BY timestampMs DESC LIMIT 1",
    )
    suspend fun findCollapsibleHeldEvent(
        pkg: String,
        sender: String,
        preview: String,
        sinceMs: Long,
    ): NotificationEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: NotificationEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<NotificationEventEntity>)

    @Query("UPDATE notification_events SET inHeldInbox = 0 WHERE id = :id")
    suspend fun removeFromHeldInbox(id: Long)

    @Query("UPDATE notification_events SET inHeldInbox = 0, status = 'EXCEPTION', exceptionReason = :reason WHERE id = :id")
    suspend fun markHeldAllowedOnce(id: Long, reason: String)

    @Query("UPDATE notification_events SET inHeldInbox = 0 WHERE inHeldInbox = 1")
    suspend fun clearHeldInbox()

    @Query("UPDATE notification_events SET inHeldInbox = 0 WHERE inHeldInbox = 1 AND packageName = :pkg")
    suspend fun clearHeldInboxForApp(pkg: String)

    @Query("UPDATE notification_events SET inHeldInbox = 1 WHERE id IN (:ids)")
    suspend fun restoreToHeldInbox(ids: List<Long>)

    @Query("UPDATE notification_events SET isPinned = :pinned WHERE id = :id")
    suspend fun setHeldPinned(id: Long, pinned: Boolean)

    @Query("UPDATE notification_events SET isRead = :isRead WHERE id = :id")
    suspend fun setHeldRead(id: Long, isRead: Boolean)

    @Query("UPDATE notification_events SET isRead = 1 WHERE inHeldInbox = 1")
    suspend fun markAllHeldRead()

    @Query("UPDATE notification_events SET snoozedUntilMs = :untilMs WHERE id = :id")
    suspend fun setHeldSnoozedUntil(id: Long, untilMs: Long)

    @Query(
        "UPDATE notification_events SET sbnKey = :sbnKey, bundledCount = :count, " +
            "preview = :preview, timestampMs = :ts, holdReason = :holdReason, isRead = 0, " +
            "payloadBytes = payloadBytes + :payloadDelta, " +
            "bitmapBytes = bitmapBytes + :bitmapDelta, " +
            "estimatedRamBytes = estimatedRamBytes + :ramDelta, " +
            "wakeWeight = wakeWeight + :wakeDelta, " +
            "uidNetDeltaBytes = CASE " +
            "WHEN :netDelta >= 0 AND uidNetDeltaBytes < 0 THEN :netDelta " +
            "WHEN :netDelta > 0 AND uidNetDeltaBytes >= 0 THEN uidNetDeltaBytes + :netDelta " +
            "ELSE uidNetDeltaBytes END " +
            "WHERE id = :id",
    )
    suspend fun updateBundledHeldEvent(
        id: Long,
        sbnKey: String,
        count: Int,
        preview: String,
        ts: Long,
        holdReason: String?,
        payloadDelta: Int = 0,
        bitmapDelta: Int = 0,
        ramDelta: Int = 0,
        wakeDelta: Int = 1,
        netDelta: Long = -1L,
    )

    @Query(
        "UPDATE notification_events SET sbnKey = :sbnKey, duplicateCount = :dupCount, " +
            "duplicateTimestampsCsv = :timestampsCsv, timestampMs = :ts, holdReason = :holdReason, isRead = 0, " +
            "payloadBytes = payloadBytes + :payloadDelta, " +
            "bitmapBytes = bitmapBytes + :bitmapDelta, " +
            "estimatedRamBytes = estimatedRamBytes + :ramDelta, " +
            "wakeWeight = wakeWeight + :wakeDelta, " +
            "uidNetDeltaBytes = CASE " +
            "WHEN :netDelta >= 0 AND uidNetDeltaBytes < 0 THEN :netDelta " +
            "WHEN :netDelta > 0 AND uidNetDeltaBytes >= 0 THEN uidNetDeltaBytes + :netDelta " +
            "ELSE uidNetDeltaBytes END " +
            "WHERE id = :id",
    )
    suspend fun incrementDuplicateHeldEvent(
        id: Long,
        sbnKey: String,
        dupCount: Int,
        timestampsCsv: String,
        ts: Long,
        holdReason: String?,
        payloadDelta: Int = 0,
        bitmapDelta: Int = 0,
        ramDelta: Int = 0,
        wakeDelta: Int = 1,
        netDelta: Long = -1L,
    )

    @Query("UPDATE notification_events SET inHeldInbox = 0 WHERE inHeldInbox = 1 AND isPinned = 0 AND timestampMs < :cutoffMs")
    suspend fun autoPurgeUnpinnedHeldOlderThan(cutoffMs: Long): Int

    @Query("DELETE FROM notification_events WHERE timestampMs < :cutoffMs AND inHeldInbox = 0")
    suspend fun pruneOldEvents(cutoffMs: Long)
}
