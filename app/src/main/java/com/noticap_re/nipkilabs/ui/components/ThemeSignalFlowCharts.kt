package com.noticap_re.nipkilabs.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.DailyStat
import com.noticap_re.nipkilabs.ui.theme.DesignTheme
import com.noticap_re.nipkilabs.ui.theme.LocalDesignTheme
import com.noticap_re.nipkilabs.ui.theme.TelemetryMonoFamily
import kotlin.math.roundToInt

/**
 * Distinct, theme-native Signal Flow graph for InsightsScreen.
 * Each of the 6 DesignThemes renders a completely different chart architecture:
 * - TACTILE_SYNTH     -> Dual-channel stepped hardware oscilloscope with LED nodes
 * - FROSTED_SANCTUARY -> Layered translucent cubic aurora area spline
 * - COZY_PIXEL        -> Warm stepped pixel-bead matrix garden
 * - NEO_EDITORIAL     -> Diverging mirror butterfly chart (Held up / Allowed down)
 * - OBSIDIAN_AMBER    -> Centered luminous streamgraph ribbon with glowing spire
 * - CLASSIC_OG        -> Modern dual-stem lollipop curve chart
 */
@Composable
fun ThemeSignalFlowChart(
    stats: List<DailyStat>,
    selectedIndex: Int,
    heldColor: Color,
    allowedColor: Color,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (stats.isEmpty()) return

    val theme = LocalDesignTheme.current
    val clampedIdx = selectedIndex.coerceIn(0, stats.lastIndex)
    val maxTotal = (stats.maxOfOrNull { it.allowed + it.held } ?: 1).coerceAtLeast(1)
    val maxSingle = (stats.maxOfOrNull { maxOf(it.allowed, it.held) } ?: 1).coerceAtLeast(1)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVar = MaterialTheme.colorScheme.onSurfaceVariant
    val revealProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessVeryLow,
        ),
        label = "signal_flow_reveal",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .pointerInput(stats.size) {
                    detectHorizontalDragGestures { change, _ ->
                        val slot = ((change.position.x / size.width.coerceAtLeast(1)) * stats.size)
                            .toInt()
                            .coerceIn(0, stats.lastIndex)
                        if (slot != clampedIdx) onSelectIndex(slot)
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val topPad = 14.dp.toPx()
                val bottomPad = 14.dp.toPx()
                val plotH = (h - topPad - bottomPad).coerceAtLeast(24f)
                val count = stats.size
                val slotW = w / count
                fun cx(i: Int): Float = i * slotW + slotW / 2f

                when (theme) {
                    DesignTheme.TACTILE_SYNTH -> {
                        // Subtle hardware rack horizontal grid & vertical ticks
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        for (g in 0..3) {
                            val gy = topPad + (plotH * g / 3f)
                            drawLine(
                                color = gridColor.copy(alpha = if (g == 3) 0.7f else 0.4f),
                                start = Offset(0f, gy),
                                end = Offset(w, gy),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = if (g == 3) null else dash,
                            )
                        }
                        for (i in 0 until count) {
                            val x = cx(i)
                            drawLine(
                                color = if (i == clampedIdx) primaryColor.copy(alpha = 0.65f) else gridColor.copy(alpha = 0.25f),
                                start = Offset(x, topPad),
                                end = Offset(x, h - bottomPad),
                                strokeWidth = if (i == clampedIdx) 1.5.dp.toPx() else 1.dp.toPx(),
                                pathEffect = if (i == clampedIdx) null else dash,
                            )
                        }

                        // Build stepped digital oscilloscope paths for Held & Allowed
                        val heldPts = stats.mapIndexed { i, d ->
                            val v = (d.held.toFloat() / maxSingle) * plotH * revealProgress
                            Offset(cx(i), h - bottomPad - v)
                        }
                        val allowPts = stats.mapIndexed { i, d ->
                            val v = (d.allowed.toFloat() / maxSingle) * plotH * revealProgress
                            Offset(cx(i), h - bottomPad - v)
                        }

                        // Stepped Held area wash
                        val heldStepPath = buildSteppedPath(heldPts, closedToY = null)
                        val heldFillPath = buildSteppedPath(heldPts, closedToY = h - bottomPad)
                        drawPath(
                            path = heldFillPath,
                            brush = Brush.verticalGradient(
                                listOf(heldColor.copy(alpha = 0.26f), Color.Transparent),
                                startY = topPad,
                                endY = h - bottomPad,
                            ),
                        )
                        drawPath(
                            path = heldStepPath,
                            color = heldColor,
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Square),
                        )

                        // Stepped Allowed trace
                        val allowStepPath = buildSteppedPath(allowPts, closedToY = null)
                        val allowFillPath = buildSteppedPath(allowPts, closedToY = h - bottomPad)
                        drawPath(
                            path = allowFillPath,
                            brush = Brush.verticalGradient(
                                listOf(allowedColor.copy(alpha = 0.22f), Color.Transparent),
                                startY = topPad,
                                endY = h - bottomPad,
                            ),
                        )
                        drawPath(
                            path = allowStepPath,
                            color = allowedColor,
                            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Square),
                        )

                        // Glowing LED vertex nodes
                        heldPts.forEachIndexed { i, pt ->
                            val sel = i == clampedIdx
                            if (sel) drawCircle(heldColor.copy(alpha = 0.30f), 9.dp.toPx(), pt)
                            drawCircle(heldColor, if (sel) 4.5.dp.toPx() else 2.8.dp.toPx(), pt)
                        }
                        allowPts.forEachIndexed { i, pt ->
                            val sel = i == clampedIdx
                            if (sel) drawCircle(allowedColor.copy(alpha = 0.30f), 9.dp.toPx(), pt)
                            drawCircle(allowedColor, if (sel) 4.5.dp.toPx() else 2.8.dp.toPx(), pt)
                        }
                    }

                    DesignTheme.FROSTED_SANCTUARY -> {
                        val baselineY = h - bottomPad
                        // Soft horizontal mist lines
                        for (g in 1..2) {
                            val gy = topPad + plotH * g / 3f
                            drawLine(
                                color = gridColor.copy(alpha = 0.22f),
                                start = Offset(0f, gy),
                                end = Offset(w, gy),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        // Highlight frosted lane behind selected day
                        val selX = cx(clampedIdx)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(primaryColor.copy(alpha = 0.18f), Color.Transparent),
                            ),
                            topLeft = Offset(selX - slotW * 0.42f, 2.dp.toPx()),
                            size = Size(slotW * 0.84f, h - 4.dp.toPx()),
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        )

                        val heldPts = stats.mapIndexed { i, d ->
                            val v = (d.held.toFloat() / maxSingle) * plotH * revealProgress
                            Offset(cx(i), baselineY - v)
                        }
                        val allowPts = stats.mapIndexed { i, d ->
                            val v = (d.allowed.toFloat() / maxSingle) * plotH * revealProgress
                            Offset(cx(i), baselineY - v)
                        }

                        val heldLine = buildSmoothSplinePath(heldPts, closedToY = null)
                        val heldArea = buildSmoothSplinePath(heldPts, closedToY = baselineY)
                        drawPath(
                            path = heldArea,
                            brush = Brush.verticalGradient(
                                listOf(heldColor.copy(alpha = 0.38f), heldColor.copy(alpha = 0.02f)),
                                startY = topPad,
                                endY = baselineY,
                            ),
                        )
                        drawPath(
                            path = heldLine,
                            color = heldColor,
                            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
                        )

                        val allowLine = buildSmoothSplinePath(allowPts, closedToY = null)
                        val allowArea = buildSmoothSplinePath(allowPts, closedToY = baselineY)
                        drawPath(
                            path = allowArea,
                            brush = Brush.verticalGradient(
                                listOf(allowedColor.copy(alpha = 0.34f), allowedColor.copy(alpha = 0.02f)),
                                startY = topPad,
                                endY = baselineY,
                            ),
                        )
                        drawPath(
                            path = allowLine,
                            color = allowedColor,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                        )

                        // Soft beacon dots on active day
                        val hPt = heldPts[clampedIdx]
                        val aPt = allowPts[clampedIdx]
                        drawCircle(heldColor.copy(alpha = 0.25f), 11.dp.toPx(), hPt)
                        drawCircle(Color.White, 5.dp.toPx(), hPt)
                        drawCircle(heldColor, 3.2.dp.toPx(), hPt)
                        drawCircle(allowedColor.copy(alpha = 0.25f), 11.dp.toPx(), aPt)
                        drawCircle(Color.White, 5.dp.toPx(), aPt)
                        drawCircle(allowedColor, 3.2.dp.toPx(), aPt)
                    }

                    DesignTheme.COZY_PIXEL -> {
                        val baselineY = h - bottomPad
                        val maxRows = 10
                        val gap = 3.dp.toPx()
                        val beadSize = minOf(
                            ((plotH - gap * (maxRows - 1)) / maxRows),
                            (slotW * 0.42f),
                        ).coerceAtLeast(6.dp.toPx())

                        // Baseline ground bar
                        drawRect(
                            color = gridColor.copy(alpha = 0.65f),
                            topLeft = Offset(0f, baselineY + 2.dp.toPx()),
                            size = Size(w, 3.dp.toPx()),
                        )

                        stats.forEachIndexed { i, d ->
                            val x = cx(i)
                            val sel = i == clampedIdx
                            if (sel) {
                                drawRoundRect(
                                    color = surfaceHigh.copy(alpha = 0.72f),
                                    topLeft = Offset(x - slotW * 0.44f, 4.dp.toPx()),
                                    size = Size(slotW * 0.88f, h - 6.dp.toPx()),
                                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                                )
                            }
                            val allowBricks = ((d.allowed.toFloat() / maxSingle) * (maxRows * 0.7f) * revealProgress).roundToInt()
                                .coerceIn(if (d.allowed > 0) 1 else 0, maxRows)
                            val heldBricks = ((d.held.toFloat() / maxSingle) * maxRows * revealProgress).roundToInt()
                                .coerceIn(if (d.held > 0) 1 else 0, maxRows)

                            // Twin pixel-garden columns: Held left, Allow right
                            val colGap = 2.5.dp.toPx()
                            val heldLeft = x - beadSize - colGap / 2f
                            val allowLeft = x + colGap / 2f
                            for (r in 0 until maxRows) {
                                val y = baselineY - (r + 1) * beadSize - r * gap
                                if (r < heldBricks) {
                                    drawRoundRect(
                                        color = heldColor.copy(alpha = if (sel) 1f else 0.78f),
                                        topLeft = Offset(heldLeft, y),
                                        size = Size(beadSize, beadSize),
                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                    )
                                } else {
                                    drawRoundRect(
                                        color = gridColor.copy(alpha = 0.14f),
                                        topLeft = Offset(heldLeft, y),
                                        size = Size(beadSize, beadSize),
                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                    )
                                }
                                if (r < allowBricks) {
                                    drawRoundRect(
                                        color = allowedColor.copy(alpha = if (sel) 1f else 0.78f),
                                        topLeft = Offset(allowLeft, y),
                                        size = Size(beadSize, beadSize),
                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                    )
                                } else {
                                    drawRoundRect(
                                        color = gridColor.copy(alpha = 0.14f),
                                        topLeft = Offset(allowLeft, y),
                                        size = Size(beadSize, beadSize),
                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                    )
                                }
                            }
                        }
                    }

                    DesignTheme.NEO_EDITORIAL -> {
                        // Diverging Mirror Butterfly Chart: Held shoots UP, Allowed shoots DOWN
                        val centerY = topPad + plotH / 2f
                        val halfH = plotH / 2f - 4.dp.toPx()

                        // Sharp outer hairline frame rules
                        drawLine(gridColor.copy(alpha = 0.35f), Offset(0f, topPad), Offset(w, topPad), 1.dp.toPx())
                        drawLine(gridColor.copy(alpha = 0.35f), Offset(0f, h - bottomPad), Offset(w, h - bottomPad), 1.dp.toPx())
                        // Strong ink datum axis
                        drawLine(onSurface.copy(alpha = 0.85f), Offset(0f, centerY), Offset(w, centerY), 2.dp.toPx())

                        stats.forEachIndexed { i, d ->
                            val sel = i == clampedIdx
                            val x = cx(i)
                            val barW = (slotW * 0.56f).coerceAtLeast(10.dp.toPx())
                            val left = x - barW / 2f
                            if (sel) {
                                drawRect(
                                    color = surfaceHigh.copy(alpha = 0.85f),
                                    topLeft = Offset(x - slotW * 0.44f, topPad),
                                    size = Size(slotW * 0.88f, plotH),
                                )
                            }
                            val heldH = ((d.held.toFloat() / maxSingle) * halfH * revealProgress).coerceAtLeast(if (d.held > 0) 4f else 0f)
                            val allowH = ((d.allowed.toFloat() / maxSingle) * halfH * revealProgress).coerceAtLeast(if (d.allowed > 0) 4f else 0f)

                            if (heldH > 0f) {
                                drawRect(
                                    color = heldColor.copy(alpha = if (sel) 1f else 0.72f),
                                    topLeft = Offset(left, centerY - heldH),
                                    size = Size(barW, heldH - 1.dp.toPx()),
                                )
                            }
                            if (allowH > 0f) {
                                drawRect(
                                    color = allowedColor.copy(alpha = if (sel) 1f else 0.72f),
                                    topLeft = Offset(left, centerY + 2.dp.toPx()),
                                    size = Size(barW, allowH),
                                )
                            }
                        }
                    }

                    DesignTheme.OBSIDIAN_AMBER -> {
                        // Centered Luminous Streamgraph Ribbon with glowing amber spire
                        val centerY = topPad + plotH / 2f
                        val halfH = plotH * 0.46f

                        // Horizon rule
                        drawLine(
                            color = primaryColor.copy(alpha = 0.25f),
                            start = Offset(0f, centerY),
                            end = Offset(w, centerY),
                            strokeWidth = 1.dp.toPx(),
                        )

                        // Ambient glow behind selected day
                        val selX = cx(clampedIdx)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(primaryColor.copy(alpha = 0.28f), Color.Transparent),
                                center = Offset(selX, centerY),
                                radius = slotW * 1.45f,
                            ),
                            radius = slotW * 1.45f,
                            center = Offset(selX, centerY),
                        )

                        val topPts = stats.mapIndexed { i, d ->
                            val r = ((d.held.toFloat() / maxSingle) * halfH * revealProgress).coerceAtLeast(5.dp.toPx())
                            Offset(cx(i), centerY - r)
                        }
                        val botPts = stats.mapIndexed { i, d ->
                            val r = ((d.allowed.toFloat() / maxSingle) * halfH * revealProgress).coerceAtLeast(5.dp.toPx())
                            Offset(cx(i), centerY + r)
                        }

                        val upperLine = buildSmoothSplinePath(topPts, closedToY = null)
                        val upperRibbon = buildSmoothSplinePath(topPts, closedToY = centerY)
                        drawPath(
                            path = upperRibbon,
                            brush = Brush.verticalGradient(
                                listOf(heldColor.copy(alpha = 0.56f), heldColor.copy(alpha = 0.14f)),
                                startY = topPad,
                                endY = centerY,
                            ),
                        )
                        drawPath(upperLine, heldColor, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))

                        val lowerLine = buildSmoothSplinePath(botPts, closedToY = null)
                        val lowerRibbon = buildSmoothSplinePath(botPts, closedToY = centerY)
                        drawPath(
                            path = lowerRibbon,
                            brush = Brush.verticalGradient(
                                listOf(allowedColor.copy(alpha = 0.14f), allowedColor.copy(alpha = 0.54f)),
                                startY = centerY,
                                endY = h - bottomPad,
                            ),
                        )
                        drawPath(lowerLine, allowedColor, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))

                        // Vertical champagne needle at selected day
                        drawLine(
                            color = primaryColor.copy(alpha = 0.8f),
                            start = Offset(selX, topPad),
                            end = Offset(selX, h - bottomPad),
                            strokeWidth = 1.5.dp.toPx(),
                        )
                        // Diamond markers
                        stats.indices.forEach { i ->
                            val sel = i == clampedIdx
                            val dr = if (sel) 5.5.dp.toPx() else 3.dp.toPx()
                            drawDiamond(topPts[i], dr, if (sel) heldColor else heldColor.copy(alpha = 0.8f))
                            drawDiamond(botPts[i], dr, if (sel) allowedColor else allowedColor.copy(alpha = 0.8f))
                        }
                    }

                    DesignTheme.CLASSIC_OG -> {
                        // Modern Dual-Stem Lollipop Curve Chart
                        val baselineY = h - bottomPad
                        for (g in 0..2) {
                            val gy = topPad + (plotH * g / 2f)
                            drawLine(
                                color = gridColor.copy(alpha = 0.35f),
                                start = Offset(0f, gy),
                                end = Offset(w, gy),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        val heldPts = stats.mapIndexed { i, d ->
                            val v = (d.held.toFloat() / maxTotal) * plotH * revealProgress
                            Offset(cx(i) - slotW * 0.14f, baselineY - v)
                        }
                        val allowPts = stats.mapIndexed { i, d ->
                            val v = (d.allowed.toFloat() / maxTotal) * plotH * revealProgress
                            Offset(cx(i) + slotW * 0.14f, baselineY - v)
                        }

                        // Connecting soft trend curves
                        drawPath(
                            path = buildSmoothSplinePath(heldPts, closedToY = null),
                            color = heldColor.copy(alpha = 0.35f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawPath(
                            path = buildSmoothSplinePath(allowPts, closedToY = null),
                            color = allowedColor.copy(alpha = 0.35f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        )

                        // Lollipop stems & ringed heads
                        stats.indices.forEach { i ->
                            val sel = i == clampedIdx
                            val hp = heldPts[i]
                            val ap = allowPts[i]
                            drawLine(
                                color = heldColor.copy(alpha = if (sel) 1f else 0.72f),
                                start = Offset(hp.x, baselineY),
                                end = hp,
                                strokeWidth = if (sel) 3.2.dp.toPx() else 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = allowedColor.copy(alpha = if (sel) 1f else 0.72f),
                                start = Offset(ap.x, baselineY),
                                end = ap,
                                strokeWidth = if (sel) 3.2.dp.toPx() else 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawCircle(heldColor, if (sel) 6.dp.toPx() else 4.2.dp.toPx(), hp)
                            drawCircle(Color.White, if (sel) 2.6.dp.toPx() else 1.8.dp.toPx(), hp)
                            drawCircle(allowedColor, if (sel) 6.dp.toPx() else 4.2.dp.toPx(), ap)
                            drawCircle(Color.White, if (sel) 2.6.dp.toPx() else 1.8.dp.toPx(), ap)
                        }
                    }
                }
            }

            // Invisible accessible tap columns spanning every day slot
            Row(modifier = Modifier.fillMaxSize()) {
                stats.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectIndex(idx) },
                            )
                            .testTag("insights_day_bar_$idx"),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Day Axis Labels Row
        Row(modifier = Modifier.fillMaxWidth()) {
            stats.forEachIndexed { idx, day ->
                val sel = idx == clampedIdx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectIndex(idx) },
                        )
                        .padding(vertical = 4.dp),
                ) {
                    Text(
                        text = day.dayLabel.take(3),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = TelemetryMonoFamily,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (sel) primaryColor else onSurfaceVar,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

fun signalFlowSubtitleFor(theme: DesignTheme): String = when (theme) {
    DesignTheme.TACTILE_SYNTH -> "STEPPED OSCILLOSCOPE"
    DesignTheme.FROSTED_SANCTUARY -> "AURORA SPLINE"
    DesignTheme.COZY_PIXEL -> "PIXEL MATRIX"
    DesignTheme.NEO_EDITORIAL -> "MIRROR BUTTERFLY"
    DesignTheme.OBSIDIAN_AMBER -> "STREAM RIBBON"
    DesignTheme.CLASSIC_OG -> "LOLLIPOP CURVE"
}

private fun buildSteppedPath(points: List<Offset>, closedToY: Float?): Path {
    val path = Path()
    if (points.isEmpty()) return path
    if (closedToY != null) {
        path.moveTo(points.first().x, closedToY)
        path.lineTo(points.first().x, points.first().y)
    } else {
        path.moveTo(points.first().x, points.first().y)
    }
    for (i in 0 until points.lastIndex) {
        val curr = points[i]
        val next = points[i + 1]
        val midX = (curr.x + next.x) / 2f
        path.lineTo(midX, curr.y)
        path.lineTo(midX, next.y)
        path.lineTo(next.x, next.y)
    }
    if (closedToY != null) {
        path.lineTo(points.last().x, closedToY)
        path.close()
    }
    return path
}

private fun buildSmoothSplinePath(points: List<Offset>, closedToY: Float?): Path {
    val path = Path()
    if (points.isEmpty()) return path
    if (closedToY != null) {
        path.moveTo(points.first().x, closedToY)
        path.lineTo(points.first().x, points.first().y)
    } else {
        path.moveTo(points.first().x, points.first().y)
    }
    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val cx = (p0.x + p1.x) / 2f
        path.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
    }
    if (closedToY != null) {
        path.lineTo(points.last().x, closedToY)
        path.close()
    }
    return path
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDiamond(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(p, color)
}
