package com.noticap_re.nipkilabs.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.AppMode
import com.noticap_re.nipkilabs.data.HeldFilter
import com.noticap_re.nipkilabs.data.HeldNotification
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.NotiCapUiState
import com.noticap_re.nipkilabs.ui.components.AppIconBadge
import com.noticap_re.nipkilabs.ui.components.EmptyStateCard
import com.noticap_re.nipkilabs.ui.components.ExpressiveSearchPill
import com.noticap_re.nipkilabs.ui.components.ExpressiveSectionLabel
import com.noticap_re.nipkilabs.ui.components.HeldOpenWithSheet
import com.noticap_re.nipkilabs.ui.components.PermissionAlertBanner
import com.noticap_re.nipkilabs.ui.components.SegmentedPosition
import com.noticap_re.nipkilabs.ui.components.ThemeCanvasBackdrop
import com.noticap_re.nipkilabs.ui.components.ThemeEyebrowLabel
import com.noticap_re.nipkilabs.ui.components.segmentedPositionFor
import com.noticap_re.nipkilabs.ui.components.segmentedShape
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import com.noticap_re.nipkilabs.util.LocalAppStrings
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val HELD_PAGE_STEP = 40

private enum class VerticalSwipeTarget {
    NONE,
    CUSTOM_RULES,
    USE_PRESET,
    REMOVE,
}

