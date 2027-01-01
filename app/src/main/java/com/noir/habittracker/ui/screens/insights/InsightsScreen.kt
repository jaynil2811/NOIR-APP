package com.noir.habittracker.ui.screens.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.model.formatStreakLabel
import com.noir.habittracker.ui.components.GlassCard
import com.noir.habittracker.ui.components.HabitBadgeVisual
import com.noir.habittracker.ui.components.MonthlyActivityCalendar
import com.noir.habittracker.ui.components.MonthlyProgressLineChart
import com.noir.habittracker.ui.components.NoirSectionHeader
import com.noir.habittracker.ui.components.WeeklyActivityBarChart
import com.noir.habittracker.ui.theme.NoirTheme
import com.noir.habittracker.ui.theme.NoirFont
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val SelectedDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")

@Composable
fun InsightsScreen(
    state: InsightsUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val data = state.data

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 18.dp,
                bottom = 148.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column {
                    Text(
                        text = "Insights",
                        color = palette.textPrimary,
                        fontFamily = NoirFont,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.8).sp
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Your consistency at a glance",
                        color = palette.textSecondary,
                        fontFamily = NoirFont,
                        fontSize = 13.sp
                    )
                }
            }

            if (data != null) {
                item(key = "kpis") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            InsightKpiCard(
                                label = "WEEKLY",
                                value = "${(data.weeklyCompletionRate * 100f).roundToInt()}%",
                                accent = palette.accent,
                                modifier = Modifier.weight(1f)
                            )
                            InsightKpiCard(
                                label = "MONTHLY",
                                value = "${(data.monthlyCompletionRate * 100f).roundToInt()}%",
                                accent = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            InsightKpiCard(
                                label = "CHECK-INS",
                                value = "${data.totalCompletedAllTime}",
                                accent = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            InsightKpiCard(
                                label = "BEST STREAK",
                                value = if (data.longestEverStreak == 1) "1 Day" else "${data.longestEverStreak} Days",
                                accent = palette.accentSoft,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item(key = "weekly_chart") {
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        NoirSectionHeader(title = "Last 7 Days")
                        Spacer(Modifier.height(16.dp))
                        WeeklyActivityBarChart(
                            points = data.weeklySeries,
                            accentColor = palette.accent
                        )
                    }
                }

                item(key = "monthly_chart") {
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        NoirSectionHeader(title = "30-Day Trend")
                        Spacer(Modifier.height(16.dp))
                        MonthlyProgressLineChart(
                            points = data.monthlySeries,
                            accentColor = palette.accent
                        )
                    }
                }

                item(key = "calendar") {
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        NoirSectionHeader(title = "Calendar")
                        Spacer(Modifier.height(14.dp))
                        MonthlyActivityCalendar(
                            month = data.activeMonth,
                            selectedDate = state.selectedDate,
                            heatmapDays = data.heatmapDays,
                            onPreviousMonth = onPreviousMonth,
                            onNextMonth = onNextMonth,
                            onSelectDate = onSelectDate,
                            accentColor = palette.accent
                        )

                        Spacer(Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(palette.divider)
                        )
                        Spacer(Modifier.height(12.dp))

                        val selectedPoint = data.heatmapDays[state.selectedDate.toEpochDay()]
                        Text(
                            text = "${state.selectedDate.format(SelectedDateFormatter)} · ${selectedPoint?.completedCount ?: 0} done",
                            color = palette.textPrimary,
                            fontFamily = NoirFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))

                        if (state.completedEntriesOnSelectedDate.isEmpty()) {
                            Text(
                                text = "Nothing recorded on this date.",
                                color = palette.textMuted,
                                fontFamily = NoirFont,
                                fontSize = 12.5.sp
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.completedEntriesOnSelectedDate.forEach { entry ->
                                    val c = Color(entry.habit.colorHex)
                                    GlassCard(
                                        fillColor = palette.glassFill,
                                        onClick = { onOpenHabitDetail(entry.habit.id) },
                                        contentPadding = PaddingValues(12.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                tint = c,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = entry.habit.name,
                                                color = palette.textPrimary,
                                                fontFamily = NoirFont,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        if (entry.note.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = entry.note,
                                                color = palette.textSecondary,
                                                fontFamily = NoirFont,
                                                fontSize = 12.5.sp,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "breakdown_header") {
                    NoirSectionHeader(
                        title = "By Habit",
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(
                    items = data.habitRows,
                    key = { it.habit.id }
                ) { row ->
                    val accent = Color(row.habit.colorHex)
                    val pct = (row.stats.completionRate * 100f).roundToInt()
                    GlassCard(
                        onClick = { onOpenHabitDetail(row.habit.id) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HabitBadgeVisual(
                                icon = row.habit.icon,
                                accent = accent,
                                size = 40.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.habit.name,
                                    color = palette.textPrimary,
                                    fontFamily = NoirFont,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0x18FFFFFF))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(row.stats.completionRate.coerceIn(0f, 1f))
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(accent)
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${formatStreakLabel(row.stats.currentStreak, row.habit.frequency)} · ${row.stats.totalCompletedDays} total",
                                    color = palette.textMuted,
                                    fontFamily = NoirFont,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "$pct%",
                                color = accent,
                                fontFamily = NoirFont,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Light
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    GlassCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Text(
            text = label,
            color = palette.textMuted,
            fontFamily = NoirFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            color = accent,
            fontFamily = NoirFont,
            fontSize = 34.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-1.1).sp
        )
    }
}
