package com.noir.habittracker.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.model.ProgressRingStyle
import com.noir.habittracker.ui.theme.NoirFont
import com.noir.habittracker.ui.theme.NoirTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 8 Pinterest-inspired, ultra-refined Aura Meter animations (Oura, Apple Watch Ultra & Nothing aesthetic).
 * Clean, whisper-quiet, silky 60–120 Hz Canvas rendering with zero clutter.
 */
@Composable
fun NoirProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    strokeWidth: Dp = 8.dp,
    accentColor: Color = NoirTheme.palette.accent,
    trackColor: Color = Color(0x18FFFFFF),
    style: ProgressRingStyle = NoirTheme.progressRingStyle,
    centerContent: @Composable (() -> Unit)? = null
) {
    val palette = NoirTheme.palette
    val clamped = progress.coerceIn(0f, 1f)
    val isComplete = clamped >= 0.999f

    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "auraProgress"
    )

    val needsLoop = style == ProgressRingStyle.ECLIPSE ||
        style == ProgressRingStyle.BREATH ||
        style == ProgressRingStyle.SILK ||
        style == ProgressRingStyle.STARDUST ||
        style == ProgressRingStyle.GLASS_ORB

    val phase = if (needsLoop) {
        val infinite = rememberInfiniteTransition(label = "auraMotion")
        val v by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (style) {
                        ProgressRingStyle.ECLIPSE -> 4200
                        ProgressRingStyle.BREATH -> 3200
                        ProgressRingStyle.SILK -> 3600
                        ProgressRingStyle.STARDUST -> 3800
                        else -> 3000
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "auraPhase"
        )
        v
    } else 0f

    val wavePath = remember { Path() }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .then(if (style == ProgressRingStyle.GLASS_ORB) Modifier.clip(CircleShape) else Modifier)
        ) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val strokePx = strokeWidth.toPx()
            val pad = (this.size.minDimension * 0.08f) + strokePx / 2f
            val radius = (this.size.minDimension / 2f) - pad

            when (style) {
                ProgressRingStyle.HALO -> drawHaloAura(cx, cy, radius, strokePx, animatedProgress, accentColor, trackColor)
                ProgressRingStyle.ECLIPSE -> drawEclipseAura(cx, cy, radius, strokePx, animatedProgress, phase, accentColor, trackColor)
                ProgressRingStyle.TWIN_ARC -> drawTwinArcAura(cx, cy, radius, strokePx, animatedProgress, accentColor, palette.accentSoft, trackColor)
                ProgressRingStyle.BREATH -> drawBreathAura(cx, cy, radius, strokePx, animatedProgress, phase, accentColor, trackColor)
                ProgressRingStyle.SILK -> drawSilkAura(cx, cy, radius, strokePx, animatedProgress, phase, accentColor, palette.accentSoft, palette.auroraSecondary, trackColor)
                ProgressRingStyle.CHRONO -> drawChronoTicksAura(cx, cy, radius, strokePx, animatedProgress, accentColor, trackColor)
                ProgressRingStyle.STARDUST -> drawStardustAura(cx, cy, radius, strokePx, animatedProgress, phase, accentColor, trackColor)
                ProgressRingStyle.GLASS_ORB -> drawGlassOrbAura(wavePath, this.size.width, this.size.height, animatedProgress, phase, accentColor, palette.accentSoft)
            }
        }

        if (centerContent != null) {
            centerContent()
        } else {
            val pct = (animatedProgress * 100f).roundToInt()
            val numSize = (size.value * (if (size < 96.dp) 0.19f else 0.22f)).sp
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$pct%",
                    color = if (isComplete) accentColor else palette.textPrimary,
                    fontFamily = NoirFont,
                    fontSize = numSize,
                    fontWeight = FontWeight.Light,
                    letterSpacing = if (size < 96.dp) (-0.6).sp else (-1.4).sp
                )
                if (size >= 88.dp) {
                    Text(
                        text = if (isComplete) "COMPLETE" else "TODAY",
                        color = if (style == ProgressRingStyle.GLASS_ORB && animatedProgress > 0.55f) {
                            Color(0xD8FFFFFF)
                        } else {
                            palette.textMuted
                        },
                        fontFamily = NoirFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp
                    )
                }
            }
        }
    }
}

