package app.offline.player.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun FallbackCoverArt(
    style: FallbackCoverStyle,
    glyph: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    when (style) {
        FallbackCoverStyle.VINYL -> SpinningVinylCover(glyph, isPlaying, modifier)
        FallbackCoverStyle.SOUNDWAVE -> MinimalistSoundwaveCover(isPlaying, modifier)
        FallbackCoverStyle.GRADIENT -> FlowingGradientCover(glyph, isPlaying, modifier)
    }
}

@Composable
private fun SpinningVinylCover(glyph: String, isPlaying: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val darkUi = colors.background.luminance() < 0.5f
    val disc = if (darkUi) Color(0xFF0C0C0E) else Color(0xFF161618)
    val groove = Color.White.copy(alpha = if (darkUi) 0.10f else 0.08f)
    val rim = Color.White.copy(alpha = 0.16f)
    val sheen = Color.White.copy(alpha = if (darkUi) 0.16f else 0.22f)
    val label = colors.primary
    val onLabel = colors.onPrimary
    val spindle = if (darkUi) Color(0xFF1A1A1C) else Color(0xFF101012)

    var angle by remember { mutableFloatStateOf(0f) }
    var speed by remember { mutableFloatStateOf(0f) }
    val targetSpeed = if (isPlaying) VINYL_DEGREES_PER_SECOND else 0f
    LaunchedEffect(isPlaying) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    val delta = targetSpeed - speed
                    val step = VINYL_ACCEL * dt
                    speed = when {
                        kotlin.math.abs(delta) <= step -> targetSpeed
                        delta > 0f -> speed + step
                        else -> speed - step
                    }
                    if (speed != 0f) {
                        angle = (angle + speed * dt) % 360f
                    }
                }
                last = now
            }
            if (!isPlaying && speed == 0f) break
        }
    }

    Canvas(modifier.fillMaxSize()) {
        val radius = min(size.width, size.height) * 0.42f
        val center = Offset(size.width / 2f, size.height / 2f)
        val discPath = Path().apply {
            addOval(
                Rect(
                    center.x - radius,
                    center.y - radius,
                    center.x + radius,
                    center.y + radius,
                ),
            )
        }
        clipPath(discPath) {
            rotate(angle, center) {
                drawCircle(disc, radius, center)
                val inner = radius * 0.36f
                val outer = radius * 0.96f
                val grooves = 22
                for (i in 0..grooves) {
                    val r = inner + (outer - inner) * (i / grooves.toFloat())
                    drawCircle(
                        color = groove,
                        radius = r,
                        center = center,
                        style = Stroke(width = if (i % 4 == 0) 1.6f else 1.0f),
                    )
                }
                drawCircle(rim, radius, center, style = Stroke(width = 3.2f))
                drawCircle(label, radius * 0.30f, center)
                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = onLabel.toArgb()
                        textAlign = android.graphics.Paint.Align.CENTER
                        textSize = radius * 0.28f
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                    val textY = center.y - radius * 0.07f - (paint.descent() + paint.ascent()) / 2f
                    canvas.nativeCanvas.drawText(glyph, center.x, textY, paint)
                }
                drawCircle(spindle, radius * 0.048f, center)
            }
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, sheen, Color.Transparent),
                    start = Offset(center.x - radius, center.y - radius),
                    end = Offset(center.x + radius, center.y + radius),
                ),
                radius = radius,
                center = center,
            )
        }
    }
}

@Composable
private fun MinimalistSoundwaveCover(isPlaying: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val barColor = colors.primary
    val restColor = colors.primary.copy(alpha = 0.55f)
    val time = rememberPlaybackTime(isPlaying)
    val energy by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "soundwave-energy",
    )

    Canvas(modifier.fillMaxSize()) {
        val bars = 15
        val width = size.width
        val height = size.height
        val gap = width * 0.018f
        val usable = width * 0.62f
        val barWidth = ((usable - gap * (bars - 1)) / bars).coerceAtLeast(4f)
        val total = barWidth * bars + gap * (bars - 1)
        val startX = (width - total) / 2f
        val maxBar = height * 0.46f
        val rest = height * 0.08f
        for (i in 0 until bars) {
            val phase = i * 0.62f
            val slow = sin(time * 1.55f + phase * 0.7f)
            val mid = sin(time * 2.85f + phase)
            val fast = sin(time * 4.35f + phase * 1.35f)
            val wave = ((slow * 0.45f + mid * 0.35f + fast * 0.20f) + 1f) / 2f
            val envelope = 0.55f + 0.45f * sin((i / (bars - 1f)) * PI.toFloat())
            val live = rest + (maxBar - rest) * (0.18f + 0.82f * wave) * envelope
            val barHeight = rest + (live - rest) * energy
            val x = startX + i * (barWidth + gap)
            val y = (height - barHeight) / 2f
            drawRoundRect(
                color = if (energy > 0.04f) barColor else restColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
private fun FlowingGradientCover(glyph: String, isPlaying: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val time = rememberPlaybackTime(isPlaying)
    val motion by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.18f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "gradient-motion",
    )
    val primary = colors.primary
    val container = colors.primaryContainer
    val secondary = colors.secondary
    val ink = colors.onSurfaceVariant

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val minSide = min(w, h)
            drawRect(colors.surfaceVariant)
            val orbs = listOf(
                Orb(0.28f, 0.34f, 0.46f, 0.42f, 0.31f, 0.55f, primary.copy(alpha = 0.58f)),
                Orb(0.72f, 0.30f, 0.40f, 0.27f, 0.48f, 0.70f, container.copy(alpha = 0.72f)),
                Orb(0.50f, 0.70f, 0.50f, 0.36f, 0.22f, 0.62f, primary.copy(alpha = 0.40f)),
                Orb(0.22f, 0.68f, 0.34f, 0.51f, 0.39f, 0.48f, secondary.copy(alpha = 0.28f)),
            )
            orbs.forEachIndexed { index, orb ->
                val drift = 0.10f * motion
                val cx = w * (orb.x + drift * sin(time * orb.sx + index))
                val cy = h * (orb.y + drift * cos(time * orb.sy + index * 0.8f))
                val breath = 1f + 0.10f * motion * sin(time * orb.breath + index)
                val radius = minSide * orb.radius * breath
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb.color, orb.color.copy(alpha = 0f)),
                        center = Offset(cx, cy),
                        radius = radius,
                    ),
                    radius = radius,
                    center = Offset(cx, cy),
                )
            }
        }
        Text(
            text = glyph,
            color = ink.copy(alpha = 0.72f),
            fontSize = 34.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun rememberPlaybackTime(isPlaying: Boolean): Float {
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    time += ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                }
                last = now
            }
        }
    }
    return time
}

private data class Orb(
    val x: Float,
    val y: Float,
    val radius: Float,
    val sx: Float,
    val sy: Float,
    val breath: Float,
    val color: Color,
)

private const val VINYL_DEGREES_PER_SECOND = 48f
private const val VINYL_ACCEL = 90f
