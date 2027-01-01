package com.noir.habittracker.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.noir.habittracker.R
import com.noir.habittracker.domain.model.HeroThemePreset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Maps each Hero Preset to its dedicated bundled AMOLED dark wallpaper resource. */
@DrawableRes
fun heroWallpaperRes(preset: HeroThemePreset): Int = when (preset) {
    HeroThemePreset.IRON_MAN -> R.drawable.hero_bg_iron_man
    HeroThemePreset.BATMAN -> R.drawable.hero_bg_batman
    HeroThemePreset.SUPERMAN -> R.drawable.hero_bg_superman
    HeroThemePreset.LOKI -> R.drawable.hero_bg_loki
    HeroThemePreset.VENOM -> R.drawable.hero_bg_venom
    HeroThemePreset.THOR -> R.drawable.hero_bg_thor
    HeroThemePreset.DEADPOOL -> R.drawable.hero_bg_deadpool
    HeroThemePreset.CAPTAIN_AMERICA -> R.drawable.hero_bg_captain_america
    HeroThemePreset.BLACK_PANTHER -> R.drawable.hero_bg_black_panther
    HeroThemePreset.SPIDER_MAN -> R.drawable.hero_bg_spider_man
}

/** Exact user-supplied transparent PNG icons (256×256) where provided. */
@DrawableRes
private fun heroIconDrawableRes(preset: HeroThemePreset): Int? = when (preset) {
    HeroThemePreset.IRON_MAN -> R.drawable.hero_icon_iron_man
    HeroThemePreset.BATMAN -> R.drawable.hero_icon_batman
    HeroThemePreset.SUPERMAN -> R.drawable.hero_icon_superman
    HeroThemePreset.LOKI -> R.drawable.hero_icon_loki
    HeroThemePreset.VENOM -> R.drawable.hero_icon_venom
    HeroThemePreset.CAPTAIN_AMERICA -> R.drawable.hero_icon_captain_america
    else -> null
}

/**
 * Full-screen dark AMOLED wallpaper rendered strictly when a Hero Preset is active.
 */
@Composable
fun HeroWallpaperBackdrop(
    preset: HeroThemePreset,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(preset.bgHex))
    ) {
        Image(
            painter = painterResource(id = heroWallpaperRes(preset)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.80f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(preset.bgHex).copy(alpha = 0.62f),
                            Color(preset.bgHex).copy(alpha = 0.50f),
                            Color(preset.bgHex).copy(alpha = 0.68f)
                        )
                    )
                )
        )
    }
}

/**
 * Displays the user's exact uploaded 256×256 transparent PNGs for Iron Man, Batman, Superman,
 * Loki, Venom & Captain America, plus crisp custom vectors for Thor (silver Mjolnir with Triquetra
 * & brown leather-wrapped handle matching the photo reference), Spider-Man, Deadpool & Black Panther.
 */
