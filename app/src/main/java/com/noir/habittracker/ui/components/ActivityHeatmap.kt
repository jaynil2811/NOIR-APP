package com.noir.habittracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.model.DailyActivityPoint
import com.noir.habittracker.ui.theme.NoirDefaults
import com.noir.habittracker.ui.theme.NoirFont
import com.noir.habittracker.ui.theme.NoirTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val MonthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
private val WeekdayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")

fun githubLevelColor(ratio: Float, hasActivity: Boolean, isFuture: Boolean = false): Color = when {
    isFuture -> Color(0x08FFFFFF)
    !hasActivity || ratio <= 0f -> NoirDefaults.GithubEmpty
    ratio < 0.30f -> NoirDefaults.GithubLevel1
    ratio < 0.60f -> NoirDefaults.GithubLevel2
    ratio < 0.90f -> NoirDefaults.GithubLevel3
    else -> NoirDefaults.GithubLevel4
}

@Composable
fun MonthlyActivityCalendar(
    month: YearMonth,
    selectedDate: LocalDate,
    heatmapDays: Map<Long, DailyActivityPoint>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    accentColor: Color = NoirTheme.palette.accent,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val soundEngine = NoirTheme.soundEngine
    val soundsEnabled = NoirTheme.soundsEnabled
    val today = LocalDate.now()
    val firstOfMonth = month.atDay(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value).coerceAtLeast(0)
    val totalDays = month.lengthOfMonth()
    val totalCells = ((leadingBlanks + totalDays + 6) / 7) * 7
    val canGoNext = month.isBefore(YearMonth.from(today))

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = month.format(MonthYearFormatter),
                color = palette.textPrimary,
                fontFamily = NoirFont,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPreviousMonth, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.ChevronLeft, "Previous month", tint = palette.textSecondary)
                }
                IconButton(
                    onClick = onNextMonth,
                    enabled = canGoNext,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        "Next month",
                        tint = if (canGoNext) palette.textSecondary else palette.textMuted.copy(alpha = 0.35f)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            WeekdayHeaders.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    color = palette.textMuted,
                    fontFamily = NoirFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val rows = totalCells / 7
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (c in 0 until 7) {
                        val idx = r * 7 + c
                        val dayNum = idx - leadingBlanks + 1
                        if (dayNum in 1..totalDays) {
                            val date = month.atDay(dayNum)
                            val point = heatmapDays[date.toEpochDay()]
                            val isFuture = date.isAfter(today)
                            val isSelected = date == selectedDate
                            val isToday = date == today
                            val ratio = if (isFuture) 0f else (point?.ratio ?: 0f)
                            val cellColor = githubLevelColor(
                                ratio = ratio,
                                hasActivity = (point?.completedCount ?: 0) > 0,
                                isFuture = isFuture
                            )
                            val textColor = when {
                                isFuture -> palette.textMuted.copy(alpha = 0.35f)
                                ratio >= 0.70f -> Color(0xFF041408)
                                ratio > 0f -> Color.White
                                else -> palette.textSecondary
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cellColor)
                                    .then(
                                        when {
                                            isSelected -> Modifier.border(1.6.dp, palette.textPrimary, RoundedCornerShape(8.dp))
                                            isToday -> Modifier.border(1.2.dp, accentColor.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                                            else -> Modifier
                                        }
                                    )
                                    .clickable(enabled = !isFuture) {
                                        soundEngine?.playTick(soundsEnabled)
                                        onSelectDate(date)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    color = textColor,
                                    fontFamily = NoirFont,
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday || isSelected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        GitHubLegend()
    }
}

/** GitHub-style multi-habit green contribution grid (shows overall intensity per day). */
@Composable
fun GitHubContributionGrid(
    heatmapDays: Map<Long, DailyActivityPoint>,
    weeks: Int = 16,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val today = LocalDate.now()
    val endOfCurrentWeek = today.plusDays((DayOfWeek.SUNDAY.value - today.dayOfWeek.value).toLong())
    val startDay = endOfCurrentWeek.minusWeeks((weeks - 1).toLong()).minusDays(6)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            for (w in 0 until weeks) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    for (d in 0 until 7) {
                        val date = startDay.plusDays((w * 7 + d).toLong())
                        val isFuture = date.isAfter(today)
                        val point = heatmapDays[date.toEpochDay()]
                        val bg = githubLevelColor(
                            ratio = point?.ratio ?: 0f,
                            hasActivity = (point?.completedCount ?: 0) > 0,
                            isFuture = isFuture
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(3.5.dp))
                                .background(bg)
                                .then(
                                    if (date == today) {
                                        Modifier.border(1.dp, palette.textPrimary.copy(alpha = 0.7f), RoundedCornerShape(3.5.dp))
                                    } else Modifier
                                )
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        GitHubLegend()
    }
}

/** Single-habit GitHub green contribution heatmap covering the last 14 weeks. */
@Composable
fun HabitContributionHeatmap(
    completedEpochDays: Set<Long>,
    @Suppress("UNUSED_PARAMETER") accentColor: Color = NoirDefaults.GithubLevel4,
    weeks: Int = 14,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val today = LocalDate.now()
    val endOfCurrentWeek = today.plusDays((DayOfWeek.SUNDAY.value - today.dayOfWeek.value).toLong())
    val startDay = endOfCurrentWeek.minusWeeks((weeks - 1).toLong()).minusDays(6)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            for (w in 0 until weeks) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    for (d in 0 until 7) {
                        val date = startDay.plusDays((w * 7 + d).toLong())
                        val isFuture = date.isAfter(today)
                        val done = date.toEpochDay() in completedEpochDays
                        val bg = when {
                            isFuture -> Color(0x08FFFFFF)
                            done -> NoirDefaults.GithubLevel4
                            else -> NoirDefaults.GithubEmpty
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(3.5.dp))
                                .background(bg)
                                .then(
                                    if (date == today && !done) {
                                        Modifier.border(1.dp, palette.borderHighlight, RoundedCornerShape(3.5.dp))
                                    } else Modifier
                                )
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        GitHubLegend()
    }
}

@Composable
private fun GitHubLegend() {
    val palette = NoirTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Less", color = palette.textMuted, fontFamily = NoirFont, fontSize = 10.sp)
        Spacer(Modifier.padding(horizontal = 3.dp))
        listOf(
            NoirDefaults.GithubEmpty,
            NoirDefaults.GithubLevel1,
            NoirDefaults.GithubLevel2,
            NoirDefaults.GithubLevel3,
            NoirDefaults.GithubLevel4
        ).forEach { color ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 1.8.dp)
                    .size(9.5.dp)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(color)
            )
        }
        Spacer(Modifier.padding(horizontal = 3.dp))
        Text("More", color = palette.textMuted, fontFamily = NoirFont, fontSize = 10.sp)
    }
}
