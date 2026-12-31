package com.noticap_re.nipkilabs.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import com.noticap_re.nipkilabs.ui.theme.LocalThemeVisualSpec
import com.noticap_re.nipkilabs.ui.theme.TelemetryMonoFamily
import com.noticap_re.nipkilabs.util.HolidayChime
import com.noticap_re.nipkilabs.util.HolidaySoundEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private data class StroopColor(
    val name: String,
    val color: Color,
)

private val stroopPalette = listOf(
    StroopColor("MINT", Color(0xFF10B981)),
    StroopColor("AMBER", Color(0xFFF59E0B)),
    StroopColor("COBALT", Color(0xFF3B82F6)),
    StroopColor("CORAL", Color(0xFFEF4444)),
)

/**
 * Attention Game 1: Stroop Focus
 * Tap the button that matches the INK COLOR of the word (not what the word reads).
 * Builds selective attention and impulse control over a 30-second sprint.
 */
@Composable
fun StroopFocusGame(
    onEarnCoins: (Int) -> Unit,
) {
    val visualSpec = LocalThemeVisualSpec.current
    val semantic = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val roundDurationMs = 30_000L
    var running by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var remainingMs by remember { mutableLongStateOf(roundDurationMs) }
    var wordIndex by remember { mutableIntStateOf(0) }
    var inkIndex by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(0) }
    var lastCoinsEarned by remember { mutableIntStateOf(0) }
    var flashState by remember { mutableIntStateOf(0) } // -1 wrong, 0 idle, 1 right

    fun nextPrompt() {
        val nextInk = Random.nextInt(stroopPalette.size)
        var nextWord = Random.nextInt(stroopPalette.size)
        // Always favor an incongruent word/ink mismatch for true focus training
        if (nextWord == nextInk && Random.nextFloat() < 0.85f) {
            nextWord = (nextInk + 1 + Random.nextInt(stroopPalette.size - 1)) % stroopPalette.size
        }
        inkIndex = nextInk
        wordIndex = nextWord
    }

    fun startRound() {
        score = 0
        streak = 0
        lastCoinsEarned = 0
        remainingMs = roundDurationMs
        finished = false
        flashState = 0
        nextPrompt()
        running = true
    }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        val startNanos = withFrameNanos { it }
        while (running) {
            val nowNanos = withFrameNanos { it }
            val elapsedMs = (nowNanos - startNanos) / 1_000_000L
            val left = (roundDurationMs - elapsedMs).coerceAtLeast(0L)
            remainingMs = left
            if (left <= 0L) {
                running = false
                finished = true
                if (score > bestScore) bestScore = score
                val coins = when {
                    score >= 30 -> 8
                    score >= 18 -> 5
                    score >= 8 -> 3
                    score >= 3 -> 2
                    else -> 0
                }
                lastCoinsEarned = coins
                if (coins > 0) {
                    HolidaySoundEngine.play(HolidayChime.GAME_WIN)
                    onEarnCoins(coins)
                }
            }
        }
    }

    val multiplier = when {
        streak >= 8 -> 3
        streak >= 4 -> 2
        else -> 1
    }

    val cardBorderColor by animateColorAsState(
        targetValue = when (flashState) {
            1 -> semantic.allowed
            -1 -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(140),
        label = "stroop_border",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SCORE $score · ×$multiplier",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = TelemetryMonoFamily),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = if (running) "${"%.1f".format(remainingMs / 1000f)}s" else "BEST $bestScore",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LinearProgressIndicator(
            progress = { (remainingMs.toFloat() / roundDurationMs.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
        )

        Surface(
            shape = RoundedCornerShape(visualSpec.cardRadius),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(if (flashState != 0) 2.dp else visualSpec.borderWidth, cardBorderColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 26.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeEyebrowLabel(
                    text = if (running) "TAP THE INK COLOR" else if (finished) "ROUND COMPLETE" else "SELECTIVE ATTENTION",
                )
                if (finished) {
                    Text(
                        text = "$score PTS",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = TelemetryMonoFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (lastCoinsEarned > 0) {
                            "Earned +$lastCoinsEarned ★ Calm Coins!"
                        } else {
                            "Score 3+ to earn Calm Coins — try again!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lastCoinsEarned > 0) semantic.allowed else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = stroopPalette[wordIndex].name,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp,
                        color = stroopPalette[inkIndex].color,
                    )
                    Text(
                        text = if (running) {
                            if (streak >= 4) "Streak $streak — locked in!" else "Ignore the text, match the ink."
                        } else {
                            "30-second sprint · tap the color of the letters."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            stroopPalette.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEachIndexed { colIdx, item ->
                        val colorIdx = rowIdx * 2 + colIdx
                        Surface(
                            shape = RoundedCornerShape(visualSpec.buttonRadius),
                            color = item.color.copy(alpha = if (running) 0.92f else 0.45f),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(visualSpec.buttonRadius))
                                .clickable(enabled = running) {
                                    if (colorIdx == inkIndex) {
                                        streak++
                                        val gain = when {
                                            streak >= 8 -> 3
                                            streak >= 4 -> 2
                                            else -> 1
                                        }
                                        score += gain
                                        flashState = 1
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        HolidaySoundEngine.play(HolidayChime.TAB_SOFT)
                                    } else {
                                        streak = 0
                                        score = (score - 1).coerceAtLeast(0)
                                        flashState = -1
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    nextPrompt()
                                    scope.launch {
                                        delay(140L)
                                        flashState = 0
                                    }
                                }
                                .testTag("stroop_btn_${item.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp,
                                    ),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { startRound() },
            shape = RoundedCornerShape(visualSpec.buttonRadius),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("stroop_start_button"),
        ) {
            Text(
                when {
                    running -> "Restart Sprint"
                    finished -> "Play Again"
                    else -> "Start 30s Focus Sprint"
                },
            )
        }
    }
}

/**
 * Attention Game 2: Schulte Grid (4×4)
 * Classic peripheral-vision & concentration drill: tap 1 through 16 in order as fast as possible.
 */
@Composable
fun SchulteGridGame(
    onEarnCoins: (Int) -> Unit,
) {
    val visualSpec = LocalThemeVisualSpec.current
    val semantic = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var numbers by remember { mutableStateOf((1..16).shuffled()) }
    var nextTarget by remember { mutableIntStateOf(1) }
    var running by remember { mutableStateOf(false) }
    var solved by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var bestMs by remember { mutableLongStateOf(0L) }
    var wrongTile by remember { mutableIntStateOf(-1) }
    var lastCoins by remember { mutableIntStateOf(0) }

    fun resetGrid(autoStart: Boolean) {
        numbers = (1..16).shuffled()
        nextTarget = 1
        elapsedMs = 0L
        solved = false
        wrongTile = -1
        lastCoins = 0
        running = autoStart
    }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        val startNanos = withFrameNanos { it }
        while (running) {
            val nowNanos = withFrameNanos { it }
            elapsedMs = (nowNanos - startNanos) / 1_000_000L
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = if (solved) "DONE!" else "FIND: $nextTarget",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = TelemetryMonoFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Text(
                text = "${"%.2f".format(elapsedMs / 1000f)}s" + if (bestMs > 0L) " · BEST ${"%.1f".format(bestMs / 1000f)}s" else "",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            numbers.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { num ->
                        val isCleared = num < nextTarget
                        val isWrong = wrongTile == num
                        val bgColor by animateColorAsState(
                            targetValue = when {
                                isWrong -> MaterialTheme.colorScheme.errorContainer
                                isCleared -> semantic.allowed.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            animationSpec = tween(120),
                            label = "schulte_cell_$num",
                        )
                        val borderColor = when {
                            isWrong -> MaterialTheme.colorScheme.error
                            isCleared -> semantic.allowed.copy(alpha = 0.5f)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bgColor,
                            border = BorderStroke(if (isWrong) 2.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !solved && !isCleared) {
                                    if (!running) running = true
                                    if (num == nextTarget) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        HolidaySoundEngine.play(HolidayChime.TAB_SOFT)
                                        if (nextTarget == 16) {
                                            nextTarget = 17
                                            running = false
                                            solved = true
                                            if (bestMs == 0L || elapsedMs < bestMs) bestMs = elapsedMs
                                            val coins = when {
                                                elapsedMs <= 16_000L -> 6
                                                elapsedMs <= 26_000L -> 4
                                                else -> 2
                                            }
                                            lastCoins = coins
                                            HolidaySoundEngine.play(HolidayChime.GAME_WIN)
                                            onEarnCoins(coins)
                                        } else {
                                            nextTarget++
                                        }
                                    } else {
                                        wrongTile = num
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        scope.launch {
                                            delay(220L)
                                            if (wrongTile == num) wrongTile = -1
                                        }
                                    }
                                }
                                .testTag("schulte_cell_$num"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$num",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = TelemetryMonoFamily,
                                        fontWeight = if (isCleared) FontWeight.Normal else FontWeight.Bold,
                                    ),
                                    color = when {
                                        isWrong -> MaterialTheme.colorScheme.onErrorContainer
                                        isCleared -> semantic.allowed
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = if (solved) {
                "Cleared 1–16 in ${"%.2f".format(elapsedMs / 1000f)}s! Earned +$lastCoins ★"
            } else {
                "Tap 1 → 16 in order. Keep your gaze near the center to spot numbers faster."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (solved) semantic.allowed else MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FilledTonalButton(
            onClick = { resetGrid(autoStart = false) },
            shape = RoundedCornerShape(visualSpec.buttonRadius),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("schulte_reset_button"),
        ) {
            Text(if (solved) "New Shuffled Grid" else "Shuffle Grid")
        }
    }
}

/**
 * Attention Game 3: Signal Echo
 * Working-memory & sustained-focus synth grid: watch the glowing LED pads and repeat the pattern.
 */
@Composable
fun SignalEchoGame(
    onEarnCoins: (Int) -> Unit,
) {
    val visualSpec = LocalThemeVisualSpec.current
    val semantic = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val sequence = remember { mutableStateListOf<Int>() }
    var playerIdx by remember { mutableIntStateOf(0) }
    var activeTile by remember { mutableIntStateOf(-1) }
    var errorTile by remember { mutableIntStateOf(-1) }
    var showingSequence by remember { mutableStateOf(false) }
    var playbackTrigger by remember { mutableIntStateOf(0) }
    var round by remember { mutableIntStateOf(0) }
    var bestRound by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(2) }
    var status by remember { mutableStateOf("Watch the LED sequence, then echo it back.") }

    fun startNewGame() {
        sequence.clear()
        repeat(3) { sequence.add(Random.nextInt(0, 9)) }
        round = 1
        lives = 2
        playerIdx = 0
        errorTile = -1
        showingSequence = true
        playbackTrigger++
        status = "Watch closely…"
    }

    LaunchedEffect(playbackTrigger) {
        if (playbackTrigger == 0 || !showingSequence) return@LaunchedEffect
        delay(320L)
        for (idx in sequence) {
            activeTile = idx
            HolidaySoundEngine.play(HolidayChime.TAB_SOFT)
            delay(380L)
            activeTile = -1
            delay(170L)
        }
        showingSequence = false
        status = "Your turn · tap ${sequence.size} pads"
    }

    val primary = MaterialTheme.colorScheme.primary
    val echoAccent = semantic.allowed

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "LVL $round · BEST $bestRound",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = TelemetryMonoFamily),
                color = primary,
            )
            Text(
                text = if (sequence.isNotEmpty()) "LIVES: ${"●".repeat(lives)}${"○".repeat((2 - lives).coerceAtLeast(0))}" else "READY",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = TelemetryMonoFamily),
                color = if (lives <= 1 && sequence.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (c in 0 until 3) {
                        val id = r * 3 + c
                        val isLit = activeTile == id
                        val isErr = errorTile == id
                        val targetColor = when {
                            isErr -> MaterialTheme.colorScheme.error
                            isLit && showingSequence -> primary
                            isLit -> echoAccent
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val bgColor by animateColorAsState(
                            targetValue = targetColor,
                            animationSpec = tween(100),
                            label = "echo_pad_$id",
                        )
                        val padScale by animateFloatAsState(
                            targetValue = if (isLit || isErr) 0.94f else 1f,
                            animationSpec = spring(stiffness = 600f),
                            label = "echo_scale_$id",
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = bgColor,
                            border = BorderStroke(
                                width = if (isLit || isErr) 2.dp else 1.dp,
                                color = when {
                                    isErr -> MaterialTheme.colorScheme.error
                                    isLit && showingSequence -> primary
                                    isLit -> echoAccent
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .scale(padScale)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !showingSequence && sequence.isNotEmpty()) {
                                    if (sequence[playerIdx] == id) {
                                        activeTile = id
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        HolidaySoundEngine.play(HolidayChime.TAB_SOFT)
                                        scope.launch {
                                            delay(150L)
                                            if (activeTile == id) activeTile = -1
                                        }
                                        playerIdx++
                                        if (playerIdx >= sequence.size) {
                                            if (round > bestRound) bestRound = round
                                            HolidaySoundEngine.play(HolidayChime.GAME_WIN)
                                            onEarnCoins(2)
                                            round++
                                            sequence.add(Random.nextInt(0, 9))
                                            playerIdx = 0
                                            showingSequence = true
                                            status = "Level cleared! +2 ★ · watch next"
                                            scope.launch {
                                                delay(350L)
                                                playbackTrigger++
                                            }
                                        }
                                    } else {
                                        errorTile = id
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        scope.launch {
                                            delay(260L)
                                            if (errorTile == id) errorTile = -1
                                        }
                                        lives--
                                        if (lives <= 0) {
                                            status = "Signal lost at level $round — tap Start to retry."
                                            sequence.clear()
                                        } else {
                                            playerIdx = 0
                                            showingSequence = true
                                            status = "Oops! 1 life left — replaying sequence…"
                                            scope.launch {
                                                delay(420L)
                                                playbackTrigger++
                                            }
                                        }
                                    }
                                }
                                .testTag("echo_pad_$id"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ThemeLedDot(
                                    color = when {
                                        isLit || isErr -> Color.White
                                        else -> MaterialTheme.colorScheme.outline
                                    },
                                    size = if (isLit) 10.dp else 6.dp,
                                    glow = isLit,
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedButton(
            onClick = { startNewGame() },
            shape = RoundedCornerShape(visualSpec.buttonRadius),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("echo_start_button"),
        ) {
            Text(if (sequence.isEmpty()) "Start Signal Echo" else "Restart Session")
        }
    }
}
