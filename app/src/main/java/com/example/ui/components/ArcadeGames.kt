package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TelemetryMonoFamily
import com.example.util.HolidayChime
import com.example.util.HolidaySoundEngine
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Mini-game 1: Orbit Gate
 * Tap precisely as the orbiting spark enters the calm gate arc to earn Calm Coins.
 */
@Composable
fun OrbitGateGame(
    onEarnCoins: (Int) -> Unit,
) {
    var running by remember { mutableStateOf(false) }
    var angle by remember { mutableStateOf(0f) }
    var gateStart by remember { mutableStateOf(30f) }
    var score by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf("Tap the ring when the dot enters the highlighted gate.") }

    LaunchedEffect(running, score) {
        while (running) {
            delay(16L)
            val speed = 2.6f + (score * 0.25f).coerceAtMost(3.5f)
            angle = (angle + speed) % 360f
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Score: $score",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = TelemetryMonoFamily),
                color = primary,
            )
            Text(
                text = "Tries left: ${(3 - misses).coerceAtLeast(0)}",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = TelemetryMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, outline),
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .pointerInput(running, angle, gateStart) {
                    detectTapGestures {
                        if (!running) {
                            running = true
                            misses = 0
                            score = 0
                            feedback = "Catch the gate!"
                            return@detectTapGestures
                        }
                        val diff = abs(((angle - (gateStart + 25f) + 540f) % 360f) - 180f)
                        if (diff <= 30f) {
                            score++
                            gateStart = Random.nextInt(0, 310).toFloat()
                            HolidaySoundEngine.play(HolidayChime.GAME_COIN)
                            if (score % 3 == 0) {
                                onEarnCoins(3)
                                feedback = "Clean gate! +3 ★"
                            } else {
                                onEarnCoins(1)
                                feedback = "Nice catch! +1 ★"
                            }
                        } else {
                            misses++
                            if (misses >= 3) {
                                running = false
                                feedback = "Round ended ($score hits). Tap to play again!"
                            } else {
                                feedback = "Slightly off — wait for the gate."
                            }
                        }
                    }
                }
                .testTag("arcade_orbit_canvas"),
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.34f
                drawCircle(
                    color = outline,
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 14f),
                )
                drawArc(
                    color = tertiary,
                    startAngle = gateStart,
                    sweepAngle = 50f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                    style = Stroke(width = 18f),
                )
                val rad = angle * PI.toFloat() / 180f
                val dotX = cx + cos(rad) * r
                val dotY = cy + sin(rad) * r
                drawCircle(color = primary, radius = 15f, center = Offset(dotX, dotY))
            }
        }

        Text(
            text = feedback,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = {
                running = !running
                if (running) {
                    misses = 0
                    score = 0
                    feedback = "Tap the ring when the dot enters the highlighted gate."
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("orbit_start_button"),
        ) {
            Text(if (running) "Pause Orbit" else "Start Orbit Gate")
        }
    }
}

/**
 * Mini-game 2: Blink Path
 * Watch the glowing tile pattern and repeat it from memory for Calm Coins.
 */
@Composable
fun BlinkPathGame(
    onEarnCoins: (Int) -> Unit,
) {
    val sequence = remember { mutableStateListOf<Int>() }
    var playerIdx by remember { mutableIntStateOf(0) }
    var activeTile by remember { mutableIntStateOf(-1) }
    var showingSequence by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Tap Start to memorize a calm 3-tile sequence.") }

    fun startNewGame() {
        sequence.clear()
        repeat(3) { sequence.add(Random.nextInt(0, 9)) }
        round = 1
        playerIdx = 0
        showingSequence = true
        status = "Watch closely…"
    }

    LaunchedEffect(showingSequence, round) {
        if (!showingSequence) return@LaunchedEffect
        delay(300L)
        for (idx in sequence) {
            activeTile = idx
            HolidaySoundEngine.play(HolidayChime.TAB_SOFT)
            delay(420L)
            activeTile = -1
            delay(180L)
        }
        showingSequence = false
        status = "Your turn (${sequence.size} steps)"
    }

    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Round: $round",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = TelemetryMonoFamily),
                color = primary,
            )
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        val lit = activeTile == id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (lit) primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (lit) primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !showingSequence && sequence.isNotEmpty()) {
                                    if (sequence[playerIdx] == id) {
                                        HolidaySoundEngine.play(HolidayChime.TAB_SOFT)
                                        playerIdx++
                                        if (playerIdx >= sequence.size) {
                                            HolidaySoundEngine.play(HolidayChime.GAME_WIN)
                                            onEarnCoins(2)
                                            round++
                                            sequence.add(Random.nextInt(0, 9))
                                            playerIdx = 0
                                            showingSequence = true
                                            status = "Round cleared! +2 ★"
                                        }
                                    } else {
                                        status = "Missed step — tap Start to try again."
                                        sequence.clear()
                                    }
                                }
                                .testTag("blink_tile_$id"),
                        ) {}
                    }
                }
            }
        }

        FilledTonalButton(
            onClick = { startNewGame() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("blink_start_button"),
        ) {
            Text(if (sequence.isEmpty()) "Start Blink Path" else "Restart Round")
        }
    }
}

/**
 * Mini-game 3: Hue Flow
 * Tap the 2x2 color tiles to balance them all to the same calm hue.
 */
@Composable
fun HueFlowGame(
    onEarnCoins: (Int) -> Unit,
) {
    val palette = listOf(
        Color(0xFF0284C7),
        Color(0xFF0D9488),
        Color(0xFF7C3AED),
    )
    var board by remember { mutableStateOf(listOf(0, 1, 2, 1, 0, 2)) }
    var moves by remember { mutableIntStateOf(0) }
    var solved by remember { mutableStateOf(false) }

    fun resetBoard() {
        board = List(6) { Random.nextInt(0, palette.size) }.let { list ->
            if (list.distinct().size == 1) listOf(0, 1, 2, 0, 1, 2) else list
        }
        moves = 0
        solved = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Match all 6 tiles to 1 hue",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = "Moves: $moves",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = TelemetryMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in 0 until 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (col in 0 until 3) {
                        val idx = row * 3 + col
                        val color = palette[board[idx] % palette.size]
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = color,
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !solved) {
                                    val next = board.toMutableList()
                                    next[idx] = (next[idx] + 1) % palette.size
                                    board = next
                                    moves++
                                    HolidaySoundEngine.play(HolidayChime.TAB_SOFT)
                                    if (next.distinct().size == 1) {
                                        solved = true
                                        HolidaySoundEngine.play(HolidayChime.GAME_WIN)
                                        onEarnCoins(3)
                                    }
                                }
                                .testTag("hue_tile_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.6f)),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (solved) {
            Text(
                text = "Balanced in $moves moves! +3 ★ earned.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        OutlinedButton(
            onClick = { resetBoard() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("hue_shuffle_button"),
        ) {
            Text(if (solved) "Play Again" else "Shuffle Tiles")
        }
    }
}
