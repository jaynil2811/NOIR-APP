package com.noir.habittracker.ui.screens.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCategory
import com.noir.habittracker.domain.model.QuickNote
import com.noir.habittracker.domain.model.formatStreakLabel
import com.noir.habittracker.timer.HabitTimerState
import com.noir.habittracker.ui.components.GlassButton
import com.noir.habittracker.ui.components.GlassCard
import com.noir.habittracker.ui.components.GlassDialog
import com.noir.habittracker.ui.components.GlassSurface
import com.noir.habittracker.ui.components.HabitBadgeVisual
import com.noir.habittracker.ui.components.StreakIcon
import com.noir.habittracker.ui.theme.NoirTheme
import com.noir.habittracker.ui.theme.NoirFont
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val NoteDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

@Composable
fun HabitsScreen(
    state: HabitsUiState,
    timerState: HabitTimerState = HabitTimerState(),
    onSelectSection: (HabitsTabSection) -> Unit,
    onSelectCategory: (HabitCategory?) -> Unit = {},
    onOpenDetail: (Long) -> Unit,
    onEditHabit: (Long) -> Unit,
    onToggleArchive: (Habit) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onSaveNote: (id: Long, title: String, content: String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onTimerSelectHabit: (Long?, String) -> Unit = { _, _ -> },
    onTimerSelectDuration: (Long) -> Unit = {},
    onTimerAddSeconds: (Long) -> Unit = {},
    onTimerStartOrResume: () -> Unit = {},
    onTimerPause: () -> Unit = {},
    onTimerStop: () -> Unit = {},
    onTimerDismissAlarm: () -> Unit = {},
    onTimerCompleteHabit: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val soundEngine = NoirTheme.soundEngine
    val soundsEnabled = NoirTheme.soundsEnabled
    var habitPendingDelete by remember { mutableStateOf<Habit?>(null) }
    var editingNote by remember { mutableStateOf<QuickNote?>(null) }
    var showNoteEditor by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Column {
                    Text(
                        text = when (state.section) {
                            HabitsTabSection.NOTES -> "Notes"
                            HabitsTabSection.TIMER -> "Timer"
                            else -> "Habits"
                        },
                        color = palette.textPrimary,
                        fontFamily = NoirFont,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.8).sp
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = when (state.section) {
                            HabitsTabSection.NOTES -> "${state.notes.size} saved locally"
                            HabitsTabSection.TIMER -> "Focus & alarm"
                            else -> "${state.activeItems.size} active · ${state.notes.size} notes"
                        },
                        color = palette.textSecondary,
                        fontFamily = NoirFont,
                        fontSize = 13.sp
                    )
                }
            }

            // Clean 4-way glass segmented switch: Active | Archived | Notes | Timer
            item(key = "tabs") {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    fillColor = palette.glassFill,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        HabitsTabSection.entries.forEach { tab ->
                            SegmentedGlassItem(
                                label = tab.label,
                                selected = state.section == tab,
                                onClick = {
                                    if (state.section != tab) soundEngine?.playTabSelect(soundsEnabled)
                                    onSelectSection(tab)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (state.section == HabitsTabSection.TIMER) {
                item(key = "timer_body") {
                    HabitTimerSection(
                        timer = timerState,
                        activeHabits = state.activeItems.map { it.habit },
                        onSelectHabit = onTimerSelectHabit,
                        onSelectDurationSeconds = onTimerSelectDuration,
                        onAddSeconds = onTimerAddSeconds,
                        onStartOrResume = onTimerStartOrResume,
                        onPause = onTimerPause,
                        onStop = onTimerStop,
                        onDismissAlarm = onTimerDismissAlarm,
                        onCompleteLinkedHabit = onTimerCompleteHabit
                    )
                }
            } else if (state.section == HabitsTabSection.NOTES) {
                item(key = "new_note_cta") {
                    GlassButton(
                        text = "New Note",
                        isPrimary = true,
                        onClick = {
                            editingNote = null
                            showNoteEditor = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (state.notes.isEmpty() && !state.isLoading) {
                    item(key = "empty_notes") {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(28.dp),
                            onClick = {
                                editingNote = null
                                showNoteEditor = true
                            }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.NoteAdd,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "No notes yet",
                                    color = palette.textPrimary,
                                    fontFamily = NoirFont,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Save thoughts, plans, or daily reflections locally.",
                                    color = palette.textSecondary,
                                    fontFamily = NoirFont,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = state.notes,
                        key = { "note_${it.id}" }
                    ) { note ->
                        val dateText = Instant.ofEpochMilli(note.updatedAtMillis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                            .format(NoteDateFormatter)
                        GlassCard(
                            onClick = {
                                editingNote = note
                                showNoteEditor = true
                            },
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.animateItem()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.title,
                                        color = palette.textPrimary,
                                        fontFamily = NoirFont,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (note.content.isNotBlank()) {
                                        Spacer(Modifier.height(5.dp))
                                        Text(
                                            text = note.content,
                                            color = palette.textSecondary,
                                            fontFamily = NoirFont,
                                            fontSize = 13.5.sp,
                                            lineHeight = 19.sp,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = dateText.uppercase(),
                                        color = palette.textMuted,
                                        fontFamily = NoirFont,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.2.sp
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteNote(note.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete note",
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (state.filteredItems.isEmpty() && !state.isLoading) {
                    item(key = "empty") {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(28.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = if (state.section == HabitsTabSection.ARCHIVED) {
                                        Icons.Outlined.Archive
                                    } else {
                                        Icons.Outlined.EditNote
                                    },
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (state.section == HabitsTabSection.ARCHIVED) {
                                        "No archived habits"
                                    } else {
                                        "No matching habits"
                                    },
                                    color = palette.textPrimary,
                                    fontFamily = NoirFont,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = state.filteredItems,
                        key = { it.habit.id }
                    ) { item ->
                        ManageHabitCard(
                            item = item,
                            onClick = { onOpenDetail(item.habit.id) },
                            onEdit = { onEditHabit(item.habit.id) },
                            onToggleArchive = { onToggleArchive(item.habit) },
                            onRequestDelete = { habitPendingDelete = item.habit },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    if (showNoteEditor) {
        QuickNoteDialog(
            existing = editingNote,
            onSave = { title, content ->
                onSaveNote(editingNote?.id ?: 0L, title, content)
                showNoteEditor = false
                editingNote = null
            },
            onDismiss = {
                showNoteEditor = false
                editingNote = null
            }
        )
    }

    habitPendingDelete?.let { target ->
        GlassDialog(
            onDismissRequest = { habitPendingDelete = null },
            title = "Delete \"${target.name}\"?",
            content = {
                Text(
                    "This removes the habit and its history.",
                    color = palette.textSecondary,
                    fontFamily = NoirFont,
                    fontSize = 13.5.sp
                )
            },
            actions = {
                TextButton(onClick = { habitPendingDelete = null }) {
                    Text("Cancel", color = palette.textSecondary, fontFamily = NoirFont)
                }
                TextButton(
                    onClick = {
                        onDeleteHabit(target.id)
                        habitPendingDelete = null
                    }
                ) {
                    Text("Delete", color = palette.error, fontFamily = NoirFont, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun QuickNoteDialog(
    existing: QuickNote?,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = NoirTheme.palette
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var content by remember(existing?.id) { mutableStateOf(existing?.content.orEmpty()) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accent,
        unfocusedBorderColor = palette.borderSubtle,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        cursorColor = palette.accent,
        focusedContainerColor = palette.glassSurface,
        unfocusedContainerColor = palette.glassSurface
    )

    GlassDialog(
        onDismissRequest = onDismiss,
        title = if (existing == null) "New Note" else "Edit Note",
        content = {
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                placeholder = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("Write your note...") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors
            )
        },
        actions = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary, fontFamily = NoirFont)
            }
            TextButton(onClick = { onSave(title, content) }) {
                Text(
                    "Save",
                    color = palette.accent,
                    fontFamily = NoirFont,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun SegmentedGlassItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.20f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) palette.accent else palette.textSecondary,
            fontFamily = NoirFont,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun ManageHabitCard(
    item: HabitManageItem,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val habit = item.habit
    val accent = Color(habit.colorHex)
    val streakText = formatStreakLabel(item.stats.currentStreak, habit.frequency)
    var menuExpanded by remember { mutableStateOf(false) }

    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(start = 14.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HabitBadgeVisual(
                icon = habit.icon,
                accent = accent
            )

            Spacer(Modifier.width(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = habit.name,
                        color = palette.textPrimary,
                        fontFamily = NoirFont,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (habit.reminderEnabled && !habit.archived) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = "Reminder enabled",
                            tint = palette.textMuted,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${habit.displayCategory} · ${habit.scheduleSummary}",
                    color = palette.textMuted,
                    fontFamily = NoirFont,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StreakIcon(
                            tint = accent,
                            size = 12.dp
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = streakText,
                            color = palette.textSecondary,
                            fontFamily = NoirFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "${(item.stats.completionRate * 100f).roundToInt()}%",
                        color = palette.textSecondary,
                        fontFamily = NoirFont,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    habit.goalRangeSummary?.let { range ->
                        Text(
                            text = range,
                            color = palette.textMuted,
                            fontFamily = NoirFont,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Options",
                        tint = palette.textSecondary
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = palette.glassFallbackOpaque
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit", color = palette.textPrimary, fontFamily = NoirFont) },
                        leadingIcon = { Icon(Icons.Outlined.Edit, null, tint = palette.textSecondary) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (habit.archived) "Restore" else "Archive",
                                color = palette.textPrimary,
                                fontFamily = NoirFont
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (habit.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                null,
                                tint = palette.textSecondary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleArchive()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = palette.error, fontFamily = NoirFont) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = palette.error) },
                        onClick = {
                            menuExpanded = false
                            onRequestDelete()
                        }
                    )
                }
            }
        }
    }
}