private data class HeldDateSection(
    val key: String,
    val title: String,
    val totalCount: Int,
    val appGroups: Map<String, List<HeldNotification>>,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HeldScreen(
    state: NotiCapUiState,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onAlwaysAllowSender: (String) -> Unit,
    onClearAll: () -> Unit,
    onClearApp: (String, String) -> Unit = { _, _ -> },
    onFixService: () -> Unit = {},
    onOpenWithApp: (id: String, preferExactIntent: Boolean, removeFromHeld: Boolean, launcherContext: Context) -> Unit = { id, _, _, _ ->
        onOpen(id)
    },
    onOpenAppSettings: (packageName: String, appName: String) -> Unit = { _, _ -> },
    onOpenAppRules: (String) -> Unit = {},
    onOpenPresets: () -> Unit = {},
    onOpenUrl: (String) -> Unit = {},
    onCopiedText: () -> Unit = {},
    onTogglePin: (String) -> Unit = {},
    onSnooze1h: (String) -> Unit = {},
    onToggleRead: (String) -> Unit = {},
    onMarkAllRead: () -> Unit = {},
    onAllowOnce: (String) -> Unit = {},
    onResume30mForApp: (String) -> Unit = {},
    onRaiseCapForApp: (String) -> Unit = {},
    onCapChannel: (pkg: String, channelName: String, limit: Int, window: LimitWindow, mode: AppMode) -> Unit = { _, _, _, _, _ -> },
    onRequestBiometricUnlock: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val appMap = remember(state.apps) { state.apps.associateBy { it.id } }
    val strings = LocalAppStrings.current
    val repeatTimeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    var searchQuery by remember { mutableStateOf("") }
    var heldFilter by remember { mutableStateOf(HeldFilter.ALL) }
    var selectedAppFilter by remember { mutableStateOf<String?>(null) }
    var visibleLimit by remember { mutableIntStateOf(HELD_PAGE_STEP) }
    val collapsedGroups = remember { mutableStateListOf<String>() }
    var selectedNotificationId by remember { mutableStateOf<String?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    val selectedNotification = selectedNotificationId?.let { id ->
        state.heldNotifications.find { it.id == id }
    }
    LaunchedEffect(selectedNotificationId, selectedNotification) {
        if (selectedNotificationId != null && selectedNotification == null) {
            selectedNotificationId = null
        }
    }

    // Memoize counts in a single pass to prevent repeated scans during scrolling/recomposition
    val counts = remember(state.heldNotifications) {
        var pinned = 0
        var unread = 0
        var snoozed = 0
        val appCounts = LinkedHashMap<String, Int>()
        state.heldNotifications.forEach { n ->
            if (n.isPinned) pinned++
            if (!n.isRead) unread++
            if (n.isSnoozed) snoozed++
            appCounts[n.appId] = (appCounts[n.appId] ?: 0) + 1
        }
        Triple(Triple(pinned, unread, snoozed), appCounts.entries.map { it.key to it.value }, state.heldNotifications.size)
    }
    val pinnedCount = counts.first.first
    val unreadCount = counts.first.second
    val snoozedCount = counts.first.third
    val distinctHeldApps = counts.second

    val effectiveAppFilter = if (selectedAppFilter != null && distinctHeldApps.any { it.first == selectedAppFilter }) {
        selectedAppFilter
    } else {
        null
    }

    val filtered = remember(state.heldNotifications, searchQuery, heldFilter, effectiveAppFilter, appMap) {
        val q = searchQuery.trim()
        state.heldNotifications.filter { n ->
            val matchesApp = effectiveAppFilter == null || n.appId == effectiveAppFilter
            val matchesTabFilter = when (heldFilter) {
                HeldFilter.ALL -> true
                HeldFilter.PINNED -> n.isPinned
                HeldFilter.UNREAD -> !n.isRead
                HeldFilter.SNOOZED -> n.isSnoozed
            }
            val matchesQuery = if (q.isEmpty()) {
                true
            } else {
                val appName = appMap[n.appId]?.name.orEmpty()
                n.sender.contains(q, ignoreCase = true) ||
                    n.preview.contains(q, ignoreCase = true) ||
                    n.channelTag.contains(q, ignoreCase = true) ||
                    appName.contains(q, ignoreCase = true)
            }
            matchesApp && matchesTabFilter && matchesQuery
        }
    }

    val visibleFiltered = remember(filtered, visibleLimit) {
        if (filtered.size > visibleLimit) filtered.take(visibleLimit) else filtered
    }
    val remainingCount = (filtered.size - visibleFiltered.size).coerceAtLeast(0)

    // Single-pass date & app grouping for fast frame times even with 250+ held items
    val dateSections = remember(visibleFiltered) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfToday = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val startOfYesterday = cal.timeInMillis

        val todayMap = LinkedHashMap<String, MutableList<HeldNotification>>()
        val yesterdayMap = LinkedHashMap<String, MutableList<HeldNotification>>()
        val earlierMap = LinkedHashMap<String, MutableList<HeldNotification>>()
        var todayCount = 0
        var yesterdayCount = 0
        var earlierCount = 0

        visibleFiltered.forEach { item ->
            val target = when {
                item.timestampMs >= startOfToday -> {
                    todayCount++
                    todayMap
                }
                item.timestampMs >= startOfYesterday -> {
                    yesterdayCount++
                    yesterdayMap
                }
                else -> {
                    earlierCount++
                    earlierMap
                }
            }
            target.getOrPut(item.appId) { ArrayList() }.add(item)
        }

        buildList {
            if (todayCount > 0) add(HeldDateSection("today", "Today", todayCount, todayMap))
            if (yesterdayCount > 0) add(HeldDateSection("yesterday", "Yesterday", yesterdayCount, yesterdayMap))
            if (earlierCount > 0) add(HeldDateSection("earlier", "Earlier", earlierCount, earlierMap))
        }
    }

    val hasActiveFilter = searchQuery.isNotBlank() || effectiveAppFilter != null || heldFilter != HeldFilter.ALL

    if (state.biometricLockEnabled && !state.isHeldUnlocked) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .testTag("held_biometric_gate"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Text(
                        text = "Held inbox locked",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Unlock with biometrics or device credentials to read held notifications.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onRequestBiometricUnlock,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("held_unlock_button"),
                    ) {
                        Text("Unlock Held Inbox")
                    }
                }
            }
        }
        return
    }

    ThemeCanvasBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "held_header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        ThemeEyebrowLabel(
                            text = "QUIET INBOX",
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = strings.heldInbox,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (state.heldNotifications.isEmpty()) {
                                "All caught up"
                            } else {
                                "${state.heldNotifications.size} stored · $unreadCount unread"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onOpenPresets,
                        modifier = Modifier.testTag("held_presets_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Open Presets Hub",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (state.heldNotifications.isNotEmpty()) {
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("held_overflow_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "More inbox actions",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Presets Hub") },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenPresets()
                                    },
                                )
                                if (unreadCount > 0) {
                                    DropdownMenuItem(
                                        text = { Text("Mark all read") },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.DoneAll, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onMarkAllRead()
                                        },
                                        modifier = Modifier.testTag("held_mark_all_read_button"),
                                    )
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = strings.clearAll,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteSweep,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        showClearAllConfirm = true
                                    },
                                    modifier = Modifier.testTag("held_clear_all_button"),
                                )
                            }
                        }
                    }
                }
            }

            if (!state.listenerPermissionGranted) {
                item(key = "held_missing_listener", contentType = "banner") {
                    PermissionAlertBanner(
                        title = "Filtering stopped",
                        reason = "Enable Notification Access so NotiCap can hold extra notifications here.",
                        actionLabel = "Enable Notification Access",
                        onAction = onFixService,
                    )
                }
            }

            if (state.heldNotifications.isNotEmpty()) {
                item(key = "held_search", contentType = "search") {
                    ExpressiveSearchPill(
                        query = searchQuery,
                        onQueryChange = {
                            searchQuery = it
                            visibleLimit = HELD_PAGE_STEP
                        },
                        placeholder = "Search sender, message, or app",
                        modifier = Modifier.testTag("held_search_input"),
                    )
                }

                item(key = "held_gesture_hint", contentType = "hint") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "← Open in app  ·  → Remove  ·  Hold + ↑ Rules / ↑↑ Presets  ·  Hold + ↓ Remove",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }

                item(key = "held_filter_chips", contentType = "chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HeldFilter.entries.forEach { f ->
                            val count = when (f) {
                                HeldFilter.ALL -> state.heldNotifications.size
                                HeldFilter.PINNED -> pinnedCount
                                HeldFilter.UNREAD -> unreadCount
                                HeldFilter.SNOOZED -> snoozedCount
                            }
                            if (f == HeldFilter.ALL || count > 0) {
                                FilterChip(
                                    selected = heldFilter == f && effectiveAppFilter == null,
                                    onClick = {
                                        heldFilter = f
                                        selectedAppFilter = null
                                        visibleLimit = HELD_PAGE_STEP
                                    },
                                    label = { Text("${f.label} ($count)", maxLines = 1, softWrap = false) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("held_filter_${f.name.lowercase()}"),
                                )
                            }
                        }
                        if (distinctHeldApps.size >= 2) {
                            distinctHeldApps.forEach { (appId, count) ->
                                val labelName = appMap[appId]?.name ?: appId.substringAfterLast('.')
                                FilterChip(
                                    selected = effectiveAppFilter == appId,
                                    onClick = {
                                        selectedAppFilter = if (effectiveAppFilter == appId) null else appId
                                        visibleLimit = HELD_PAGE_STEP
                                    },
                                    label = { Text("$labelName ($count)", maxLines = 1, softWrap = false) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (dateSections.isEmpty()) {
                item(key = "held_empty_state", contentType = "empty") {
                    EmptyStateCard(
                        title = if (hasActiveFilter) "No matching alerts" else "All quiet",
                        subtitle = if (hasActiveFilter) {
                            "Clear the search or filter to see all held notifications."
                        } else {
                            "Nothing has been held today."
                        },
                        useMascotArt = !hasActiveFilter,
                    )
                }
            } else {
                dateSections.forEach { section ->
                    item(key = "date_header_${section.key}", contentType = "date_header") {
                        ExpressiveSectionLabel(
                            title = section.title,
                            trailing = "${section.totalCount} held",
                            showWavyAccent = true,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    section.appGroups.forEach { (appId, notifications) ->
                        val groupKey = "${section.key}_$appId"
                        val app = appMap[appId]
                        val appName = app?.name ?: appId
                        val isCollapsed = groupKey in collapsedGroups

                        item(key = "header_$groupKey", contentType = "app_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (isCollapsed) collapsedGroups.remove(groupKey) else collapsedGroups.add(groupKey)
                                    }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (app != null) {
                                        AppIconBadge(
                                            iconKey = app.iconKey,
                                            color = app.color,
                                            size = 28.dp,
                                            packageName = app.id,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    Text(
                                        text = appName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${notifications.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onClearApp(appId, appName)
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("held_clear_app_$appId"),
                                    ) {
                                        Text("Clear", maxLines = 1, softWrap = false)
                                    }
                                    Icon(
                                        imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                        contentDescription = if (isCollapsed) "Expand $appName" else "Collapse $appName",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }

                        if (!isCollapsed) {
                            itemsIndexed(
                                items = notifications,
                                key = { _, n -> n.id },
                                contentType = { _, _ -> "held_card" },
                            ) { idx, notif ->
                                Column {
                                    SwipeableHeldCard(
                                        notification = notif,
                                        repeatTimeFmt = repeatTimeFmt,
                                        position = segmentedPositionFor(idx, notifications.size),
                                        onCardClick = { selectedNotificationId = notif.id },
                                        onSwipeOpenApp = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenWithApp(notif.id, true, true, context)
                                        },
                                        onDelete = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onDelete(notif.id)
                                        },
                                        onOpenRules = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenAppRules(notif.appId)
                                        },
                                        onOpenPresets = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onOpenPresets()
                                        },
                                        onTogglePin = { onTogglePin(notif.id) },
                                        onSnooze1h = { onSnooze1h(notif.id) },
                                    )
                                    if (idx < notifications.lastIndex) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (remainingCount > 0) {
                    item(key = "held_load_more", contentType = "load_more") {
                        OutlinedButton(
                            onClick = { visibleLimit += HELD_PAGE_STEP },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("held_load_more_button"),
                        ) {
                            Text("Show more ($remainingCount remaining)")
                        }
                    }
                }
            }
        }
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text("Clear all held alerts?") },
            text = {
                Text("This removes all ${state.heldNotifications.size} held notifications from your inbox. You can undo right after clearing.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllConfirm = false
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("held_clear_all_confirm_button"),
                ) {
                    Text("Clear all")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (selectedNotification != null) {
        val targetApp = appMap[selectedNotification.appId]
        HeldOpenWithSheet(
            notification = selectedNotification,
            app = targetApp,
            onDismiss = { selectedNotificationId = null },
            onOpenWithApp = { preferExact, removeAfter, launchCtx ->
                onOpenWithApp(selectedNotification.id, preferExact, removeAfter, launchCtx)
            },
            onAlwaysAllowSender = { onAlwaysAllowSender(selectedNotification.id) },
            onOpenAppSettings = {
                onOpenAppSettings(selectedNotification.appId, targetApp?.name ?: selectedNotification.appId)
            },
            onOpenUrl = onOpenUrl,
            onCopiedText = onCopiedText,
            onAllowOnce = { onAllowOnce(selectedNotification.id) },
            onResume30m = { onResume30mForApp(selectedNotification.appId) },
            onRaiseCap = { onRaiseCapForApp(selectedNotification.appId) },
            onTogglePin = { onTogglePin(selectedNotification.id) },
            onSnooze1h = { onSnooze1h(selectedNotification.id) },
            onToggleRead = { onToggleRead(selectedNotification.id) },
            onCapChannel = { chName, lim, win, mode ->
                onCapChannel(selectedNotification.appId, chName, lim, win, mode)
            },
            onDelete = { onDelete(selectedNotification.id) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableHeldCard(
    notification: HeldNotification,
    repeatTimeFmt: SimpleDateFormat,
    position: SegmentedPosition,
    onCardClick: () -> Unit,
    onSwipeOpenApp: () -> Unit,
    onDelete: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenPresets: () -> Unit,
    onTogglePin: () -> Unit,
    onSnooze1h: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val cardShape = segmentedShape(position, outer = 20.dp, inner = 6.dp)
    var expandDuplicates by remember(notification.id) { mutableStateOf(false) }

    // Keep latest callbacks without restarting pointerInput mid-gesture
    val currentOnOpenRules by rememberUpdatedState(onOpenRules)
    val currentOnOpenPresets by rememberUpdatedState(onOpenPresets)
    val currentOnDelete by rememberUpdatedState(onDelete)
    val currentOnSwipeOpenApp by rememberUpdatedState(onSwipeOpenApp)

    // Draw-phase offset so vertical drag stays 60/120fps with zero per-pixel layout/recomposition churn
    val dragOffsetY = remember(notification.id) { mutableFloatStateOf(0f) }
    var isVerticalDragging by remember(notification.id) { mutableStateOf(false) }
    var presetHoldArmed by remember(notification.id) { mutableStateOf(false) }
    var verticalTarget by remember(notification.id) { mutableStateOf(VerticalSwipeTarget.NONE) }

    val rulesThresholdPx = remember(density) { with(density) { 40.dp.toPx() } }
    val presetThresholdPx = remember(density) { with(density) { 96.dp.toPx() } }
    val removeThresholdPx = remember(density) { with(density) { 44.dp.toPx() } }

    fun computeTarget(offsetY: Float, holdArmed: Boolean): VerticalSwipeTarget = when {
        offsetY <= -presetThresholdPx || (holdArmed && offsetY <= -rulesThresholdPx) -> VerticalSwipeTarget.USE_PRESET
        offsetY <= -rulesThresholdPx -> VerticalSwipeTarget.CUSTOM_RULES
        offsetY >= removeThresholdPx -> VerticalSwipeTarget.REMOVE
        else -> VerticalSwipeTarget.NONE
    }

    val isPulledUp by remember(notification.id, rulesThresholdPx) {
        derivedStateOf { isVerticalDragging && dragOffsetY.floatValue <= -rulesThresholdPx }
    }

    // Pulling UP slightly and holding for 420ms arms "Use Preset"
    LaunchedEffect(isPulledUp) {
        if (isPulledUp) {
            delay(420L)
            presetHoldArmed = true
            val next = computeTarget(dragOffsetY.floatValue, true)
            if (next != verticalTarget) {
                verticalTarget = next
            }
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            presetHoldArmed = false
        }
    }

    LaunchedEffect(verticalTarget) {
        if (verticalTarget != VerticalSwipeTarget.NONE) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    DisposableEffect(notification.id) {
        onDispose {
            isVerticalDragging = false
            presetHoldArmed = false
            dragOffsetY.floatValue = 0f
            verticalTarget = VerticalSwipeTarget.NONE
        }
    }

    // Horizontal swipe directions per user spec:
    // Swipe LEFT (EndToStart)  -> Open in originating app (return false so card snaps back cleanly if still present)
    // Swipe RIGHT (StartToEnd) -> Remove from held
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> {
                    currentOnSwipeOpenApp()
                    false
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    currentOnDelete()
                    true
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = !isVerticalDragging,
            enableDismissFromEndToStart = !isVerticalDragging,
            backgroundContent = {
                val isOpenLeft = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                val bg = if (isOpenLeft) semantic.allowedContainer else MaterialTheme.colorScheme.errorContainer
                val tint = if (isOpenLeft) semantic.allowed else MaterialTheme.colorScheme.error
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(cardShape)
                        .background(bg)
                        .padding(horizontal = 20.dp),
                    contentAlignment = if (isOpenLeft) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!isOpenLeft) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = tint)
                            Text("Remove", style = MaterialTheme.typography.labelMedium, color = tint, fontWeight = FontWeight.SemiBold)
                        } else {
                            Text("Open in app", style = MaterialTheme.typography.labelMedium, color = tint, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = tint)
                        }
                    }
                }
            },
        ) {
            Surface(
                shape = cardShape,
                color = if (notification.isPinned) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (isVerticalDragging) 1.75.dp else 1.dp,
                    color = when (verticalTarget) {
                        VerticalSwipeTarget.CUSTOM_RULES -> MaterialTheme.colorScheme.primary
                        VerticalSwipeTarget.USE_PRESET -> MaterialTheme.colorScheme.secondary
                        VerticalSwipeTarget.REMOVE -> MaterialTheme.colorScheme.error
                        VerticalSwipeTarget.NONE -> MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = (dragOffsetY.floatValue * 0.28f).coerceIn(-36f, 36f)
                    }
                    .clip(cardShape)
                    .pointerInput(notification.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                isVerticalDragging = true
                                dragOffsetY.floatValue = 0f
                                presetHoldArmed = false
                                verticalTarget = VerticalSwipeTarget.NONE
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDragCancel = {
                                isVerticalDragging = false
                                dragOffsetY.floatValue = 0f
                                presetHoldArmed = false
                                verticalTarget = VerticalSwipeTarget.NONE
                            },
                            onDragEnd = {
                                // Evaluate LIVE drag offset & hold flag instead of stale closure value
                                val finalTarget = computeTarget(dragOffsetY.floatValue, presetHoldArmed)
                                isVerticalDragging = false
                                dragOffsetY.floatValue = 0f
                                presetHoldArmed = false
                                verticalTarget = VerticalSwipeTarget.NONE
                                when (finalTarget) {
                                    VerticalSwipeTarget.CUSTOM_RULES -> currentOnOpenRules()
                                    VerticalSwipeTarget.USE_PRESET -> currentOnOpenPresets()
                                    VerticalSwipeTarget.REMOVE -> currentOnDelete()
                                    VerticalSwipeTarget.NONE -> Unit
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val nextY = dragOffsetY.floatValue + dragAmount.y
                                dragOffsetY.floatValue = nextY
                                val nextTarget = computeTarget(nextY, presetHoldArmed)
                                if (nextTarget != verticalTarget) {
                                    verticalTarget = nextTarget
                                }
                            },
                        )
                    }
                    .clickable(onClick = onCardClick)
                    .testTag("held_card_${notification.id}"),
            ) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (!notification.isRead) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            if (notification.isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pinned",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = notification.sender,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (notification.isRead) FontWeight.Medium else FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (notification.duplicateCount > 1) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { expandDuplicates = !expandDuplicates }
                                        .testTag("held_dup_badge_${notification.id}"),
                                ) {
                                    Text(
                                        text = "×${notification.duplicateCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            } else if (notification.bundledCount > 1) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Layers,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${notification.bundledCount}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            if (notification.isSnoozed) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Outlined.Snooze,
                                    contentDescription = "Snoozed",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = notification.timestampLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = notification.preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 8.dp),
                    )

                    AnimatedVisibility(visible = expandDuplicates && notification.duplicateTimestamps.isNotEmpty()) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp, end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            notification.duplicateTimestamps.reversed().take(6).forEachIndexed { i, ts ->
                                Text(
                                    text = "Repeat #${notification.duplicateCount - i} at ${repeatTimeFmt.format(Date(ts))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(
                            onClick = onSwipeOpenApp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("held_open_${notification.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Open app",
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Hold and drag up for Rules or Presets, down to remove",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .padding(end = 2.dp)
                                    .size(18.dp),
                            )
                            IconButton(
                                onClick = onTogglePin,
                                modifier = Modifier.testTag("held_pin_${notification.id}"),
                            ) {
                                Icon(
                                    imageVector = if (notification.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (notification.isPinned) "Unpin" else "Pin",
                                    tint = if (notification.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = onSnooze1h,
                                modifier = Modifier.testTag("held_snooze_${notification.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Snooze,
                                    contentDescription = "Snooze 1 hour",
                                    tint = if (notification.isSnoozed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.testTag("held_delete_${notification.id}"),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete alert from ${notification.sender}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating vertical gesture pill indicator shown during long-press + vertical drag
        if (isVerticalDragging) {
            val pillLabel: String
            val pillIcon: androidx.compose.ui.graphics.vector.ImageVector
            val pillBg: androidx.compose.ui.graphics.Color
            val pillFg: androidx.compose.ui.graphics.Color
            when (verticalTarget) {
                VerticalSwipeTarget.USE_PRESET -> {
                    pillLabel = "Use Preset (release)"
                    pillIcon = Icons.Outlined.AutoAwesome
                    pillBg = MaterialTheme.colorScheme.secondaryContainer
                    pillFg = MaterialTheme.colorScheme.onSecondaryContainer
                }
                VerticalSwipeTarget.CUSTOM_RULES -> {
                    pillLabel = "Custom Rules · hold ↑ for Presets"
                    pillIcon = Icons.Outlined.Tune
                    pillBg = MaterialTheme.colorScheme.primaryContainer
                    pillFg = MaterialTheme.colorScheme.onPrimaryContainer
                }
                VerticalSwipeTarget.REMOVE -> {
                    pillLabel = "Remove from Held"
                    pillIcon = Icons.Outlined.DeleteOutline
                    pillBg = MaterialTheme.colorScheme.errorContainer
                    pillFg = MaterialTheme.colorScheme.onErrorContainer
                }
                VerticalSwipeTarget.NONE -> {
                    pillLabel = "↑ Rules / Presets  ·  ↓ Remove"
                    pillIcon = if (dragOffsetY.floatValue <= 0f) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward
                    pillBg = MaterialTheme.colorScheme.surfaceContainerHighest
                    pillFg = MaterialTheme.colorScheme.onSurface
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = pillBg,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = pillIcon,
                        contentDescription = null,
                        tint = pillFg,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = pillFg,
                    )
                }
            }
        }
    }
}