/** Oura-inspired whisper-thin glowing ring with soft inner atmospheric diffusion. */
private fun DrawScope.drawHaloAura(
    cx: Float, cy: Float, radius: Float, strokePx: Float,
    progress: Float, accent: Color, track: Color
) {
    val tl = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)
    val thin = (strokePx * 0.62f).coerceAtLeast(2.dp.toPx())

    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.copy(alpha = if (progress > 0f) 0.14f else 0.04f), Color.Transparent),
            Offset(cx, cy), radius * 1.15f
        ),
        radius = radius * 1.15f,
        center = Offset(cx, cy)
    )
    drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(thin, cap = StrokeCap.Round))
    if (progress > 0.005f) {
        val sweep = 360f * progress
        drawArc(accent.copy(alpha = 0.24f), -90f, sweep, false, tl, sz, style = Stroke(thin * 2.8f, cap = StrokeCap.Round))
        drawArc(Color.White.copy(alpha = 0.9f), -90f, sweep, false, tl, sz, style = Stroke(thin * 0.55f, cap = StrokeCap.Round))
        drawArc(accent, -90f, sweep, false, tl, sz, style = Stroke(thin, cap = StrokeCap.Round))
    }
}

/** Cinematic solar-eclipse rim light gliding gently around obsidian circle. */
private fun DrawScope.drawEclipseAura(
    cx: Float, cy: Float, radius: Float, strokePx: Float,
    progress: Float, phase: Float, accent: Color, track: Color
) {
    val tl = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)
    drawCircle(Color(0xFF060709), radius * 0.94f, Offset(cx, cy))
    drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(strokePx * 0.42f))

    // Gliding eclipse light crescent
    rotate(degrees = phase * 360f, pivot = Offset(cx, cy)) {
        drawArc(
            brush = Brush.sweepGradient(
                0f to Color.Transparent,
                0.70f to Color.Transparent,
                0.90f to accent.copy(alpha = 0.55f),
                1f to Color.White.copy(alpha = 0.9f)
            ),
            startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = tl, size = sz,
            style = Stroke(strokePx * 0.9f, cap = StrokeCap.Round)
        )
    }

    if (progress > 0.005f) {
        drawArc(
            color = accent,
            startAngle = -90f, sweepAngle = 360f * progress, useCenter = false, topLeft = tl, size = sz,
            style = Stroke(strokePx * 0.55f, cap = StrokeCap.Round)
        )
    }
}

/** Apple Fitness–inspired paired concentric minimal glass arcs. */
private fun DrawScope.drawTwinArcAura(
    cx: Float, cy: Float, radius: Float, strokePx: Float,
    progress: Float, accent: Color, soft: Color, track: Color
) {
    val outerR = radius
    val innerR = radius * 0.79f
    val outerStroke = strokePx * 0.65f
    val innerStroke = strokePx * 0.42f

    drawArc(track, 0f, 360f, false, Offset(cx - outerR, cy - outerR), Size(outerR * 2f, outerR * 2f), style = Stroke(outerStroke, cap = StrokeCap.Round))
    drawArc(track.copy(alpha = 0.12f), 0f, 360f, false, Offset(cx - innerR, cy - innerR), Size(innerR * 2f, innerR * 2f), style = Stroke(innerStroke, cap = StrokeCap.Round))

    if (progress > 0.005f) {
        val sweep = 360f * progress
        drawArc(accent, -90f, sweep, false, Offset(cx - outerR, cy - outerR), Size(outerR * 2f, outerR * 2f), style = Stroke(outerStroke, cap = StrokeCap.Round))
        drawArc(soft.copy(alpha = 0.72f), 90f, sweep * 0.85f, false, Offset(cx - innerR, cy - innerR), Size(innerR * 2f, innerR * 2f), style = Stroke(innerStroke, cap = StrokeCap.Round))
    }
}

/** Zen mindfulness breathing aura with calm soft rings. */
private fun DrawScope.drawBreathAura(
    cx: Float, cy: Float, radius: Float, strokePx: Float,
    progress: Float, phase: Float, accent: Color, track: Color
) {
    val breath = 0.5f + 0.5f * sin(phase * 2f * PI).toFloat()
    val glowR = radius * (0.68f + breath * 0.28f)
    drawCircle(
        Brush.radialGradient(listOf(accent.copy(alpha = 0.18f * (0.4f + breath * 0.6f)), Color.Transparent), Offset(cx, cy), glowR),
        glowR, Offset(cx, cy)
    )
    drawCircle(accent.copy(alpha = 0.12f + breath * 0.14f), radius * (0.90f + breath * 0.14f), Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
    val tl = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)
    drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(strokePx * 0.52f, cap = StrokeCap.Round))
    if (progress > 0.005f) {
        drawArc(accent, -90f, 360f * progress, false, tl, sz, style = Stroke(strokePx * 0.52f, cap = StrokeCap.Round))
    }
}

