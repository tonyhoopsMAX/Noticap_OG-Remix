package com.noticap_re.nipkilabs.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.BuildConfig
import com.noticap_re.nipkilabs.data.AppMode
import com.noticap_re.nipkilabs.data.BellHat
import com.noticap_re.nipkilabs.data.ManagedApp
import com.noticap_re.nipkilabs.data.NotiCapUiState
import com.noticap_re.nipkilabs.ui.components.AllowanceDots
import com.noticap_re.nipkilabs.ui.components.AppIconBadge
import com.noticap_re.nipkilabs.ui.components.ExpressiveWavyProgress
import com.noticap_re.nipkilabs.ui.components.LATEST_WHATS_NEW_ITEMS
import com.noticap_re.nipkilabs.ui.components.PermissionAlertBanner
import com.noticap_re.nipkilabs.ui.components.SectionHeader
import com.noticap_re.nipkilabs.ui.components.SegmentedPosition
import com.noticap_re.nipkilabs.ui.components.segmentedPositionFor
import com.noticap_re.nipkilabs.ui.components.segmentedShape
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import com.noticap_re.nipkilabs.ui.components.ThemeAdaptiveMeter
import com.noticap_re.nipkilabs.ui.components.ThemeCanvasBackdrop
import com.noticap_re.nipkilabs.ui.components.ThemeCard
import com.noticap_re.nipkilabs.ui.components.ThemeEyebrowLabel
import com.noticap_re.nipkilabs.ui.components.ThemeLedDot
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import com.noticap_re.nipkilabs.ui.theme.LocalThemeVisualSpec
import com.noticap_re.nipkilabs.ui.theme.TelemetryMonoFamily
import com.noticap_re.nipkilabs.ui.theme.ThemeMeterStyle
import com.noticap_re.nipkilabs.util.DeviceIntegration
import com.noticap_re.nipkilabs.util.LocalAppStrings

