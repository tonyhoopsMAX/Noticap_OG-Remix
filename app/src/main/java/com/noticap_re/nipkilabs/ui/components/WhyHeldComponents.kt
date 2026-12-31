package com.noticap_re.nipkilabs.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.AppMode
import com.noticap_re.nipkilabs.data.HeldNotification
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.ManagedApp
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun WhyHeldAuditCard(
    notification: HeldNotification,
    app: ManagedApp?,
    onAllowOnce: () -> Unit,
    onResume30m: () -> Unit,
    onRaiseCap: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val appName = app?.name ?: notification.appId
    val explanation = notification.holdReason?.takeIf { it.isNotBlank() }
        ?: "Held by ${appName}'s cap rule at ${notification.timestampLabel}"

    var showOccurrences by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = semantic.heldContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("why_held_audit_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.HelpOutline,
                    contentDescription = null,
                    tint = semantic.held,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Why was this held?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = semantic.onHeldContainer,
                )
            }
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = semantic.onHeldContainer,
            )

            if (notification.duplicateCount > 1 && notification.duplicateTimestamps.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showOccurrences = !showOccurrences }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${notification.duplicateCount} matching alerts collapsed today",
                        style = MaterialTheme.typography.labelMedium,
                        color = semantic.held,
                    )
                    Icon(
                        imageVector = if (showOccurrences) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showOccurrences) "Hide timestamps" else "Show timestamps",
                        tint = semantic.held,
                        modifier = Modifier.size(18.dp),
                    )
                }
                AnimatedVisibility(visible = showOccurrences) {
                    val fmt = remember { SimpleDateFormat("h:mm:ss a", Locale.getDefault()) }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        notification.duplicateTimestamps.reversed().forEachIndexed { i, ts ->
                            Text(
                                text = "• #${notification.duplicateCount - i} at ${fmt.format(Date(ts))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.onHeldContainer,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onAllowOnce,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("why_held_allow_once"),
                ) {
                    Text("Allow once", maxLines = 1, softWrap = false)
                }
                FilledTonalButton(
                    onClick = onResume30m,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("why_held_resume_30m"),
                ) {
                    Text("Resume 30m", maxLines = 1, softWrap = false)
                }
                if (app != null && app.mode != AppMode.UNLIMITED) {
                    OutlinedButton(
                        onClick = onRaiseCap,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("why_held_raise_cap"),
                    ) {
                        Text("Raise cap (+1)", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelCapQuickDialog(
    appName: String,
    initialChannelName: String,
    onDismiss: () -> Unit,
    onSave: (channelName: String, limit: Int, window: LimitWindow, mode: AppMode) -> Unit,
) {
    var channelName by remember { mutableStateOf(initialChannelName) }
    var limit by remember { mutableIntStateOf(2) }
    var window by remember { mutableStateOf(LimitWindow.DAY) }
    var firstOnly by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cap chat / channel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Only cap this specific chat, group, or channel inside $appName — leaving the rest of $appName untouched.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = channelName,
                    onValueChange = { channelName = it },
                    label = { Text("Chat, group, or channel name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !firstOnly,
                        onClick = { firstOnly = false },
                        label = { Text("Daily/Window cap") },
                    )
                    FilterChip(
                        selected = firstOnly,
                        onClick = { firstOnly = true },
                        label = { Text("1st Only") },
                    )
                }
                if (!firstOnly) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        IconButton(onClick = { if (limit > 0) limit-- }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease limit")
                        }
                        Text("$limit", style = MaterialTheme.typography.headlineSmall)
                        IconButton(onClick = { if (limit < 50) limit++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase limit")
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LimitWindow.entries.forEach { w ->
                        FilterChip(
                            selected = window == w,
                            onClick = { window = w },
                            label = { Text(w.label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mode = if (firstOnly) AppMode.FIRST_THEN_HOLD else AppMode.MANUAL
                    onSave(channelName.trim(), limit, window, mode)
                    onDismiss()
                },
                enabled = channelName.trim().isNotEmpty(),
            ) {
                Text("Save cap")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemporaryPassSheet(
    app: ManagedApp,
    onDismiss: () -> Unit,
    onGrantPassUntil: (Long) -> Unit,
) {
    val now = remember { System.currentTimeMillis() }
    val tonightMs = remember(now) {
        Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            if (timeInMillis <= now + 15L * 60_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis
    }
    val activeUntilLabel = remember(app.tempPassUntilMs) {
        if (app.isTempPassActive) {
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(app.tempPassUntilMs))
        } else {
            null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Temporary Pass · ${app.name}",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (activeUntilLabel != null) {
                            "Active until $activeUntilLabel — all alerts break through"
                        } else {
                            "Let deliveries, cabs, or active replies through temporarily"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        onGrantPassUntil(now + 30L * 60_000L)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("30 min", maxLines = 1, softWrap = false)
                }
                FilledTonalButton(
                    onClick = {
                        onGrantPassUntil(now + 2L * 3_600_000L)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("2 hours", maxLines = 1, softWrap = false)
                }
                FilledTonalButton(
                    onClick = {
                        onGrantPassUntil(tonightMs)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("Tonight", maxLines = 1, softWrap = false)
                }
            }
            if (app.isTempPassActive) {
                OutlinedButton(
                    onClick = {
                        onGrantPassUntil(0L)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("End Temporary Pass now")
                }
            }
        }
    }
}
