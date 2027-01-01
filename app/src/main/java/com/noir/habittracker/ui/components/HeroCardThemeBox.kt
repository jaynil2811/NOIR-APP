package com.noir.habittracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.noir.habittracker.domain.model.HeroCardTheme
import com.noir.habittracker.ui.theme.NoirRadii
import com.noir.habittracker.ui.theme.NoirTheme

/**
 * 14 Pinterest-inspired, ultra-clean dark aesthetic card themes for the Home Today square.
 * Every theme keeps crisp foreground contrast so the Daily Dial progress ring & text pop effortlessly.
 */
@Composable
fun ThemedHeroCard(
    theme: HeroCardTheme,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(NoirRadii.CardLarge),
    contentPadding: PaddingValues = PaddingValues(20.dp),
    accentHighlight: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = NoirTheme.palette
    val accent = palette.accent

    val borderBrush: Brush = when {
        theme == HeroCardTheme.PRISM_RIM -> Brush.linearGradient(
            listOf(accent.copy(alpha = 0.85f), Color(0xFF7DB8FF).copy(alpha = 0.55f), Color(0xFFD4C4FF).copy(alpha = 0.6f))
        )
        theme == HeroCardTheme.MATTE_INK -> Brush.linearGradient(
            listOf(Color(0x28FFFFFF), Color(0x10FFFFFF))
        )
        accentHighlight -> Brush.linearGradient(
            listOf(accent.copy(alpha = 0.68f), Color(0x14FFFFFF))
        )
        theme == HeroCardTheme.GLACIER -> Brush.linearGradient(
            listOf(Color(0x66D6EEFF), Color(0x14AEE2FF))
        )
        theme == HeroCardTheme.HORIZON -> Brush.linearGradient(
            listOf(Color(0x38FFFFFF), Color(0x45FFA94D))
        )
        theme == HeroCardTheme.VELVET -> Brush.linearGradient(
            listOf(Color(0x48FFC0D9), Color(0x16B85D82))
        )
        theme == HeroCardTheme.SMOKED_PEARL -> Brush.linearGradient(
            listOf(Color(0x60FFFFFF), Color(0x14FFFFFF))
        )
        else -> Brush.linearGradient(
            listOf(palette.borderTopLeft, palette.borderBottomRight)
        )
    }

    val borderWidth: Dp = when {
        theme == HeroCardTheme.PRISM_RIM -> 1.5.dp
        accentHighlight -> 1.2.dp
        else -> 1.dp
    }

    Box(
        modifier = modifier
            .shadow(10.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .border(borderWidth, borderBrush, shape)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawHeroCardBackground(theme = theme, accent = accent, secondary = palette.auroraSecondary)
        }
        Box(modifier = Modifier.padding(contentPadding), content = content)
    }
}

