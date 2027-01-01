package com.noir.habittracker.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.model.DailyActivityPoint
import com.noir.habittracker.ui.theme.NoirTheme

@Composable
fun WeeklyActivityBarChart(
    points: List<DailyActivityPoint>,
    accentColor: Color = NoirTheme.palette.accent,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(points) { target = 1f }
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "barChartProgress"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val count = points.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.42f).coerceAtMost(24.dp.toPx())
            val maxHeight = size.height - 12.dp.toPx()

            // Subtle baseline
            drawLine(
                color = Color(0x14FFFFFF),
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx()
            )

            points.forEachIndexed { index, point ->
                val centerX = slotWidth * index + slotWidth / 2f
                val left = centerX - barWidth / 2f

                // Track pill
                drawRoundRect(
                    color = Color(0x10FFFFFF),
                    topLeft = Offset(left, size.height - maxHeight),
                    size = Size(barWidth, maxHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )

                val ratio = (point.ratio * progress).coerceIn(0f, 1f)
                if (ratio > 0.01f) {
                    val h = (maxHeight * ratio).coerceAtLeast(barWidth * 0.6f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(accentColor, accentColor.copy(alpha = 0.55f)),
                            startY = size.height - h,
                            endY = size.height
                        ),
                        topLeft = Offset(left, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, point ->
                val isToday = idx == points.lastIndex
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = point.label,
                        color = if (isToday) palette.textPrimary else palette.textMuted,
                        fontSize = 11.sp,
                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyProgressLineChart(
    points: List<DailyActivityPoint>,
    accentColor: Color = NoirTheme.palette.accent,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val linePath = remember { Path() }
    val fillPath = remember { Path() }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            if (points.size < 2) return@Canvas
            val topPad = 10.dp.toPx()
            val bottomPad = 6.dp.toPx()
            val usableHeight = size.height - topPad - bottomPad
            val stepX = size.width / (points.size - 1)

            // Subtle guide lines at 50% and 100%
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = topPad + usableHeight * frac
                drawLine(
                    color = Color(0x10FFFFFF),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            linePath.reset()
            fillPath.reset()

            val coords = points.mapIndexed { i, p ->
                Offset(
                    x = i * stepX,
                    y = topPad + usableHeight * (1f - p.ratio)
                )
            }

            linePath.moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val curr = coords[i]
                val midX = (prev.x + curr.x) / 2f
                linePath.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }

            fillPath.addPath(linePath)
            fillPath.lineTo(coords.last().x, size.height)
            fillPath.lineTo(coords.first().x, size.height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.24f), Color.Transparent),
                    startY = topPad,
                    endY = size.height
                )
            )
            drawPath(
                path = linePath,
                color = accentColor,
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Highlight latest point
            val last = coords.last()
            drawCircle(
                color = palette.background,
                radius = 5.5.dp.toPx(),
                center = last
            )
            drawCircle(
                color = accentColor,
                radius = 3.5.dp.toPx(),
                center = last
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (points.isNotEmpty()) {
                Text(
                    text = "30d ago",
                    color = palette.textMuted,
                    fontSize = 10.5.sp
                )
                Text(
                    text = "15d ago",
                    color = palette.textMuted,
                    fontSize = 10.5.sp
                )
                Text(
                    text = "Today",
                    color = palette.textPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
