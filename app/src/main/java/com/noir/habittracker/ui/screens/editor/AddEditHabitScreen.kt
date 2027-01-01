package com.noir.habittracker.ui.screens.editor

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.engine.ScheduleEngine
import com.noir.habittracker.domain.model.HabitCategory
import com.noir.habittracker.domain.model.HabitColorOptions
import com.noir.habittracker.domain.model.HabitFrequency
import com.noir.habittracker.domain.model.HabitIcon
import com.noir.habittracker.domain.model.HabitPreset
import com.noir.habittracker.domain.model.HabitPresets
import com.noir.habittracker.ui.components.GlassButton
import com.noir.habittracker.ui.components.GlassCard
import com.noir.habittracker.ui.components.GlassChip
import com.noir.habittracker.ui.components.GlassDialog
import com.noir.habittracker.ui.components.GlassSurface
import com.noir.habittracker.ui.components.NoirSectionHeader
import com.noir.habittracker.ui.components.toImageVector
import com.noir.habittracker.ui.theme.NoirFont
import com.noir.habittracker.ui.theme.NoirTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val TimeFormatter = DateTimeFormatter.ofPattern("hh:mm a")
private val GoalDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")
private val DayLabels = listOf(
    DayOfWeek.MONDAY to "M",
    DayOfWeek.TUESDAY to "T",
    DayOfWeek.WEDNESDAY to "W",
    DayOfWeek.THURSDAY to "T",
    DayOfWeek.FRIDAY to "F",
    DayOfWeek.SATURDAY to "S",
    DayOfWeek.SUNDAY to "S"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditHabitScreen(
    state: AddEditHabitUiState,
    onApplyPreset: (HabitPreset) -> Unit,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSelectIcon: (HabitIcon) -> Unit,
    onSelectCategory: (HabitCategory) -> Unit,
    onSetCustomCategory: (String) -> Unit,
    onSelectColor: (Long) -> Unit,
    onSelectFrequency: (HabitFrequency) -> Unit,
    onToggleWeekday: (DayOfWeek) -> Unit,
    onWeeklyTargetChange: (Int) -> Unit,
    onDailyTargetCountChange: (Int) -> Unit = {},
    onStartDateChange: (LocalDate) -> Unit,
    onEndDateChange: (LocalDate?) -> Unit,
    onToggleBackfillDay: (Long) -> Unit,
    onReminderEnabledChange: (Boolean) -> Unit,
    onReminderTimeChange: (Int, Int) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val soundEngine = NoirTheme.soundEngine
    val soundsEnabled = NoirTheme.soundsEnabled
    val context = LocalContext.current
    val chosenAccent = Color(state.colorHex)
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showCustomCategoryInput by remember(state.habitId) { mutableStateOf(state.customCategory != null) }
    var customCategoryDraft by remember(state.habitId, state.customCategory) {
        mutableStateOf(state.customCategory.orEmpty())
    }

    val today = remember { LocalDate.now() }
    val minStartDate = remember(today) { ScheduleEngine.earliestEditableDate(today) }
    val startDate = LocalDate.ofEpochDay(state.startDateEpochDay)
    val endDate = state.endDateEpochDay?.let { LocalDate.ofEpochDay(it) }
    val last7Days = remember(today) { (6L downTo 0L).map { today.minusDays(it) } }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary
                    )
                }
                Text(
                    text = if (state.isEditing) "Edit Habit" else "New Habit",
                    color = palette.textPrimary,
                    fontFamily = NoirFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (state.isEditing) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete habit",
                            tint = palette.error
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!state.isEditing) {
                    item(key = "presets") {
                        Column {
                            NoirSectionHeader(title = "Presets")
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(HabitPresets.all) { preset ->
                                    GlassChip(
                                        label = preset.name,
                                        selected = false,
                                        accentColor = Color(preset.colorHex),
                                        onClick = {
                                            soundEngine?.playTick(soundsEnabled)
                                            onApplyPreset(preset)
                                        },
                                        leading = {
                                            Icon(
                                                imageVector = preset.icon.toImageVector(),
                                                contentDescription = null,
                                                tint = Color(preset.colorHex),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "details") {
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        NoirSectionHeader(title = "Details")
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = state.name,
                            onValueChange = onNameChange,
                            label = { Text("Habit name") },
                            placeholder = { Text("e.g., Gym, Food, Learning") },
                            singleLine = true,
                            isError = state.nameError != null,
                            supportingText = state.nameError?.let { msg -> { Text(msg, color = palette.error) } },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = noirFieldColors(chosenAccent)
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = state.description,
                            onValueChange = onDescriptionChange,
                            label = { Text("Short description (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = noirFieldColors(chosenAccent)
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = state.note,
                            onValueChange = onNoteChange,
                            label = { Text("Note (optional)") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = noirFieldColors(chosenAccent)
                        )
                    }
                }

                // Goal Date Range (Start clamped to past 7 days, optional End Date)
                item(key = "goal_dates") {
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        NoirSectionHeader(
                            title = "Goal Dates",
                            subtitle = "Start can go back up to 7 days"
                        )
                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassSurface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                fillColor = palette.glassFill,
                                shadowElevation = 0.dp,
                                onClick = {
                                    val picker = DatePickerDialog(
                                        context,
                                        { _, y, m, d -> onStartDateChange(LocalDate.of(y, m + 1, d)) },
                                        startDate.year,
                                        startDate.monthValue - 1,
                                        startDate.dayOfMonth
                                    )
                                    picker.datePicker.minDate = minStartDate
                                        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                    picker.show()
                                }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.CalendarMonth, null, tint = chosenAccent, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("START", color = palette.textMuted, fontFamily = NoirFont, fontSize = 9.5.sp, letterSpacing = 1.2.sp)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = startDate.format(GoalDateFormatter),
                                        color = palette.textPrimary,
                                        fontFamily = NoirFont,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            GlassSurface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                fillColor = palette.glassFill,
                                shadowElevation = 0.dp,
                                onClick = {
                                    val seed = endDate ?: startDate.plusDays(30)
                                    val picker = DatePickerDialog(
                                        context,
                                        { _, y, m, d -> onEndDateChange(LocalDate.of(y, m + 1, d)) },
                                        seed.year,
                                        seed.monthValue - 1,
                                        seed.dayOfMonth
                                    )
                                    picker.datePicker.minDate = startDate
                                        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                    picker.show()
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("END", color = palette.textMuted, fontFamily = NoirFont, fontSize = 9.5.sp, letterSpacing = 1.2.sp)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = endDate?.format(GoalDateFormatter) ?: "Ongoing",
                                            color = if (endDate != null) palette.textPrimary else palette.textSecondary,
                                            fontFamily = NoirFont,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    if (endDate != null) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear end date",
                                            tint = palette.textMuted,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { onEndDateChange(null) }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "LOG PAST 7 DAYS",
                            color = palette.textMuted,
                            fontFamily = NoirFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.3.sp
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Tap any day you already completed this week.",
                            color = palette.textSecondary,
                            fontFamily = NoirFont,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            last7Days.forEach { day ->
                                val epoch = day.toEpochDay()
                                val selected = epoch in state.backfillDays
                                val shortDay = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2)
                                GlassSurface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    fillColor = if (selected) Color(0xFF26A641) else palette.glassFill,
                                    topBorderColor = if (selected) Color(0xFF39D353) else palette.borderTopLeft,
                                    bottomBorderColor = if (selected) Color(0xFF0E4429) else palette.borderBottomRight,
                                    shadowElevation = 0.dp,
                                    onClick = {
                                        soundEngine?.playTick(soundsEnabled)
                                        onToggleBackfillDay(epoch)
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = shortDay,
                                            color = if (selected) Color(0xFF041408) else palette.textMuted,
                                            fontFamily = NoirFont,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = day.dayOfMonth.toString(),
                                            color = if (selected) Color(0xFF041408) else palette.textPrimary,
                                            fontFamily = NoirFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "color") {
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        NoirSectionHeader(title = "Accent")
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HabitColorOptions.forEach { hex ->
                                val c = Color(hex)
                                val selected = state.colorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .semantics { contentDescription = "Accent #${hex.toString(16).uppercase()}" }
                                        .clip(CircleShape)
                                        .background(c)
                                        .then(
                                            if (selected) Modifier.border(2.5.dp, palette.textPrimary, CircleShape)
                                            else Modifier
                                        )
                                        .clickable {
                                            soundEngine?.playTick(soundsEnabled)
                                            onSelectColor(hex)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF050505),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Icon selector row — tap to browse & apply all 56 icons
                item(key = "icon_picker") {
                    GlassCard(
                        onClick = {
                            soundEngine?.playTick(soundsEnabled)
                            showIconPicker = true
                        },
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassSurface(
                                modifier = Modifier.size(48.dp),
                                shape = RoundedCornerShape(15.dp),
                                fillColor = chosenAccent.copy(alpha = 0.16f),
                                topBorderColor = chosenAccent,
                                bottomBorderColor = chosenAccent.copy(alpha = 0.25f),
                                shadowElevation = 0.dp
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = state.icon.toImageVector(),
                                        contentDescription = state.icon.label,
                                        tint = chosenAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Icon",
                                    color = palette.textPrimary,
                                    fontFamily = NoirFont,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${state.icon.label} · Tap to choose from ${HabitIcon.entries.size} icons",
                                    color = palette.textMuted,
                                    fontFamily = NoirFont,
                                    fontSize = 12.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open icon picker",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Category with built-in chips + inline custom input with checkmark inside
                item(key = "category") {
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        NoirSectionHeader(title = "Category")
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HabitCategory.entries
                                .filter { it != HabitCategory.CUSTOM }
                                .forEach { category ->
                                    GlassChip(
                                        label = category.displayName,
                                        selected = state.customCategory == null && state.category == category,
                                        accentColor = chosenAccent,
                                        onClick = {
                                            soundEngine?.playTick(soundsEnabled)
                                            showCustomCategoryInput = false
                                            onSelectCategory(category)
                                        }
                                    )
                                }
                            GlassChip(
                                label = state.customCategory?.takeIf { it.isNotBlank() } ?: "+ Custom",
                                selected = state.customCategory != null || showCustomCategoryInput,
                                accentColor = chosenAccent,
                                onClick = {
                                    soundEngine?.playTick(soundsEnabled)
                                    showCustomCategoryInput = true
                                }
                            )
                        }

                        if (showCustomCategoryInput) {
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = customCategoryDraft,
                                onValueChange = { if (it.length <= 20) customCategoryDraft = it },
                                placeholder = { Text("Type custom category") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = noirFieldColors(chosenAccent),
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            if (customCategoryDraft.trim().isNotEmpty()) {
                                                soundEngine?.playComplete(soundsEnabled)
                                                onSetCustomCategory(customCategoryDraft)
                                                showCustomCategoryInput = false
                                            }
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (customCategoryDraft.trim().isNotEmpty()) chosenAccent
                                                    else palette.glassFillStrong
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Apply custom category",
                                                tint = if (customCategoryDraft.trim().isNotEmpty()) Color(0xFF06150A) else palette.textMuted,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                item(key = "frequency") {
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        NoirSectionHeader(title = "Schedule")
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HabitFrequency.entries.forEach { freq ->
                                val selected = state.frequency == freq
                                GlassChip(
                                    label = when (freq) {
                                        HabitFrequency.DAILY -> "Daily"
                                        HabitFrequency.SPECIFIC_DAYS -> "Weekdays"
                                        HabitFrequency.WEEKLY_TARGET -> "Weekly"
                                    },
                                    selected = selected,
                                    accentColor = chosenAccent,
                                    onClick = {
                                        soundEngine?.playTick(soundsEnabled)
                                        onSelectFrequency(freq)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (state.frequency == HabitFrequency.SPECIFIC_DAYS) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DayLabels.forEach { (day, short) ->
                                    val selected = day in state.selectedDays
                                    GlassSurface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        fillColor = if (selected) chosenAccent else palette.glassFill,
                                        topBorderColor = if (selected) chosenAccent else palette.borderTopLeft,
                                        bottomBorderColor = if (selected) chosenAccent.copy(alpha = 0.3f) else palette.borderBottomRight,
                                        shadowElevation = 0.dp,
                                        onClick = {
                                            soundEngine?.playTick(soundsEnabled)
                                            onToggleWeekday(day)
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = short,
                                                color = if (selected) Color(0xFF06150A) else palette.textSecondary,
                                                fontFamily = NoirFont,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state.frequency == HabitFrequency.WEEKLY_TARGET) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Times per week",
                                    color = palette.textPrimary,
                                    fontFamily = NoirFont,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onWeeklyTargetChange(state.weeklyTarget - 1) },
                                        enabled = state.weeklyTarget > 1
                                    ) {
                                        Icon(Icons.Rounded.Remove, "Decrease", tint = palette.textPrimary)
                                    }
                                    Text(
                                        text = "${state.weeklyTarget}×",
                                        color = chosenAccent,
                                        fontFamily = NoirFont,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Light
                                    )
                                    IconButton(
                                        onClick = { onWeeklyTargetChange(state.weeklyTarget + 1) },
                                        enabled = state.weeklyTarget < 7
                                    ) {
                                        Icon(Icons.Rounded.Add, "Increase", tint = palette.textPrimary)
                                    }
                                }
                            }
                        }

                        // Times per day counter stepper (1..20)
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(palette.divider)
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Times per day",
                                    color = palette.textPrimary,
                                    fontFamily = NoirFont,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (state.dailyTargetCount == 1) "Single check-in" else "${state.dailyTargetCount} taps to finish today",
                                    color = palette.textMuted,
                                    fontFamily = NoirFont,
                                    fontSize = 11.5.sp
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        soundEngine?.playTimerTick(soundsEnabled)
                                        onDailyTargetCountChange(state.dailyTargetCount - 1)
                                    },
                                    enabled = state.dailyTargetCount > 1
                                ) {
                                    Icon(Icons.Rounded.Remove, "Decrease times per day", tint = palette.textPrimary)
                                }
                                Text(
                                    text = "${state.dailyTargetCount}×",
                                    color = chosenAccent,
                                    fontFamily = NoirFont,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                IconButton(
                                    onClick = {
                                        soundEngine?.playPop(soundsEnabled)
                                        onDailyTargetCountChange(state.dailyTargetCount + 1)
                                    },
                                    enabled = state.dailyTargetCount < 20
                                ) {
                                    Icon(Icons.Rounded.Add, "Increase times per day", tint = palette.textPrimary)
                                }
                            }
                        }
                    }
                }

                item(key = "reminder") {
                    val formattedTime = LocalTime.of(state.reminderHour, state.reminderMinute).format(TimeFormatter)
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = chosenAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Reminder",
                                    color = palette.textPrimary,
                                    fontFamily = NoirFont,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (state.reminderEnabled) formattedTime else "Off",
                                    color = palette.textMuted,
                                    fontFamily = NoirFont,
                                    fontSize = 12.sp
                                )
                            }
                            Switch(
                                checked = state.reminderEnabled,
                                onCheckedChange = onReminderEnabledChange,
                                modifier = Modifier.semantics { contentDescription = "Toggle daily reminder" },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = chosenAccent,
                                    uncheckedThumbColor = palette.textSecondary,
                                    uncheckedTrackColor = palette.glassFillStrong
                                )
                            )
                        }

                        if (state.reminderEnabled) {
                            Spacer(Modifier.height(12.dp))
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                fillColor = palette.glassFill,
                                shadowElevation = 0.dp,
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m -> onReminderTimeChange(h, m) },
                                        state.reminderHour,
                                        state.reminderMinute,
                                        false
                                    ).show()
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Time", color = palette.textSecondary, fontFamily = NoirFont, fontSize = 13.5.sp)
                                    }
                                    Text(
                                        text = formattedTime,
                                        color = chosenAccent,
                                        fontFamily = NoirFont,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                GlassButton(
                    text = if (state.isEditing) "Save Changes" else "Create Habit",
                    enabled = !state.isSaving,
                    accentColor = chosenAccent,
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showIconPicker) {
        GlassDialog(
            onDismissRequest = { showIconPicker = false },
            title = "Choose Icon (${HabitIcon.entries.size})",
            content = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    gridItems(HabitIcon.entries) { icon ->
                        val selected = state.icon == icon
                        GlassSurface(
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            fillColor = if (selected) chosenAccent.copy(alpha = 0.24f) else palette.glassFill,
                            topBorderColor = if (selected) chosenAccent else palette.borderTopLeft,
                            bottomBorderColor = if (selected) chosenAccent.copy(alpha = 0.30f) else palette.borderBottomRight,
                            shadowElevation = 0.dp,
                            onClick = {
                                soundEngine?.playTick(soundsEnabled)
                                onSelectIcon(icon)
                                showIconPicker = false
                            }
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon.toImageVector(),
                                    contentDescription = icon.label,
                                    tint = if (selected) chosenAccent else palette.textSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            },
            actions = {
                TextButton(onClick = { showIconPicker = false }) {
                    Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        GlassDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = "Delete this habit?",
            content = {
                Text(
                    "History for \"${state.name}\" will be removed.",
                    color = palette.textSecondary,
                    fontFamily = NoirFont,
                    fontSize = 13.5.sp
                )
            },
            actions = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = palette.textSecondary, fontFamily = NoirFont)
                }
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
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
private fun noirFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = NoirTheme.palette.borderSubtle,
    focusedLabelColor = accent,
    unfocusedLabelColor = NoirTheme.palette.textSecondary,
    cursorColor = accent,
    focusedTextColor = NoirTheme.palette.textPrimary,
    unfocusedTextColor = NoirTheme.palette.textPrimary,
    focusedContainerColor = NoirTheme.palette.glassSurface,
    unfocusedContainerColor = NoirTheme.palette.glassSurface
)
