package com.noir.habittracker.ui.screens.run

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.noir.habittracker.domain.model.RoutePoint
import com.noir.habittracker.domain.model.RunVisualStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * 12 lively, dynamic GPU Canvas Running animations & Strava-style dark route map visuals.
 * Zero boring static dots — every visual sweeps, traces, or glides smoothly.
 */
@Composable
fun RunVisualSurface(
    style: RunVisualStyle,
    routePoints: List<RoutePoint>,
    isRunning: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val phase = if (isRunning) {
        val inf = rememberInfiniteTransition(label = "runVisual")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
            label = "runVisualPhase"
        )
        p
    } else 0f

    Canvas(modifier = modifier) {
        when (style) {
            RunVisualStyle.STRAVA_MAP -> {
                drawGoogleDarkCartoGrid()
                if (routePoints.size >= 2) drawRoutePolyline(routePoints, Color(0xFFFC4C02), showGlow = true)
                else drawAnimatedCityLoop(phase, isRunning, Color(0xFFFC4C02))
            }

            RunVisualStyle.HEAT_LOOP -> {
                drawGoogleDarkCartoGrid()
                if (routePoints.size >= 2) drawRoutePolyline(routePoints, Color(0xFFFC4C02), showGlow = true)
                else drawHeatLoop(phase, isRunning, Color(0xFFFC4C02))
            }

            RunVisualStyle.PURE_ROUTE -> {
                if (routePoints.size >= 2) drawRoutePolyline(routePoints, accent, showGlow = true)
                else drawNeonLoopTracer(phase, isRunning, accent)
            }

            RunVisualStyle.PULSE_WAVE -> drawPulseWave(phase, isRunning, accent)
            RunVisualStyle.STRIDE_BARS -> drawStrideBars(phase, isRunning, accent)
            RunVisualStyle.GPS_RADAR -> drawGpsRadar(phase, isRunning, accent)
            RunVisualStyle.OVAL_TRACK -> drawOvalTrack(phase, isRunning, accent)
            RunVisualStyle.ECG_RHYTHM -> drawEcgRhythm(phase, isRunning, accent)
            RunVisualStyle.AERO_LINES -> drawAeroLines(phase, isRunning, accent)
            RunVisualStyle.HORIZON_GRID -> drawHorizonGrid(phase, isRunning, accent)
            RunVisualStyle.SPEED_RINGS -> drawGyroRings(phase, isRunning, accent)
            RunVisualStyle.ELEVATION -> drawElevationRidge(phase, isRunning, accent)
        }
    }
}

/**
 * Clean offline Google-Dark-Map-style orthogonal slate-charcoal coordinate grid
 * (zero fake rivers or slanted lines distorting your true North-up GPS trajectory).
 */
private fun DrawScope.drawGoogleDarkCartoGrid() {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFF0E1319))
    val minor = Color(0xFF161E27)
    val major = Color(0xFF212D3A)
    for (i in 1..7) {
        val y = h * (i / 8f)
        drawLine(if (i % 2 == 0) major else minor, Offset(0f, y), Offset(w, y), if (i % 2 == 0) 1.2.dp.toPx() else 0.7.dp.toPx())
    }
    for (i in 1..7) {
        val x = w * (i / 8f)
        drawLine(if (i % 2 == 0) major else minor, Offset(x, 0f), Offset(x, h), if (i % 2 == 0) 1.2.dp.toPx() else 0.7.dp.toPx())
    }
    // Subtle corner north compass tick
    val nx = w - 16.dp.toPx()
    val ny = 14.dp.toPx()
    drawLine(Color(0x66FFFFFF), Offset(nx, ny + 8.dp.toPx()), Offset(nx, ny), 1.4.dp.toPx(), StrokeCap.Round)
    drawLine(Color(0xFFFC4C02), Offset(nx - 3.dp.toPx(), ny + 3.5.dp.toPx()), Offset(nx, ny), 1.4.dp.toPx(), StrokeCap.Round)
    drawLine(Color(0xFFFC4C02), Offset(nx + 3.dp.toPx(), ny + 3.5.dp.toPx()), Offset(nx, ny), 1.4.dp.toPx(), StrokeCap.Round)
}

