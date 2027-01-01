package com.noir.habittracker.ui.screens.run

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.model.RoutePoint
import com.noir.habittracker.run.formatDuration
import com.noir.habittracker.run.formatPace
import com.noir.habittracker.ui.theme.NoirFont
import com.noir.habittracker.ui.theme.SpaceGroteskFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

/**
 * 5-second Strava-inspired cinematic reveal played when the user taps Stop/Finish:
 * - Animated radial pulse aura
 * - Live GPS route trace drawing from Start -> Finish with a glowing comet head
 * - Rolling KM / Pace / Time / Calories count-up
 * - Animated checkmark badge + tap-to-skip pill
 */
@Composable
fun SavingRunRevealOverlay(
    distanceKm: Double,
    avgPaceSecPerKm: Int,
    durationSeconds: Long,
    caloriesKcal: Int,
    steps: Int,
    routePoints: List<RoutePoint>,
    accent: Color,
    isWalk: Boolean,
    onRevealComplete: () -> Unit
) {
    val routeProgress = remember { Animatable(0f) }
    val countProgress = remember { Animatable(0f) }
    val checkScale = remember { Animatable(0f) }
    val auraAlpha = remember { Animatable(0.0f) }

    LaunchedEffect(Unit) {
        launch {
            auraAlpha.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
        launch {
            routeProgress.animateTo(1f, tween(2_700, easing = FastOutSlowInEasing))
        }
        launch {
            delay(450L)
            countProgress.animateTo(1f, tween(2_600, easing = FastOutSlowInEasing))
        }
        delay(3_250L)
        checkScale.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow))
        delay(1_750L)
        onRevealComplete()
    }

    val shownKm = distanceKm * countProgress.value
    val shownKcal = (caloriesKcal * countProgress.value).toInt()
    val shownSteps = (steps * countProgress.value).toInt()
    val shownTime = (durationSeconds * countProgress.value).toLong()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5000000))
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 28.dp)
    ) {
        // Ambient radial pulse aura
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = auraAlpha.value }
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                        radius = 780f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Checkmark badge pops in during second half
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer {
                        val s = checkScale.value
                        scaleX = s
                        scaleY = s
                        alpha = s.coerceIn(0f, 1f)
                    }
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Complete",
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = if (isWalk) "WALK COMPLETE" else "RUN COMPLETE",
                color = accent,
                fontFamily = SpaceGroteskFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.2.sp
            )

            Spacer(Modifier.height(22.dp))

            // Animated GPS Route Drawing Canvas
            if (routePoints.size >= 2) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    val avgLat = routePoints.map { it.lat }.average()
                    val lngScale = cos(avgLat * PI / 180.0).coerceAtLeast(0.2)
                    val xs = routePoints.map { it.lng * lngScale }
                    val ys = routePoints.map { it.lat }
                    val minX = xs.minOrNull() ?: return@Canvas
                    val maxX = xs.maxOrNull() ?: return@Canvas
                    val minY = ys.minOrNull() ?: return@Canvas
                    val maxY = ys.maxOrNull() ?: return@Canvas
                    val spanX = max(maxX - minX, 0.0001)
                    val spanY = max(maxY - minY, 0.0001)
                    val pad = 20.dp.toPx()
                    val availW = size.width - pad * 2f
                    val availH = size.height - pad * 2f
                    val scale = min(availW / spanX, availH / spanY)
                    val ox = pad + (availW - (spanX * scale).toFloat()) / 2f
                    val oy = pad + (availH - (spanY * scale).toFloat()) / 2f

                    val mapped = routePoints.indices.map { i ->
                        Offset(
                            ox + ((xs[i] - minX) * scale).toFloat(),
                            size.height - oy - ((ys[i] - minY) * scale).toFloat()
                        )
                    }
                    val fullPath = Path().apply {
                        moveTo(mapped.first().x, mapped.first().y)
                        for (i in 1 until mapped.size) {
                            val p0 = mapped[i - 1]
                            val p1 = mapped[i]
                            quadraticTo(p0.x, p0.y, (p0.x + p1.x) / 2f, (p0.y + p1.y) / 2f)
                        }
                        lineTo(mapped.last().x, mapped.last().y)
                    }
                    val pm = PathMeasure()
                    pm.setPath(fullPath, false)
                    val drawLen = pm.length * routeProgress.value
                    val partial = Path()
                    pm.getSegment(0f, drawLen, partial, true)

                    // Subtle ghost full path
                    drawPath(
                        fullPath,
                        color = Color(0x1EFFFFFF),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Glow trail
                    drawPath(
                        partial,
                        color = accent.copy(alpha = 0.30f),
                        style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Core route line
                    drawPath(
                        partial,
                        color = accent,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    val head = pm.getPosition(drawLen)
                    if (head != Offset.Unspecified) {
                        drawCircle(accent.copy(alpha = 0.38f), radius = 14.dp.toPx(), center = head)
                        drawCircle(Color.White, radius = 5.5.dp.toPx(), center = head)
                    }
                }
                Spacer(Modifier.height(26.dp))
            }

            // Rolling Big Distance Readout
            Text(
                text = String.format(Locale.ENGLISH, "%.2f", shownKm),
                color = Color.White,
                fontFamily = SpaceGroteskFont,
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-2.6).sp
            )
            Text(
                text = "KILOMETERS",
                color = Color(0x99FFFFFF),
                fontFamily = SpaceGroteskFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.4.sp
            )

            Spacer(Modifier.height(30.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                RevealStat("TIME", formatDuration(shownTime))
                RevealStat("PACE", formatPace(avgPaceSecPerKm))
                RevealStat("KCAL", "$shownKcal")
                if (steps > 0) RevealStat("STEPS", "$shownSteps")
            }
        }

        // Subtle Skip button at bottom center
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(99.dp))
                .background(Color(0x1CFFFFFF))
                .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(99.dp))
                .clickable(onClick = onRevealComplete)
                .padding(horizontal = 20.dp, vertical = 9.dp)
        ) {
            Text(
                text = "Skip",
                color = Color(0xCCFFFFFF),
                fontFamily = NoirFont,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun RevealStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = Color.White,
            fontFamily = SpaceGroteskFont,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = Color(0x88FFFFFF),
            fontFamily = NoirFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp
        )
    }
}
