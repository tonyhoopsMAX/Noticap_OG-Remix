package com.noticap_re.nipkilabs.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.AppMode
import com.noticap_re.nipkilabs.data.HeldNotification
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.ManagedApp
import com.noticap_re.nipkilabs.service.NotiCapListenerService
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import com.noticap_re.nipkilabs.util.DeviceIntegration

private val urlRegex = Regex("""https?://[^\s<>()]+""", RegexOption.IGNORE_CASE)

private fun extractFirstUrl(text: String): String? =
    urlRegex.find(text)?.value?.trimEnd('.', ',', ';', ')', ']')

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeldOpenWithSheet(
    notification: HeldNotification,
    app: ManagedApp?,
    onDismiss: () -> Unit,
    onOpenWithApp: (preferExactIntent: Boolean, removeFromHeld: Boolean, launcherContext: Context) -> Unit,
    onAlwaysAllowSender: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenUrl: (String) -> Unit = {},
    onCopiedText: () -> Unit = {},
    onAllowOnce: () -> Unit = {},
    onResume30m: () -> Unit = {},
    onRaiseCap: () -> Unit = {},
    onTogglePin: () -> Unit = {},
    onSnooze1h: () -> Unit = {},
    onToggleRead: () -> Unit = {},
    onCapChannel: (channelName: String, limit: Int, window: LimitWindow, mode: AppMode) -> Unit = { _, _, _, _ -> },
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val semantic = LocalSemanticColors.current
    val appName = app?.name ?: notification.appId
    val numericId = remember(notification.id) { notification.id.toLongOrNull() }
    val hasExactIntent = remember(numericId, notification.sbnKey, notification.appId, notification.sender) {
        NotiCapListenerService.getCachedIntent(
            eventId = numericId,
            sbnKey = notification.sbnKey,
            packageName = notification.appId,
            sender = notification.sender,
        ) != null
    }
    val isAppInstalled = remember(notification.appId) {
        DeviceIntegration.isAppInstalled(context, notification.appId)
    }
    val embeddedUrl = remember(notification.preview) { extractFirstUrl(notification.preview) }
    var removeAfterOpen by remember { mutableStateOf(true) }
    var showChannelCapDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = notification.sender,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val channelSuffix = if (notification.channelTag.isNotBlank() &&
                        !notification.channelTag.equals(notification.sender, ignoreCase = true)
                    ) {
                        " · ${notification.channelTag}"
                    } else {
                        ""
                    }
                    Text(
                        text = "$appName$channelSuffix · ${notification.timestampLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePin()
                        },
                        modifier = Modifier.testTag("open_with_pin_button"),
                    ) {
                        Icon(
                            imageVector = if (notification.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (notification.isPinned) "Unpin alert" else "Pin alert",
                            tint = if (notification.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(
                                ClipData.newPlainText(
                                    "Notification from ${notification.sender}",
                                    "${notification.sender}\n${notification.preview}",
                                ),
                            )
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopiedText()
                        },
                        modifier = Modifier.testTag("open_with_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy notification text",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // "Why was this held?" audit & instant resolution
            WhyHeldAuditCard(
                notification = notification,
                app = app,
                onAllowOnce = {
                    onAllowOnce()
                    onDismiss()
                },
                onResume30m = {
                    onResume30m()
                    onDismiss()
                },
                onRaiseCap = {
                    onRaiseCap()
                },
            )

            // Full stored notification reader card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (app != null) {
                            AppIconBadge(
                                iconKey = app.iconKey,
                                color = app.color,
                                size = 36.dp,
                                packageName = app.id,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (hasExactIntent) "Direct alert link ready" else "Saved message snapshot",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasExactIntent) semantic.allowed else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (notification.duplicateCount > 1 || notification.bundledCount > 1) {
                            val badgeCount = maxOf(notification.duplicateCount, notification.bundledCount)
                            Surface(
                                color = semantic.heldContainer,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Layers,
                                        contentDescription = null,
                                        tint = semantic.onHeldContainer,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "×$badgeCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.onHeldContainer,
                                    )
                                }
                            }
                        }
                    }

                    SelectionContainer {
                        Text(
                            text = notification.preview,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Daily-driver quick pills: Snooze 1h & Mark Read
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onSnooze1h()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_with_snooze_1h"),
                ) {
                    Icon(Icons.Outlined.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Snooze 1h", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = { onToggleRead() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_with_mark_read"),
                ) {
                    Icon(Icons.Outlined.Done, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (notification.isRead) "Mark unread" else "Mark read", maxLines = 1, softWrap = false)
                }
            }

            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenWithApp(hasExactIntent, removeAfterOpen, context)
                    onDismiss()
                },
                enabled = hasExactIntent || isAppInstalled,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("open_with_originating_app_button"),
            ) {
                Icon(
                    imageVector = if (hasExactIntent) Icons.Outlined.NotificationsActive else Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        hasExactIntent -> "Open this notification in $appName"
                        isAppInstalled -> "Open $appName"
                        else -> "$appName not installed"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (embeddedUrl != null) {
                FilledTonalButton(
                    onClick = {
                        onOpenUrl(embeddedUrl)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_with_url_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Link,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open link in notification", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (hasExactIntent && isAppInstalled) {
                OutlinedButton(
                    onClick = {
                        onOpenWithApp(false, removeAfterOpen, context)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_with_launch_app_button"),
                ) {
                    Icon(Icons.Outlined.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Launch $appName home screen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { removeAfterOpen = !removeAfterOpen }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = removeAfterOpen,
                    onCheckedChange = { removeAfterOpen = it },
                    modifier = Modifier.testTag("open_with_remove_checkbox"),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Remove from Held inbox after opening",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            val capTargetName = notification.channelTag.ifBlank { notification.sender }
            SheetActionRow(
                icon = Icons.Outlined.ChatBubbleOutline,
                title = "Cap just '$capTargetName'",
                subtitle = "Limit this specific chat/channel without changing the rest of $appName",
                onClick = { showChannelCapDialog = true },
                testTag = "open_with_cap_channel_row",
            )
            SheetActionRow(
                icon = Icons.Outlined.PersonAdd,
                title = "Always allow ${notification.sender}",
                subtitle = "Add sender to VIP list so future alerts show immediately",
                onClick = {
                    onAlwaysAllowSender()
                    onDismiss()
                },
                testTag = "open_with_always_allow_row",
            )
            SheetActionRow(
                icon = Icons.Outlined.Info,
                title = "App info & settings",
                subtitle = "Open Android settings for $appName",
                onClick = {
                    onOpenAppSettings()
                    onDismiss()
                },
                testTag = "open_with_app_info_row",
            )

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("open_with_delete_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete alert", color = MaterialTheme.colorScheme.error)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("open_with_close_button"),
                ) {
                    Text("Keep in Held")
                }
            }
        }
    }

    if (showChannelCapDialog) {
        ChannelCapQuickDialog(
            appName = appName,
            initialChannelName = notification.channelTag.ifBlank { notification.sender },
            onDismiss = { showChannelCapDialog = false },
            onSave = { name, limit, window, mode ->
                onCapChannel(name, limit, window, mode)
                onDismiss()
            },
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
