package com.noticap_re.nipkilabs.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class ScallopedCookieShape(
    private val lobes: Int = 8,
    private val depthFraction: Float = 0.08f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseR = min(cx, cy) * (1f - depthFraction)
        val amp = min(cx, cy) * depthFraction
        val steps = 64
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseR + amp * cos(lobes * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

class ExpressivePillWaveShape(
    private val corners: Dp = 22.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val r = with(density) { corners.toPx() }.coerceAtMost(min(size.width, size.height) * 0.45f)
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(r, 0f)
            lineTo(w - r * 0.85f, 0f)
            cubicTo(w, 0f, w, r * 0.25f, w, r * 0.95f)
            lineTo(w, h - r)
            cubicTo(w, h, w - r * 0.2f, h, w - r, h)
            lineTo(r * 0.85f, h)
            cubicTo(0f, h, 0f, h - r * 0.25f, 0f, h - r * 0.95f)
            lineTo(0f, r)
            cubicTo(0f, 0f, r * 0.2f, 0f, r, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun ExpressiveWavyProgress(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 4.dp,
    amplitude: Dp = 2.4.dp,
    wavelength: Dp = 18.dp,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val smoothProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "wavy_progress",
    )
    val activePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp),
    ) {
        val midY = size.height / 2f
        val strokePx = strokeWidth.toPx()
        val ampPx = amplitude.toPx()
        val wlPx = wavelength.toPx().coerceAtLeast(10f)
        val activeEndX = (size.width * smoothProgress).coerceIn(0f, size.width)

        drawLine(
            color = trackColor,
            start = androidx.compose.ui.geometry.Offset(0f, midY),
            end = androidx.compose.ui.geometry.Offset(size.width, midY),
            strokeWidth = strokePx * 0.9f,
            cap = StrokeCap.Round,
        )

        if (activeEndX > 2f) {
            activePath.reset()
            val step = 4f
            var x = 0f
            while (x <= activeEndX) {
                val y = midY + sin((x / wlPx) * 2.0 * PI).toFloat() * ampPx
                if (x == 0f) activePath.moveTo(x, y) else activePath.lineTo(x, y)
                x += step
            }
            val endY = midY + sin((activeEndX / wlPx) * 2.0 * PI).toFloat() * ampPx
            activePath.lineTo(activeEndX, endY)
            drawPath(
                path = activePath,
                color = color,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun ExpressiveWavyDivider(
    color: Color,
    modifier: Modifier = Modifier,
    amplitude: Dp = 1.8.dp,
    wavelength: Dp = 20.dp,
    strokeWidth: Dp = 1.5.dp,
) {
    val path = remember { Path() }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp),
    ) {
        val midY = size.height / 2f
        path.reset()
        val ampPx = amplitude.toPx()
        val wlPx = wavelength.toPx().coerceAtLeast(10f)
        var x = 0f
        while (x <= size.width) {
            val y = midY + sin((x / wlPx) * 2.0 * PI).toFloat() * ampPx
            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
            x += 5f
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
        )
    }
}

fun Modifier.springyClickable(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "springy_scale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}