private fun DrawScope.drawAnimatedCityLoop(phase: Float, isRunning: Boolean, accent: Color) {
    val w = size.width
    val h = size.height
    val pts = listOf(
        Offset(w * 0.16f, h * 0.72f),
        Offset(w * 0.30f, h * 0.30f),
        Offset(w * 0.54f, h * 0.24f),
        Offset(w * 0.78f, h * 0.42f),
        Offset(w * 0.72f, h * 0.76f),
        Offset(w * 0.36f, h * 0.80f),
        Offset(w * 0.16f, h * 0.72f)
    )
    val path = Path().apply {
        moveTo(pts.first().x, pts.first().y)
        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
    }
    drawPath(path, accent.copy(alpha = 0.24f), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, accent.copy(alpha = 0.82f), style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Moving runner marker gliding along the city loop
    val seg = (if (isRunning) phase else 0.3f) * (pts.size - 1)
    val idx = seg.toInt().coerceIn(0, pts.size - 2)
    val f = seg - idx
    val mx = pts[idx].x + (pts[idx + 1].x - pts[idx].x) * f
    val my = pts[idx].y + (pts[idx + 1].y - pts[idx].y) * f
    drawCircle(accent.copy(alpha = 0.32f), 11.dp.toPx(), Offset(mx, my))
    drawCircle(accent, 5.dp.toPx(), Offset(mx, my))
    drawCircle(Color.White, 2.dp.toPx(), Offset(mx, my))
}

private fun DrawScope.drawHeatLoop(phase: Float, isRunning: Boolean, accent: Color) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.14f, h * 0.60f)
        cubicTo(w * 0.28f, h * 0.12f, w * 0.72f, h * 0.12f, w * 0.86f, h * 0.56f)
        cubicTo(w * 0.92f, h * 0.84f, w * 0.56f, h * 0.88f, w * 0.38f, h * 0.72f)
        cubicTo(w * 0.22f, h * 0.56f, w * 0.10f, h * 0.78f, w * 0.14f, h * 0.60f)
    }
    val glowAlpha = 0.22f + 0.18f * sin(phase * 2f * PI).toFloat()
    drawPath(path, accent.copy(alpha = if (isRunning) glowAlpha else 0.18f), style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, accent, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    drawCircle(Color.White, 3.dp.toPx(), Offset(w * 0.28f, h * 0.30f))
    drawCircle(Color.White, 3.dp.toPx(), Offset(w * 0.76f, h * 0.34f))
}

private fun DrawScope.drawNeonLoopTracer(phase: Float, isRunning: Boolean, accent: Color) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        val cx = w / 2f
        val cy = h / 2f
        val rx = w * 0.34f
        val ry = h * 0.30f
        for (i in 0..48) {
            val a = (i / 48f) * 2f * PI
            val x = cx + (rx * cos(a)).toFloat()
            val y = cy + (ry * sin(2f * a) * 0.85f).toFloat() // infinity figure-8 runner trail
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
    }
    drawPath(path, accent.copy(alpha = 0.18f), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, accent.copy(alpha = 0.65f), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
    val a = (if (isRunning) phase else 0.15f) * 2f * PI
    val mx = w / 2f + (w * 0.34f * cos(a)).toFloat()
    val my = h / 2f + (h * 0.30f * sin(2f * a) * 0.85f).toFloat()
    drawCircle(accent.copy(alpha = 0.35f), 11.dp.toPx(), Offset(mx, my))
    drawCircle(Color.White, 4.dp.toPx(), Offset(mx, my))
}

/**
 * True North-up aspect-ratio accurate route polyline with cos(avgLat) longitude correction,
 * uniform scaling (zero stretching!), smooth quadratic curves & crisp Start/Finish pins.
 */
