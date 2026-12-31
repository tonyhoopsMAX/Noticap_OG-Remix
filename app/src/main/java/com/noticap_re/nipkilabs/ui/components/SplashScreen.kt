package com.noticap_re.nipkilabs.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noticap_re.nipkilabs.R
import com.noticap_re.nipkilabs.data.AmbientEffect
import com.noticap_re.nipkilabs.data.BellHat
import com.noticap_re.nipkilabs.data.DailyQuote
import com.noticap_re.nipkilabs.data.FestivalProfile
import com.noticap_re.nipkilabs.util.HolidayChime
import com.noticap_re.nipkilabs.util.HolidaySoundEngine
import com.noticap_re.nipkilabs.util.LocalAppStrings
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * NotiCap OG Animated Splash Intro Screen:
 * - Festive/everyday bell emblem wearing any equipped BellHat cosmetic (when Fun Extras enabled)
 * - Optional gentle snow / gold sparkle ambient overlay
 * - Overlapping shield crest + editorial NotiCap OG wordmark + active festival badge
 * - Staggered Daily Quote card with Live / Local provenance tag
 * - Optional synthesized music-box intro melody
 */
@Composable
fun SplashIntroScreen(
    visible: Boolean,
    equippedHat: BellHat,
    equippedAmbient: AmbientEffect,
    funExtrasEnabled: Boolean,
    introMelodyEnabled: Boolean,
    dailyQuote: DailyQuote,
    activeFestival: FestivalProfile,
    onFinished: () -> Unit,
    durationMs: Long = 2600L,
    replayKey: Int = 0,
    restartLabel: String? = null,
) {
    if (!visible) return

    val strings = LocalAppStrings.current
    var started by remember(replayKey) { mutableStateOf(false) }
    var quoteVisible by remember(replayKey) { mutableStateOf(false) }
    var dismissed by remember(replayKey) { mutableStateOf(false) }

    fun finishOnce() {
        if (!dismissed) {
            dismissed = true
            onFinished()
        }
    }

    LaunchedEffect(visible, replayKey) {
        if (!visible) return@LaunchedEffect
        started = true
        if (introMelodyEnabled && replayKey == 0) {
            HolidaySoundEngine.play(HolidayChime.INTRO_MELODY)
        }
        delay(if (restartLabel != null) 220L else 420L)
        quoteVisible = true
        delay((durationMs - if (restartLabel != null) 220L else 420L).coerceAtLeast(800L))
        finishOnce()
    }

    val iconScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "splash_icon_scale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "splash_alpha",
    )

    val inf = rememberInfiniteTransition(label = "splash_loops")
    val haloSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(20_000, easing = LinearEasing)),
        label = "halo_spin",
    )
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )
    val snowPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5500, easing = LinearEasing)),
        label = "ambient_phase",
    )

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val festivalAccent = activeFestival.accentTint

    ThemeCanvasBackdrop(
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { finishOnce() },
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("splash_screen"),
    ) {
        // Aurora backdrop & optional snow / gold sparkles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.25f, h * 0.26f),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.25f, h * 0.26f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(festivalAccent.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * 0.78f, h * 0.65f),
                    radius = w * 0.66f,
                ),
                radius = w * 0.66f,
                center = Offset(w * 0.78f, h * 0.65f),
            )

            if (funExtrasEnabled && equippedAmbient != AmbientEffect.OFF) {
                val isGold = equippedAmbient == AmbientEffect.GOLD_SPARKLES
                val particleColor = if (isGold) Color(0xFFF59E0B) else Color.White
                for (i in 0 until 26) {
                    val px = ((i * 73 + 19) % 100) / 100f * w + sin((snowPhase * 2f + i) * PI).toFloat() * 14f
                    val py = (((i * 41) / 100f + snowPhase) % 1f) * h
                    val r = if (isGold) (2.5f + (i % 3) * 1.4f) else (2f + (i % 4) * 1.2f)
                    drawCircle(
                        color = particleColor.copy(alpha = if (isGold) 0.55f else 0.42f),
                        radius = r,
                        center = Offset(px, py),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Festival badge pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, festivalAccent.copy(alpha = 0.35f)),
            ) {
                Text(
                    text = "${activeFestival.badgeLabel} · OG v0.9",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Bell Emblem with Scalloped Halo, Overlapping Shield Crest, and BellHat overlay
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(210.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val baseR = size.minDimension * 0.34f

                    // Sonar ring
                    drawCircle(
                        color = primary.copy(alpha = (1f - pulse) * 0.28f),
                        radius = baseR * (1.0f + pulse * 0.46f),
                        center = Offset(cx, cy),
                        style = Stroke(width = 3f),
                    )

                    // Calibration tick ring + subtle aura matching Tactile Synth hardware feel
                    rotate(degrees = haloSpin * 0.4f, pivot = Offset(cx, cy)) {
                        val ticks = 24
                        val rInner = baseR * 1.12f
                        val rOuter = baseR * 1.24f
                        for (i in 0 until ticks) {
                            val a = (i.toFloat() / ticks) * (2f * PI.toFloat())
                            val major = i % 6 == 0
                            val x1 = cx + cos(a) * rInner
                            val y1 = cy + sin(a) * rInner
                            val x2 = cx + cos(a) * (if (major) rOuter * 1.04f else rOuter * 0.96f)
                            val y2 = cy + sin(a) * (if (major) rOuter * 1.04f else rOuter * 0.96f)
                            drawLine(
                                color = if (major) primary.copy(alpha = 0.65f) else primary.copy(alpha = 0.24f),
                                start = Offset(x1, y1),
                                end = Offset(x2, y2),
                                strokeWidth = if (major) 3.5f else 2f,
                            )
                        }
                    }
                }

                // Matte 3D Bell Emblem Card
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 2.dp,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.5.dp, primary.copy(alpha = 0.36f)),
                    modifier = Modifier.size(126.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(R.drawable.ic_noticap_og_fg),
                            contentDescription = stringResource(R.string.splash_icon_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                // Equipped Bell Hat Cosmetic overlay (when Fun Extras enabled)
                if (funExtrasEnabled && equippedHat != BellHat.NONE) {
                    Canvas(
                        modifier = Modifier
                            .size(72.dp)
                            .offset(y = (-64).dp),
                    ) {
                        drawBellHatCosmetic(equippedHat, primary, tertiary)
                    }
                }

                // Overlapping Shield Crest
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp,
                    border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .size(42.dp)
                        .offset(x = 46.dp, y = 44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Wordmark + OG Tag
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.splash_wordmark),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "OG",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = strings.splashTagline,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (!restartLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeLedDot(color = primary, size = 7.dp, glow = true)
                        Text(
                            text = restartLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Staggered Daily Quote card
            AnimatedVisibility(
                visible = quoteVisible,
                enter = fadeIn(tween(420)),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .testTag("splash_quote_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.dailyQuoteLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = if (dailyQuote.isOnline) strings.onlineTag else strings.offlineTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "“${dailyQuote.text}”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "— ${dailyQuote.author}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = strings.splashTapContinue,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBellHatCosmetic(
    hat: BellHat,
    primary: Color,
    tertiary: Color,
) {
    val w = size.width
    val h = size.height
    when (hat) {
        BellHat.NONE -> Unit
        BellHat.SANTA_CAP -> {
            val triangle = Path().apply {
                moveTo(w * 0.16f, h * 0.76f)
                lineTo(w * 0.52f, h * 0.14f)
                lineTo(w * 0.84f, h * 0.76f)
                close()
            }
            drawPath(triangle, Color(0xFFDC2626))
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.12f, h * 0.68f),
                size = Size(w * 0.76f, h * 0.16f),
                cornerRadius = CornerRadius(12f, 12f),
            )
            drawCircle(Color.White, radius = w * 0.10f, center = Offset(w * 0.54f, h * 0.14f))
        }
        BellHat.GOLD_STAR -> {
            drawCircle(Color(0xFFF59E0B), radius = w * 0.22f, center = Offset(w * 0.5f, h * 0.52f))
            drawCircle(Color(0xFFFEF3C7), radius = w * 0.10f, center = Offset(w * 0.5f, h * 0.52f))
        }
        BellHat.PINE_WREATH -> {
            drawCircle(
                color = Color(0xFF15803D),
                radius = w * 0.28f,
                center = Offset(w * 0.5f, h * 0.62f),
                style = Stroke(width = w * 0.12f),
            )
            drawCircle(Color(0xFFEF4444), radius = w * 0.07f, center = Offset(w * 0.34f, h * 0.48f))
            drawCircle(Color(0xFFEF4444), radius = w * 0.07f, center = Offset(w * 0.66f, h * 0.48f))
        }
        BellHat.FROST_CROWN -> {
            val crown = Path().apply {
                moveTo(w * 0.16f, h * 0.76f)
                lineTo(w * 0.24f, h * 0.34f)
                lineTo(w * 0.40f, h * 0.54f)
                lineTo(w * 0.50f, h * 0.24f)
                lineTo(w * 0.60f, h * 0.54f)
                lineTo(w * 0.76f, h * 0.34f)
                lineTo(w * 0.84f, h * 0.76f)
                close()
            }
            drawPath(crown, Color(0xFF38BDF8))
            drawPath(crown, Color.White.copy(alpha = 0.7f), style = Stroke(width = 2.5f))
        }
        BellHat.NEW_YEAR_HALO -> {
            drawOval(
                color = Color(0xFFFBBF24),
                topLeft = Offset(w * 0.14f, h * 0.34f),
                size = Size(w * 0.72f, h * 0.26f),
                style = Stroke(width = w * 0.09f),
            )
            drawCircle(primary, radius = w * 0.06f, center = Offset(w * 0.22f, h * 0.32f))
            drawCircle(tertiary, radius = w * 0.06f, center = Offset(w * 0.78f, h * 0.32f))
        }
    }
}
