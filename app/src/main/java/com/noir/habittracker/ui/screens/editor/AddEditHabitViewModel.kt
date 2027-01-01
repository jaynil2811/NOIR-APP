package com.noir.habittracker.ui.screens.editor

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noir.habittracker.data.preferences.UserPreferencesRepository
import com.noir.habittracker.data.repository.HabitRepository
import com.noir.habittracker.domain.engine.ScheduleEngine
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCategory
import com.noir.habittracker.domain.model.HabitFrequency
import com.noir.habittracker.domain.model.HabitIcon
import com.noir.habittracker.domain.model.HabitPreset
import com.noir.habittracker.domain.model.WeekdayMask
import com.noir.habittracker.reminders.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

@Immutable
data class AddEditHabitUiState(
    val habitId: Long = 0L,
    val name: String = "",
    val description: String = "",
    val note: String = "",
    val icon: HabitIcon = HabitIcon.CHECK,
    val category: HabitCategory = HabitCategory.HEALTH,
    val customCategory: String? = null,
    val colorHex: Long = 0xFFB7F7C2,
    val frequency: HabitFrequency = HabitFrequency.DAILY,
    val selectedDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val weeklyTarget: Int = 5,
    val dailyTargetCount: Int = 1,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val archived: Boolean = false,
    val sortOrder: Int = 0,
    val startDateEpochDay: Long = LocalDate.now().toEpochDay(),
    val endDateEpochDay: Long? = null,
    val backfillDays: Set<Long> = emptySet(),
    val nameError: String? = null,
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false
) {
    val isEditing: Boolean get() = habitId > 0L
}

