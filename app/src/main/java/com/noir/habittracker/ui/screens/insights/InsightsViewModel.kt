package com.noir.habittracker.ui.screens.insights

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noir.habittracker.data.repository.HabitRepository
import com.noir.habittracker.domain.engine.InsightsEngine
import com.noir.habittracker.domain.model.DateCompletedEntry
import com.noir.habittracker.domain.model.InsightsData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class InsightsUiState(
    val data: InsightsData? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val completedEntriesOnSelectedDate: List<DateCompletedEntry> = emptyList(),
    val isLoading: Boolean = true
)

class InsightsViewModel(
    habitRepository: HabitRepository
) : ViewModel() {

    private val activeMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<InsightsUiState> = combine(
        habitRepository.observeHabits(),
        habitRepository.observeCompletions(),
        activeMonth,
        selectedDate
    ) { habits, completions, month, date ->
        val data = InsightsEngine.compute(
            habits = habits,
            completions = completions,
            activeMonth = month,
            today = LocalDate.now()
        )
        val byId = habits.associateBy { it.id }
        val entriesOnDate = completions
            .filter { it.dateEpochDay == date.toEpochDay() }
            .mapNotNull { c ->
                val habit = byId[c.habitId] ?: return@mapNotNull null
                DateCompletedEntry(habit = habit, note = c.note)
            }

        InsightsUiState(
            data = data,
            selectedDate = date,
            completedEntriesOnSelectedDate = entriesOnDate,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState()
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
        if (!date.isAfter(LocalDate.now())) {
            selectedDate.value = date
        }
    }
}
