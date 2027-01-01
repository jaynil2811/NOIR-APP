package com.noir.habittracker.ui.screens.habits

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noir.habittracker.data.preferences.UserPreferencesRepository
import com.noir.habittracker.data.repository.HabitRepository
import com.noir.habittracker.domain.engine.StreakEngine
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCategory
import com.noir.habittracker.domain.model.HabitStats
import com.noir.habittracker.domain.model.QuickNote
import com.noir.habittracker.reminders.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class HabitsTabSection(val label: String) {
    ACTIVE("Active"),
    ARCHIVED("Archived"),
    NOTES("Notes"),
    TIMER("Timer")
}

@Immutable
data class HabitManageItem(
    val habit: Habit,
    val stats: HabitStats,
    val isCompletedToday: Boolean
)

@Immutable
data class HabitsUiState(
    val section: HabitsTabSection = HabitsTabSection.ACTIVE,
    val selectedCategory: HabitCategory? = null,
    val activeItems: List<HabitManageItem> = emptyList(),
    val archivedItems: List<HabitManageItem> = emptyList(),
    val filteredItems: List<HabitManageItem> = emptyList(),
    val notes: List<QuickNote> = emptyList(),
    val isLoading: Boolean = true
)

class HabitsViewModel(
    private val habitRepository: HabitRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val currentSection = MutableStateFlow(HabitsTabSection.ACTIVE)
    private val selectedCategory = MutableStateFlow<HabitCategory?>(null)

    val uiState: StateFlow<HabitsUiState> = combine(
        habitRepository.observeHabits(),
        habitRepository.observeCompletions(),
        habitRepository.observeNotes(),
        currentSection,
        selectedCategory
    ) { habits, completions, notes, section, category ->
        val today = LocalDate.now()
        val todayDay = today.toEpochDay()
        val byHabit = completions.groupBy { it.habitId }
        val mapped = habits.map { habit ->
            val target = habit.dailyTargetCount.coerceAtLeast(1)
            val days = byHabit[habit.id].orEmpty()
                .filter { it.count >= target }
                .mapTo(hashSetOf()) { it.dateEpochDay }
            HabitManageItem(
                habit = habit,
                stats = StreakEngine.calculate(habit, days, today),
                isCompletedToday = todayDay in days
            )
        }
        val active = mapped.filter { !it.habit.archived }
        val archived = mapped.filter { it.habit.archived }
        val source = when (section) {
            HabitsTabSection.ACTIVE -> active
            HabitsTabSection.ARCHIVED -> archived
            HabitsTabSection.NOTES, HabitsTabSection.TIMER -> emptyList()
        }

        HabitsUiState(
            section = section,
            selectedCategory = category,
            activeItems = active,
            archivedItems = archived,
            filteredItems = source,
            notes = notes,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitsUiState()
    )

    fun selectSection(section: HabitsTabSection) {
        currentSection.value = section
    }

    @Suppress("UNUSED_PARAMETER")
    fun selectCategory(category: HabitCategory?) {
        selectedCategory.value = null
    }

    fun markHabitCompleteFromTimer(habitId: Long) {
        viewModelScope.launch {
            val habit = habitRepository.getHabitById(habitId) ?: return@launch
            habitRepository.setCompletionCount(
                habitId = habitId,
                dateEpochDay = LocalDate.now().toEpochDay(),
                count = habit.dailyTargetCount.coerceAtLeast(1)
            )
        }
    }

    fun toggleArchive(habit: Habit) {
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

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            reminderScheduler.cancelForHabit(habitId)
            habitRepository.deleteHabit(habitId)
        }
    }

    fun saveNote(id: Long, title: String, content: String) {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.isEmpty() && cleanContent.isEmpty()) return
        viewModelScope.launch {
            habitRepository.saveNote(
                QuickNote(
                    id = id,
                    title = cleanTitle.ifEmpty { "Note" },
                    content = cleanContent
                )
            )
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            habitRepository.deleteNote(noteId)
        }
    }
}
