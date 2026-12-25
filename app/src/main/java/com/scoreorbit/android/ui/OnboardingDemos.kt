package com.scoreorbit.android.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scoreorbit.android.ui.theme.ScoreOrbitColors
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Animated walkthrough demos for the onboarding tour. Each demo loops a
 * single action in slow motion with a glowing ring where the finger goes,
 * so the page shows the gesture instead of only describing it.
 */

/** Loops 0f..1f over [periodMs], forever. Restarts when [key] changes. */
@Composable
private fun loopProgress(periodMs: Int, key: Any? = Unit): Float {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        while (true) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(periodMs, easing = LinearEasing))
        }
    }
    return progress.value
}

/** Gentle scale pulse for the finger ring. */
@Composable
private fun rememberPulse(): Float {
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulse",
    )
    return pulse
}

private fun smooth(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun playerColor(index: Int): Color = Color(ScoreOrbitColors.PlayerColors[index])

private fun androidx.compose.ui.graphics.drawscope.DrawScope.textCenter(
    tm: TextMeasurer,
    text: String,
    center: Offset,
    style: TextStyle,
) {
    val layout = tm.measure(text, style)
    drawText(
        layout,
        topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f),
    )
}

/** Draws a rounded score pill and returns its width in px. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPill(
    tm: TextMeasurer,
    text: String,
    center: Offset,
    container: Color,
    textColor: Color,
): Float {
    val padH = 14.dp.toPx()
    val padV = 6.dp.toPx()
    val layout = tm.measure(
        text,
        TextStyle(color = textColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    )
    val w = layout.size.width + padH * 2
    val h = layout.size.height + padV * 2
    drawRoundRect(
        color = container,
        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f, h / 2f),
    )
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
    return w
}

/** A soft ring that marks where the finger touches and drags. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.fingerRing(
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float,
) {
    if (alpha <= 0.01f) return
    drawCircle(color = color.copy(alpha = 0.22f * alpha), radius = radius, center = center)
    drawCircle(
        color = color.copy(alpha = 0.9f * alpha),
        radius = radius,
        center = center,
        style = Stroke(width = 2.5.dp.toPx()),
    )
}

// ---------------------------------------------------------------------------
// 1. Spin to score
// ---------------------------------------------------------------------------

/**
 * A finger rings player one's dot and drags it one full turn around the
 * track. The score counts up in real time as the dot moves, reaches
 * [points] at the end of the turn, then the finger lets go: the dot springs
 * back and the points stay locked in.
 */
