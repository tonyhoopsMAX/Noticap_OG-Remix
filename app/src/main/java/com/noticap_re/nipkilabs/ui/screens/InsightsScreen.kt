package com.noticap_re.nipkilabs.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noticap_re.nipkilabs.data.AppMode
import com.noticap_re.nipkilabs.data.DailyStat
import com.noticap_re.nipkilabs.data.NotiCapUiState
import com.noticap_re.nipkilabs.data.SuggestionState
import com.noticap_re.nipkilabs.ui.components.AppIconBadge
import com.noticap_re.nipkilabs.ui.components.EmptyStateCard
import com.noticap_re.nipkilabs.ui.components.MiniTelemetrySparkline
import com.noticap_re.nipkilabs.ui.components.ThemeAdaptiveMeter
import com.noticap_re.nipkilabs.ui.components.ThemeCanvasBackdrop
import com.noticap_re.nipkilabs.ui.components.ThemeCard
import com.noticap_re.nipkilabs.ui.components.ThemeEyebrowLabel
import com.noticap_re.nipkilabs.ui.components.ThemeLedDot
import com.noticap_re.nipkilabs.ui.components.ThemeSectionTitle
import com.noticap_re.nipkilabs.ui.components.ThemeSignalFlowChart
import com.noticap_re.nipkilabs.ui.components.signalFlowSubtitleFor
import com.noticap_re.nipkilabs.ui.theme.LocalDesignTheme
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import com.noticap_re.nipkilabs.ui.theme.LocalThemeVisualSpec
import com.noticap_re.nipkilabs.ui.theme.TelemetryMonoFamily
import com.noticap_re.nipkilabs.ui.theme.ThemeMeterStyle
import com.noticap_re.nipkilabs.util.LocalAppStrings
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class InsightsRange(val label: String) {
    TODAY("Today"),
    WEEK("7 Days"),
    ALL("All"),
}

