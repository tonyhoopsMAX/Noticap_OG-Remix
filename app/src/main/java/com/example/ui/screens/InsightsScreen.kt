package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppMode
import com.example.data.NotiCapUiState
import com.example.data.SuggestionState
import com.example.ui.components.AppIconBadge
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.TelemetryMonoFamily
import com.example.util.LocalAppStrings
import java.util.Locale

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
    val summary = state.analyticsSummary
    val autoLearningApps = state.apps.filter { it.mode == AppMode.AUTO }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("insights_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "insights_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Insights,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
                Column {
                    Text(
                        text = strings.insightsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "7-day notification flow, precision & auto-learning",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 4 KPI Grid
        item(key = "insights_kpis") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    InsightKpiCard(
                        title = "Held (7d)",
                        value = "${summary.totalHeld7d}",
                        subtitle = "Quietly captured",
                        accent = semantic.held,
                        container = semantic.heldContainer,
                        onContainer = semantic.onHeldContainer,
                        modifier = Modifier.weight(1f),
                    )
                    InsightKpiCard(
                        title = "Avg Held / day",
                        value = String.format(Locale.US, "%.1f", summary.avgHeldPerDay),
                        subtitle = "${summary.totalAllowed7d} allowed",
                        accent = MaterialTheme.colorScheme.primary,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        onContainer = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    InsightKpiCard(
                        title = "Quiet Rate",
                        value = "${summary.quietRatePercent}%",
                        subtitle = "${summary.totalExceptions7d} VIP/OTP pass-through",
                        accent = semantic.allowed,
                        container = semantic.allowedContainer,
                        onContainer = semantic.onAllowedContainer,
                        modifier = Modifier.weight(1f),
                    )
                    InsightKpiCard(
                        title = "Focus Saved (7d)",
                        value = "${summary.focusMinutesSaved7d}m",
                        subtitle = "Approx. distraction-free time",
                        accent = MaterialTheme.colorScheme.tertiary,
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        onContainer = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 7-day Stacked Bar Chart (Allowed vs Held)
        item(key = "insights_chart") {
            val stats = state.dailyStats
            val maxTotal = (stats.maxOfOrNull { it.allowed + it.held } ?: 1).coerceAtLeast(1)
            val allowedColor = semantic.allowed
            val heldColor = semantic.held
            val gridColor = MaterialTheme.colorScheme.outlineVariant

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("insights_7day_chart"),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "7-Day Allowed vs. Held",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LegendDot("Allowed", allowedColor)
                            LegendDot("Held", heldColor)
                        }
                    }

                    if (stats.isEmpty()) {
                        Text(
                            text = "No notification history logged yet. Use the local rule tester or wait for alerts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                        ) {
                            val count = stats.size.coerceAtLeast(1)
                            val slotW = size.width / count
                            val barW = (slotW * 0.44f).coerceAtLeast(12f)
                            val usableH = size.height - 8f

                            drawLine(
                                color = gridColor,
                                start = Offset(0f, usableH),
                                end = Offset(size.width, usableH),
                                strokeWidth = 2f,
                            )

                            stats.forEachIndexed { idx, day ->
                                val cx = idx * slotW + slotW / 2f
                                val left = cx - barW / 2f
                                val allowedH = (day.allowed.toFloat() / maxTotal) * (usableH - 8f)
                                val heldH = (day.held.toFloat() / maxTotal) * (usableH - 8f)

                                if (allowedH > 1f) {
                                    drawRoundRect(
                                        color = allowedColor,
                                        topLeft = Offset(left, usableH - allowedH),
                                        size = Size(barW, allowedH),
                                        cornerRadius = CornerRadius(6f, 6f),
                                    )
                                }
                                if (heldH > 1f) {
                                    drawRoundRect(
                                        color = heldColor,
                                        topLeft = Offset(left, usableH - allowedH - heldH),
                                        size = Size(barW, heldH),
                                        cornerRadius = CornerRadius(6f, 6f),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                        ) {
                            stats.forEach { day ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = day.dayLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${day.held}h",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryMonoFamily),
                                        color = semantic.held,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Engine Precision Today
        item(key = "insights_precision") {
            val eng = state.engineStats
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Engine Precision Today", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PrecisionPill("Duplicates folded", "${eng.duplicatesSuppressedToday}", Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        PrecisionPill("Bursts coalesced", "${eng.burstsCoalescedToday}", Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        PrecisionPill("OTP fail-opens", "${eng.otpFailOpensToday}", Modifier.weight(1f))
                    }
                }
            }
        }

        // Top 5 Noisy Apps
        if (summary.topNoisyApps.isNotEmpty()) {
            item(key = "noisy_header") {
                Text(
                    text = "Top Noisy Apps (7d)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(summary.topNoisyApps.take(5), key = { "noisy_${it.packageName}" }) { entry ->
                val matchedApp = state.apps.firstOrNull { it.id == entry.packageName }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenAppDetail(entry.packageName) }
                        .testTag("insights_noisy_${entry.packageName}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppIconBadge(
                            iconKey = matchedApp?.iconKey ?: "app",
                            color = matchedApp?.color ?: MaterialTheme.colorScheme.primary,
                            size = 40.dp,
                            packageName = entry.packageName,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.appName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${entry.heldCount} held · ${entry.allowedCount} allowed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.heldContainer,
                        ) {
                            Text(
                                text = "${entry.total}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryMonoFamily),
                                color = semantic.onHeldContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Auto-Learning Suggestion Cards
        if (autoLearningApps.isNotEmpty()) {
            item(key = "auto_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Auto-Learning Suggestions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            items(autoLearningApps, key = { "auto_${it.id}" }) { app ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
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
                                    text = "Suggested: ${app.signals.suggestedLimit} / ${app.window.shortLabel} (${app.signals.confidence.label} confidence)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = "${(app.signals.openRate * 100).toInt()}% open",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = TelemetryMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = app.signals.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onAcceptAutoSuggestion(app.id) },
                                enabled = app.signals.suggestionState != SuggestionState.ACCEPTED,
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

@Composable
private fun InsightKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    container: androidx.compose.ui.graphics.Color,
    onContainer: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = onContainer.copy(alpha = 0.85f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = TelemetryMonoFamily),
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = onContainer.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PrecisionPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = TelemetryMonoFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
