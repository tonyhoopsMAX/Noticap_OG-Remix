package com.noticap_re.nipkilabs.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noticap_re.nipkilabs.ui.theme.DesignTheme
import com.noticap_re.nipkilabs.ui.theme.LocalIsDarkTheme
import com.noticap_re.nipkilabs.ui.theme.LocalThemeVisualSpec
import com.noticap_re.nipkilabs.ui.theme.TelemetryMonoFamily
import com.noticap_re.nipkilabs.ui.theme.ThemeMode

/**
 * Tactile Settings Theme Gallery featuring a System/Light/Dark/AMOLED segmented control
 * and a 2-column grid of live miniature theme preview cards.
 */
@Composable
fun SettingsThemeGalleryCard(
    selectedMode: ThemeMode,
    selectedTheme: DesignTheme,
    onSelectMode: (ThemeMode) -> Unit,
    onSelectTheme: (DesignTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val spec = LocalThemeVisualSpec.current
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ThemeEyebrowLabel(text = "DESIGN STUDIO")
                Text(
                    text = "${selectedTheme.label} · ${selectedMode.label}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            ThemeLedDot(color = spec.ledAccent, size = 8.dp, glow = true)
        }

        // System / Light / Dark / AMOLED segmented control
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
                ThemeMode.entries.forEach { mode ->
                    val active = mode == selectedMode
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMode(mode)
                        },
                        shape = RoundedCornerShape(spec.compactRadius - 1.dp),
                        color = if (active) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
                        border = if (active) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                        } else {
                            null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("theme_chip_${mode.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = if (spec.uppercaseEyebrows) TelemetryMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // 2-column visual theme preview grid
        val rows = DesignTheme.entries.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { theme ->
                        val previewDark = when (selectedMode) {
                            ThemeMode.LIGHT -> false
                            ThemeMode.DARK, ThemeMode.AMOLED -> true
                            ThemeMode.SYSTEM -> isDark
                        }
                        ThemePreviewTile(
                            theme = theme,
                            previewDark = previewDark,
                            isAmoled = selectedMode == ThemeMode.AMOLED,
                            selected = theme == selectedTheme,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTheme(theme)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("palette_chip_${theme.name.lowercase()}"),
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewTile(
    theme: DesignTheme,
    previewDark: Boolean,
    isAmoled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canvasBg = if (isAmoled) Color(0xFF000000) else if (previewDark) theme.darkCanvasPreview else theme.lightCanvasPreview
    val cardBg = if (previewDark) theme.darkCardPreview else theme.lightCardPreview
    val primary = if (previewDark) theme.darkPrimaryPreview else theme.lightPrimaryPreview
    val secondary = if (previewDark) theme.darkSecondaryPreview else theme.lightSecondaryPreview
    val subtleText = if (previewDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.22f)
    val tileRadius = when (theme) {
        DesignTheme.NEO_EDITORIAL -> 8.dp
        DesignTheme.TACTILE_SYNTH -> 12.dp
        DesignTheme.COZY_PIXEL -> 16.dp
        else -> 18.dp
    }

    Surface(
        shape = RoundedCornerShape(tileRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .clip(RoundedCornerShape(tileRadius))
            .clickable(onClick = onClick),
    ) {
        Column {
            // Miniature live phone preview window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .background(canvasBg)
                    .padding(8.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 28.dp, height = 5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(subtleText),
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(primary),
                        )
                    }
                    // Mini hero card with LED meter bars
                    Surface(
                        shape = RoundedCornerShape(if (theme == DesignTheme.NEO_EDITORIAL) 4.dp else 8.dp),
                        color = cardBg,
                        border = BorderStroke(0.75.dp, primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 24.dp, height = 6.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(primary),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 12.dp, height = 6.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(secondary),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(6) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(1.dp))
                                            .background(if (idx < 4) primary else subtleText),
                                    )
                                }
                            }
                        }
                    }
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected theme",
                            tint = if (previewDark) Color(0xFF0A0A0A) else Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }

            // Theme title & tag footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = theme.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = theme.tag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = TelemetryMonoFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = primary,
                    )
                }
                Text(
                    text = theme.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 13.sp,
                )
            }
        }
    }
}
