package com.noticap_re.nipkilabs.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noticap_re.nipkilabs.ui.theme.LocalIsAmoledTheme
import com.noticap_re.nipkilabs.ui.theme.LocalIsDarkTheme
import com.noticap_re.nipkilabs.ui.theme.LocalThemeVisualSpec
import com.noticap_re.nipkilabs.ui.theme.TelemetryMonoFamily
import com.noticap_re.nipkilabs.ui.theme.ThemeBackdropStyle
import com.noticap_re.nipkilabs.ui.theme.ThemeMeterStyle
import kotlin.math.PI
import kotlin.math.sin

/**
 * Full-bleed atmospheric backdrop reactive to the active DesignTheme & Light/Dark/AMOLED mode.
 */
@Composable
fun ThemeCanvasBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val spec = LocalThemeVisualSpec.current
    val isDark = LocalIsDarkTheme.current
    val isAmoled = LocalIsAmoledTheme.current
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(
        alpha = when {
            isAmoled -> 0.08f
            isDark -> 0.10f
            else -> 0.11f
        },
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .drawBehind {
                when (spec.backdropStyle) {
                    ThemeBackdropStyle.DOT_GRID -> {
                        val step = 22.dp.toPx()
                        val dotR = 1.15.dp.toPx()
                        var y = step * 0.6f
                        while (y < size.height) {
                            var x = step * 0.6f
                            while (x < size.width) {
                                drawCircle(color = dotColor, radius = dotR, center = Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    }
                    ThemeBackdropStyle.AURORA_MIST -> {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primary.copy(alpha = if (isAmoled) 0.10f else if (isDark) 0.16f else 0.14f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.18f, size.height * 0.08f),
                                radius = size.width * 0.85f,
                            ),
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    secondary.copy(alpha = if (isAmoled) 0.08f else if (isDark) 0.14f else 0.11f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.92f, size.height * 0.34f),
                                radius = size.width * 0.78f,
                            ),
                        )
                    }
                    ThemeBackdropStyle.PAPER_GRAIN -> {
                        val step = 28.dp.toPx()
                        val grainColor = secondary.copy(alpha = if (isDark) 0.06f else 0.07f)
                        var y = step * 0.5f
                        var row = 0
                        while (y < size.height) {
                            var x = if (row % 2 == 0) step * 0.4f else step * 0.9f
                            while (x < size.width) {
                                drawRect(
                                    color = grainColor,
                                    topLeft = Offset(x, y),
                                    size = Size(2.dp.toPx(), 2.dp.toPx()),
                                )
                                x += step
                            }
                            y += step
                            row++
                        }
                    }
                    ThemeBackdropStyle.CANDLE_GLOW -> {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primary.copy(alpha = if (isAmoled) 0.11f else if (isDark) 0.16f else 0.12f),
                                    secondary.copy(alpha = if (isDark) 0.04f else 0.03f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.05f),
                                radius = size.width * 0.95f,
                            ),
                        )
                    }
                    ThemeBackdropStyle.EDITORIAL_FLAT,
                    ThemeBackdropStyle.CLEAN_SLATE,
                    -> Unit
                }
            },
        content = content,
    )
}

/**
 * Shared card surface adopting the active DesignTheme's radius, border weight,
 * translucent glass sheen (Frosted / Obsidian), or crisp bottom lip (Cozy Pixel).
 */
@Composable
fun ThemeCard(
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    containerColor: Color? = null,
    radiusOverride: Dp? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spec = LocalThemeVisualSpec.current
    val isDark = LocalIsDarkTheme.current
    val radius = radiusOverride ?: spec.cardRadius
    val shape = RoundedCornerShape(radius)
    val baseFill = containerColor ?: MaterialTheme.colorScheme.surfaceContainerLow
    val fill = if (spec.usesTranslucentCards) {
        baseFill.copy(alpha = if (isDark) 0.80f else 0.86f)
    } else {
        baseFill
    }
    val stroke = accentBorder ?: if (spec.usesTranslucentCards) {
        if (isDark) Color.White.copy(alpha = 0.13f)
        else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    val cardModifier = modifier
        .fillMaxWidth()
        .then(
            if (onClick != null) {
                Modifier
                    .clip(shape)
                    .clickable(onClick = onClick)
            } else {
                Modifier
            },
        )

    if (spec.hasHardBottomLip) {
        Box(modifier = cardModifier) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = 3.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.85f else 0.9f)),
            )
            Surface(
                shape = shape,
                color = fill,
                border = BorderStroke(spec.borderWidth, stroke),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 3.dp),
            ) {
                Column(content = content)
            }
        }
    } else {
        Surface(
            shape = shape,
            color = fill,
            border = BorderStroke(spec.borderWidth, stroke),
            shadowElevation = if (spec.usesTranslucentCards && !isDark) 4.dp else 0.dp,
            modifier = cardModifier,
        ) {
            Column(content = content)
        }
    }
}

/**
 * Compact LED status dot that feels like a hardware lamp on Tactile Synth and a clean pip elsewhere.
 */
@Composable
fun ThemeLedDot(
    color: Color,
    size: Dp = 8.dp,
    glow: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(size + if (glow) 6.dp else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (glow) {
            Box(
                modifier = Modifier
                    .size(size + 6.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.24f)),
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color),
        )
    }
}

/**
 * Theme-matched eyebrow label (wide-tracked uppercase mono on Synth/Editorial, clean sentence elsewhere).
 */
