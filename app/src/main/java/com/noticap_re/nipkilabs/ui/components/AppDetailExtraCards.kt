package com.noticap_re.nipkilabs.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.CapPreviewSummary
import com.noticap_re.nipkilabs.data.ChannelCap
import com.noticap_re.nipkilabs.data.ManagedApp
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun TemporaryPassCard(
    app: ManagedApp,
    onGrantPassUntil: (Long) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val now = remember { System.currentTimeMillis() }
    val tonightMs = remember(now) {
        Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            if (timeInMillis <= now + 15L * 60_000L) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
    }
    val passUntilText = remember(app.tempPassUntilMs) {
        if (app.isTempPassActive) {
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(app.tempPassUntilMs))
        } else {
            null
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (app.isTempPassActive) semantic.allowedContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (app.isTempPassActive) semantic.allowed else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth().testTag("temp_pass_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Timer,
                    contentDescription = null,
                    tint = if (app.isTempPassActive) semantic.allowed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Temporary Pass",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (passUntilText != null) {
                            "Active until $passUntilText — alerts break through"
                        } else {
                            "Let deliveries, cabs, or chats through temporarily"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (app.isTempPassActive) semantic.onAllowedContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = { onGrantPassUntil(now + 30L * 60_000L) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("pass_30m_button"),
                ) {
                    Text("30 min", maxLines = 1, softWrap = false)
                }
                FilledTonalButton(
                    onClick = { onGrantPassUntil(now + 2L * 3_600_000L) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("pass_2h_button"),
                ) {
                    Text("2 hours", maxLines = 1, softWrap = false)
                }
                FilledTonalButton(
                    onClick = { onGrantPassUntil(tonightMs) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("pass_tonight_button"),
                ) {
                    Text("Until tonight", maxLines = 1, softWrap = false)
                }
                if (app.isTempPassActive) {
                    OutlinedButton(
                        onClick = { onGrantPassUntil(0L) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pass_end_button"),
                    ) {
                        Text("End pass", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
fun CapPreviewBanner(preview: CapPreviewSummary) {
    val semantic = LocalSemanticColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (preview.hasHistory) semantic.exceptionContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cap_preview_banner"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Insights,
                contentDescription = null,
                tint = if (preview.hasHistory) semantic.exception else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = preview.headline,
                style = MaterialTheme.typography.bodySmall,
                color = if (preview.hasHistory) semantic.onExceptionContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ChannelCapsCard(
    appName: String,
    channelCaps: List<ChannelCap>,
    recentSenders: List<String>,
    onOpenAddDialog: (prefillName: String) -> Unit,
    onDeleteChannelCap: (Long) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("channel_caps_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Per-chat / per-channel caps",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Cap a noisy group, channel, or server without capping all of $appName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (channelCaps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    channelCaps.forEach { cap ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cap.channelName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = cap.ruleLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteChannelCap(cap.id) },
                                    modifier = Modifier.testTag("delete_channel_cap_${cap.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove ${cap.channelName} cap",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (recentSenders.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Quick pick from recent chats",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        recentSenders.forEach { sender ->
                            FilterChip(
                                selected = false,
                                onClick = { onOpenAddDialog(sender) },
                                label = { Text(sender, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onOpenAddDialog("") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_channel_cap_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add chat or channel cap")
            }
        }
    }
}

@Composable
fun RepeatBreakthroughToggleCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Bolt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Repeat breakthrough (3+ in 10 min)",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = "Let urgent follow-ups break through if the same person pings 3× in 10m",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("app_repeat_breakthrough_toggle"),
            )
        }
    }
}