/** Liquid-mercury silky rotating multi-tone gradient sweep. */
private fun DrawScope.drawSilkAura(
    cx: Float, cy: Float, radius: Float, strokePx: Float,
    progress: Float, phase: Float, accent: Color, soft: Color, secondary: Color, track: Color
) {
    val tl = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)
    val w = strokePx * 0.78f
    drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))

    if (progress > 0.005f) {
        val sweep = 360f * progress
        rotate(degrees = phase * 360f, pivot = Offset(cx, cy)) {
            drawArc(
                brush = Brush.sweepGradient(
                    0f to accent,
                    0.35f to soft,
                    0.65f to secondary,
                    1f to accent
                ),
                startAngle = -90f, sweepAngle = sweep, useCenter = false, topLeft = tl, size = sz,
                style = Stroke(w, cap = StrokeCap.Round)
            )
        }
    }
}

/** 60 razor-fine Swiss luxury watch ticks lighting smoothly clockwise. */
private fun DrawScope.drawChronoTicksAura(
    cx: Float, cy: Float, radius: Float, strokePx: Float,
    progress: Float, accent: Color, track: Color
) {
    val total = 60
    val active = (total * progress).roundToInt()
    val outer = radius + strokePx * 0.25f
    for (i in 0 until total) {
        val isMajor = i % 5 == 0
        val inner = outer - if (isMajor) 8.dp.toPx() else 4.dp.toPx()
        val rad = (-90f + i * 6f) * (PI / 180.0)
        val on = i < active
        drawLine(
            color = if (on) accent else if (isMajor) Color(0x32FFFFFF) else track,
            start = Offset(cx + (inner * cos(rad)).toFloat(), cy + (inner * sin(rad)).toFloat()),
            end = Offset(cx + (outer * cos(rad)).toFloat(), cy + (outer * sin(rad)).toFloat()),
            strokeWidth = if (isMajor) 1.7.dp.toPx() else 0.9.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/** Delicate twinkling star constellation nodes along a whisper-thin orbit. */
private fun DrawScope.drawStardustAura(
    cx: Float, cy: Float, radius: Float, strokePx: Float,
    progress: Float, phase: Float, accent: Color, track: Color
) {
    val tl = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)
    drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(1.dp.toPx()))
    if (progress > 0.005f) {
        drawArc(accent.copy(alpha = 0.55f), -90f, 360f * progress, false, tl, sz, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
    }

    val count = 12
    val lit = (count * progress).roundToInt()
    for (i in 0 until count) {
        val rad = (-90f + i * 30f) * (PI / 180.0)
        val px = cx + (radius * cos(rad)).toFloat()
        val py = cy + (radius * sin(rad)).toFloat()
        val tw = 0.5f + 0.5f * sin((phase + i * 0.11f) * 2f * PI).toFloat()
        if (i < lit) {
            drawCircle(accent.copy(alpha = 0.28f * tw), (4.dp.toPx() * (0.7f + 0.4f * tw)), Offset(px, py))
            drawCircle(Color.White, 2.dp.toPx(), Offset(px, py))
        } else {
            drawCircle(Color(0x28FFFFFF), 1.2.dp.toPx(), Offset(px, py))
        }
    }
}

/** Minimal frosted translucent sphere with softly undulating horizon liquid level. */
private fun DrawScope.drawGlassOrbAura(
    path: Path, width: Float, height: Float,
    progress: Float, phase: Float, accent: Color, soft: Color
) {
    drawRect(Color(0x0EFFFFFF))
    val levelY = height * (1f - progress.coerceIn(0f, 1f))
    val amp = if (progress in 0.02f..0.98f) 4.dp.toPx() else 1.5.dp.toPx()

    path.reset()
    path.moveTo(0f, height)
    var x = 0f
    while (x <= width + 6f) {
        val y = levelY + sin((x / width) * 2f * PI + phase * 2f * PI).toFloat() * amp
        path.lineTo(x, y)
        x += 6f
    }
    path.lineTo(width, height)
    path.close()
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            listOf(accent.copy(alpha = 0.42f), soft.copy(alpha = 0.14f)),
            startY = levelY,
            endY = height
        )
    )
    drawCircle(
        color = Color(0x2EFFFFFF),
        radius = minOf(width, height) / 2f - 1.dp.toPx(),
        center = Offset(width / 2f, height / 2f),
        style = Stroke(1.2.dp.toPx())
    )
}
