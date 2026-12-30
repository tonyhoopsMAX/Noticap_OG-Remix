package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Snooze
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
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppMode
import com.example.data.HeldFilter
import com.example.data.HeldNotification
import com.example.data.LimitWindow
import com.example.data.NotiCapUiState
import com.example.service.NotiCapListenerService
import com.example.ui.components.AppIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpressiveSearchPill
import com.example.ui.components.ExpressiveSectionLabel
import com.example.ui.components.HeldOpenWithSheet
import com.example.ui.components.PermissionAlertBanner
import com.example.ui.components.SegmentedPosition
import com.example.ui.components.segmentedPositionFor
import com.example.ui.components.segmentedShape
import com.example.ui.theme.LocalSemanticColors
import com.example.util.LocalAppStrings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class HeldDateSection(
    val key: String,
    val title: String,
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

    var searchQuery by remember { mutableStateOf("") }
    var heldFilter by remember { mutableStateOf(HeldFilter.ALL) }
    var selectedAppFilter by remember { mutableStateOf<String?>(null) }
    val collapsedGroups = remember { mutableStateListOf<String>() }
    var selectedNotificationId by remember { mutableStateOf<String?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    val selectedNotification = selectedNotificationId?.let { id ->
        state.heldNotifications.find { it.id == id }
    }

    val distinctHeldApps = remember(state.heldNotifications) {
        state.heldNotifications.groupBy { it.appId }.map { (appId, list) -> appId to list.size }
    }

    val effectiveAppFilter = if (selectedAppFilter != null && distinctHeldApps.any { it.first == selectedAppFilter }) {
        selectedAppFilter
    } else {
        null
    }

    val filtered = remember(state.heldNotifications, searchQuery, heldFilter, effectiveAppFilter, appMap) {
        state.heldNotifications.filter { n ->
            val matchesApp = effectiveAppFilter == null || n.appId == effectiveAppFilter
            val matchesTabFilter = when (heldFilter) {
                HeldFilter.ALL -> true
                HeldFilter.PINNED -> n.isPinned
                HeldFilter.UNREAD -> !n.isRead
                HeldFilter.SNOOZED -> n.isSnoozed
            }
            val matchesQuery = if (searchQuery.isBlank()) {
                true
            } else {
                val appName = appMap[n.appId]?.name.orEmpty()
                n.sender.contains(searchQuery, ignoreCase = true) ||
                    n.preview.contains(searchQuery, ignoreCase = true) ||
                    n.channelTag.contains(searchQuery, ignoreCase = true) ||
                    appName.contains(searchQuery, ignoreCase = true)
            }
            matchesApp && matchesTabFilter && matchesQuery
        }
    }

    val dateSections = remember(filtered) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfToday = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val startOfYesterday = cal.timeInMillis

        val todayItems = filtered.filter { it.timestampMs >= startOfToday }
        val yesterdayItems = filtered.filter { it.timestampMs in startOfYesterday until startOfToday }
        val earlierItems = filtered.filter { it.timestampMs < startOfYesterday }

        buildList {
            if (todayItems.isNotEmpty()) {
                add(HeldDateSection("today", "Today", todayItems.groupBy { it.appId }))
            }
            if (yesterdayItems.isNotEmpty()) {
                add(HeldDateSection("yesterday", "Yesterday", yesterdayItems.groupBy { it.appId }))
            }
            if (earlierItems.isNotEmpty()) {
                add(HeldDateSection("earlier", "Earlier", earlierItems.groupBy { it.appId }))
            }
        }
    }

    val unreadCount = remember(state.heldNotifications) {
        state.heldNotifications.count { !it.isRead }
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "held_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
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
                            if (unreadCount > 0) {
                                DropdownMenuItem(
                                    text = { Text("Mark all read") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.DoneAll,
                                            contentDescription = null,
                                        )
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
            item(key = "held_missing_listener") {
                PermissionAlertBanner(
                    title = "Filtering stopped",
                    reason = "Enable Notification Access so NotiCap can hold extra notifications here.",
                    actionLabel = "Enable Notification Access",
                    onAction = onFixService,
                )
            }
        }

        if (state.heldNotifications.isNotEmpty()) {
            item(key = "held_search") {
                ExpressiveSearchPill(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search sender, message, or app",
                    modifier = Modifier.testTag("held_search_input"),
                )
            }

            item(key = "held_filter_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeldFilter.entries.forEach { f ->
                        val count = when (f) {
                            HeldFilter.ALL -> state.heldNotifications.size
                            HeldFilter.PINNED -> state.heldNotifications.count { it.isPinned }
                            HeldFilter.UNREAD -> unreadCount
                            HeldFilter.SNOOZED -> state.heldNotifications.count { it.isSnoozed }
                        }
                        if (f == HeldFilter.ALL || count > 0) {
                            FilterChip(
                                selected = heldFilter == f && effectiveAppFilter == null,
                                onClick = {
                                    heldFilter = f
                                    selectedAppFilter = null
                                },
                                label = { Text("${f.label} ($count)", maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("held_filter_${f.name.lowercase()}"),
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
                                },
                                label = { Text("$labelName ($count)", maxLines = 1, softWrap = false) },
                            )
                        }
                    }
                }
            }
        }

        if (dateSections.isEmpty()) {
            item(key = "held_empty_state") {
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
                item(key = "date_header_${section.key}") {
                    val sectionCount = section.appGroups.values.sumOf { it.size }
                    ExpressiveSectionLabel(
                        title = section.title,
                        trailing = "$sectionCount held",
                        showWavyAccent = true,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                section.appGroups.forEach { (appId, notifications) ->
                    val groupKey = "${section.key}_$appId"
                    val app = appMap[appId]
                    val appName = app?.name ?: appId
                    val isCollapsed = groupKey in collapsedGroups

                    item(key = "header_$groupKey") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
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
                        itemsIndexed(notifications, key = { _, n -> n.id }) { idx, notif ->
                            val hasDirectIntent = remember(notif.id, notif.sbnKey, notif.appId, notif.sender) {
                                NotiCapListenerService.getCachedIntent(
                                    eventId = notif.id.toLongOrNull(),
                                    sbnKey = notif.sbnKey,
                                    packageName = notif.appId,
                                    sender = notif.sender,
                                ) != null
                            }
                            Column(modifier = Modifier.animateItem()) {
                                SwipeableHeldCard(
                                    notification = notif,
                                    hasDirectIntent = hasDirectIntent,
                                    position = segmentedPositionFor(idx, notifications.size),
                                    onCardClick = { selectedNotificationId = notif.id },
                                    onQuickOpen = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (hasDirectIntent) {
                                            onOpenWithApp(notif.id, true, true, context)
                                            true
                                        } else {
                                            selectedNotificationId = notif.id
                                            false
                                        }
                                    },
                                    onDelete = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDelete(notif.id)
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
    hasDirectIntent: Boolean,
    position: SegmentedPosition,
    onCardClick: () -> Unit,
    onQuickOpen: () -> Boolean,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onSnooze1h: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cardShape = segmentedShape(position, outer = 20.dp, inner = 6.dp)
    var expandDuplicates by remember(notification.id) { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    true
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    onQuickOpen()
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val isOpen = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd
            val bg = if (isOpen) semantic.allowedContainer else MaterialTheme.colorScheme.errorContainer
            val tint = if (isOpen) semantic.allowed else MaterialTheme.colorScheme.error
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(cardShape)
                    .background(bg)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (isOpen) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = if (isOpen) Icons.AutoMirrored.Outlined.OpenInNew else Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = tint,
                )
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
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .clickable(onClick = onCardClick)
                .testTag("held_card_${notification.id}"),
        ) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp)) {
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
                    val fmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
                    Column(
                        modifier = Modifier.padding(top = 8.dp, end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        notification.duplicateTimestamps.reversed().take(6).forEachIndexed { i, ts ->
                            Text(
                                text = "Repeat #${notification.duplicateCount - i} at ${fmt.format(Date(ts))}",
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
                        onClick = onCardClick,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("held_open_${notification.id}"),
                    ) {
                        Icon(
                            imageVector = if (hasDirectIntent) Icons.Outlined.NotificationsActive else Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasDirectIntent) "Open" else "Details",
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
}
