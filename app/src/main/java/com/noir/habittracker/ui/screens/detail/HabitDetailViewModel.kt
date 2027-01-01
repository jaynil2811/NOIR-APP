package com.noir.habittracker.ui.screens.detail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noir.habittracker.data.preferences.UserPreferencesRepository
import com.noir.habittracker.data.repository.HabitRepository
import com.noir.habittracker.domain.engine.ScheduleEngine
import com.noir.habittracker.domain.engine.StreakEngine
import com.noir.habittracker.domain.model.DailyActivityPoint
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitStats
import com.noir.habittracker.reminders.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class HabitDetailUiState(
    val habit: Habit? = null,
    val stats: HabitStats? = null,
    val completedDays: Set<Long> = emptySet(),
    val notesByDay: Map<Long, String> = emptyMap(),
    val activeMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val canModifySelectedDate: Boolean = true,
    val calendarPoints: Map<Long, DailyActivityPoint> = emptyMap(),
    val isLoading: Boolean = true
)

class HabitDetailViewModel(
    private val habitId: Long,
    private val habitRepository: HabitRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val activeMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<HabitDetailUiState> = combine(
        habitRepository.observeHabit(habitId),
        habitRepository.observeCompletionsForHabit(habitId),
        activeMonth,
        selectedDate
    ) { habit, completions, month, pickedDate ->
        if (habit == null) {
            return@combine HabitDetailUiState(isLoading = false)
        }
        val today = LocalDate.now()
        val doneDays = completions.mapTo(hashSetOf()) { it.dateEpochDay }
        val notesMap = completions
            .filter { it.note.isNotBlank() }
            .associate { it.dateEpochDay to it.note }
        val stats = StreakEngine.calculate(habit, doneDays, today)

        val points = HashMap<Long, DailyActivityPoint>()
        for (d in 1..month.lengthOfMonth()) {
            val date = month.atDay(d)
            val epoch = date.toEpochDay()
            val done = epoch in doneDays
            val scheduled = ScheduleEngine.isScheduledOn(habit, date) || done
            points[epoch] = DailyActivityPoint(
                date = date,
                label = d.toString(),
                completedCount = if (done) 1 else 0,
                scheduledCount = if (scheduled) 1 else 0
            )
        }

        HabitDetailUiState(
            habit = habit,
            stats = stats,
            completedDays = doneDays,
            notesByDay = notesMap,
            activeMonth = month,
            selectedDate = pickedDate,
            canModifySelectedDate = ScheduleEngine.canModifyDate(pickedDate, today),
            calendarPoints = points,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitDetailUiState()
    )

    fun previousMonth() {
        activeMonth.value = activeMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        val next = activeMonth.value.plusMonths(1)
        if (!next.isAfter(YearMonth.now())) {
            activeMonth.value = next
        }
    }

    fun selectDate(date: LocalDate) {
        if (date.isAfter(LocalDate.now())) return
        selectedDate.value = date
    }

    fun toggleDate(date: LocalDate) {
        if (!ScheduleEngine.canModifyDate(date)) return
        selectedDate.value = date
        viewModelScope.launch {
            habitRepository.toggleCompletion(habitId, date.toEpochDay())
        }
    }

    fun saveDailyNote(date: LocalDate, note: String) {
        val canMarkDone = ScheduleEngine.canModifyDate(date)
        val alreadyDone = date.toEpochDay() in uiState.value.completedDays
        if (!canMarkDone && !alreadyDone) return
        viewModelScope.launch {
            habitRepository.saveCompletionNote(habitId, date.toEpochDay(), note)
        }
    }

    fun toggleToday() {
        val today = LocalDate.now()
        selectedDate.value = today
        viewModelScope.launch {
            habitRepository.toggleCompletion(habitId, today.toEpochDay())
        }
    }

    fun toggleArchive() {
        val habit = uiState.value.habit ?: return
        viewModelScope.launch {
            val newArchived = !habit.archived
            habitRepository.setArchived(habit.id, newArchived)
            if (newArchived) {
                reminderScheduler.cancelForHabit(habit.id)
            } else {
                val prefs = preferencesRepository.preferences.first()
                reminderScheduler.scheduleForHabit(habit.copy(archived = false), prefs.remindersGlobalEnabled)
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            reminderScheduler.cancelForHabit(habitId)
            habitRepository.deleteHabit(habitId)
            onDeleted()
        }
    }
}
