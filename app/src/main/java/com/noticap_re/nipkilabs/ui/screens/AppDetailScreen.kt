package com.noticap_re.nipkilabs.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.noticap_re.nipkilabs.data.CapPreviewSummary
import com.noticap_re.nipkilabs.data.ChannelCap
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.ManagedApp
import com.noticap_re.nipkilabs.data.OverflowAction
import com.noticap_re.nipkilabs.ui.components.AppIconBadge
import com.noticap_re.nipkilabs.ui.components.CapPreviewBanner
import com.noticap_re.nipkilabs.ui.components.ChannelCapQuickDialog
import com.noticap_re.nipkilabs.ui.components.ChannelCapsCard
import com.noticap_re.nipkilabs.ui.components.ExpressiveWavyProgress
import com.noticap_re.nipkilabs.ui.components.RepeatBreakthroughToggleCard
import com.noticap_re.nipkilabs.ui.components.TemporaryPassCard
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppDetailScreen(
    app: ManagedApp,
    learningPeriodDays: Int,
    channelCaps: List<ChannelCap> = emptyList(),
    recentSenders: List<String> = emptyList(),
    capPreview: CapPreviewSummary? = null,
    onBack: () -> Unit,
    onModeChange: (AppMode) -> Unit,
    onLimitChange: (Int) -> Unit,
    onWindowChange: (LimitWindow) -> Unit,
    onOverflowChange: (OverflowAction) -> Unit,
    onGrantTempPass: (Long) -> Unit = {},
    onUpsertChannelCap: (channelName: String, limit: Int, window: LimitWindow, mode: AppMode) -> Unit = { _, _, _, _ -> },
    onDeleteChannelCap: (Long) -> Unit = {},
    onToggleRepeatBreakthrough: (Boolean) -> Unit = {},
    onAddVip: (String) -> Unit,
    onRemoveVip: (String) -> Unit,
    onAddKeyword: (String) -> Unit,
    onRemoveKeyword: (String) -> Unit,
    onToggleQuiet: (Boolean) -> Unit,
    onUpdateQuietHours: (Int, Int) -> Unit,
    onAcceptSuggestion: () -> Unit,
    onRejectSuggestion: () -> Unit = {},
    onResetLearning: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val semantic = LocalSemanticColors.current

    var newVip by remember { mutableStateOf("") }
    var newKeyword by remember { mutableStateOf("") }
    var channelDialogPrefill by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconBadge(
                        iconKey = app.iconKey,
                        color = app.color,
                        size = 34.dp,
                        packageName = app.id,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${app.category.label} · ${app.allowedToday} shown, ${app.heldToday} held",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("app_detail_back"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Temporary Pass card
            item(key = "detail_temp_pass") {
                TemporaryPassCard(
                    app = app,
                    onGrantPassUntil = onGrantTempPass,
                )
            }

            // Mode selector (4 modes rendered cleanly without truncation)
            item(key = "detail_mode") {
                DetailCard(title = "Mode") {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AppMode.entries.forEach { mode ->
                            FilterChip(
                                selected = app.mode == mode,
                                onClick = { onModeChange(mode) },
                                label = {
                                    Text(
                                        text = when (mode) {
                                            AppMode.FIRST_THEN_HOLD -> "Allow 1st, Hold repeats"
                                            else -> mode.label
                                        },
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag("mode_${mode.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Auto Mode Insight Panel
            if (app.mode == AppMode.AUTO) {
                item(key = "detail_auto_insights") {
                    val s = app.signals
                    val learningRatio = (s.learningDaysElapsed.toFloat() / learningPeriodDays.toFloat()).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = semantic.exceptionContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = semantic.exception,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Suggested: ${s.suggestedLimit} / day",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = semantic.onExceptionContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        text = "${s.confidence.label} conf.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.exception,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }

                            Text(
                                text = s.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.onExceptionContainer,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SignalMiniStat("Opened", "${s.opened}", Modifier.weight(1f))
                                SignalMiniStat("Dismissed", "${s.dismissed}", Modifier.weight(1f))
                                SignalMiniStat("Ignored", "${s.ignored}", Modifier.weight(1f))
                                SignalMiniStat("Peak", s.peakHourLabel, Modifier.weight(1.2f))
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (s.learningDaysElapsed < learningPeriodDays) {
                                        "Learning day ${s.learningDaysElapsed} of $learningPeriodDays · suggestions only"
                                    } else {
                                        "Learning complete · adapts between 1–20 / day"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.onExceptionContainer,
                                )
                                ExpressiveWavyProgress(
                                    progress = learningRatio,
                                    color = semantic.exception,
                                    trackColor = MaterialTheme.colorScheme.surface,
                                    strokeWidth = 3.2.dp,
                                    amplitude = 2.dp,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onAcceptSuggestion,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("auto_accept_button"),
                                ) {
                                    Text("Accept")
                                }
                                OutlinedButton(
                                    onClick = onRejectSuggestion,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("auto_reject_button"),
                                ) {
                                    Text("Reject")
                                }
                                FilledTonalButton(
                                    onClick = { onModeChange(AppMode.MANUAL) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("auto_adjust_button"),
                                ) {
                                    Text("Adjust")
                                }
                            }
                            OutlinedButton(
                                onClick = onResetLearning,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("auto_reset_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset learning")
                            }
                        }
                    }
                }
            }

            // Limit stepper + Window + Cap Preview
            if (app.mode != AppMode.UNLIMITED) {
                item(key = "detail_limit_window") {
                    DetailCard(
                        title = if (app.mode == AppMode.FIRST_THEN_HOLD) "Repeat window" else "Limit & time window",
                    ) {
                        if (app.mode == AppMode.FIRST_THEN_HOLD) {
                            Text(
                                text = "The first notification per chat passes automatically. Repeats within the chosen window are held quietly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "Max shown in status bar", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Extra alerts are saved quietly in Held",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        IconButton(
                                            onClick = { onLimitChange(app.limit - 1) },
                                            modifier = Modifier.testTag("limit_decrease"),
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease limit")
                                        }
                                    }
                                    Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${app.limit}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        IconButton(
                                            onClick = { onLimitChange(app.limit + 1) },
                                            modifier = Modifier.testTag("limit_increase"),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Increase limit")
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LimitWindow.entries.forEach { w ->
                                FilterChip(
                                    selected = app.window == w,
                                    onClick = { onWindowChange(w) },
                                    label = { Text(w.label) },
                                    modifier = Modifier.testTag("window_${w.name.lowercase()}"),
                                )
                            }
                        }

                        if (capPreview != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            CapPreviewBanner(preview = capPreview)
                        }
                    }
                }

                // Overflow Action
                item(key = "detail_overflow") {
                    DetailCard(title = "When over the limit") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OverflowAction.entries.forEach { action ->
                                val selected = app.overflowAction == action
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOverflowChange(action) }
                                        .testTag("overflow_${action.name.lowercase()}"),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = action.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = action.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            if (app.overflowAction == OverflowAction.DISMISS) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = semantic.warningContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = semantic.warning,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Dismissed alerts are permanently dropped and won't appear in Held.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantic.onWarningContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Per-chat / per-channel caps
            item(key = "detail_channel_caps") {
                ChannelCapsCard(
                    appName = app.name,
                    channelCaps = channelCaps,
                    recentSenders = recentSenders,
                    onOpenAddDialog = { prefill -> channelDialogPrefill = prefill },
                    onDeleteChannelCap = onDeleteChannelCap,
                )
            }

            // Per-app Repeat Breakthrough switch
            item(key = "detail_repeat_breakthrough") {
                RepeatBreakthroughToggleCard(
                    enabled = app.repeatBreakthroughEnabled,
                    onToggle = onToggleRepeatBreakthrough,
                )
            }

            // Quiet schedule
            item(key = "detail_quiet_schedule") {
                DetailCard(title = "Quiet schedule") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Hold automatically at night", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = app.quietSchedule.format(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Switch(
                            checked = app.quietSchedule.enabled,
                            onCheckedChange = onToggleQuiet,
                            modifier = Modifier.testTag("quiet_schedule_toggle"),
                        )
                    }
                    if (app.quietSchedule.enabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HourAdjuster(
                                label = "Starts",
                                hour = app.quietSchedule.startHour,
                                onChange = { onUpdateQuietHours(it, app.quietSchedule.endHour) },
                                modifier = Modifier.weight(1f),
                            )
                            HourAdjuster(
                                label = "Ends",
                                hour = app.quietSchedule.endHour,
                                onChange = { onUpdateQuietHours(app.quietSchedule.startHour, it) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // VIP Contacts
            item(key = "detail_vip") {
                DetailCard(title = "VIP contacts (always allowed)") {
                    if (app.vipContacts.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            app.vipContacts.forEach { contact ->
                                InputChip(
                                    selected = true,
                                    onClick = { onRemoveVip(contact) },
                                    label = { Text(contact) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove $contact",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newVip,
                            onValueChange = { newVip = it },
                            placeholder = { Text("Add contact name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = {
                                onAddVip(newVip)
                                newVip = ""
                            },
                            modifier = Modifier.height(52.dp),
                        ) {
                            Text("Add")
                        }
                    }
                }
            }

            // Priority Keywords
            item(key = "detail_keywords") {
                DetailCard(title = "Priority keywords") {
                    if (app.priorityKeywords.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            app.priorityKeywords.forEach { kw ->
                                InputChip(
                                    selected = false,
                                    onClick = { onRemoveKeyword(kw) },
                                    label = { Text(kw) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove $kw",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newKeyword,
                            onValueChange = { newKeyword = it },
                            placeholder = { Text("e.g. OTP, flight, urgent") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = {
                                onAddKeyword(newKeyword)
                                newKeyword = ""
                            },
                            modifier = Modifier.height(52.dp),
                        ) {
                            Text("Add")
                        }
                    }
                }
            }
        }
    }

    if (channelDialogPrefill != null) {
        ChannelCapQuickDialog(
            appName = app.name,
            initialChannelName = channelDialogPrefill.orEmpty(),
            onDismiss = { channelDialogPrefill = null },
            onSave = { name, limit, window, mode ->
                onUpsertChannelCap(name, limit, window, mode)
            },
        )
    }
}

@Composable
private fun DetailCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SignalMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Column {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HourAdjuster(
    label: String,
    hour: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = { onChange((hour + 23) % 24) }) {
                Icon(Icons.Rounded.Remove, contentDescription = "Earlier $label hour", modifier = Modifier.size(18.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text("%02d:00".format(hour), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
            }
            IconButton(onClick = { onChange((hour + 1) % 24) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Later $label hour", modifier = Modifier.size(18.dp))
            }
        }
    }
}
