package com.noir.habittracker.ui.screens.habits

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.timer.HabitTimerState
import com.noir.habittracker.timer.HabitTimerStatus
import com.noir.habittracker.timer.formatTimerClock
import com.noir.habittracker.ui.components.GlassButton
import com.noir.habittracker.ui.components.GlassCard
import com.noir.habittracker.ui.components.GlassChip
import com.noir.habittracker.ui.components.GlassDialog
import com.noir.habittracker.ui.components.GlassSurface
import com.noir.habittracker.ui.components.toImageVector
import com.noir.habittracker.ui.theme.NoirFont
import com.noir.habittracker.ui.theme.NoirTheme
import com.noir.habittracker.ui.theme.SpaceGroteskFont
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val TIMER_PRESETS_MIN = listOf(1, 5, 10, 15, 20, 30, 45, 60)

@Composable
fun HabitTimerSection(
    timer: HabitTimerState,
    activeHabits: List<Habit>,
    onSelectHabit: (Long?, String) -> Unit,
    onSelectDurationSeconds: (Long) -> Unit,
    onAddSeconds: (Long) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onDismissAlarm: () -> Unit,
    onCompleteLinkedHabit: (Long) -> Unit
) {
    val palette = NoirTheme.palette
    val soundEngine = NoirTheme.soundEngine
    val soundsEnabled = NoirTheme.soundsEnabled
    val hapticsEnabled = NoirTheme.hapticsEnabled
    val haptic = LocalHapticFeedback.current
    var showCustomDialog by remember { mutableStateOf(false) }

    val linkedHabit = remember(timer.linkedHabitId, activeHabits) {
        activeHabits.firstOrNull { it.id == timer.linkedHabitId }
    }
    val ringColor = linkedHabit?.let { Color(it.colorHex) } ?: palette.accent

    val pulseTransition = rememberInfiniteTransition(label = "timerPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = timer.progress,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "timerProgress"
    )

    fun tapHaptic() {
        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Alarm Ringing Banner
        AnimatedVisibility(
            visible = timer.alarmRinging,
            enter = scaleIn(spring(dampingRatio = 0.65f)) + fadeIn(),
            exit = fadeOut()
        ) {
            GlassCard(
                fillColor = ringColor.copy(alpha = 0.22f),
                accentBorder = ringColor,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.NotificationsActive, null, tint = ringColor, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Time's Up!",
                                color = palette.textPrimary,
                                fontFamily = NoirFont,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = timer.linkedHabitName,
                                color = palette.textSecondary,
                                fontFamily = NoirFont,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (linkedHabit != null) {
                            GlassButton(
                                text = "Done",
                                accentColor = ringColor,
                                onClick = {
                                    tapHaptic()
                                    soundEngine?.playComplete(soundsEnabled)
                                    onDismissAlarm()
                                    onCompleteLinkedHabit(linkedHabit.id)
                                }
                            )
                        }
                        GlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            fillColor = Color(0x28FFFFFF),
                            shadowElevation = 0.dp,
                            onClick = {
                                tapHaptic()
                                soundEngine?.playUndo(soundsEnabled)
                                onDismissAlarm()
                            }
                        ) {
                            Text(
                                text = "Stop",
                                color = palette.textPrimary,
                                fontFamily = NoirFont,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Link Timer to Any Habit
        if (activeHabits.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item(key = "focus_none") {
                    GlassChip(
                        label = "Focus",
                        selected = timer.linkedHabitId == null,
                        onClick = {
                            tapHaptic()
                            soundEngine?.playPop(soundsEnabled)
                            onSelectHabit(null, "Focus Timer")
                        }
                    )
                }
                items(activeHabits, key = { it.id }) { habit ->
                    GlassChip(
                        label = habit.name,
                        selected = timer.linkedHabitId == habit.id,
                        onClick = {
                            tapHaptic()
                            soundEngine?.playPop(soundsEnabled)
                            onSelectHabit(habit.id, habit.name)
                        },
                        leading = {
                            Icon(
                                imageVector = habit.icon.toImageVector(),
                                contentDescription = null,
                                tint = Color(habit.colorHex),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }
            }
        }

        // 3. Main Animated Circular Countdown Dial
        GlassCard(
            elevated = true,
            contentPadding = PaddingValues(vertical = 28.dp, horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(248.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Ambient breathing halo while running
                    if (timer.status == HabitTimerStatus.RUNNING || timer.alarmRinging) {
                        Box(
                            modifier = Modifier
                                .size(226.dp)
                                .graphicsLayer {
                                    scaleX = pulse
                                    scaleY = pulse
                                    alpha = if (timer.alarmRinging) 0.50f else 0.24f
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(ringColor.copy(alpha = 0.55f), Color.Transparent)
                                    )
                                )
                        )
                    }

                    Canvas(modifier = Modifier.size(234.dp)) {
                        val strokeW = 11.dp.toPx()
                        val inset = strokeW / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val topLeft = Offset(inset, inset)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val tickR = size.width / 2f - inset - 16.dp.toPx()

                        // Subtle Swiss dial ticks
                        for (i in 0 until 60) {
                            val angle = (i * 6.0 - 90.0) * PI / 180.0
                            val major = i % 5 == 0
                            val len = if (major) 7.dp.toPx() else 3.5.dp.toPx()
                            val p1 = Offset(
                                center.x + cos(angle).toFloat() * tickR,
                                center.y + sin(angle).toFloat() * tickR
                            )
                            val p2 = Offset(
                                center.x + cos(angle).toFloat() * (tickR - len),
                                center.y + sin(angle).toFloat() * (tickR - len)
                            )
                            drawLine(
                                color = if (major) Color(0x45FFFFFF) else Color(0x1EFFFFFF),
                                start = p1,
                                end = p2,
                                strokeWidth = if (major) 1.6.dp.toPx() else 1.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Background track
                        drawArc(
                            color = Color(0x1FFFFFFF),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )

                        // Remaining sweep arc
                        val sweep = ((1f - animatedProgress) * 360f).coerceIn(0f, 360f)
                        if (sweep > 0.5f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(ringColor, ringColor.copy(alpha = 0.65f), ringColor)
                                ),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (timer.status == HabitTimerStatus.FINISHED) Icons.Outlined.CheckCircle else Icons.Outlined.Alarm,
                                contentDescription = null,
                                tint = ringColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = when (timer.status) {
                                    HabitTimerStatus.RUNNING -> "RUNNING"
                                    HabitTimerStatus.PAUSED -> "PAUSED"
                                    HabitTimerStatus.FINISHED -> "DONE"
                                    HabitTimerStatus.IDLE -> "ALARM ON"
                                },
                                color = ringColor,
                                fontFamily = NoirFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.6.sp
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = formatTimerClock(timer.remainingSeconds),
                            color = palette.textPrimary,
                            fontFamily = SpaceGroteskFont,
                            fontSize = if (timer.remainingSeconds >= 3600) 40.sp else 52.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.6).sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = timer.linkedHabitName,
                            color = palette.textSecondary,
                            fontFamily = NoirFont,
                            fontSize = 12.5.sp
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Quick adjust row: -1m | +1m | +5m
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimerAdjustPill("-1m") {
                        tapHaptic()
                        soundEngine?.playTimerTick(soundsEnabled)
                        onAddSeconds(-60L)
                    }
                    TimerAdjustPill("+1m") {
                        tapHaptic()
                        soundEngine?.playTimerTick(soundsEnabled)
                        onAddSeconds(60L)
                    }
                    TimerAdjustPill("+5m") {
                        tapHaptic()
                        soundEngine?.playTimerTick(soundsEnabled)
                        onAddSeconds(300L)
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Primary controls: Reset | Play/Pause | Custom
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassSurface(
                        modifier = Modifier
                            .size(54.dp)
                            .clickable {
                                tapHaptic()
                                soundEngine?.playUndo(soundsEnabled)
                                onStop()
                            },
                        shape = CircleShape,
                        fillColor = palette.glassFill,
                        shadowElevation = 0.dp
                    ) {
                        Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (timer.status == HabitTimerStatus.RUNNING || timer.status == HabitTimerStatus.PAUSED) {
                                    Icons.Rounded.Stop
                                } else {
                                    Icons.Rounded.Refresh
                                },
                                contentDescription = "Reset",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    val isRunning = timer.status == HabitTimerStatus.RUNNING
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(ringColor)
                            .clickable {
                                tapHaptic()
                                if (isRunning) {
                                    soundEngine?.playPause(soundsEnabled)
                                    onPause()
                                } else {
                                    soundEngine?.playStart(soundsEnabled)
                                    onStartOrResume()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isRunning) "Pause" else "Start",
                            tint = Color(0xFF07120A),
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    GlassSurface(
                        modifier = Modifier
                            .size(54.dp)
                            .clickable {
                                tapHaptic()
                                soundEngine?.playPop(soundsEnabled)
                                showCustomDialog = true
                            },
                        shape = CircleShape,
                        fillColor = palette.glassFill,
                        shadowElevation = 0.dp
                    ) {
                        Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "SET",
                                color = palette.textPrimary,
                                fontFamily = NoirFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }
            }
        }

        // 4. Duration Presets Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(TIMER_PRESETS_MIN, key = { it }) { mins ->
                val sec = mins * 60L
                val selected = timer.status == HabitTimerStatus.IDLE && timer.totalSeconds == sec
                GlassChip(
                    label = "${mins}m",
                    selected = selected,
                    onClick = {
                        tapHaptic()
                        soundEngine?.playPop(soundsEnabled)
                        onSelectDurationSeconds(sec)
                    }
                )
            }
        }
    }

    if (showCustomDialog) {
        var minsText by remember { mutableStateOf((timer.totalSeconds / 60L).coerceAtLeast(1L).toString()) }
        var secsText by remember { mutableStateOf((timer.totalSeconds % 60L).toString()) }
        GlassDialog(
            onDismissRequest = { showCustomDialog = false },
            title = "Custom Timer",
            content = {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = minsText,
                        onValueChange = { minsText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Min") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ringColor,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                    OutlinedTextField(
                        value = secsText,
                        onValueChange = { secsText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Sec") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ringColor,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                }
            },
            actions = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text("Cancel", color = palette.textMuted, fontFamily = NoirFont)
                }
                GlassButton(
                    text = "Apply",
                    accentColor = ringColor,
                    onClick = {
                        val m = minsText.toLongOrNull() ?: 0L
                        val s = (secsText.toLongOrNull() ?: 0L).coerceIn(0L, 59L)
                        val total = (m * 60L + s).coerceAtLeast(10L)
                        tapHaptic()
                        soundEngine?.playComplete(soundsEnabled)
                        onSelectDurationSeconds(total)
                        showCustomDialog = false
                    }
                )
            }
        )
    }
}

@Composable
private fun TimerAdjustPill(label: String, onClick: () -> Unit) {
    val palette = NoirTheme.palette
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.glassFill)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = palette.textPrimary,
            fontFamily = SpaceGroteskFont,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