@Composable
fun HeroEmblemMark(
    preset: HeroThemePreset,
    size: Dp = 30.dp,
    modifier: Modifier = Modifier
) {
    val iconRes = heroIconDrawableRes(preset)
    if (iconRes != null) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = preset.displayName,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size)
        )
        return
    }

    val accent = Color(preset.accentHex)
    val ink = Color.White

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.46f

        when (preset) {
            HeroThemePreset.THOR -> {
                // Beveled gunmetal-silver Mjolnir with Triquetra knot & brown leather-wrapped handle
                rotate(degrees = -18f, pivot = Offset(cx, cy)) {
                    // Brown leather-wrapped handle with silver diagonal bands
                    val handleLeft = cx - r * 0.12f
                    val handleTop = cy + r * 0.04f
                    val handleW = r * 0.24f
                    val handleH = r * 0.88f
                    drawRoundRect(
                        color = Color(0xFF6B3F24),
                        topLeft = Offset(handleLeft, handleTop),
                        size = Size(handleW, handleH),
                        cornerRadius = CornerRadius(r * 0.05f)
                    )
                    // Metallic collar ferrule
                    drawRect(Color(0xFFB8C0CC), Offset(cx - r * 0.16f, cy - r * 0.02f), Size(r * 0.32f, r * 0.14f))
                    // Silver leather wrap stripes
                    for (i in 0..3) {
                        val hy = cy + r * (0.24f + i * 0.17f)
                        drawLine(Color(0xFFD1D5DB), Offset(handleLeft, hy), Offset(handleLeft + handleW, hy + r * 0.06f), w * 0.028f)
                    }
                    // Heavy beveled silver-metallic hammer head
                    val head = Path().apply {
                        moveTo(cx - r * 0.62f, cy - r * 0.68f)
                        lineTo(cx + r * 0.62f, cy - r * 0.68f)
                        lineTo(cx + r * 0.78f, cy - r * 0.48f)
                        lineTo(cx + r * 0.78f, cy - r * 0.16f)
                        lineTo(cx + r * 0.62f, cy + r * 0.02f)
                        lineTo(cx - r * 0.62f, cy + r * 0.02f)
                        lineTo(cx - r * 0.78f, cy - r * 0.16f)
                        lineTo(cx - r * 0.78f, cy - r * 0.48f)
                        close()
                    }
                    drawPath(
                        head,
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFE5E7EB), Color(0xFF9CA3AF), Color(0xFF4B5563)),
                            startY = cy - r * 0.68f,
                            endY = cy + r * 0.02f
                        )
                    )
                    drawPath(head, Color(0xFFF3F4F6).copy(alpha = 0.8f), style = Stroke(w * 0.028f, join = StrokeJoin.Miter))
                    // Subtle Triquetra symbol engraved on center face
                    val tcx = cx
                    val tcy = cy - r * 0.32f
                    val tr = r * 0.17f
                    val knotColor = Color(0xFFE2E8F0)
                    for (k in 0 until 3) {
                        val a = (-90.0 + k * 120.0) * PI / 180.0
                        drawCircle(
                            color = knotColor,
                            radius = tr * 0.72f,
                            center = Offset(tcx + (tr * 0.44f * cos(a)).toFloat(), tcy + (tr * 0.44f * sin(a)).toFloat()),
                            style = Stroke(w * 0.024f)
                        )
                    }
                }
            }

            HeroThemePreset.SPIDER_MAN -> {
                val baseRed = Color(0xFFB91C1C)
                val webInk = Color(0xFF0A0608)
                val circleClip = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
                drawCircle(baseRed, r, Offset(cx, cy))
                clipPath(circleClip) {
                    val webSw = w * 0.026f
                    val nose = Offset(cx, cy + r * 0.05f)
                    for (i in 0 until 12) {
                        val a = (i * 30.0 - 90.0) * PI / 180.0
                        drawLine(webInk, nose, Offset(cx + (r * 1.15f * cos(a)).toFloat(), cy + (r * 1.15f * sin(a)).toFloat()), webSw)
                    }
                    for (frac in listOf(0.32f, 0.58f, 0.84f)) {
                        val rr = r * frac
                        val ring = Path()
                        for (i in 0 until 12) {
                            val a1 = (i * 30.0 - 90.0) * PI / 180.0
                            val a2 = ((i + 1) * 30.0 - 90.0) * PI / 180.0
                            val am = (a1 + a2) / 2.0
                            val p1 = Offset(nose.x + (rr * cos(a1)).toFloat(), nose.y + (rr * sin(a1)).toFloat())
                            val p2 = Offset(nose.x + (rr * cos(a2)).toFloat(), nose.y + (rr * sin(a2)).toFloat())
                            val ctrl = Offset(nose.x + (rr * 0.82f * cos(am)).toFloat(), nose.y + (rr * 0.82f * sin(am)).toFloat())
                            if (i == 0) ring.moveTo(p1.x, p1.y)
                            ring.quadraticTo(ctrl.x, ctrl.y, p2.x, p2.y)
                        }
                        ring.close()
                        drawPath(ring, webInk, style = Stroke(webSw))
                    }
                }
                drawCircle(ink.copy(alpha = 0.90f), r, Offset(cx, cy), style = Stroke(w * 0.044f))
                val leftEye = Path().apply {
                    moveTo(cx - r * 0.78f, cy - r * 0.44f)
                    cubicTo(cx - r * 0.40f, cy - r * 0.24f, cx - r * 0.14f, cy - r * 0.02f, cx - r * 0.10f, cy + r * 0.28f)
                    cubicTo(cx - r * 0.44f, cy + r * 0.36f, cx - r * 0.74f, cy + r * 0.10f, cx - r * 0.78f, cy - r * 0.44f)
                    close()
                }
                val rightEye = Path().apply {
                    moveTo(cx + r * 0.78f, cy - r * 0.44f)
                    cubicTo(cx + r * 0.40f, cy - r * 0.24f, cx + r * 0.14f, cy - r * 0.02f, cx + r * 0.10f, cy + r * 0.28f)
                    cubicTo(cx + r * 0.44f, cy + r * 0.36f, cx + r * 0.74f, cy + r * 0.10f, cx + r * 0.78f, cy - r * 0.44f)
                    close()
                }
                drawPath(leftEye, ink)
                drawPath(rightEye, ink)
                drawPath(leftEye, webInk, style = Stroke(w * 0.072f, join = StrokeJoin.Round))
                drawPath(rightEye, webInk, style = Stroke(w * 0.072f, join = StrokeJoin.Round))
            }

            HeroThemePreset.BLACK_PANTHER -> {
                val mask = Path().apply {
                    moveTo(cx - r * 0.56f, cy - r * 0.94f)
                    lineTo(cx - r * 0.24f, cy - r * 0.62f)
                    quadraticTo(cx, cy - r * 0.70f, cx + r * 0.24f, cy - r * 0.62f)
                    lineTo(cx + r * 0.56f, cy - r * 0.94f)
                    lineTo(cx + r * 0.68f, cy - r * 0.12f)
                    cubicTo(cx + r * 0.68f, cy + r * 0.48f, cx + r * 0.40f, cy + r * 0.86f, cx, cy + r * 0.96f)
                    cubicTo(cx - r * 0.40f, cy + r * 0.86f, cx - r * 0.68f, cy + r * 0.48f, cx - r * 0.68f, cy - r * 0.12f)
                    close()
                }
                drawPath(mask, Color(0xFF0A0810))
                drawPath(mask, ink.copy(alpha = 0.88f), style = Stroke(w * 0.048f, join = StrokeJoin.Round))
                val lineSw = w * 0.028f
                val lBrow = Path().apply { moveTo(cx - r * 0.56f, cy - r * 0.30f); lineTo(cx - r * 0.14f, cy - r * 0.06f); lineTo(cx - r * 0.06f, cy - r * 0.56f) }
                val rBrow = Path().apply { moveTo(cx + r * 0.56f, cy - r * 0.30f); lineTo(cx + r * 0.14f, cy - r * 0.06f); lineTo(cx + r * 0.06f, cy - r * 0.56f) }
                val lCheek = Path().apply { moveTo(cx - r * 0.62f, cy + r * 0.02f); lineTo(cx - r * 0.24f, cy + r * 0.24f); lineTo(cx - r * 0.18f, cy + r * 0.80f) }
                val rCheek = Path().apply { moveTo(cx + r * 0.62f, cy + r * 0.02f); lineTo(cx + r * 0.24f, cy + r * 0.24f); lineTo(cx + r * 0.18f, cy + r * 0.80f) }
                drawPath(lBrow, accent.copy(alpha = 0.90f), style = Stroke(lineSw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(rBrow, accent.copy(alpha = 0.90f), style = Stroke(lineSw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(lCheek, ink.copy(alpha = 0.72f), style = Stroke(lineSw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(rCheek, ink.copy(alpha = 0.72f), style = Stroke(lineSw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val lEye = Path().apply { moveTo(cx - r * 0.48f, cy - r * 0.16f); lineTo(cx - r * 0.14f, cy - r * 0.02f); lineTo(cx - r * 0.42f, cy + r * 0.06f); close() }
                val rEye = Path().apply { moveTo(cx + r * 0.48f, cy - r * 0.16f); lineTo(cx + r * 0.14f, cy - r * 0.02f); lineTo(cx + r * 0.42f, cy + r * 0.06f); close() }
                drawPath(lEye, ink)
                drawPath(rEye, ink)
            }

            HeroThemePreset.DEADPOOL -> {
                val dark = Color(0xFF0A0608)
                val red = Color(0xFFDC2626)
                drawCircle(red, r, Offset(cx, cy))
                val leftPatch = Path().apply {
                    addArc(Rect(cx - r * 0.78f, cy - r * 0.78f, cx + r * 0.78f, cy + r * 0.78f), 104f, 152f)
                    close()
                }
                val rightPatch = Path().apply {
                    addArc(Rect(cx - r * 0.78f, cy - r * 0.78f, cx + r * 0.78f, cy + r * 0.78f), -76f, 152f)
                    close()
                }
                drawPath(leftPatch, dark)
                drawPath(rightPatch, dark)
                drawCircle(dark, r, Offset(cx, cy), style = Stroke(w * 0.05f))
                drawCircle(ink.copy(alpha = 0.25f), r, Offset(cx, cy), style = Stroke(w * 0.024f))
                val lEye = Path().apply { moveTo(cx - r * 0.62f, cy - r * 0.04f); lineTo(cx - r * 0.22f, cy + r * 0.10f); lineTo(cx - r * 0.54f, cy + r * 0.18f); close() }
                val rEye = Path().apply { moveTo(cx + r * 0.62f, cy - r * 0.04f); lineTo(cx + r * 0.22f, cy + r * 0.10f); lineTo(cx + r * 0.54f, cy + r * 0.18f); close() }
                drawPath(lEye, ink)
                drawPath(rEye, ink)
            }

            else -> Unit
        }
    }
}

/**
 * Full hero-specific Home screen falling/drifting animations matching each hero's exact icon & identity.
 * Uses the user's real PNG icons softly as floating sprites for Superman, Loki, Batman, Iron Man,
 * Venom & Captain America!
 */
@Composable
fun HeroAtmosphereOverlay(
    preset: HeroThemePreset?,
    modifier: Modifier = Modifier
) {
    if (preset == null) return

    val infinite = rememberInfiniteTransition(label = "heroParticles")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (preset) {
                    HeroThemePreset.BATMAN -> 9000
                    HeroThemePreset.SPIDER_MAN -> 11000
                    HeroThemePreset.THOR -> 7200
                    HeroThemePreset.DEADPOOL -> 8600
                    else -> 10200
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "heroPhase"
    )

    val iconRes = heroIconDrawableRes(preset)
    val spriteBitmap: ImageBitmap? = iconRes?.let { ImageBitmap.imageResource(id = it) }
    val accent = Color(preset.accentHex)
    val secondary = Color(preset.accentSoftHex)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        when (preset) {
            HeroThemePreset.SPIDER_MAN -> {
                for (i in 0 until 7) {
                    val t = (progress + i * 0.143f) % 1f
                    val x = w * ((0.10f + i * 0.145f) % 0.92f) + sin(t * 2f * PI + i).toFloat() * 16.dp.toPx()
                    val y = h * (t * 1.16f - 0.08f)
                    val webR = 16.dp.toPx() + (i % 3) * 8.dp.toPx()
                    drawFallingCobweb(
                        center = Offset(x, y),
                        radius = webR,
                        rotationDeg = progress * 60f * (if (i % 2 == 0) 1f else -1f) + i * 35f,
                        color = Color.White.copy(alpha = (0.22f + 0.12f * sin(t * PI).toFloat()))
                    )
                }
            }

            HeroThemePreset.BATMAN -> {
                // Real uploaded Bat emblems gliding diagonally across the Gotham night sky
                for (i in 0 until 7) {
                    val t = (progress + i * 0.143f) % 1f
                    val x = w * ((i * 0.17f + t * 0.95f) % 1.20f - 0.10f)
                    val y = h * ((t * 0.90f + i * 0.15f) % 1.08f - 0.04f)
                    val s = (26.dp.toPx() + (i % 3) * 10.dp.toPx()).roundToInt()
                    val alpha = (0.18f + 0.16f * sin(t * PI).toFloat()).coerceIn(0f, 0.34f)
                    if (spriteBitmap != null) {
                        rotate(sin(t * 6f * PI + i).toFloat() * 14f, Offset(x, y)) {
                            drawImage(
                                image = spriteBitmap,
                                dstOffset = IntOffset((x - s / 2f).roundToInt(), (y - s / 2f).roundToInt()),
                                dstSize = IntSize(s, s),
                                alpha = alpha
                            )
                        }
                    }
                }
            }

            HeroThemePreset.SUPERMAN -> {
                // Drifting mini red & yellow S-shields + subtle blue/red soaring sparks
                for (i in 0 until 6) {
                    val t = (progress + i * 0.167f) % 1f
                    val x = w * ((0.12f + i * 0.16f) % 0.90f) + sin(t * 2f * PI + i).toFloat() * 12.dp.toPx()
                    val y = h * (t * 1.15f - 0.07f)
                    val s = (24.dp.toPx() + (i % 3) * 8.dp.toPx()).roundToInt()
                    val alpha = (0.16f + 0.14f * sin(t * PI).toFloat()).coerceIn(0f, 0.30f)
                    if (spriteBitmap != null) {
                        rotate(sin(t * 2f * PI + i).toFloat() * 12f, Offset(x, y)) {
                            drawImage(
                                image = spriteBitmap,
                                dstOffset = IntOffset((x - s / 2f).roundToInt(), (y - s / 2f).roundToInt()),
                                dstSize = IntSize(s, s),
                                alpha = alpha
                            )
                        }
                    }
                }
                for (i in 0 until 8) {
                    val t = (progress * 1.8f + i * 0.125f) % 1f
                    val x = w * ((i * 0.19f + 0.06f) % 0.92f)
                    val y = h * (1.06f - t * 1.15f)
                    drawLine(
                        color = (if (i % 2 == 0) accent else secondary).copy(alpha = (1f - t) * 0.32f),
                        start = Offset(x, y),
                        end = Offset(x, y + 20.dp.toPx()),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            HeroThemePreset.LOKI -> {
                // Falling exact golden Loki horned emblems + glowing emerald time-mist motes
                for (i in 0 until 6) {
                    val t = (progress + i * 0.167f) % 1f
                    val x = w * ((0.12f + i * 0.165f) % 0.90f) + cos(t * 2f * PI + i).toFloat() * 14.dp.toPx()
                    val y = h * (t * 1.14f - 0.07f)
                    val s = (28.dp.toPx() + (i % 3) * 10.dp.toPx()).roundToInt()
                    val alpha = (0.18f + 0.15f * sin(t * PI).toFloat()).coerceIn(0f, 0.33f)
                    if (spriteBitmap != null) {
                        rotate(progress * 50f * (if (i % 2 == 0) 1f else -1f) + i * 22f, Offset(x, y)) {
                            drawImage(
                                image = spriteBitmap,
                                dstOffset = IntOffset((x - s / 2f).roundToInt(), (y - s / 2f).roundToInt()),
                                dstSize = IntSize(s, s),
                                alpha = alpha
                            )
                        }
                    }
                }
                for (i in 0 until 10) {
                    val t = (progress * 1.3f + i * 0.10f) % 1f
                    val x = w * ((i * 0.17f + 0.04f) % 0.94f) + sin(t * 2f * PI + i).toFloat() * 10.dp.toPx()
                    val y = h * (1.04f - t * 1.12f)
                    drawCircle(accent.copy(alpha = sin(t * PI).toFloat() * 0.42f), 2.4.dp.toPx(), Offset(x, y))
                }
            }

            HeroThemePreset.IRON_MAN -> {
                // Rising golden-cyan repulsor sparks + soft falling Iron Man helmet badges
                for (i in 0 until 5) {
                    val t = (progress + i * 0.20f) % 1f
                    val x = w * ((0.14f + i * 0.18f) % 0.90f) + sin(t * 2f * PI + i).toFloat() * 12.dp.toPx()
                    val y = h * (t * 1.14f - 0.07f)
                    val s = (26.dp.toPx() + (i % 2) * 8.dp.toPx()).roundToInt()
                    val alpha = (0.16f + 0.14f * sin(t * PI).toFloat()).coerceIn(0f, 0.30f)
                    if (spriteBitmap != null) {
                        rotate(sin(t * 2f * PI + i).toFloat() * 10f, Offset(x, y)) {
                            drawImage(
                                image = spriteBitmap,
                                dstOffset = IntOffset((x - s / 2f).roundToInt(), (y - s / 2f).roundToInt()),
                                dstSize = IntSize(s, s),
                                alpha = alpha
                            )
                        }
                    }
                }
                for (i in 0 until 14) {
                    val t = (progress * 1.5f + i * 0.071f) % 1f
                    val x = w * ((i * 0.19f + 0.03f) % 0.95f)
                    val y = h * (1.06f - t * 1.14f)
                    drawCircle(
                        color = (if (i % 3 == 0) Color(0xFF38BDF8) else accent).copy(alpha = (1f - t) * 0.55f),
                        radius = 2.dp.toPx() + (i % 2) * 1.2.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }

            HeroThemePreset.CAPTAIN_AMERICA -> {
                // Falling slowly spinning exact red-white-blue vibranium star shields
                for (i in 0 until 6) {
                    val t = (progress + i * 0.167f) % 1f
                    val x = w * ((0.12f + i * 0.16f) % 0.90f) + sin(t * 2f * PI + i).toFloat() * 14.dp.toPx()
                    val y = h * (t * 1.16f - 0.08f)
                    val s = (28.dp.toPx() + (i % 3) * 8.dp.toPx()).roundToInt()
                    val alpha = (0.18f + 0.14f * sin(t * PI).toFloat()).coerceIn(0f, 0.32f)
                    if (spriteBitmap != null) {
                        rotate(progress * 160f * (if (i % 2 == 0) 1f else -1f) + i * 30f, Offset(x, y)) {
                            drawImage(
                                image = spriteBitmap,
                                dstOffset = IntOffset((x - s / 2f).roundToInt(), (y - s / 2f).roundToInt()),
                                dstSize = IntSize(s, s),
                                alpha = alpha
                            )
                        }
                    }
                }
            }

            HeroThemePreset.VENOM -> {
                // Floating exact Venom masks + eerie drifting symbiote tendrils
                for (i in 0 until 5) {
                    val t = (progress + i * 0.20f) % 1f
                    val x = w * ((0.14f + i * 0.19f) % 0.90f) + sin(t * 2f * PI + i).toFloat() * 14.dp.toPx()
                    val y = h * (t * 1.14f - 0.07f)
                    val s = (30.dp.toPx() + (i % 2) * 10.dp.toPx()).roundToInt()
                    val alpha = (0.18f + 0.14f * sin(t * PI).toFloat()).coerceIn(0f, 0.32f)
                    if (spriteBitmap != null) {
                        drawImage(
                            image = spriteBitmap,
                            dstOffset = IntOffset((x - s / 2f).roundToInt(), (y - s / 2f).roundToInt()),
                            dstSize = IntSize(s, s),
                            alpha = alpha
                        )
                    }
                }
                for (i in 0 until 5) {
                    val t = (progress + i * 0.20f + 0.10f) % 1f
                    val x = w * ((0.20f + i * 0.17f) % 0.92f)
                    val y = h * (t * 1.14f - 0.07f)
                    drawMiniSymbioteTendril(
                        center = Offset(x, y),
                        radius = 15.dp.toPx() + (i % 3) * 4.dp.toPx(),
                        rotationDeg = progress * 80f * (if (i % 2 == 0) 1f else -1f) + i * 45f,
                        color = Color.White.copy(alpha = 0.20f * sin(t * PI).toFloat())
                    )
                }
            }

            HeroThemePreset.THOR -> {
                // Storm rain + spinning Mjolnir hammers + crackling electric lightning bolt
                val rainCol = accent.copy(alpha = 0.20f)
                for (i in 0 until 16) {
                    val t = (progress * 3f + i * 0.09f) % 1f
                    val x = w * ((i * 0.13f + t * 0.14f) % 1f)
                    val y = h * t
                    drawLine(rainCol, Offset(x, y), Offset(x - 6.dp.toPx(), y + 18.dp.toPx()), 1.dp.toPx(), StrokeCap.Round)
                }
                for (i in 0 until 6) {
                    val t = (progress + i * 0.167f) % 1f
                    val x = w * ((0.14f + i * 0.165f) % 0.90f) + cos(t * 2f * PI + i).toFloat() * 12.dp.toPx()
                    val y = h * (t * 1.16f - 0.08f)
                    drawMiniMjolnir(
                        center = Offset(x, y),
                        size = 15.dp.toPx() + (i % 3) * 4.dp.toPx(),
                        rotationDeg = progress * 160f * (if (i % 2 == 0) 1f else -1f) + i * 35f,
                        color = Color.White.copy(alpha = 0.26f * sin(t * PI).toFloat()),
                        glow = accent.copy(alpha = 0.34f * sin(t * PI).toFloat())
                    )
                }
                val flash = if (progress in 0.72f..0.77f) 1f - abs(progress - 0.745f) / 0.025f else 0f
                if (flash > 0f) {
                    drawRect(accent.copy(alpha = 0.09f * flash))
                    val bolt = Path().apply {
                        moveTo(w * 0.78f, 0f)
                        lineTo(w * 0.67f, h * 0.14f)
                        lineTo(w * 0.74f, h * 0.14f)
                        lineTo(w * 0.63f, h * 0.32f)
                    }
                    drawPath(bolt, Color.White.copy(alpha = 0.70f * flash), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                }
            }

            HeroThemePreset.DEADPOOL -> {
                for (i in 0 until 7) {
                    val t = (progress + i * 0.143f) % 1f
                    val x = w * ((0.12f + i * 0.15f) % 0.90f) + sin(t * 2f * PI + i).toFloat() * 12.dp.toPx()
                    val y = h * (t * 1.16f - 0.08f)
                    val a = 0.30f * sin(t * PI).toFloat()
                    drawMiniCrossedKatanas(
                        center = Offset(x, y),
                        radius = 14.dp.toPx() + (i % 3) * 4.dp.toPx(),
                        rotationDeg = progress * 120f * (if (i % 2 == 0) 1f else -1f) + i * 40f,
                        bladeColor = Color.White.copy(alpha = a),
                        hiltColor = accent.copy(alpha = a * 1.25f)
                    )
                }
            }

            HeroThemePreset.BLACK_PANTHER -> {
                for (i in 0 until 6) {
                    val t = (progress + i * 0.167f) % 1f
                    val x = w * ((0.12f + i * 0.16f) % 0.90f) + sin(t * 2f * PI + i).toFloat() * 10.dp.toPx()
                    val y = h * (t * 1.16f - 0.08f)
                    val a = 0.36f * sin(t * PI).toFloat()
                    drawMiniClawSlash(
                        center = Offset(x, y),
                        size = 16.dp.toPx() + (i % 3) * 5.dp.toPx(),
                        rotationDeg = -22f + (i % 3) * 14f,
                        color = accent.copy(alpha = a),
                        core = Color.White.copy(alpha = a * 0.55f)
                    )
                }
                drawCircle(accent.copy(alpha = (1f - progress) * 0.09f), w * (0.18f + progress * 0.45f), Offset(w * 0.5f, h * 0.22f), style = Stroke(1.4.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.drawFallingCobweb(center: Offset, radius: Float, rotationDeg: Float, color: Color) {
    val sw = 0.9.dp.toPx()
    val spokes = 8
    rotate(degrees = rotationDeg, pivot = center) {
        for (i in 0 until spokes) {
            val a = (i * (360.0 / spokes)) * PI / 180.0
            drawLine(color, center, Offset(center.x + (radius * cos(a)).toFloat(), center.y + (radius * sin(a)).toFloat()), sw, StrokeCap.Round)
        }
        for (frac in listOf(0.36f, 0.68f, 0.96f)) {
            val rr = radius * frac
            val p = Path()
            for (i in 0 until spokes) {
                val a1 = (i * (360.0 / spokes)) * PI / 180.0
                val a2 = ((i + 1) * (360.0 / spokes)) * PI / 180.0
                val am = (a1 + a2) / 2.0
                val p1 = Offset(center.x + (rr * cos(a1)).toFloat(), center.y + (rr * sin(a1)).toFloat())
                val p2 = Offset(center.x + (rr * cos(a2)).toFloat(), center.y + (rr * sin(a2)).toFloat())
                val ctrl = Offset(center.x + (rr * 0.78f * cos(am)).toFloat(), center.y + (rr * 0.78f * sin(am)).toFloat())
                if (i == 0) p.moveTo(p1.x, p1.y)
                p.quadraticTo(ctrl.x, ctrl.y, p2.x, p2.y)
            }
            p.close()
            drawPath(p, color, style = Stroke(sw))
        }
    }
}

private fun DrawScope.drawMiniMjolnir(center: Offset, size: Float, rotationDeg: Float, color: Color, glow: Color) {
    rotate(rotationDeg, center) {
        drawRoundRect(
            color = glow,
            topLeft = Offset(center.x - size * 0.55f, center.y - size * 0.58f),
            size = Size(size * 1.1f, size * 0.52f),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(1.3.dp.toPx())
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(center.x - size * 0.50f, center.y - size * 0.53f),
            size = Size(size, size * 0.44f),
            cornerRadius = CornerRadius(1.5.dp.toPx())
        )
        drawLine(color, Offset(center.x, center.y - size * 0.08f), Offset(center.x, center.y + size * 0.65f), 2.4.dp.toPx(), StrokeCap.Round)
    }
}

private fun DrawScope.drawMiniCrossedKatanas(center: Offset, radius: Float, rotationDeg: Float, bladeColor: Color, hiltColor: Color) {
    rotate(rotationDeg, center) {
        for (sign in listOf(-1f, 1f)) {
            rotate(sign * 36f, center) {
                drawLine(bladeColor, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius * 0.38f), 1.4.dp.toPx(), StrokeCap.Round)
                drawLine(hiltColor, Offset(center.x - radius * 0.24f, center.y + radius * 0.38f), Offset(center.x + radius * 0.24f, center.y + radius * 0.38f), 1.8.dp.toPx(), StrokeCap.Round)
                drawLine(hiltColor, Offset(center.x, center.y + radius * 0.38f), Offset(center.x, center.y + radius * 0.90f), 2.2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawMiniClawSlash(center: Offset, size: Float, rotationDeg: Float, color: Color, core: Color) {
    rotate(rotationDeg, center) {
        for (i in -1..1) {
            val dx = i * size * 0.28f
            val p = Path().apply {
                moveTo(center.x + dx - size * 0.10f, center.y - size * 0.72f)
                quadraticTo(center.x + dx + size * 0.12f, center.y, center.x + dx - size * 0.08f, center.y + size * 0.72f)
            }
            drawPath(p, color, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(p, core, style = Stroke(0.9.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawMiniSymbioteTendril(center: Offset, radius: Float, rotationDeg: Float, color: Color) {
    rotate(rotationDeg, center) {
        for (i in 0 until 5) {
            val a = (i * 72.0) * PI / 180.0
            val p = Path().apply {
                moveTo(center.x, center.y)
                quadraticTo(
                    center.x + (radius * 0.55f * cos(a + 0.35)).toFloat(),
                    center.y + (radius * 0.55f * sin(a + 0.35)).toFloat(),
                    center.x + (radius * cos(a)).toFloat(),
                    center.y + (radius * sin(a)).toFloat()
                )
            }
            drawPath(p, color, style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
        }
        drawCircle(color, radius * 0.20f, center)
    }
}
