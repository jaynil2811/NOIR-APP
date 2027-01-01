package com.noir.habittracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.noir.habittracker.domain.model.SeasonEffect
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class SeasonParticle(
    val xSeed: Float,     // 0..1 normalized X start
    val yOffset: Float,   // 0..1 initial Y phase
    val speed: Float,     // cycles per second
    val size: Float,      // logical dp radius / length
    val swayAmp: Float,   // horizontal sine drift
    val swayFreq: Float,  // horizontal sine frequency
    val phase: Float,     // radians offset
    val alpha: Float,     // base opacity
    val colorIndex: Int
)

private val AutumnLeafColors = listOf(
    Color(0xFFD97736), // warm terracotta
    Color(0xFFC45B2C), // burnt rust
    Color(0xFFE5A445), // soft amber gold
    Color(0xFFB36A3E)  // deep maple
)

/**
 * Lightweight, zero-bloat seasonal weather overlay rendered on a single Compose Canvas.
 * Runs only when a season is active; completely idle (0 frame callbacks) when [season] == OFF.
 */
@Composable
fun SeasonOverlay(
    season: SeasonEffect,
    modifier: Modifier = Modifier
) {
    if (season == SeasonEffect.OFF) return

    val particles = remember(season) {
        val rng = Random(season.ordinal * 7919 + 42)
        val count = when (season) {
            SeasonEffect.WINTER -> 32
            SeasonEffect.RAIN -> 36
            SeasonEffect.AUTUMN -> 18
            SeasonEffect.SUMMER -> 22
            SeasonEffect.OFF -> 0
        }
        List(count) {
            when (season) {
                SeasonEffect.WINTER -> SeasonParticle(
                    xSeed = rng.nextFloat(),
                    yOffset = rng.nextFloat(),
                    speed = 0.045f + rng.nextFloat() * 0.065f,
                    size = 1.6f + rng.nextFloat() * 2.8f,
                    swayAmp = 10f + rng.nextFloat() * 18f,
                    swayFreq = 0.6f + rng.nextFloat() * 0.9f,
                    phase = rng.nextFloat() * (2f * PI.toFloat()),
                    alpha = 0.35f + rng.nextFloat() * 0.45f,
                    colorIndex = 0
                )

                SeasonEffect.RAIN -> SeasonParticle(
                    xSeed = rng.nextFloat(),
                    yOffset = rng.nextFloat(),
                    speed = 0.68f + rng.nextFloat() * 0.55f,
                    size = 12f + rng.nextFloat() * 14f,
                    swayAmp = 0f,
                    swayFreq = 0f,
                    phase = 0f,
                    alpha = 0.14f + rng.nextFloat() * 0.22f,
                    colorIndex = 0
                )

                SeasonEffect.AUTUMN -> SeasonParticle(
                    xSeed = rng.nextFloat(),
                    yOffset = rng.nextFloat(),
                    speed = 0.048f + rng.nextFloat() * 0.055f,
                    size = 5.5f + rng.nextFloat() * 5.0f,
                    swayAmp = 18f + rng.nextFloat() * 28f,
                    swayFreq = 0.5f + rng.nextFloat() * 0.8f,
                    phase = rng.nextFloat() * (2f * PI.toFloat()),
                    alpha = 0.45f + rng.nextFloat() * 0.38f,
                    colorIndex = rng.nextInt(AutumnLeafColors.size)
                )

                SeasonEffect.SUMMER -> SeasonParticle(
                    xSeed = rng.nextFloat(),
                    yOffset = rng.nextFloat(),
                    speed = 0.028f + rng.nextFloat() * 0.042f,
                    size = 2.0f + rng.nextFloat() * 3.8f,
                    swayAmp = 8f + rng.nextFloat() * 16f,
                    swayFreq = 0.4f + rng.nextFloat() * 0.6f,
                    phase = rng.nextFloat() * (2f * PI.toFloat()),
                    alpha = 0.16f + rng.nextFloat() * 0.28f,
                    colorIndex = 0
                )

                SeasonEffect.OFF -> SeasonParticle(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0)
            }
        }
    }

    // Drive time strictly inside Canvas draw lambda (zero tree recompositions!)
    var elapsedNanos by remember(season) { mutableLongStateOf(0L) }
    LaunchedEffect(season) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                elapsedNanos = now - start
            }
        }
    }

    val leafPath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val tSec = elapsedNanos / 1_000_000_000f

        when (season) {
            SeasonEffect.SUMMER -> {
                // Soft warm golden sun glow in upper-right corner
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x28FFD479), Color(0x0AFFB84D), Color.Transparent),
                        center = Offset(w * 0.92f, h * 0.04f),
                        radius = w * 0.72f
                    ),
                    center = Offset(w * 0.92f, h * 0.04f),
                    radius = w * 0.72f
                )
                for (p in particles) {
                    val progress = (p.yOffset + tSec * p.speed) % 1f
                    // Gently float upward
                    val y = h * (1f - progress)
                    val x = (p.xSeed * w) + sin(tSec * p.swayFreq + p.phase) * p.swayAmp.dp.toPx()
                    val r = p.size.dp.toPx()
                    val fade = sin(progress * PI).toFloat().coerceIn(0f, 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFE59E).copy(alpha = p.alpha * fade),
                                Color.Transparent
                            ),
                            center = Offset(x, y),
                            radius = r * 2.2f
                        ),
                        radius = r * 2.2f,
                        center = Offset(x, y)
                    )
                }
            }

            SeasonEffect.WINTER -> {
                // Subtle cool frosted top ambient mist
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color(0x14DCEEFF),
                        0.28f to Color.Transparent
                    ),
                    size = Size(w, h * 0.35f)
                )
                for (p in particles) {
                    val progress = (p.yOffset + tSec * p.speed) % 1f
                    val y = -16f + progress * (h + 32f)
                    val x = (p.xSeed * w) + sin(tSec * p.swayFreq + p.phase) * p.swayAmp.dp.toPx()
                    val r = p.size.dp.toPx()
                    drawCircle(
                        color = Color(0xFFF0F8FF).copy(alpha = p.alpha),
                        radius = r,
                        center = Offset(x, y)
                    )
                }
            }

            SeasonEffect.RAIN -> {
                // Cool misty top haze
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color(0x129AC5FF),
                        0.30f to Color.Transparent
                    ),
                    size = Size(w, h * 0.32f)
                )
                val slant = 7.dp.toPx()
                for (p in particles) {
                    val progress = (p.yOffset + tSec * p.speed) % 1f
                    val y = -40f + progress * (h + 80f)
                    val x = ((p.xSeed * w) - progress * 48f + w) % w
                    val len = p.size.dp.toPx()
                    drawLine(
                        color = Color(0xFFCDE2FF).copy(alpha = p.alpha),
                        start = Offset(x, y),
                        end = Offset(x - slant, y + len),
                        strokeWidth = 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            SeasonEffect.AUTUMN -> {
                // Subtle warm amber top whisper
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color(0x12E09145),
                        0.25f to Color.Transparent
                    ),
                    size = Size(w, h * 0.28f)
                )
                for (p in particles) {
                    val progress = (p.yOffset + tSec * p.speed) % 1f
                    val y = -28f + progress * (h + 56f)
                    val sway = sin(tSec * p.swayFreq + p.phase)
                    val x = (p.xSeed * w) + sway * p.swayAmp.dp.toPx()
                    val angle = sway * 38f + (tSec * 22f * if (p.colorIndex % 2 == 0) 1f else -1f)
                    val sz = p.size.dp.toPx()
                    val col = AutumnLeafColors[p.colorIndex].copy(alpha = p.alpha)

                    rotate(degrees = angle, pivot = Offset(x, y)) {
                        leafPath.reset()
                        leafPath.moveTo(x, y - sz * 0.9f)
                        leafPath.quadraticTo(x + sz * 0.85f, y - sz * 0.1f, x, y + sz * 0.9f)
                        leafPath.quadraticTo(x - sz * 0.85f, y - sz * 0.1f, x, y - sz * 0.9f)
                        leafPath.close()
                        drawPath(leafPath, color = col)
                    }
                }
            }

            SeasonEffect.OFF -> Unit
        }
    }
}

/**
 * Delicate frosted white snow cap resting smoothly along the top curve of habit icon tiles
 * or glass cards when Winter atmosphere is active.
 */
@Composable
fun SnowCapOverlay(
    modifier: Modifier = Modifier,
    heightRatio: Float = 0.26f
) {
    val path = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val capH = (h * heightRatio).coerceAtLeast(4.dp.toPx())
        path.reset()
        path.moveTo(0f, capH * 0.65f)
        path.quadraticTo(w * 0.18f, -capH * 0.08f, w * 0.42f, capH * 0.38f)
        path.quadraticTo(w * 0.66f, capH * 0.85f, w * 0.84f, capH * 0.30f)
        path.quadraticTo(w * 0.94f, capH * 0.04f, w, capH * 0.58f)
        path.lineTo(w, 0f)
        path.lineTo(0f, 0f)
        path.close()

        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xE8F6FBFF), Color(0x88D7ECFF)),
                startY = 0f,
                endY = capH
            )
        )
    }
}
