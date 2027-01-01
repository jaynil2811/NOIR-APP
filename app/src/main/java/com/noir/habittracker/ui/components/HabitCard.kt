package com.noir.habittracker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.model.HabitIcon
import com.noir.habittracker.domain.model.HabitTodayItem
import com.noir.habittracker.domain.model.formatStreakLabel
import com.noir.habittracker.ui.theme.NoirFont
import com.noir.habittracker.ui.theme.NoirRadii
import com.noir.habittracker.ui.theme.NoirTheme

/**
 * Transparent Liquid Glass icon badge with crisp outlined vector icon (4K-sharp, zero emojis).
 */
@Composable
fun HabitBadgeVisual(
    icon: HabitIcon,
    accent: Color,
    dimmed: Boolean = false,
    size: Dp = 44.dp
) {
    val isWinter = NoirTheme.seasonEffect == com.noir.habittracker.domain.model.SeasonEffect.WINTER
    GlassSurface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(15.dp),
        fillColor = Color(0x0DFFFFFF),
        topBorderColor = accent.copy(alpha = if (dimmed) 0.25f else 0.45f),
        bottomBorderColor = Color(0x0CFFFFFF),
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon.toImageVector(),
                contentDescription = icon.label,
                tint = if (dimmed) accent.copy(alpha = 0.65f) else accent,
                modifier = Modifier.size(size * 0.50f)
            )
            if (isWinter) {
                SnowCapOverlay(
                    modifier = Modifier.matchParentSize(),
                    heightRatio = 0.24f
                )
            }
        }
    }
}

/**
 * Clean, distraction-free Home habit card (no edit icon beside the checkmark; tap card to view/edit/notes).
 */
@Composable
fun HabitTodayCard(
    item: HabitTodayItem,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val habit = item.habit
    val accent = Color(habit.colorHex)
    val completed = item.isCompletedToday

    val cardFill by animateColorAsState(
        targetValue = if (completed) palette.glassFillStrong else palette.glassFill,
        animationSpec = tween(220),
        label = "habitCardBg"
    )
    val titleColor by animateColorAsState(
        targetValue = if (completed) palette.textSecondary else palette.textPrimary,
        animationSpec = tween(200),
        label = "habitTitleColor"
    )

    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(NoirRadii.Card),
        fillColor = cardFill,
        accentBorder = if (completed) accent else null,
        contentPadding = PaddingValues(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HabitBadgeVisual(
                icon = habit.icon,
                accent = accent,
                dimmed = completed
            )

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.name,
                    color = titleColor,
                    fontFamily = NoirFont,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val subtitle = when {
                    item.todayNote.isNotBlank() -> item.todayNote
                    habit.description.isNotBlank() -> habit.description
                    habit.note.isNotBlank() -> habit.note
                    else -> null
                }
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = if (item.todayNote.isNotBlank()) accent.copy(alpha = 0.88f) else palette.textSecondary.copy(alpha = 0.82f),
                        fontFamily = NoirFont,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (item.stats.currentStreak > 0) {
                    Spacer(Modifier.height(5.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StreakIcon(tint = accent, size = 12.dp)
                        Text(
                            text = formatStreakLabel(item.stats.currentStreak, habit.frequency),
                            color = accent,
                            fontFamily = NoirFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            val target = habit.dailyTargetCount.coerceAtLeast(1)
            val soundEngine = NoirTheme.soundEngine
            val soundsEnabled = NoirTheme.soundsEnabled
            if (target > 1 && !completed) {
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable {
                            soundEngine?.playCounterStep(soundsEnabled, item.todayCount + 1, target)
                            onToggleComplete()
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${item.todayCount} / $target",
                        color = accent,
                        fontFamily = NoirFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                AnimatedCheckmarkButton(
                    checked = completed,
                    accentColor = accent,
                    onToggle = onToggleComplete,
                    description = if (completed) "Undo ${habit.name}" else "Complete ${habit.name}"
                )
            }
        }
    }
}