@Composable
fun ThemeEyebrowLabel(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier,
) {
    val spec = LocalThemeVisualSpec.current
    val formatted = if (spec.uppercaseEyebrows) text.uppercase() else text
    Text(
        text = formatted,
        style = if (spec.uppercaseEyebrows) {
            MaterialTheme.typography.labelSmall.copy(
                fontFamily = TelemetryMonoFamily,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
            )
        } else {
            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
        },
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}

/**
 * Multi-style linear meter adapting to the active DesignTheme:
 * LED segments (Synth), liquid smooth pill (Frosted), pixel blocks (Cozy Pixel),
 * razor crisp bar (Neo-Editorial), glowing halo track (Obsidian), or wavy line (Classic OG).
 */
@Composable
fun ThemeAdaptiveMeter(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
) {
    val spec = LocalThemeVisualSpec.current
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "theme_adaptive_meter",
    )

    if (spec.meterStyle == ThemeMeterStyle.WAVY_CLASSIC) {
        ExpressiveWavyProgress(
            progress = smoothProgress,
            color = color,
            trackColor = trackColor,
            modifier = modifier,
            strokeWidth = 3.2.dp,
            amplitude = 2.dp,
            wavelength = 20.dp,
        )
        return
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val w = size.width
        val h = size.height
        when (spec.meterStyle) {
            ThemeMeterStyle.LED_SEGMENTS -> {
                val segments = 24
                val gap = 3.dp.toPx()
                val segW = ((w - gap * (segments - 1)) / segments).coerceAtLeast(2f)
                val activeCount = (smoothProgress * segments).toInt()
                val partialFrac = (smoothProgress * segments) - activeCount
                for (i in 0 until segments) {
                    val x = i * (segW + gap)
                    val litAlpha = when {
                        i < activeCount -> 1f
                        i == activeCount && partialFrac > 0.15f -> 0.48f
                        else -> 0f
                    }
                    drawRoundRect(
                        color = if (litAlpha > 0f) color.copy(alpha = litAlpha) else trackColor,
                        topLeft = Offset(x, h * 0.12f),
                        size = Size(segW, h * 0.76f),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }
            }
            ThemeMeterStyle.PIXEL_BLOCKS -> {
                val blocks = 18
                val gap = 2.5.dp.toPx()
                val bw = ((w - gap * (blocks - 1)) / blocks).coerceAtLeast(3f)
                val active = (smoothProgress * blocks).toInt()
                for (i in 0 until blocks) {
                    val x = i * (bw + gap)
                    drawRect(
                        color = if (i < active) color else trackColor,
                        topLeft = Offset(x, h * 0.14f),
                        size = Size(bw, h * 0.72f),
                    )
                }
            }
            ThemeMeterStyle.RAZOR_LINEAR -> {
                val barH = (h * 0.45f).coerceAtLeast(4f)
                val top = (h - barH) / 2f
                drawRect(color = trackColor, topLeft = Offset(0f, top), size = Size(w, barH))
                if (smoothProgress > 0.005f) {
                    drawRect(
                        color = color,
                        topLeft = Offset(0f, top),
                        size = Size(w * smoothProgress, barH),
                    )
                }
            }
            ThemeMeterStyle.LIQUID_SMOOTH,
            ThemeMeterStyle.HALO_ARC,
            ThemeMeterStyle.WAVY_CLASSIC,
            -> {
                val barH = (h * 0.62f).coerceAtLeast(6f)
                val top = (h - barH) / 2f
                val corner = CornerRadius(barH / 2f, barH / 2f)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(0f, top),
                    size = Size(w, barH),
                    cornerRadius = corner,
                )
                if (smoothProgress > 0.005f) {
                    val fillW = (w * smoothProgress).coerceAtLeast(barH)
                    if (spec.meterStyle == ThemeMeterStyle.HALO_ARC) {
                        drawRoundRect(
                            color = color.copy(alpha = 0.28f),
                            topLeft = Offset(0f, top - 2.dp.toPx()),
                            size = Size(fillW, barH + 4.dp.toPx()),
                            cornerRadius = CornerRadius(barH, barH),
                        )
                    }
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(color.copy(alpha = 0.85f), color)),
                        topLeft = Offset(0f, top),
                        size = Size(fillW, barH),
                        cornerRadius = corner,
                    )
                }
            }
        }
    }
}

/**
 * Tactile horizontal section header pairing an eyebrow label, title, and optional right badge/action.
 */
@Composable
fun ThemeSectionTitle(
    eyebrow: String?,
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (!eyebrow.isNullOrBlank()) {
                ThemeEyebrowLabel(text = eyebrow)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Decorative subtle miniature sparkline used inside hero telemetry cards.
 */
@Composable
fun MiniTelemetrySparkline(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.height(26.dp)) {
        if (values.size < 2) {
            val midY = size.height / 2f
            drawLine(
                color = color.copy(alpha = 0.4f),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            return@Canvas
        }
        val maxV = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        val stepX = size.width / (values.size - 1)
        val path = androidx.compose.ui.graphics.Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val normalized = (v / maxV).coerceIn(0f, 1f)
            val y = size.height - (normalized * (size.height - 6.dp.toPx())) - 3.dp.toPx()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
        )
        val lastVal = (values.last() / maxV).coerceIn(0f, 1f)
        val lastY = size.height - (lastVal * (size.height - 6.dp.toPx())) - 3.dp.toPx()
        drawCircle(
            color = color,
            radius = 3.2.dp.toPx(),
            center = Offset(size.width, lastY),
        )
    }
}