class AddEditHabitViewModel(
    private val editingHabitId: Long?,
    private val habitRepository: HabitRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditHabitUiState())
    val uiState: StateFlow<AddEditHabitUiState> = _uiState.asStateFlow()

    init {
        if (editingHabitId != null && editingHabitId > 0L) {
            viewModelScope.launch {
                val habit = habitRepository.getHabitById(editingHabitId)
                if (habit != null) {
                    val today = LocalDate.now()
                    val minEditable = ScheduleEngine.earliestEditableDate(today).toEpochDay()
                    val maxEditable = today.toEpochDay()
                    val existingBackfill = habitRepository.getAllCompletions()
                        .filter { it.habitId == habit.id && it.dateEpochDay in minEditable..maxEditable }
                        .mapTo(hashSetOf()) { it.dateEpochDay }

                    _uiState.value = AddEditHabitUiState(
                        habitId = habit.id,
                        name = habit.name,
                        description = habit.description,
                        note = habit.note,
                        icon = habit.icon,
                        category = habit.category,
                        customCategory = habit.customCategory,
                        colorHex = habit.colorHex,
                        frequency = habit.frequency,
                        selectedDays = WeekdayMask.fromMask(habit.weekdaysMask),
                        weeklyTarget = habit.weeklyTarget,
                        dailyTargetCount = habit.dailyTargetCount.coerceIn(1, 20),
                        reminderEnabled = habit.reminderEnabled,
                        reminderHour = habit.reminderHour,
                        reminderMinute = habit.reminderMinute,
                        archived = habit.archived,
                        sortOrder = habit.sortOrder,
                        startDateEpochDay = habit.createdAtEpochDay,
                        endDateEpochDay = habit.endDateEpochDay,
                        backfillDays = existingBackfill,
                        isLoaded = true
                    )
                } else {
                    _uiState.update { it.copy(isLoaded = true) }
                }
            }
        } else {
            _uiState.update { it.copy(isLoaded = true) }
        }
    }

    fun applyPreset(preset: HabitPreset) {
        _uiState.update {
            it.copy(
                name = preset.name,
                description = preset.description,
                icon = preset.icon,
                category = preset.category,
                colorHex = preset.colorHex,
                frequency = preset.frequency,
                weeklyTarget = preset.weeklyTarget,
                reminderHour = preset.reminderHour,
                reminderMinute = preset.reminderMinute,
                nameError = null
            )
        }
    }

    fun updateName(value: String) = _uiState.update { it.copy(name = value, nameError = null) }
    fun updateDescription(value: String) = _uiState.update { it.copy(description = value) }
    fun updateNote(value: String) = _uiState.update { it.copy(note = value) }
    fun selectIcon(icon: HabitIcon) = _uiState.update { it.copy(icon = icon) }
    fun selectCategory(category: HabitCategory) = _uiState.update {
        it.copy(category = category, customCategory = null)
    }
    fun setCustomCategory(label: String) = _uiState.update {
        val cleaned = label.trim().take(20)
        if (cleaned.isEmpty()) it else it.copy(category = HabitCategory.CUSTOM, customCategory = cleaned)
    }
    fun selectColor(hex: Long) = _uiState.update { it.copy(colorHex = hex) }
    fun selectFrequency(frequency: HabitFrequency) = _uiState.update { it.copy(frequency = frequency) }

    fun setStartDate(date: LocalDate) {
        val today = LocalDate.now()
        val earliestAllowed = ScheduleEngine.earliestEditableDate(today)
        val clamped = when {
            date.isBefore(earliestAllowed) -> earliestAllowed
            else -> date
        }
        _uiState.update { state ->
            val adjustedEnd = state.endDateEpochDay?.let { end ->
                if (end < clamped.toEpochDay()) clamped.toEpochDay() else end
            }
            state.copy(
                startDateEpochDay = clamped.toEpochDay(),
                endDateEpochDay = adjustedEnd
            )
        }
    }

    fun setEndDate(date: LocalDate?) {
        _uiState.update { state ->
            if (date == null) {
                state.copy(endDateEpochDay = null)
            } else {
                val start = state.startDateEpochDay
                val clamped = maxOf(date.toEpochDay(), start)
                state.copy(endDateEpochDay = clamped)
            }
        }
    }

    fun toggleBackfillDay(epochDay: Long) {
        val date = LocalDate.ofEpochDay(epochDay)
        if (!ScheduleEngine.canModifyDate(date)) return
        _uiState.update { state ->
            val updated = if (epochDay in state.backfillDays) {
                state.backfillDays - epochDay
            } else {
                state.backfillDays + epochDay
            }
            // Automatically pull startDate back to earliest backfilled day (bounded by 7-day limit).
            val earliest = updated.minOrNull()
            val newStart = if (earliest != null && earliest < state.startDateEpochDay) {
                earliest
            } else {
                state.startDateEpochDay
            }
            state.copy(backfillDays = updated, startDateEpochDay = newStart)
        }
    }

    fun toggleWeekday(day: DayOfWeek) {
        _uiState.update { state ->
            val current = state.selectedDays
            val updated = if (day in current) {
                if (current.size > 1) current - day else current
            } else {
                current + day
            }
            state.copy(selectedDays = updated)
        }
    }

    fun updateWeeklyTarget(target: Int) = _uiState.update {
        it.copy(weeklyTarget = target.coerceIn(1, 7))
    }

    fun updateDailyTargetCount(target: Int) = _uiState.update {
        it.copy(dailyTargetCount = target.coerceIn(1, 20))
    }

    fun setReminderEnabled(enabled: Boolean) = _uiState.update {
        it.copy(reminderEnabled = enabled)
    }

    fun setReminderTime(hour: Int, minute: Int) = _uiState.update {
        it.copy(
            reminderHour = hour.coerceIn(0, 23),
            reminderMinute = minute.coerceIn(0, 59)
        )
    }

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        val trimmedName = state.name.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(nameError = "Enter a habit name.") }
            return
        }

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val today = LocalDate.now()
            val minEditable = ScheduleEngine.earliestEditableDate(today).toEpochDay()
            val maxEditable = today.toEpochDay()
            val effectiveStart = listOfNotNull(
                state.startDateEpochDay,
                state.backfillDays.minOrNull()
            ).min()

            val habit = Habit(
                id = state.habitId,
                name = trimmedName,
                description = state.description.trim(),
                note = state.note.trim(),
                icon = state.icon,
                emoji = null,
                category = state.category,
                customCategory = state.customCategory,
                colorHex = state.colorHex,
                frequency = state.frequency,
                weekdaysMask = WeekdayMask.toMask(state.selectedDays),
                weeklyTarget = state.weeklyTarget,
                dailyTargetCount = state.dailyTargetCount.coerceIn(1, 20),
                reminderEnabled = state.reminderEnabled,
                reminderHour = state.reminderHour,
                reminderMinute = state.reminderMinute,
                archived = state.archived,
                sortOrder = state.sortOrder,
                createdAtEpochDay = effectiveStart,
                endDateEpochDay = state.endDateEpochDay
            )
            val savedId = habitRepository.saveHabit(habit)

            // Sync retroactive completions strictly within the allowed 7-day window.
            for (day in minEditable..maxEditable) {
                val shouldBeDone = day in state.backfillDays
                if (state.isEditing || shouldBeDone) {
                    habitRepository.setCompletion(savedId, day, shouldBeDone)
                }
            }

            val prefs = preferencesRepository.preferences.first()
            reminderScheduler.scheduleForHabit(habit.copy(id = savedId), prefs.remindersGlobalEnabled)
            _uiState.update { it.copy(isSaving = false) }
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val id = _uiState.value.habitId
        if (id <= 0L) return
        viewModelScope.launch {
            reminderScheduler.cancelForHabit(id)
            habitRepository.deleteHabit(id)
            onDeleted()
        }
    }
}