private enum class BreakdownSegment(val label: String) {
    HELD("Held"),
    ALLOWED("Allowed"),
    DUPLICATES("Duplicates"),
    BURSTS("Bursts"),
    SAFE_PASS("OTP / Calls"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    state: NotiCapUiState,
    onOpenAppDetail: (String) -> Unit,
    onAcceptAutoSuggestion: (String) -> Unit,
    onRejectAutoSuggestion: (String) -> Unit,
    onResetAutoLearning: (String) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val strings = LocalAppStrings.current
    val spec = LocalThemeVisualSpec.current
    val haptics = LocalHapticFeedback.current

    var selectedRange by remember { mutableStateOf(InsightsRange.WEEK) }
    val stats = state.dailyStats
    var selectedDayIndex by remember(stats.size) {
        mutableIntStateOf((stats.size - 1).coerceAtLeast(0))
    }
    var highlightedBreakdown by remember { mutableStateOf<BreakdownSegment?>(null) }

    val summary = state.analyticsSummary
    val eng = state.engineStats
    val autoLearningApps = state.apps.filter { it.mode == AppMode.AUTO }

    // Range-derived telemetry
    val heldCount: Int
    val allowedCount: Int
    val passThroughCount: Int
    val focusSavedMin: Int
    val quietRatePct: Int
    when (selectedRange) {
        InsightsRange.TODAY -> {
            heldCount = state.totalHeldRecordedToday
            allowedCount = state.totalAllowedToday
            passThroughCount = eng.otpFailOpensToday
            focusSavedMin = (heldCount * 2).coerceAtLeast(state.totalFocusMinutesToday)
            val total = (heldCount + allowedCount).coerceAtLeast(1)
            quietRatePct = if (heldCount + allowedCount == 0) 100 else ((heldCount.toFloat() / total) * 100f).toInt()
        }
        InsightsRange.WEEK -> {
            heldCount = summary.totalHeld7d
            allowedCount = summary.totalAllowed7d
            passThroughCount = summary.totalExceptions7d
            focusSavedMin = summary.focusMinutesSaved7d
            quietRatePct = summary.quietRatePercent
        }
        InsightsRange.ALL -> {
            val sumHeld = stats.sumOf { it.held } + state.totalHeldToday
            val sumAllowed = stats.sumOf { it.allowed }
            heldCount = maxOf(sumHeld, summary.totalHeld7d)
            allowedCount = maxOf(sumAllowed, summary.totalAllowed7d)
            passThroughCount = summary.totalExceptions7d + eng.otpFailOpensToday
            focusSavedMin = maxOf(summary.focusMinutesSaved7d, heldCount * 2)
            val total = (heldCount + allowedCount).coerceAtLeast(1)
            quietRatePct = if (heldCount + allowedCount == 0) 100 else ((heldCount.toFloat() / total) * 100f).toInt()
        }
    }

    val sparklineValues = remember(stats) {
        stats.map { d ->
            val t = (d.held + d.allowed).coerceAtLeast(1)
            (d.held.toFloat() / t) * 100f
        }
    }

    ThemeCanvasBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("insights_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Header + Range Switcher
            item(key = "insights_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            ThemeEyebrowLabel(
                                text = "CALM TELEMETRY",
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = strings.insightsTitle,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(spec.compactRadius),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(spec.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ThemeLedDot(color = spec.ledAccent, size = 7.dp, glow = true)
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", summary.avgHeldPerDay)}/d",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // Tactile segmented range selector
                    Surface(
                        shape = RoundedCornerShape(spec.compactRadius + 2.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(spec.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            InsightsRange.entries.forEach { range ->
                                val selected = range == selectedRange
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedRange = range
                                    },
                                    shape = RoundedCornerShape(spec.compactRadius - 1.dp),
                                    color = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
                                    border = if (selected) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("insights_range_${range.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (spec.uppercaseEyebrows) range.label.uppercase() else range.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = if (spec.uppercaseEyebrows) TelemetryMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Hero Quiet Score Instrument Card
            item(key = "insights_hero_gauge") {
                ThemeCard(
                    accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                    modifier = Modifier.testTag("insights_quiet_gauge"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // Semicircular Quiet Score Gauge
                            Box(
                                contentAlignment = Alignment.BottomCenter,
                                modifier = Modifier
                                    .width(156.dp)
                                    .height(102.dp),
                            ) {
                                QuietScoreArcGauge(
                                    percent = quietRatePct,
                                    activeColor = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    meterStyle = spec.meterStyle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(102.dp),
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                ) {
                                    Text(
                                        text = "$quietRatePct%",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontFamily = TelemetryMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    ThemeEyebrowLabel(
                                        text = "Quiet Score",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            // Right Telemetry Readouts
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    ThemeEyebrowLabel(text = "Time reclaimed")
                                    Text(
                                        text = "${focusSavedMin}m",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = TelemetryMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    MiniStatTile(
                                        label = "HELD",
                                        value = "$heldCount",
                                        dotColor = semantic.held,
                                        modifier = Modifier.weight(1f),
                                    )
                                    MiniStatTile(
                                        label = "ALLOW",
                                        value = "$allowedCount",
                                        dotColor = semantic.allowed,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        // Subtle trend sparkline strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(spec.compactRadius))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                ThemeEyebrowLabel(text = "Calm trend")
                                Text(
                                    text = if (stats.isEmpty()) "Waiting for logs" else "${stats.size}-day quiet curve",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            MiniTelemetrySparkline(
                                values = sparklineValues,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(116.dp),
                            )
                        }
                    }
                }
            }

            // 3. Interactive Day-by-Day Flow Studio
            item(key = "insights_flow_chart") {
                ThemeCard(
                    modifier = Modifier.testTag("insights_7day_chart"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        ThemeSectionTitle(
                            eyebrow = signalFlowSubtitleFor(LocalDesignTheme.current),
                            title = "Signal Flow",
                            trailing = {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CompactLegend(label = "Held", color = semantic.held)
                                    CompactLegend(label = "Allow", color = semantic.allowed)
                                }
                            },
                        )

                        if (stats.isEmpty()) {
                            EmptyStateCard(
                                title = "No activity recorded yet",
                                subtitle = "Simulate alerts with the Rule Tester or let live notifications flow in to light up this deck.",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            val clampedIdx = selectedDayIndex.coerceIn(0, stats.lastIndex)

                            ThemeSignalFlowChart(
                                stats = stats,
                                selectedIndex = clampedIdx,
                                heldColor = semantic.held,
                                allowedColor = semantic.allowed,
                                onSelectIndex = { idx ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedDayIndex = idx
                                },
                            )

                            val activeDay = stats[clampedIdx]
                            AnimatedContent(
                                targetState = activeDay,
                                transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
                                label = "selected_day_detail",
                            ) { d ->
                                val dTotal = (d.held + d.allowed).coerceAtLeast(1)
                                val dQuiet = ((d.held.toFloat() / dTotal) * 100f).toInt()
                                Surface(
                                    shape = RoundedCornerShape(spec.compactRadius),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(spec.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            ThemeLedDot(color = semantic.held, size = 7.dp, glow = true)
                                            Text(
                                                text = d.dayLabel,
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = TelemetryMonoFamily),
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Text(
                                                text = "${d.held} held",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryMonoFamily),
                                                color = semantic.held,
                                            )
                                            Text(
                                                text = "${d.allowed} allow",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryMonoFamily),
                                                color = semantic.allowed,
                                            )
                                            Text(
                                                text = "$dQuiet% calm",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryMonoFamily),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Horizontal Proportional Breakdown ("Where Your Alerts Went")
            item(key = "insights_breakdown") {
                val breakdownItems = listOf(
                    Triple(BreakdownSegment.HELD, heldCount, semantic.held),
                    Triple(BreakdownSegment.ALLOWED, allowedCount, semantic.allowed),
                    Triple(BreakdownSegment.DUPLICATES, eng.duplicatesSuppressedToday, MaterialTheme.colorScheme.tertiary),
                    Triple(BreakdownSegment.BURSTS, eng.burstsCoalescedToday, semantic.warning),
                    Triple(BreakdownSegment.SAFE_PASS, passThroughCount, semantic.exception),
                )
                val sumAll = breakdownItems.sumOf { it.second }.coerceAtLeast(1)

                ThemeCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ThemeSectionTitle(
                            eyebrow = "FILTER DISTRIBUTION",
                            title = "Where Your Alerts Went",
                        )

                        // Multi-segment horizontal proportion strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(if (spec.meterStyle == ThemeMeterStyle.RAZOR_LINEAR) 2.dp else 8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            breakdownItems.forEach { (seg, count, col) ->
                                if (count > 0) {
                                    val active = highlightedBreakdown == null || highlightedBreakdown == seg
                                    Box(
                                        modifier = Modifier
                                            .weight(count.toFloat() / sumAll.toFloat())
                                            .height(16.dp)
                                            .background(col.copy(alpha = if (active) 1f else 0.25f))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                highlightedBreakdown = if (highlightedBreakdown == seg) null else seg
                                            },
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            breakdownItems.forEach { (seg, count, col) ->
                                val selected = highlightedBreakdown == seg
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        highlightedBreakdown = if (selected) null else seg
                                    },
                                    shape = RoundedCornerShape(spec.compactRadius),
                                    color = if (selected) col.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) col else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(col),
                                        )
                                        Text(
                                            text = seg.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = TelemetryMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = col,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Top Noisy Apps Ranked Leaderboard with Held vs Allowed split bars
            if (summary.topNoisyApps.isNotEmpty()) {
                item(key = "noisy_header") {
                    ThemeSectionTitle(
                        eyebrow = "LEADERBOARD",
                        title = "Top Noisy Apps",
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                val maxAppTotal = (summary.topNoisyApps.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
                itemsIndexed(
                    summary.topNoisyApps.take(5),
                    key = { _, it -> "noisy_${it.packageName}" },
                ) { index, entry ->
                    val matchedApp = state.apps.firstOrNull { it.id == entry.packageName }
                    val heldShare = (entry.heldCount.toFloat() / entry.total.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val volumeRatio = (entry.total.toFloat() / maxAppTotal).coerceIn(0.08f, 1f)

                    ThemeCard(
                        onClick = { onOpenAppDetail(entry.packageName) },
                        modifier = Modifier.testTag("insights_noisy_${entry.packageName}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d", index + 1),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = TelemetryMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (index == 0) semantic.held else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            AppIconBadge(
                                iconKey = matchedApp?.iconKey ?: "app",
                                color = matchedApp?.color ?: MaterialTheme.colorScheme.primary,
                                size = 38.dp,
                                packageName = entry.packageName,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = entry.appName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${entry.total}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = TelemetryMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                // Split Held vs Allowed bar scaled by relative volume
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth(volumeRatio)
                                            .height(6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(1.dp),
                                    ) {
                                        if (heldShare > 0.02f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(heldShare)
                                                    .height(6.dp)
                                                    .background(semantic.held),
                                            )
                                        }
                                        if (1f - heldShare > 0.02f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f - heldShare)
                                                    .height(6.dp)
                                                    .background(semantic.allowed),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${(heldShare * 100).toInt()}% held · ${entry.heldCount} quiet / ${entry.allowedCount} allow",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // 6. Auto-Learning Signal Radar
            if (autoLearningApps.isNotEmpty()) {
                item(key = "auto_header") {
                    ThemeSectionTitle(
                        eyebrow = "CALIBRATION",
                        title = "Auto-Learning Radar",
                        trailing = {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                itemsIndexed(autoLearningApps, key = { _, it -> "auto_${it.id}" }) { _, app ->
                    ThemeCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenAppDetail(app.id) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AppIconBadge(
                                    iconKey = app.iconKey,
                                    color = app.color,
                                    size = 38.dp,
                                    packageName = app.id,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Target: ${app.signals.suggestedLimit} / ${app.window.shortLabel} · ${app.signals.confidence.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(spec.compactRadius),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = "${(app.signals.openRate * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = TelemetryMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            ThemeAdaptiveMeter(
                                progress = app.signals.openRate.coerceIn(0f, 1f),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                height = 8.dp,
                            )
                            Text(
                                text = app.signals.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onAcceptAutoSuggestion(app.id) },
                                    enabled = app.signals.suggestionState != SuggestionState.ACCEPTED,
                                    shape = RoundedCornerShape(spec.buttonRadius),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("insights_accept_${app.id}"),
                                ) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (app.signals.suggestionState == SuggestionState.ACCEPTED) "Accepted" else "Accept")
                                }
                                OutlinedButton(
                                    onClick = { onRejectAutoSuggestion(app.id) },
                                    enabled = app.signals.suggestionState != SuggestionState.REJECTED,
                                    shape = RoundedCornerShape(spec.buttonRadius),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("insights_reject_${app.id}"),
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reject")
                                }
                                TextButton(
                                    onClick = { onResetAutoLearning(app.id) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = "Reset learning", modifier = Modifier.size(18.dp))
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
private fun QuietScoreArcGauge(
    percent: Int,
    activeColor: Color,
    trackColor: Color,
    meterStyle: ThemeMeterStyle,
    modifier: Modifier = Modifier,
) {
    val targetFraction = (percent.coerceIn(0, 100) / 100f)
    val animated by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "quiet_score_arc",
    )

    Canvas(modifier = modifier) {
        val strokeW = 11.dp.toPx()
        val inset = strokeW * 0.85f
        val diameter = minOf(size.width - inset * 2, (size.height - inset) * 2)
        val topLeft = Offset((size.width - diameter) / 2f, inset)
        val arcSize = Size(diameter, diameter)

        if (meterStyle == ThemeMeterStyle.LED_SEGMENTS || meterStyle == ThemeMeterStyle.PIXEL_BLOCKS) {
            val totalTicks = 20
            val activeTicks = (animated * totalTicks).toInt()
            val gapDeg = 2.6f
            val sweepPerTick = (180f - gapDeg * (totalTicks - 1)) / totalTicks
            for (i in 0 until totalTicks) {
                val startDeg = 180f + i * (sweepPerTick + gapDeg)
                val lit = i < activeTicks
                drawArc(
                    color = if (lit) activeColor else trackColor,
                    startAngle = startDeg,
                    sweepAngle = sweepPerTick,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Butt),
                )
            }
        } else {
            drawArc(
                color = trackColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
            if (animated > 0.01f) {
                if (meterStyle == ThemeMeterStyle.HALO_ARC) {
                    drawArc(
                        color = activeColor.copy(alpha = 0.25f),
                        startAngle = 180f,
                        sweepAngle = 180f * animated,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW + 8.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                drawArc(
                    color = activeColor,
                    startAngle = 180f,
                    sweepAngle = 180f * animated,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
                // Glowing tip dot
                val tipRad = ((180f + 180f * animated) * PI) / 180.0
                val r = diameter / 2f
                val cx = size.width / 2f
                val cy = inset + r
                val tipX = cx + (r * cos(tipRad)).toFloat()
                val tipY = cy + (r * sin(tipRad)).toFloat()
                drawCircle(color = activeColor.copy(alpha = 0.30f), radius = 8.dp.toPx(), center = Offset(tipX, tipY))
                drawCircle(color = activeColor, radius = 4.dp.toPx(), center = Offset(tipX, tipY))
            }
        }
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    dotColor: Color,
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = TelemetryMonoFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CompactLegend(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