private fun DrawScope.drawHeroCardBackground(
    theme: HeroCardTheme,
    accent: Color,
    secondary: Color
) {
    val w = size.width
    val h = size.height

    when (theme) {
        HeroCardTheme.GLASS -> {
            drawRect(Color(0xFF0E1013))
            drawRect(
                Brush.linearGradient(
                    colors = listOf(Color(0x1AFFFFFF), Color(0x06FFFFFF), Color(0x0EFFFFFF)),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )
            // Soft top specular lip
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color(0x14FFFFFF), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.28f
                )
            )
        }

        HeroCardTheme.MATTE_INK -> {
            drawRect(Color(0xFF090A0C))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.06f), Color.Transparent),
                    center = Offset(w * 0.8f, h * 0.5f),
                    radius = w * 0.55f
                ),
                center = Offset(w * 0.8f, h * 0.5f),
                radius = w * 0.55f
            )
        }

        HeroCardTheme.AURORA_MESH -> {
            drawRect(Color(0xFF0A0D12))
            drawCircle(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.26f), Color.Transparent),
                    Offset(w * 0.14f, h * 0.18f), w * 0.62f
                ),
                w * 0.62f, Offset(w * 0.14f, h * 0.18f)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(secondary.copy(alpha = 0.24f), Color.Transparent),
                    Offset(w * 0.88f, h * 0.82f), w * 0.58f
                ),
                w * 0.58f, Offset(w * 0.88f, h * 0.82f)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFD4C4FF).copy(alpha = 0.16f), Color.Transparent),
                    Offset(w * 0.60f, h * 0.15f), w * 0.45f
                ),
                w * 0.45f, Offset(w * 0.60f, h * 0.15f)
            )
        }

        HeroCardTheme.EDITORIAL -> {
            drawRect(Color(0xFF0D0E10))
            drawRect(
                Brush.linearGradient(
                    listOf(Color(0x14FFFFFF), Color.Transparent, Color(0x0AFFFFFF)),
                    Offset.Zero, Offset(w, h)
                )
            )
            val m = 6.dp.toPx()
            val len = 9.dp.toPx()
            val stroke = 1.dp.toPx()
            val tick = Color(0x42FFFFFF)
            // Subtle architectural corner crosshair ticks
            drawLine(tick, Offset(m, m), Offset(m + len, m), stroke)
            drawLine(tick, Offset(m, m), Offset(m, m + len), stroke)
            drawLine(tick, Offset(w - m, h - m), Offset(w - m - len, h - m), stroke)
            drawLine(tick, Offset(w - m, h - m), Offset(w - m, h - m - len), stroke)
        }

        HeroCardTheme.PRISM_RIM -> {
            drawRect(Color(0xFF0B0D12))
            drawRect(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.10f), Color(0x06FFFFFF), Color(0xFFD4C4FF).copy(alpha = 0.10f)),
                    Offset.Zero, Offset(w, h)
                )
            )
        }

        HeroCardTheme.BLUEPRINT -> {
            drawRect(Color(0xFF0B0E14))
            drawRect(
                Brush.radialGradient(
                    listOf(secondary.copy(alpha = 0.12f), Color.Transparent),
                    Offset(w * 0.78f, h * 0.48f), w * 0.55f
                )
            )
            val step = 16.dp.toPx()
            val r = 0.9.dp.toPx()
            val dotColor = Color(0x20FFFFFF)
            var y = step
            while (y < h) {
                var x = step
                while (x < w) {
                    drawCircle(dotColor, r, Offset(x, y))
                    x += step
                }
                y += step
            }
        }

        HeroCardTheme.HORIZON -> {
            drawRect(Color(0xFF0B0908))
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color(0x08FFFFFF), Color(0x00000000), Color(0xFFFF8C42).copy(alpha = 0.24f)),
                    startY = 0f,
                    endY = h
                )
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFFFD479).copy(alpha = 0.18f), Color.Transparent),
                    Offset(w * 0.5f, h * 1.15f), w * 0.72f
                ),
                w * 0.72f, Offset(w * 0.5f, h * 1.15f)
            )
        }

        HeroCardTheme.GLACIER -> {
            drawRect(Color(0xFF091016))
            drawRect(
                Brush.linearGradient(
                    listOf(Color(0xFFBCE6FF).copy(alpha = 0.20f), Color(0x08FFFFFF), Color(0xFF7FC4ED).copy(alpha = 0.10f)),
                    Offset.Zero, Offset(w, h)
                )
            )
            // Soft diagonal frosted light beam
            val beam = Path().apply {
                moveTo(w * 0.08f, 0f)
                lineTo(w * 0.34f, 0f)
                lineTo(w * 0.06f, h)
                lineTo(-w * 0.12f, h)
                close()
            }
            drawPath(beam, color = Color(0x0CFFFFFF))
        }

        HeroCardTheme.VELVET -> {
            drawRect(Color(0xFF100B0F))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFFF8FAB).copy(alpha = 0.20f), Color.Transparent),
                    Offset(w * 0.2f, h * 0.88f), w * 0.64f
                ),
                w * 0.64f, Offset(w * 0.2f, h * 0.88f)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFD4C4FF).copy(alpha = 0.14f), Color.Transparent),
                    Offset(w * 0.85f, h * 0.15f), w * 0.52f
                ),
                w * 0.52f, Offset(w * 0.85f, h * 0.15f)
            )
        }

        HeroCardTheme.SAGE_MIST -> {
            drawRect(Color(0xFF080E0B))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFF7ED9A4).copy(alpha = 0.20f), Color.Transparent),
                    Offset(w * 0.16f, h * 0.18f), w * 0.62f
                ),
                w * 0.62f, Offset(w * 0.16f, h * 0.18f)
            )
            // Delicate botanical concentric ripple arcs in corner
            val center = Offset(w * 0.96f, h * 0.96f)
            val ringCol = Color(0x18B7F7C2)
            drawCircle(ringCol, w * 0.26f, center, style = Stroke(1.dp.toPx()))
            drawCircle(ringCol, w * 0.40f, center, style = Stroke(1.dp.toPx()))
        }

        HeroCardTheme.BRUTALIST -> {
            drawRect(Color(0xFF0C0C0E))
            val spacing = 14.dp.toPx()
            val stripe = Color(0x0BFFFFFF)
            var x = -h
            while (x < w + h) {
                drawLine(stripe, Offset(x, 0f), Offset(x + h * 0.65f, h), strokeWidth = 1.dp.toPx())
                x += spacing
            }
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color(0xAA0C0C0E), Color(0x330C0C0E), Color(0x770C0C0E))
                )
            )
        }

        HeroCardTheme.STARDUST -> {
            drawRect(
                Brush.verticalGradient(listOf(Color(0xFF090C18), Color(0xFF06070B)))
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFF818CF8).copy(alpha = 0.18f), Color.Transparent),
                    Offset(w * 0.72f, h * 0.22f), w * 0.56f
                ),
                w * 0.56f, Offset(w * 0.72f, h * 0.22f)
            )
            // Curated deterministic stars (no flicker, zero allocations)
            val stars = arrayOf(
                0.08f to 0.22f, 0.16f to 0.68f, 0.28f to 0.14f, 0.36f to 0.80f,
                0.48f to 0.26f, 0.58f to 0.76f, 0.67f to 0.12f, 0.82f to 0.86f,
                0.91f to 0.18f, 0.44f to 0.52f, 0.24f to 0.42f, 0.75f to 0.60f
            )
            stars.forEachIndexed { idx, (fx, fy) ->
                val r = if (idx % 3 == 0) 1.5.dp.toPx() else 0.9.dp.toPx()
                drawCircle(Color.White.copy(alpha = if (idx % 2 == 0) 0.52f else 0.28f), r, Offset(w * fx, h * fy))
            }
        }

        HeroCardTheme.CYBER_HUD -> {
            drawRect(Color(0xFF080A0D))
            drawRect(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.12f), Color.Transparent),
                    Offset(w * 0.8f, h * 0.5f), w * 0.52f
                )
            )
            val m = 6.dp.toPx()
            val len = 11.dp.toPx()
            val sw = 1.4.dp.toPx()
            val bc = accent.copy(alpha = 0.55f)
            // Crisp L-brackets at all 4 corners
            drawLine(bc, Offset(m, m), Offset(m + len, m), sw, StrokeCap.Round)
            drawLine(bc, Offset(m, m), Offset(m, m + len), sw, StrokeCap.Round)
            drawLine(bc, Offset(w - m, m), Offset(w - m - len, m), sw, StrokeCap.Round)
            drawLine(bc, Offset(w - m, m), Offset(w - m, m + len), sw, StrokeCap.Round)
            drawLine(bc, Offset(m, h - m), Offset(m + len, h - m), sw, StrokeCap.Round)
            drawLine(bc, Offset(m, h - m), Offset(m, h - m - len), sw, StrokeCap.Round)
            drawLine(bc, Offset(w - m, h - m), Offset(w - m - len, h - m), sw, StrokeCap.Round)
            drawLine(bc, Offset(w - m, h - m), Offset(w - m, h - m - len), sw, StrokeCap.Round)
        }

        HeroCardTheme.SMOKED_PEARL -> {
            drawRect(Color(0xFF101114))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0x32E5E7EB), Color(0x0E9CA3AF), Color.Transparent),
                    Offset(w * 0.06f, h * 0.04f), w * 0.90f
                ),
                w * 0.90f, Offset(w * 0.06f, h * 0.04f)
            )
        }
    }
}