private fun DrawScope.drawRoutePolyline(points: List<RoutePoint>, accent: Color, showGlow: Boolean) {
    if (points.size < 2) return
    val pad = 20.dp.toPx()
    val uw = (size.width - pad * 2f).coerceAtLeast(1f)
    val uh = (size.height - pad * 2f).coerceAtLeast(1f)

    val avgLat = points.map { it.lat }.average()
    val lngScale = cos(avgLat * PI / 180.0).coerceAtLeast(0.2)
    val xs = points.map { it.lng * lngScale }
    val ys = points.map { it.lat }
    val minX = xs.min()
    val maxX = xs.max()
    val minY = ys.min()
    val maxY = ys.max()

    val spanX = max(maxX - minX, 1e-6)
    val spanY = max(maxY - minY, 1e-6)
    val scale = min(uw / spanX, uh / spanY)

    val drawW = (spanX * scale).toFloat()
    val drawH = (spanY * scale).toFloat()
    val ox = (size.width - drawW) / 2f
    val oy = (size.height - drawH) / 2f

    val mapped = points.indices.map { i ->
        Offset(
            ox + ((xs[i] - minX) * scale).toFloat(),
            oy + drawH - ((ys[i] - minY) * scale).toFloat()
        )
    }

    val path = Path().apply {
        moveTo(mapped.first().x, mapped.first().y)
        for (i in 1 until mapped.size) {
            val prev = mapped[i - 1]
            val curr = mapped[i]
            val mid = Offset((prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
            quadraticTo(prev.x, prev.y, mid.x, mid.y)
        }
        lineTo(mapped.last().x, mapped.last().y)
    }

    if (showGlow) {
        drawPath(path, accent.copy(alpha = 0.28f), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    drawPath(path, accent, style = Stroke(3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(accent, 4.8.dp.toPx(), mapped.first())
    drawCircle(Color.White, 2.4.dp.toPx(), mapped.first())
    drawCircle(accent.copy(alpha = 0.35f), 8.dp.toPx(), mapped.last())
    drawCircle(accent, 4.8.dp.toPx(), mapped.last())
    drawCircle(Color.White, 2.1.dp.toPx(), mapped.last())
}

private fun DrawScope.drawPulseWave(phase: Float, isRunning: Boolean, accent: Color) {
    val midY = size.height / 2f
    val path = Path()
    var x = 0f
    while (x <= size.width + 6f) {
        val n = x / size.width
        val env = sin(n * PI).toFloat()
        val amp = if (isRunning) size.height * 0.28f * env else 4.dp.toPx()
        val y = midY + sin((n * 3.5f + phase) * 2f * PI).toFloat() * amp
        if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
        x += 6f
    }
    drawPath(path, accent.copy(alpha = 0.22f), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, accent, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawStrideBars(phase: Float, isRunning: Boolean, accent: Color) {
    val bars = 18
    val gap = size.width / (bars + 2)
    val barW = gap * 0.50f
    val midY = size.height / 2f
    for (i in 0 until bars) {
        val wave = if (isRunning) abs(sin((phase * 2f * PI) + i * 0.45)).toFloat() else 0.16f
        val barH = size.height * (0.14f + wave * 0.56f)
        val x = gap * (i + 1) + (gap - barW) / 2f
        drawRoundRect(
            color = accent.copy(alpha = 0.35f + wave * 0.65f),
            topLeft = Offset(x, midY - barH / 2f),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )
    }
}

private fun DrawScope.drawGpsRadar(phase: Float, isRunning: Boolean, accent: Color) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = minOf(size.width, size.height) * 0.42f
    drawCircle(Color(0x18FFFFFF), r * 0.35f, c, style = Stroke(1.dp.toPx()))
    drawCircle(Color(0x18FFFFFF), r * 0.68f, c, style = Stroke(1.dp.toPx()))
    drawCircle(accent.copy(alpha = 0.35f), r, c, style = Stroke(1.4.dp.toPx()))
    rotate(phase * 360f, c) {
        drawArc(
            Brush.sweepGradient(0f to Color.Transparent, 0.70f to Color.Transparent, 1f to accent.copy(alpha = 0.55f)),
            0f, 360f, true, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f)
        )
    }
    drawCircle(Color.White, 3.dp.toPx(), c)
}

private fun DrawScope.drawOvalTrack(phase: Float, isRunning: Boolean, accent: Color) {
    val padX = size.width * 0.12f
    val padY = size.height * 0.18f
    val rectW = size.width - padX * 2f
    val rectH = size.height - padY * 2f
    drawRoundRect(Color(0x20FFFFFF), Offset(padX, padY), Size(rectW, rectH), CornerRadius(rectH / 2f, rectH / 2f), style = Stroke(10.dp.toPx()))
    drawRoundRect(accent.copy(alpha = 0.45f), Offset(padX, padY), Size(rectW, rectH), CornerRadius(rectH / 2f, rectH / 2f), style = Stroke(2.dp.toPx()))
    val a = (phase * 2f * PI).toFloat()
    val dot = Offset(size.width / 2f + (rectW / 2f) * cos(a), size.height / 2f + (rectH / 2f) * sin(a))
    drawCircle(accent.copy(alpha = 0.35f), 11.dp.toPx(), dot)
    drawCircle(if (isRunning) Color.White else accent, 5.dp.toPx(), dot)
}

private fun DrawScope.drawEcgRhythm(phase: Float, isRunning: Boolean, accent: Color) {
    val w = size.width
    val midY = size.height * 0.56f
    val amp = if (isRunning) size.height * 0.34f else size.height * 0.08f
    val p = Path().apply {
        moveTo(0f, midY)
        lineTo(w * 0.25f, midY)
        lineTo(w * 0.33f, midY - amp * 0.35f)
        lineTo(w * 0.40f, midY + amp * 0.48f)
        lineTo(w * 0.48f, midY - amp)
        lineTo(w * 0.56f, midY + amp * 0.65f)
        lineTo(w * 0.64f, midY)
        lineTo(w, midY)
    }
    drawPath(p, accent.copy(alpha = 0.24f), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(p, accent, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (isRunning) drawCircle(Color.White, 4.dp.toPx(), Offset(w * phase, midY))
}

private fun DrawScope.drawAeroLines(phase: Float, isRunning: Boolean, accent: Color) {
    val rows = 6
    for (i in 0 until rows) {
        val y = size.height * ((i + 0.7f) / (rows + 0.4f))
        val speedOffset = (phase * (1.2f + (i % 3) * 0.4f) + i * 0.23f) % 1f
        val xStart = size.width * (1.2f - speedOffset * 1.4f)
        val len = 34.dp.toPx() + (i % 3) * 26.dp.toPx()
        drawLine(accent.copy(alpha = if (isRunning) (0.30f + (i % 2) * 0.45f) else 0.22f), Offset(xStart, y), Offset(xStart + len, y), (if (i % 2 == 0) 2.6.dp else 1.4.dp).toPx(), StrokeCap.Round)
    }
}

private fun DrawScope.drawHorizonGrid(phase: Float, isRunning: Boolean, accent: Color) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.28f
    val vx = w / 2f
    drawLine(accent.copy(alpha = 0.55f), Offset(0f, horizonY), Offset(w, horizonY), 1.4.dp.toPx())
    for (i in -4..4) drawLine(accent.copy(alpha = 0.22f), Offset(vx, horizonY), Offset(vx + i * w * 0.26f, h), 1.2.dp.toPx())
    for (i in 0..4) {
        val t = ((i / 5f) + if (isRunning) phase else 0f) % 1f
        val y = horizonY + (t * t) * (h - horizonY)
        drawLine(accent.copy(alpha = 0.14f + t * 0.40f), Offset(0f, y), Offset(w, y), 1.2.dp.toPx())
    }
}

/** 3D tilted rotating gyroscopic rings (replaces simple Orbit Pulse dot). */
private fun DrawScope.drawGyroRings(phase: Float, isRunning: Boolean, accent: Color) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = minOf(size.width, size.height) * 0.38f
    val deg = if (isRunning) phase * 360f else 24f
    for (i in 0..2) {
        rotate(deg * (if (i % 2 == 0) 1f else -1f) + i * 60f, c) {
            drawOval(
                color = accent.copy(alpha = 0.45f + i * 0.15f),
                topLeft = Offset(c.x - r, c.y - r * (0.42f + i * 0.16f)),
                size = Size(r * 2f, r * 2f * (0.42f + i * 0.16f)),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawElevationRidge(phase: Float, isRunning: Boolean, accent: Color) {
    val w = size.width
    val h = size.height
    val fill = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.68f)
        lineTo(w * 0.18f, h * 0.46f)
        lineTo(w * 0.34f, h * 0.58f)
        lineTo(w * 0.54f, h * 0.24f)
        lineTo(w * 0.72f, h * 0.48f)
        lineTo(w * 0.88f, h * 0.34f)
        lineTo(w, h * 0.60f)
        lineTo(w, h)
        close()
    }
    drawPath(fill, Brush.verticalGradient(listOf(accent.copy(alpha = 0.34f), Color.Transparent), 0f, h))
    val line = Path().apply {
        moveTo(0f, h * 0.68f)
        lineTo(w * 0.18f, h * 0.46f)
        lineTo(w * 0.34f, h * 0.58f)
        lineTo(w * 0.54f, h * 0.24f)
        lineTo(w * 0.72f, h * 0.48f)
        lineTo(w * 0.88f, h * 0.34f)
        lineTo(w, h * 0.60f)
    }
    drawPath(line, accent, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (isRunning) drawLine(Color.White.copy(alpha = 0.42f), Offset(w * phase, h * 0.14f), Offset(w * phase, h * 0.90f), 1.4.dp.toPx())
}
