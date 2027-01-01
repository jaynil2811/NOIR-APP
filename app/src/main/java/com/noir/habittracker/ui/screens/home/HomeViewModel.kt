package com.noir.habittracker.ui.screens.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noir.habittracker.data.preferences.UserPreferencesRepository
import com.noir.habittracker.data.repository.HabitRepository
import com.noir.habittracker.domain.engine.InsightsEngine
import com.noir.habittracker.domain.engine.ScheduleEngine
import com.noir.habittracker.domain.engine.StreakEngine
import com.noir.habittracker.domain.model.DailyActivityPoint
import com.noir.habittracker.domain.model.DigitalWatchStyle
import com.noir.habittracker.domain.model.HabitTodayItem
import com.noir.habittracker.domain.model.HomeHeaderMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Immutable
data class HomeUiState(
    val homeTitle: String = "My Day",
    val homeHeaderMode: HomeHeaderMode = HomeHeaderMode.TEXT,
    val digitalWatchStyle: DigitalWatchStyle = DigitalWatchStyle.MINIMAL,
    val dateLabel: String = "",
    val todayItems: List<HabitTodayItem> = emptyList(),
    val heatmapDays: Map<Long, DailyActivityPoint> = emptyMap(),
    val weeklyRatePercent: Int = 0,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val bestActiveStreak: Int = 0,
    val longestStreak: Int = 0,
    val isLoading: Boolean = true
) {
    val progress: Float
        get() = if (totalCount == 0) 0f else (completedCount.toFloat() / totalCount).coerceIn(0f, 1f)
}

sealed interface HomeEvent {
    data class HabitToggled(
        val habitId: Long,
        val habitName: String,
        val dateEpochDay: Long,
        val nowCompleted: Boolean,
        val newCount: Int = if (nowCompleted) 1 else 0,
        val dailyTarget: Int = 1,
        val prevCount: Int = 0
    ) : HomeEvent
}

class HomeViewModel(
    private val habitRepository: HabitRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<HomeEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private val dateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d")

    val uiState: StateFlow<HomeUiState> = combine(
        habitRepository.observeHabits(),
        habitRepository.observeCompletions(),
        preferencesRepository.preferences
    ) { habits, completions, prefs ->
        val today = LocalDate.now()
        val todayEpochDay = today.toEpochDay()
        val completionsByHabit = completions.groupBy { it.habitId }

        val items = habits
            .filter { !it.archived }
            .mapNotNull { habit ->
                val target = habit.dailyTargetCount.coerceAtLeast(1)
                val habitCompletions = completionsByHabit[habit.id].orEmpty()
                val doneDays = habitCompletions
                    .filter { it.count >= target }
                    .mapTo(hashSetOf()) { it.dateEpochDay }
                val todayEntry = habitCompletions.firstOrNull { it.dateEpochDay == todayEpochDay }
                val todayCount = todayEntry?.count ?: 0
                val completedToday = todayCount >= target
                if (!ScheduleEngine.shouldShowOnDate(habit, today, completedToday)) {
                    return@mapNotNull null
                }
                val todayNote = todayEntry?.note.orEmpty()
                HabitTodayItem(
                    habit = habit,
                    isCompletedToday = completedToday,
                    todayNote = todayNote,
                    todayCount = todayCount,
                    stats = StreakEngine.calculate(habit, doneDays, today)
                )
            }
            .sortedWith(
                compareBy<HabitTodayItem> { it.isCompletedToday }
                    .thenBy { it.habit.sortOrder }
                    .thenBy { it.habit.id }
            )

        val insights = InsightsEngine.compute(
            habits = habits,
            completions = completions,
            activeMonth = YearMonth.from(today),
            today = today
        )

        val completed = items.count { it.isCompletedToday }
        val total = items.size
        val bestStreak = items.maxOfOrNull { it.stats.currentStreak } ?: 0

        HomeUiState(
            homeTitle = prefs.homeTitle,
            homeHeaderMode = prefs.homeHeaderMode,
            digitalWatchStyle = prefs.digitalWatchStyle,
            dateLabel = today.format(dateFormatter).uppercase(),
            todayItems = items,
            heatmapDays = insights.heatmapDays,
            weeklyRatePercent = (insights.weeklyCompletionRate * 100f).toInt(),
            completedCount = completed,
            totalCount = total,
            bestActiveStreak = bestStreak,
            longestStreak = insights.longestEverStreak,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun toggleHabit(item: HabitTodayItem) {
        val todayDay = LocalDate.now().toEpochDay()
        val target = item.habit.dailyTargetCount.coerceAtLeast(1)
        val prevCount = item.todayCount
        viewModelScope.launch {
            val nextCount = habitRepository.incrementOrCycleCompletion(item.habit.id, todayDay, target)
            val nowDone = nextCount >= target
            _events.emit(
                HomeEvent.HabitToggled(
                    habitId = item.habit.id,
                    habitName = item.habit.name,
                    dateEpochDay = todayDay,
                    nowCompleted = nowDone,
                    newCount = nextCount,
                    dailyTarget = target,
                    prevCount = prevCount
                )
            )
        }
    }

    fun undoToggle(habitId: Long, dateEpochDay: Long, revertToCount: Int) {
        viewModelScope.launch {
            habitRepository.setCompletionCount(habitId, dateEpochDay, revertToCount)
        }
    }
}
