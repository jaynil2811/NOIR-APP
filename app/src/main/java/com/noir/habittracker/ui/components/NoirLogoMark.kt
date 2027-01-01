package com.noir.habittracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.noir.habittracker.ui.theme.NoirTheme

/** Crisp vector mini-mark matching the uploaded NOIR horizon-dome logo. */
@Composable
fun NoirLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    accentColor: Color = NoirTheme.palette.accent
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val horizonY = h * 0.62f
        val domeR = w * 0.28f

        // Subtle ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(cx, horizonY - domeR * 0.35f),
                radius = w * 0.48f
            ),
            center = Offset(cx, horizonY - domeR * 0.35f),
            radius = w * 0.48f
        )

        // Semicircular dome gradient pearl-white -> soft accent
        val domePath = Path().apply {
            arcTo(
                rect = Rect(
                    left = cx - domeR,
                    top = horizonY - domeR - h * 0.04f,
                    right = cx + domeR,
                    bottom = horizonY + domeR - h * 0.04f
                ),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            close()
        }
        drawPath(
            path = domePath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFF2FAF4), accentColor),
                startY = horizonY - domeR,
                endY = horizonY
            )
        )

        // Crisp white horizon line
        drawLine(
            color = Color.White,
            start = Offset(w * 0.12f, horizonY),
            end = Offset(w * 0.88f, horizonY),
            strokeWidth = (w * 0.065f).coerceAtLeast(1.4f),
            cap = StrokeCap.Round
        )

        // Subtle reflection line
        drawLine(
            color = Color(0xFF727673),
            start = Offset(w * 0.28f, h * 0.78f),
            end = Offset(w * 0.72f, h * 0.78f),
            strokeWidth = (w * 0.052f).coerceAtLeast(1.1f),
            cap = StrokeCap.Round
        )
    }
}
