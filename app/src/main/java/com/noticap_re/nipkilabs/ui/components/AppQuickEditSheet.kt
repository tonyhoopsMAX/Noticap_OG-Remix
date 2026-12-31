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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.AppMode
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.ManagedApp
import com.noticap_re.nipkilabs.data.OverflowAction

/**
 * Calm Control quick-edit bottom sheet for fast per-app rule adjustments.
 * Links directly to the full AppDetailScreen for VIP contacts, priority keywords,
 * per-chat/channel caps, cap previews, and learning history.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppQuickEditSheet(
    app: ManagedApp,
    onDismiss: () -> Unit,
    onModeChange: (AppMode) -> Unit,
    onLimitChange: (Int) -> Unit,
    onWindowChange: (LimitWindow) -> Unit,
    onOverflowChange: (OverflowAction) -> Unit,
    onToggleQuiet: (Boolean) -> Unit,
    onOpenTempPass: () -> Unit,
    onOpenFullDetail: () -> Unit,
) {
    val isUnlimited = app.mode == AppMode.UNLIMITED
    var lastCappedMode by remember(app.id) {
        mutableStateOf(if (app.mode == AppMode.UNLIMITED) AppMode.MANUAL else app.mode)
    }
    if (app.mode != AppMode.UNLIMITED) {
        lastCappedMode = app.mode
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                AppIconBadge(
                    iconKey = app.iconKey,
                    color = app.color,
                    size = 44.dp,
                    packageName = app.id,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isUnlimited) {
                            "Unlimited · ${app.allowedToday} allowed today"
                        } else {
                            "${app.usedInWindow} of ${app.effectiveLimit} used · ${app.heldToday} held today"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Unlimited toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Unlimited",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Never cap or hold alerts from this app",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = isUnlimited,
                        onCheckedChange = { checked ->
                            onModeChange(if (checked) AppMode.UNLIMITED else lastCappedMode)
                        },
                        modifier = Modifier.testTag("quick_edit_unlimited_switch"),
                    )
                }
            }

            if (!isUnlimited) {
                // Allowance window (Hourly / Daily / Weekly)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Allowance window",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(LimitWindow.HOUR, LimitWindow.DAY, LimitWindow.WEEK).forEach { w ->
                            FilterChip(
                                selected = app.window == w,
                                onClick = { onWindowChange(w) },
                                label = {
                                    Text(
                                        when (w) {
                                            LimitWindow.HOUR -> "Hourly"
                                            LimitWindow.DAY -> "Daily"
                                            LimitWindow.WEEK -> "Weekly"
                                            else -> w.label
                                        },
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("quick_edit_window_${w.name.lowercase()}"),
                            )
                        }
                    }
                }

                // Limit stepper
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Limit per ${app.window.shortLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(
                                onClick = { if (app.limit > 0) onLimitChange(app.limit - 1) },
                                modifier = Modifier.testTag("quick_edit_limit_minus"),
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease limit")
                            }
                            Text(
                                text = "${app.limit}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(
                                onClick = { if (app.limit < 100) onLimitChange(app.limit + 1) },
                                modifier = Modifier.testTag("quick_edit_limit_plus"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase limit")
                            }
                        }
                    }
                }

                // Overflow action (Held, Bundled, Dismissed)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "When limit is reached",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OverflowAction.entries.forEach { action ->
                            val label = when (action) {
                                OverflowAction.HOLD -> "Hold"
                                OverflowAction.BUNDLE -> "Bundle"
                                OverflowAction.DISMISS -> "Dismiss"
                            }
                            FilterChip(
                                selected = app.overflowAction == action,
                                onClick = { onOverflowChange(action) },
                                label = { Text(label) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("quick_edit_overflow_${action.name.lowercase()}"),
                            )
                        }
                    }
                }

                // Quiet Hours quick toggle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quiet Hours",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = app.quietSchedule.format(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = app.quietSchedule.enabled,
                            onCheckedChange = onToggleQuiet,
                            modifier = Modifier.testTag("quick_edit_quiet_switch"),
                        )
                    }
                }
            }

            // Secondary actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isUnlimited) {
                    OutlinedButton(
                        onClick = onOpenTempPass,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quick_edit_temp_pass"),
                    ) {
                        Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (app.isTempPassActive) "Pass active" else "Pass", maxLines = 1, softWrap = false)
                    }
                }
                Button(
                    onClick = onOpenFullDetail,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("quick_edit_more_rules"),
                ) {
                    Text("More rules", maxLines = 1, softWrap = false)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
