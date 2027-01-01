package com.noir.habittracker.ui.screens.detail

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.model.formatStreakLabel
import com.noir.habittracker.ui.components.DailyNoteDialog
import com.noir.habittracker.ui.components.GlassButton
import com.noir.habittracker.ui.components.GlassCard
import com.noir.habittracker.ui.components.GlassDialog
import com.noir.habittracker.ui.components.HabitBadgeVisual
import com.noir.habittracker.ui.components.HabitContributionHeatmap
import com.noir.habittracker.ui.components.MonthlyActivityCalendar
import com.noir.habittracker.ui.components.NoirSectionHeader
import com.noir.habittracker.ui.theme.NoirTheme
import com.noir.habittracker.ui.theme.NoirFont
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val DetailDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")

@Composable
fun HabitDetailScreen(
    state: HabitDetailUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onToggleDate: (LocalDate) -> Unit,
    onSaveDailyNote: (LocalDate, String) -> Unit,
    onToggleToday: () -> Unit,
    onEdit: (Long) -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val habit = state.habit
    val stats = state.stats
    var confirmDelete by remember { mutableStateOf(false) }
    var editingNoteDate by remember { mutableStateOf<LocalDate?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        if (habit == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(20.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = palette.textPrimary)
                }
                if (!state.isLoading) {
                    Spacer(Modifier.height(40.dp))
                    Text("Habit not found", color = palette.textSecondary, fontFamily = NoirFont, fontSize = 15.sp)
                }
            }
            return@Box
        }

        val accent = Color(habit.colorHex)
        val completedToday = LocalDate.now().toEpochDay() in state.completedDays
        val selectedEpoch = state.selectedDate.toEpochDay()
        val isSelectedCompleted = selectedEpoch in state.completedDays
        val selectedDayNote = state.notesByDay[selectedEpoch].orEmpty()
        val recentNotes = remember(state.notesByDay) {
            state.notesByDay.entries.sortedByDescending { it.key }.take(12)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = 48.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "topbar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = palette.textPrimary)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { onEdit(habit.id) }) {
                        Icon(Icons.Outlined.Edit, "Edit", tint = palette.textPrimary)
                    }
                    IconButton(onClick = onToggleArchive) {
                        Icon(
                            imageVector = if (habit.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                            contentDescription = if (habit.archived) "Restore" else "Archive",
                            tint = palette.textSecondary
                        )
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, "Delete", tint = palette.error)
                    }
                }
            }

            item(key = "hero") {
                GlassCard(elevated = true, contentPadding = PaddingValues(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HabitBadgeVisual(
                            icon = habit.icon,
                            accent = accent,
                            size = 56.dp
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = habit.name,
                                color = palette.textPrimary,
                                fontFamily = NoirFont,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (habit.description.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = habit.description,
                                    color = palette.textSecondary,
                                    fontFamily = NoirFont,
                                    fontSize = 13.5.sp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = listOfNotNull(
                                    habit.displayCategory,
                                    habit.scheduleSummary,
                                    habit.goalRangeSummary
                                ).joinToString(" · "),
                                color = palette.textMuted,
                                fontFamily = NoirFont,
                                fontSize = 12.sp
                            )
                        }
                    }

                    if (habit.note.isNotBlank()) {
                        Spacer(Modifier.height(14.dp))
                        GlassCard(
                            fillColor = palette.glassFill,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "NOTE",
                                color = palette.textMuted,
                                fontFamily = NoirFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.4.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = habit.note,
                                color = palette.textSecondary,
                                fontFamily = NoirFont,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    GlassButton(
                        text = if (completedToday) "Completed Today · Undo" else "Mark Complete",
                        onClick = onToggleToday,
                        accentColor = accent,
                        isPrimary = !completedToday,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (stats != null) {
                item(key = "stats") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DetailKpiCard("STREAK", formatStreakLabel(stats.currentStreak, habit.frequency), accent, Modifier.weight(1f))
                            DetailKpiCard("BEST", formatStreakLabel(stats.longestStreak, habit.frequency), palette.textPrimary, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DetailKpiCard("RATE", "${(stats.completionRate * 100f).roundToInt()}%", accent, Modifier.weight(1f))
                            DetailKpiCard("TOTAL", "${stats.totalCompletedDays}", palette.textPrimary, Modifier.weight(1f))
                        }
                    }
                }
            }

            item(key = "heatmap") {
                GlassCard(contentPadding = PaddingValues(18.dp)) {
                    NoirSectionHeader(title = "Activity")
                    Spacer(Modifier.height(14.dp))
                    HabitContributionHeatmap(
                        completedEpochDays = state.completedDays,
                        accentColor = accent,
                        weeks = 12
                    )
                }
            }

            item(key = "calendar") {
                GlassCard(contentPadding = PaddingValues(18.dp)) {
                    NoirSectionHeader(title = "Calendar")
                    Spacer(Modifier.height(14.dp))
                    MonthlyActivityCalendar(
                        month = state.activeMonth,
                        selectedDate = state.selectedDate,
                        heatmapDays = state.calendarPoints,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onSelectDate = onSelectDate,
                        accentColor = accent
                    )

                    Spacer(Modifier.height(16.dp))

                    GlassCard(
                        fillColor = palette.glassFill,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.selectedDate.format(DetailDateFormatter),
                                    color = palette.textPrimary,
                                    fontFamily = NoirFont,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isSelectedCompleted) "Completed" else "Not completed",
                                    color = if (isSelectedCompleted) accent else palette.textMuted,
                                    fontFamily = NoirFont,
                                    fontSize = 12.sp
                                )
                            }
                            if (state.canModifySelectedDate) {
                                TextButton(onClick = { onToggleDate(state.selectedDate) }) {
                                    Text(
                                        text = if (isSelectedCompleted) "Undo" else "Mark Done",
                                        color = accent,
                                        fontFamily = NoirFont,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                Text(
                                    text = "Locked (>7d)",
                                    color = palette.textMuted,
                                    fontFamily = NoirFont,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        if (selectedDayNote.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = selectedDayNote,
                                color = palette.textSecondary,
                                fontFamily = NoirFont,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }

                        if (state.canModifySelectedDate || isSelectedCompleted) {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                TextButton(
                                    onClick = { editingNoteDate = state.selectedDate },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (selectedDayNote.isBlank()) "Add note" else "Edit note",
                                        color = accent,
                                        fontFamily = NoirFont,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (recentNotes.isNotEmpty()) {
                item(key = "notes_header") {
                    NoirSectionHeader(title = "Saved Notes")
                }
                items(
                    items = recentNotes,
                    key = { it.key }
                ) { entry ->
                    val dateLabel = LocalDate.ofEpochDay(entry.key).format(DetailDateFormatter)
                    GlassCard(
                        onClick = { editingNoteDate = LocalDate.ofEpochDay(entry.key) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = dateLabel.uppercase(),
                            color = accent,
                            fontFamily = NoirFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = entry.value,
                            color = palette.textPrimary,
                            fontFamily = NoirFont,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
    }

    editingNoteDate?.let { targetDate ->
        DailyNoteDialog(
            title = "Note · ${targetDate.format(DetailDateFormatter)}",
            subtitle = "Add or update the note for this day.",
            initialNote = state.notesByDay[targetDate.toEpochDay()].orEmpty(),
            accentColor = habit?.let { Color(it.colorHex) } ?: palette.accent,
            onSave = { note ->
                onSaveDailyNote(targetDate, note)
                editingNoteDate = null
            },
            onDismiss = { editingNoteDate = null }
        )
    }

    if (confirmDelete && habit != null) {
        GlassDialog(
            onDismissRequest = { confirmDelete = false },
            title = "Delete \"${habit.name}\"?",
            content = {
                Text(
                    "History and notes for this habit will be removed.",
                    color = palette.textSecondary,
                    fontFamily = NoirFont,
                    fontSize = 13.5.sp
                )
            },
            actions = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = palette.textSecondary, fontFamily = NoirFont)
                }
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    }
                ) {
                    Text("Delete", color = palette.error, fontFamily = NoirFont, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun DetailKpiCard(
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
            fontSize = 32.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-1.0).sp
        )
    }
}