@Composable
fun HomeScreen(
    state: NotiCapUiState,
    countdownText: String,
    onToggleMaster: (Boolean) -> Unit,
    onStartFocus: (Int) -> Unit,
    onStopFocus: () -> Unit,
    onFixService: () -> Unit,
    onOpenNotificationAccess: () -> Unit = onFixService,
    onRequestPostNotifPermission: () -> Unit = {},
    onOpenBatterySettings: () -> Unit = {},
    onOpenAppDetail: (String) -> Unit,
    onQuickEditApp: (String) -> Unit = onOpenAppDetail,
    onViewHeld: () -> Unit,
    onViewAllApps: () -> Unit = {},
    onRunHealthCheck: () -> Unit = {},
    onExtendFocus: () -> Unit = {},
    onRefreshQuote: () -> Unit = {},
    onOpenFocusSchedules: () -> Unit = {},
    onPinClassicWidget: () -> Unit = {},
    onOpenArcade: () -> Unit = {},
    onOpenLeaderboard: () -> Unit = {},
    onOpenPresets: () -> Unit = {},
    onOpenThemeStudio: () -> Unit = {},
    onDismissWhatsNew: () -> Unit = {},
) {
    val semantic = LocalSemanticColors.current
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    var selectedFocusMinutes by remember { mutableIntStateOf(30) }

    val noisiestApps = remember(state.apps) {
        state.apps.sortedByDescending { it.heldToday + it.allowedToday }.take(3)
    }
    val totalToday = (state.totalAllowedToday + state.totalHeldRecordedToday).coerceAtLeast(1)
    val heldShare = (state.totalHeldRecordedToday.toFloat() / totalToday.toFloat()).coerceIn(0f, 1f)
    val focusDurationTotalSec = (state.focusDurationMinutes.coerceAtLeast(1) * 60).toFloat()
    val focusProgress = if (state.focusSecondsRemaining > 0) {
        (1f - state.focusSecondsRemaining.toFloat() / focusDurationTotalSec).coerceIn(0f, 1f)
    } else {
        0f
    }

    val isStopped = !state.listenerPermissionGranted || !state.serviceRunning
    val statusText = when {
        !state.listenerPermissionGranted -> "Filtering stopped · access off"
        !state.serviceRunning -> "Filtering stopped · listener idle"
        !state.masterEnabled -> "Filtering paused"
        state.activeRecurringFocusLabel != null -> "Focus schedule · ${state.activeRecurringFocusLabel}"
        state.focusSecondsRemaining > 0 -> "Filtering on · Focus active"
        else -> "Filtering on"
    }
    val statusColor = when {
        isStopped -> MaterialTheme.colorScheme.error
        !state.masterEnabled -> semantic.warning
        else -> MaterialTheme.colorScheme.primary
    }

    val visualSpec = LocalThemeVisualSpec.current
    ThemeCanvasBackdrop {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Header: NotiCap OG + Active Festival Pill + Filtering status + Pause/Resume button
        item(key = "home_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "NotiCap",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "OG",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (state.funExtrasEnabled && state.equippedHat != BellHat.NONE) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = semantic.coinGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, semantic.coinGold.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onOpenArcade),
                            ) {
                                Text(
                                    text = "${state.equippedHat.label} · ${state.calmCoins}★",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        ) {
                            Text(
                                text = state.activeFestival.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        ThemeLedDot(
                            color = statusColor,
                            size = 8.dp,
                            glow = !isStopped && state.masterEnabled,
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isStopped) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleMaster(!state.masterEnabled)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("master_toggle"),
                    ) {
                        Icon(
                            imageVector = if (state.masterEnabled) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.masterEnabled) strings.pauseLabel else strings.resumeLabel,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        // Critical Permission / Stopped Listener Alerts
        if (!state.listenerPermissionGranted) {
            item(key = "home_missing_listener") {
                PermissionAlertBanner(
                    title = "Notification Access is off",
                    reason = "NotiCap can't cap or hold notifications until Notification Access is enabled.",
                    actionLabel = "Enable Notification Access",
                    onAction = onFixService,
                    modifier = Modifier.testTag("fix_service_button"),
                )
            }
        } else if (!state.serviceRunning) {
            item(key = "home_listener_stopped") {
                PermissionAlertBanner(
                    title = "Filtering stopped by Android",
                    reason = "Tap Restart listener, or toggle NotiCap Off and On in Notification Access settings.",
                    actionLabel = "Restart listener",
                    onAction = onFixService,
                    secondaryActionLabel = "Open Notification Access settings",
                    onSecondaryAction = onOpenNotificationAccess,
                    modifier = Modifier.testTag("fix_service_button"),
                )
            }
        }

        // Hero Instrument Card: radial segmented Quiet Dial + held today + mono telemetry pills + CTA
        item(key = "home_hero") {
            val dialColor = if (isStopped) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            val animatedShare by animateFloatAsState(
                targetValue = heldShare,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
                label = "home_hero_dial",
            )
            ThemeCard(
                accentBorder = dialColor.copy(alpha = 0.30f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Tactile Radial Quiet Meter Dial
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(132.dp),
                        ) {
                            val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeW = 9.dp.toPx()
                                val inset = strokeW
                                val d = size.minDimension - inset * 2
                                val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                                val sz = Size(d, d)
                                if (visualSpec.meterStyle == ThemeMeterStyle.LED_SEGMENTS ||
                                    visualSpec.meterStyle == ThemeMeterStyle.PIXEL_BLOCKS
                                ) {
                                    val ticks = 24
                                    val litCount = (animatedShare * ticks).toInt()
                                    val gap = 3.2f
                                    val sweep = (270f - gap * (ticks - 1)) / ticks
                                    for (i in 0 until ticks) {
                                        drawArc(
                                            color = if (i < litCount) dialColor else trackColor,
                                            startAngle = 135f + i * (sweep + gap),
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            topLeft = tl,
                                            size = sz,
                                            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
                                        )
                                    }
                                } else {
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 135f,
                                        sweepAngle = 270f,
                                        useCenter = false,
                                        topLeft = tl,
                                        size = sz,
                                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                    )
                                    if (animatedShare > 0.01f) {
                                        drawArc(
                                            color = dialColor,
                                            startAngle = 135f,
                                            sweepAngle = 270f * animatedShare,
                                            useCenter = false,
                                            topLeft = tl,
                                            size = sz,
                                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                        )
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${state.totalHeldRecordedToday}",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFamily = TelemetryMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                ThemeEyebrowLabel(text = "held")
                            }
                        }

                        // Right Stats Readout Stack
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ThemeEyebrowLabel(
                                text = "QUIET METER",
                                color = dialColor,
                            )
                            Text(
                                text = "${(heldShare * 100).toInt()}% held quietly",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                HomeTelemetryChip(
                                    label = "WK",
                                    value = "${state.exactHeldWeek}",
                                    modifier = Modifier.weight(1f),
                                )
                                HomeTelemetryChip(
                                    label = "CAP",
                                    value = "${state.cappedAppsCount}",
                                    modifier = Modifier.weight(1f),
                                )
                                HomeTelemetryChip(
                                    label = "INBOX",
                                    value = "${state.totalHeldToday}",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    ThemeAdaptiveMeter(
                        progress = heldShare,
                        color = dialColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        height = 10.dp,
                    )

                    Button(
                        onClick = onViewHeld,
                        shape = RoundedCornerShape(visualSpec.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("view_held_inbox_button"),
                    ) {
                        Text(
                            text = if (visualSpec.uppercaseEyebrows) "VIEW HELD INBOX" else "View Held inbox",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = if (visualSpec.uppercaseEyebrows) TelemetryMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
            }
        }

        // Focus Section + Streak + Recurring Focus Schedules shortcut
        item(key = "home_focus") {
            ThemeCard(
                accentBorder = if (state.isFocusActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else null,
                modifier = Modifier.animateContentSize(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Focus",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (state.focusStreakDays > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = "${state.focusStreakDays}d",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryMonoFamily),
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = when {
                                    state.focusSecondsRemaining > 0 ->
                                        "Calls, alarms, VIPs & OTPs still break through"
                                    state.activeRecurringFocusLabel != null ->
                                        "Recurring block active: ${state.activeRecurringFocusLabel}"
                                    else ->
                                        "Hold non-essential alerts · ${state.totalFocusMinutesToday}m today"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (state.focusSecondsRemaining > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = countdownText,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = TelemetryMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        } else {
                            TextButton(
                                onClick = onOpenFocusSchedules,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_focus_schedules_button"),
                            ) {
                                Text("Schedules (${state.recurringFocusSchedules.size})")
                            }
                        }
                    }

                    if (state.focusSecondsRemaining > 0) {
                        ThemeAdaptiveMeter(
                            progress = focusProgress,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            height = 10.dp,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onExtendFocus()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("focus_extend_button"),
                            ) {
                                Text("+15 min")
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStopFocus()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("focus_stop_button"),
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("End")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(15, 30, 60).forEach { mins ->
                                FilterChip(
                                    selected = selectedFocusMinutes == mins,
                                    onClick = { selectedFocusMinutes = mins },
                                    label = { Text("$mins m", maxLines = 1, softWrap = false) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("focus_${mins}_button"),
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onStartFocus(selectedFocusMinutes)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("focus_now_button"),
                            ) {
                                Text("Start", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // Dismissible What's New Release Card on Home
        if (state.dismissedHomeWhatsNewVersion != BuildConfig.VERSION_NAME) {
            item(key = "home_whats_new") {
                ThemeCard(
                    accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    modifier = Modifier.testTag("home_whats_new_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                ThemeEyebrowLabel(
                                    text = "WHAT'S NEW · v${BuildConfig.VERSION_NAME}",
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Themes, Smart Rules, 4-Way Held & Presets",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            TextButton(
                                onClick = onDismissWhatsNew,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_whats_new_dismiss"),
                            ) {
                                Text("Dismiss")
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            LATEST_WHATS_NEW_ITEMS.take(4).forEach { highlight ->
                                Text(
                                    text = "• $highlight",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenPresets,
                                shape = RoundedCornerShape(visualSpec.buttonRadius),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_whats_new_presets"),
                            ) {
                                Text("Presets Hub")
                            }
                            OutlinedButton(
                                onClick = onOpenThemeStudio,
                                shape = RoundedCornerShape(visualSpec.buttonRadius),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_whats_new_themes"),
                            ) {
                                Text("Theme Studio")
                            }
                        }
                    }
                }
            }
        }

        // Daily Quote Card (offline by default; Live refresh only when opt-in is active)
        item(key = "home_daily_quote") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_quote_card"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatQuote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = strings.dailyQuoteLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = if (state.dailyQuote.isOnline) strings.onlineTag else strings.offlineTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(
                            text = "“${state.dailyQuote.text}”",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (state.onlineQuotesAndHolidaysEnabled) {
                        IconButton(onClick = onRefreshQuote) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh quote")
                        }
                    }
                }
            }
        }

        // Optional Fun Extras Cards (hidden by default unless Settings toggle is ON)
        if (state.funExtrasEnabled) {
            item(key = "home_fun_extras") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenArcade)
                            .testTag("home_arcade_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Outlined.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("Calm Arcade", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = "${state.calmCoins} ★ · ${state.equippedHat.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenLeaderboard)
                            .testTag("home_leaderboard_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = semantic.coinGold, modifier = Modifier.size(18.dp))
                                Text("Leaderboard", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = if (state.signedInUser != null) "Sync & compare" else "Google Sign-In",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Noisiest Apps Today (tapping opens Quick Edit Sheet)
        item(key = "home_noisiest_header") {
            SectionHeader(
                title = "Noisiest apps today",
                showWavyAccent = true,
                trailing = {
                    TextButton(
                        onClick = onViewAllApps,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_view_all_apps"),
                    ) {
                        Text("View all")
                    }
                },
            )
        }

        if (noisiestApps.isNotEmpty()) {
            item(key = "home_noisiest_group") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    noisiestApps.forEachIndexed { idx, app ->
                        NoisyAppRow(
                            app = app,
                            position = segmentedPositionFor(idx, noisiestApps.size),
                            onClick = { onQuickEditApp(app.id) },
                        )
                    }
                }
            }
        }

        // Classic Home Pill Widget Pin Card
        item(key = "home_classic_widget") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Widgets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Classic Pill Widget", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "One-tap Pause/Resume & 30m Focus from your launcher",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onPinClassicWidget,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_pin_widget_button"),
                    ) {
                        Text("Pin")
                    }
                }
            }
        }

        // Health Check Footer Card
        item(key = "home_health_check") {
            val batteryMissing = !state.checklist.batteryNoRestrictions
            val listenerBad = !state.listenerPermissionGranted || !state.serviceRunning
            val report = state.healthCheckReport
            val borderColor = when {
                listenerBad -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                batteryMissing -> semantic.warning.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            val iconVector = when {
                listenerBad -> Icons.Outlined.ErrorOutline
                batteryMissing -> Icons.Outlined.WarningAmber
                else -> Icons.Outlined.CheckCircle
            }
            val iconTint = when {
                listenerBad -> MaterialTheme.colorScheme.error
                batteryMissing -> semantic.warning
                else -> MaterialTheme.colorScheme.primary
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, borderColor),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_health_check_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    listenerBad -> "Listener check needed"
                                    batteryMissing -> "Battery optimization restricted"
                                    else -> "Health check ready"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = when {
                                    batteryMissing -> DeviceIntegration.strictOemAdvice(state.hyperOsProfile)
                                    report.probeSucceeded == true && report.probeLatencyMs != null ->
                                        "Last probe passed in ${report.probeLatencyMs} ms"
                                    else -> report.summary
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRunHealthCheck,
                            enabled = !state.isTestingListener,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_health_probe_button"),
                        ) {
                            if (state.isTestingListener) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Outlined.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.isTestingListener) "Testing…" else "Test listener", maxLines = 1, softWrap = false)
                        }
                        if (batteryMissing) {
                            OutlinedButton(
                                onClick = onOpenBatterySettings,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_fix_battery_button"),
                            ) {
                                Text("Battery settings", maxLines = 1, softWrap = false)
                            }
                        } else if (!state.postNotifPermissionGranted) {
                            OutlinedButton(
                                onClick = onRequestPostNotifPermission,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("fix_post_notif_button"),
                            ) {
                                Text("Allow alerts", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun HomeTelemetryChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val spec = LocalThemeVisualSpec.current
    Surface(
        shape = RoundedCornerShape(spec.compactRadius),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(spec.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = TelemetryMonoFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = TelemetryMonoFamily,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NoisyAppRow(
    app: ManagedApp,
    position: SegmentedPosition,
    onClick: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val atCap = app.mode != AppMode.UNLIMITED && app.usedInWindow >= app.effectiveLimit
    val usageSummary = when (app.mode) {
        AppMode.UNLIMITED -> "Unlimited"
        AppMode.FIRST_THEN_HOLD -> if (app.usedInWindow > 0) "1 of 1 used" else "0 of 1 used"
        AppMode.MANUAL, AppMode.AUTO -> "${app.usedInWindow} of ${app.limit} used"
    }

    Surface(
        shape = segmentedShape(position),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(segmentedShape(position))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "${app.name}, $usageSummary"
            }
            .testTag("noisy_app_${app.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconBadge(
                iconKey = app.iconKey,
                color = app.color,
                size = 40.dp,
                packageName = app.id,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = usageSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (atCap) semantic.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            when {
                app.mode == AppMode.UNLIMITED -> Unit
                app.effectiveLimit in 1..5 -> {
                    AllowanceDots(
                        used = app.usedInWindow,
                        limit = app.effectiveLimit,
                        activeColor = if (atCap) semantic.warning else MaterialTheme.colorScheme.primary,
                    )
                }
                else -> {
                    Box(modifier = Modifier.width(64.dp)) {
                        ThemeAdaptiveMeter(
                            progress = app.usageProgress,
                            color = if (atCap) semantic.warning else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            height = 8.dp,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
