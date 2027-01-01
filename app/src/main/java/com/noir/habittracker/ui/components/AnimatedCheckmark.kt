package com.noir.habittracker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.noir.habittracker.ui.theme.NoirTheme

@Composable
fun AnimatedCheckmarkButton(
    checked: Boolean,
    accentColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    description: String = if (checked) "Mark habit incomplete" else "Mark habit complete"
) {
    val palette = NoirTheme.palette
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = NoirTheme.hapticsEnabled
    val soundsEnabled = NoirTheme.soundsEnabled
    val soundEngine = NoirTheme.soundEngine

    val bgColor by animateColorAsState(
        targetValue = if (checked) accentColor else Color(0x0DFFFFFF),
        animationSpec = tween(durationMillis = 220),
        label = "checkBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) accentColor else palette.borderHighlight,
        animationSpec = tween(durationMillis = 220),
        label = "checkBorder"
    )
    val scale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.94f,
        animationSpec = spring(
            dampingRatio = 0.52f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkScale"
    )
    val pathProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "checkPath"
    )

    val checkPath = remember { Path() }
    val drawnPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    // 48dp minimum touch target wrapping the sleek 32dp visual circle.
    Box(
        modifier = modifier
            .size(44.dp)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Checkbox,
                onClick = {
                    if (hapticsEnabled) {
                        haptics.performHapticFeedback(
                            if (checked) HapticFeedbackType.TextHandleMove
                            else HapticFeedbackType.LongPress
                        )
                    }
                    if (checked) {
                        soundEngine?.playUndo(soundsEnabled)
                    } else {
                        soundEngine?.playComplete(soundsEnabled)
                    }
                    onToggle()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(bgColor)
                .border(1.4.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (pathProgress > 0.01f) {
                Canvas(modifier = Modifier.size(size * 0.52f)) {
                    val w = this.size.width
                    val h = this.size.height
                    checkPath.reset()
                    checkPath.moveTo(w * 0.14f, h * 0.52f)
                    checkPath.lineTo(w * 0.40f, h * 0.78f)
                    checkPath.lineTo(w * 0.88f, h * 0.24f)

                    pathMeasure.setPath(checkPath, false)
                    drawnPath.reset()
                    pathMeasure.getSegment(0f, pathMeasure.length * pathProgress, drawnPath, true)

                    drawPath(
                        path = drawnPath,
                        color = palette.onAccent,
                        style = Stroke(
                            width = 2.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}