@Composable
fun SpinDemo(points: Int, modifier: Modifier = Modifier) {
    val theme = MaterialTheme.colorScheme
    val tm = rememberTextMeasurer()
    val p = loopProgress(5800)
    val pulse = rememberPulse()
    val playerA = playerColor(0)
    val playerB = playerColor(2)
    val primary = theme.primary
    val surfaceContainer = theme.surfaceContainer
    val onSurface = theme.onSurface
    val onSurfaceVariant = theme.onSurfaceVariant
    val density = LocalDensity.current
    val dotR = with(density) { 18.dp.toPx() }
    val ringR = with(density) { 62.dp.toPx() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.5f
        val track = 30.dp.toPx()
        val dragStart = 0.08f
        val dragEnd = 0.58f
        val settleEnd = 0.86f
        val startAngle = -90f

        val dragT = ((p - dragStart) / (dragEnd - dragStart)).coerceIn(0f, 1f)
        val dragE = smooth(dragT)
        val angleA = if (p < dragEnd) {
            startAngle + 360f * dragE
        } else {
            val t = ((p - dragEnd) / (settleEnd - dragEnd)).coerceIn(0f, 1f)
            // Spring back: returns to the start with a small overshoot.
            val spring = 1f - (exp(-5f * t) * cos(8f * t))
            startAngle + 360f * (1f - spring)
        }

        fun onRing(angleDeg: Float, radius: Float): Offset {
            val a = Math.toRadians(angleDeg.toDouble())
            return Offset(
                cx + radius * cos(a).toFloat(),
                cy + radius * sin(a).toFloat(),
            )
        }

        // The track.
        drawCircle(
            color = onSurfaceVariant.copy(alpha = 0.22f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = track),
        )

        // The work in progress: arc swept by the finger.
        if (p >= dragStart && p < settleEnd) {
            val sweep = if (p < dragEnd) 360f * dragE else 360f
            if (sweep > 1f) {
                drawArc(
                    color = primary.copy(alpha = 0.8f),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(cx - ringR, cy - ringR),
                    size = Size(ringR * 2f, ringR * 2f),
                    style = Stroke(width = track * 0.42f, cap = StrokeCap.Round),
                )
            }
        }

        // Player dots riding the track.
        drawCircle(color = playerB, radius = dotR, center = onRing(90f, ringR))
        val dotACenter = onRing(angleA, ringR)
        drawCircle(color = playerA, radius = dotR, center = dotACenter)

        // Finger ring: visible from the press until the dot settles.
        if (p < settleEnd) {
            val alpha = ((settleEnd - p) / 0.10f).coerceIn(0f, 1f)
            fingerRing(dotACenter, dotR * 1.75f * pulse, primary, alpha)
        }

        // Score pills above and below the ring. Player one's score counts up
        // in real time while the drag is in progress.
        val scored = p >= dragEnd
        val scoreA = when {
            scored -> points
            p <= dragStart -> 0
            else -> (points * dragE).roundToInt()
        }
        val pillY = ringR + dotR + 20.dp.toPx()
        val pillTop = Offset(cx, cy - pillY)
        drawPill(tm, "You   $scoreA", pillTop, surfaceContainer, onSurface)
        drawPill(tm, "Sam   0", Offset(cx, cy + pillY), surfaceContainer, onSurface)

        // "+points" pop when the turn completes.
        if (scored) {
            val pop = ((p - dragEnd) / 0.30f).coerceIn(0f, 1f)
            val alpha = 1f - pop
            if (alpha > 0f) {
                val popY = cy - pillY - 20.dp.toPx()
                textCenter(
                    tm,
                    "+$points",
                    Offset(cx, lerp(popY, popY - 10.dp.toPx(), pop)),
                    TextStyle(
                        color = primary.copy(alpha = alpha),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 2. Teams
// ---------------------------------------------------------------------------

private data class DemoChip(
    val name: String,
    val color: Color,
    val points: Int,
)

/**
 * Teams of two, each dot with its own score. A finger drags Tomas from the
 * blue area into the red area; the team totals update on the drop.
 */
@Composable
fun TeamsDemo(modifier: Modifier = Modifier) {
    val theme = MaterialTheme.colorScheme
    val tm = rememberTextMeasurer()
    val p = loopProgress(6400)
    val pulse = rememberPulse()
    val surfaceContainer = theme.surfaceContainer
    val onSurface = theme.onSurface
    val onSurfaceVariant = theme.onSurfaceVariant
    val primary = theme.primary

    val redTeam = playerColor(0)
    val blueTeam = playerColor(2)

    val joey = DemoChip("Joey", playerColor(0), 10)
    val sofia = DemoChip("Sofia", playerColor(1), 20)
    val tomas = DemoChip("Tomas", playerColor(2), 10)
    val ana = DemoChip("Ana", playerColor(3), 20)

    // Fade out briefly at the end of each loop before it restarts.
    val fade = if (p > 0.95f) 1f - (p - 0.95f) / 0.05f else 1f

    Canvas(modifier = modifier.alpha(fade)) {
        val w = size.width
        val h = size.height
        val pad = 10.dp.toPx()
        val gap = 10.dp.toPx()
        val zoneH = (h - pad * 2 - gap) / 2f
        val topT = pad
        val topB = pad + zoneH
        val botT = topB + gap
        val left = pad
        val right = w - pad
        val zoneW = right - left
        val corner = CornerRadius(20.dp.toPx(), 20.dp.toPx())

        val dragStart = 0.16f
        val drop = 0.46f
        val fingerEnd = 0.58f
        val dragT = ((p - dragStart) / (drop - dragStart)).coerceIn(0f, 1f)
        val dragE = smooth(dragT)

        // Team zones.
        drawRoundRect(
            color = redTeam.copy(alpha = 0.16f),
            topLeft = Offset(left, topT),
            size = Size(zoneW, zoneH),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = redTeam.copy(alpha = 0.55f),
            topLeft = Offset(left, topT),
            size = Size(zoneW, zoneH),
            cornerRadius = corner,
            style = Stroke(width = 1.5.dp.toPx()),
        )
        drawRoundRect(
            color = blueTeam.copy(alpha = 0.16f),
            topLeft = Offset(left, botT),
            size = Size(zoneW, zoneH),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = blueTeam.copy(alpha = 0.55f),
            topLeft = Offset(left, botT),
            size = Size(zoneW, zoneH),
            cornerRadius = corner,
            style = Stroke(width = 1.5.dp.toPx()),
        )

        // Team totals change when Tomas lands on the red team: red gains his
        // 10 points and blue loses them. The numbers roll and pop.
        val totalE = smooth(((p - drop) / 0.14f).coerceIn(0f, 1f))
        val redTotal = (30f + 10f * totalE).roundToInt()
        val blueTotal = (30f - 10f * totalE).roundToInt()
        val popT = if (p >= drop) ((p - drop) / 0.30f).coerceIn(0f, 1f) else 1f
        val popScale = 1f + 0.16f * (1f - popT)
        val labelStyle = TextStyle(fontSize = (13f * popScale).sp, fontWeight = FontWeight.SemiBold)
        val redLabel = tm.measure("Red   $redTotal", labelStyle.copy(color = redTeam))
        val blueLabel = tm.measure("Blue   $blueTotal", labelStyle.copy(color = blueTeam))
        drawText(
            redLabel,
            topLeft = Offset(left + zoneW * 0.5f - redLabel.size.width / 2f, topT + 8.dp.toPx()),
        )
        drawText(
            blueLabel,
            topLeft = Offset(left + zoneW * 0.5f - blueLabel.size.width / 2f, botT + 8.dp.toPx()),
        )

        fun slotX(i: Int): Float = left + zoneW * listOf(0.2f, 0.5f, 0.8f)[i]
        val topY = topT + zoneH * 0.64f
        val botY = botT + zoneH * 0.64f

        // Each chip shows the player's name and their own score.
        fun drawChip(center: Offset, chip: DemoChip) {
            val nameLayout = tm.measure(
                chip.name,
                TextStyle(color = onSurface, fontSize = 11.sp, fontWeight = FontWeight.Medium),
            )
            val scoreLayout = tm.measure(
                "${chip.points}",
                TextStyle(color = onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
            val chipH = 26.dp.toPx()
            val dotR = 5.dp.toPx()
            val padL = 8.dp.toPx()
            val gap = 5.dp.toPx()
            val chipW = padL + dotR * 2f + gap + nameLayout.size.width + gap + scoreLayout.size.width + padL
            val topLeft = Offset(center.x - chipW / 2f, center.y - chipH / 2f)
            drawRoundRect(
                color = surfaceContainer,
                topLeft = topLeft,
                size = Size(chipW, chipH),
                cornerRadius = CornerRadius(chipH / 2f, chipH / 2f),
            )
            drawRoundRect(
                color = onSurfaceVariant.copy(alpha = 0.18f),
                topLeft = topLeft,
                size = Size(chipW, chipH),
                cornerRadius = CornerRadius(chipH / 2f, chipH / 2f),
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = chip.color,
                radius = dotR,
                center = Offset(topLeft.x + padL + dotR, center.y),
            )
            drawText(
                nameLayout,
                topLeft = Offset(
                    topLeft.x + padL + dotR * 2f + gap,
                    center.y - nameLayout.size.height / 2f,
                ),
            )
            drawText(
                scoreLayout,
                topLeft = Offset(
                    topLeft.x + chipW - padL - scoreLayout.size.width,
                    center.y - scoreLayout.size.height / 2f,
                ),
            )
        }

        // Static chips.
        drawChip(Offset(slotX(0), topY), joey)
        drawChip(Offset(slotX(1), topY), sofia)
        drawChip(Offset(slotX(1), botY), ana)

        // Tomas: dragged from the blue area to the third red slot.
        val from = Offset(slotX(0), botY)
        val to = Offset(slotX(2), topY)
        val tomasCenter = Offset(lerp(from.x, to.x, dragE), lerp(from.y, to.y, dragE))

        // Target slot outline while dragging.
        if (p >= dragStart && p < drop) {
            drawCircle(
                color = primary.copy(alpha = 0.6f),
                radius = 20.dp.toPx(),
                center = to,
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
                ),
            )
        }

        drawChip(tomasCenter, tomas)

        // Finger ring on Tomas until the drop settles.
        if (p >= 0.04f && p < fingerEnd) {
            val alpha = if (p < drop) 1f else ((fingerEnd - p) / (fingerEnd - drop)).coerceIn(0f, 1f)
            fingerRing(tomasCenter, 22.dp.toPx() * pulse, primary, alpha)
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Winning
// ---------------------------------------------------------------------------

private data class DemoScore(
    val name: String,
    val score: Int,
    val color: Color,
)

/**
 * Three scores on a mini leaderboard: they glide into rank order and the
 * trophy badges pop in on the top three.
 */
@Composable
fun WinningDemo(modifier: Modifier = Modifier) {
    val theme = MaterialTheme.colorScheme
    val p = loopProgress(4800)
    val pulse = rememberPulse()

    val rows = listOf(
        DemoScore("Joey", 30, playerColor(0)),
        DemoScore("Sofia", 18, playerColor(1)),
        DemoScore("Tomas", 37, playerColor(2)),
    )
    // Highest score wins: Tomas, Joey, Sofia.
    val targetOrder = listOf(2, 0, 1)
    val reorderE = smooth(((p - 0.25f) / 0.30f).coerceIn(0f, 1f))
    val medalE = smooth(((p - 0.56f) / 0.14f).coerceIn(0f, 1f))

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.Leaderboard,
                contentDescription = null,
                tint = theme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Leaderboard",
                style = MaterialTheme.typography.titleSmall,
                color = theme.onSurface,
            )
        }
        val rowH: Dp = 52.dp
        Box(modifier = Modifier.fillMaxWidth().height(rowH * rows.size)) {
            rows.forEachIndexed { index, row ->
                val endSlot = targetOrder.indexOf(index)
                val y = lerp(index.toFloat(), endSlot.toFloat(), reorderE)
                val medalColor = medalFor(endSlot + 1) ?: Color(0xFFFFD54F)
                Surface(
                    color = theme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowH - 6.dp)
                        .offset(y = rowH * y),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = medalColor,
                            modifier = Modifier
                                .size(26.dp)
                                .graphicsLayer {
                                    val s = (0.4f + 0.6f * medalE) * (1f + (pulse - 1f) * 0.25f)
                                    scaleX = s
                                    scaleY = s
                                    alpha = medalE
                                },
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(row.color),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            row.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = theme.onSurface,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${row.score}",
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Top-bar tools
// ---------------------------------------------------------------------------

/**
 * The three top-bar buttons, tapped in turn: History first (undo removes
 * the last score), then Timer (counts down), then Settings.
 */
@Composable
fun ToolsDemo(modifier: Modifier = Modifier) {
    val theme = MaterialTheme.colorScheme
    val p = loopProgress(24000)
    val stepF = (p * 3f).coerceAtMost(2.999f)
    val step = stepF.toInt()
    val t = (stepF - step).coerceIn(0f, 1f)
    val pulse = rememberPulse()
    val icons = listOf(Icons.Default.History, Icons.Default.Timer, Icons.Default.Settings)

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(64.dp)) {
            val slot = maxWidth / 3
            Surface(
                color = theme.surfaceContainer,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    icons.forEachIndexed { i, icon ->
                        val active = i == step
                        Box(
                            modifier = Modifier.weight(1f).height(44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) theme.primaryContainer else Color.Transparent
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = if (active) theme.onPrimaryContainer else theme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
            // Finger ring on the active icon, bumping on the "tap".
            val bump = if (t < 0.22f) 1f + 0.22f * (1f - t / 0.22f) else 1f
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = slot * (step + 0.5f) - 16.dp, y = 16.dp)
                    .size(32.dp)
                    .graphicsLayer {
                        val s = bump * pulse
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(theme.primary.copy(alpha = 0.18f))
                    .border(2.dp, theme.primary, CircleShape),
            )
        }
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(156.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            // Slow crossfade between the tools instead of a hard cut.
            Crossfade(
                targetState = step,
                animationSpec = tween(1000, easing = LinearEasing),
                label = "toolFade",
            ) { s ->
                val ts = (p * 3f - s).coerceIn(0f, 1f)
                when (s) {
                    0 -> HistoryDemo(ts)
                    1 -> TimerDemo(ts)
                    else -> SettingsDemo(ts)
                }
            }
        }
    }
}

@Composable
private fun HistoryDemo(t: Float) {
    val theme = MaterialTheme.colorScheme
    val pulse = rememberPulse()
    val gone = t >= 0.58f
    val alpha1 = when {
        gone -> 0f
        t in 0.46f..0.58f -> 1f - (t - 0.46f) / 0.12f
        else -> 1f
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(48.dp)) {
            if (alpha1 > 0f) {
                Surface(
                    color = theme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).alpha(alpha1),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            tint = theme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Joey", style = MaterialTheme.typography.titleSmall, color = theme.onSurface)
                        Spacer(Modifier.weight(1f))
                        Text("+10", style = MaterialTheme.typography.titleSmall, color = theme.primary)
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(theme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.Undo,
                                contentDescription = null,
                                tint = theme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                if (t in 0.08f..0.60f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp)
                            .size(38.dp)
                            .graphicsLayer {
                                scaleX = pulse
                                scaleY = pulse
                            }
                            .clip(CircleShape)
                            .background(theme.primary.copy(alpha = 0.18f))
                            .border(2.dp, theme.primary, CircleShape),
                    )
                }
            }
        }
        Surface(
            color = theme.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.History,
                    contentDescription = null,
                    tint = theme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text("Tomas", style = MaterialTheme.typography.titleSmall, color = theme.onSurface)
                Spacer(Modifier.weight(1f))
                Text("+5", style = MaterialTheme.typography.titleSmall, color = theme.primary)
            }
        }
        Text(
            if (gone) "Undo took the last score back." else "Tap undo to take back the last score.",
            style = MaterialTheme.typography.bodySmall,
            color = theme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TimerDemo(t: Float) {
    val theme = MaterialTheme.colorScheme
    val sec = (10f - t * 10f).coerceAtLeast(0f).toInt()
    val label = "0:${sec.toString().padStart(2, '0')}"
    val fraction = (1f - t).coerceIn(0f, 1f)
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            color = theme.surfaceContainer,
            shape = RoundedCornerShape(28.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.Timer,
                    contentDescription = null,
                    tint = theme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(label, style = MaterialTheme.typography.headlineSmall, color = theme.onSurface)
                Spacer(Modifier.width(14.dp))
                Icon(
                    Icons.Default.Pause,
                    contentDescription = null,
                    tint = theme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(theme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(theme.primary),
            )
        }
        Text(
            if (sec == 0) "Time's up! The timer rings." else "The timer counts down, then rings.",
            style = MaterialTheme.typography.bodySmall,
            color = theme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsDemo(t: Float) {
    val theme = MaterialTheme.colorScheme
    val rows = listOf("Teams: 2", "Highest score wins", "Score Goal: 50")
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEachIndexed { i, text ->
            val appear = ((t - i * 0.12f) / 0.22f).coerceIn(0f, 1f)
            Surface(
                color = theme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .graphicsLayer {
                        alpha = appear
                        translationX = (1f - smooth(appear)) * 40f
                    },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = theme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(text, style = MaterialTheme.typography.bodyMedium, color = theme.onSurface)
                }
            }
        }
        Text(
            "Teams, scoring rules and Score Goal all live here.",
            style = MaterialTheme.typography.bodySmall,
            color = theme.onSurfaceVariant,
        )
    }
}
