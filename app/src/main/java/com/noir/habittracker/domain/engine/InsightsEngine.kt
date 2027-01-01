package com.noir.habittracker.domain.engine

import com.noir.habittracker.domain.model.DailyActivityPoint
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCompletion
import com.noir.habittracker.domain.model.HabitInsightRow
import com.noir.habittracker.domain.model.InsightsData
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

object InsightsEngine {

    fun compute(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        activeMonth: YearMonth = YearMonth.now(),
        today: LocalDate = LocalDate.now()
    ): InsightsData {
        val activeHabits = habits.filter { !it.archived }
        val completionsByHabit: Map<Long, Set<Long>> = completions
            .groupBy { it.habitId }
            .mapValues { (_, list) -> list.mapTo(hashSetOf()) { it.dateEpochDay } }

        val habitRows = activeHabits.map { habit ->
            val days = completionsByHabit[habit.id].orEmpty()
            HabitInsightRow(
                habit = habit,
                stats = StreakEngine.calculate(habit, days, today)
            )
        }.sortedWith(
            compareByDescending<HabitInsightRow> { it.stats.completionRate }
                .thenByDescending { it.stats.currentStreak }
                .thenBy { it.habit.name }
        )

        val totalCompletedAllTime = completions.size
        val currentBestStreak = habitRows.maxOfOrNull { it.stats.currentStreak } ?: 0
        val longestEverStreak = habitRows.maxOfOrNull { it.stats.longestStreak } ?: 0
        val mostConsistent = habitRows.firstOrNull { it.stats.totalCompletedDays > 0 } ?: habitRows.firstOrNull()

        // Rolling 7-day activity series (oldest -> today)
        val weeklySeries = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            buildDayPoint(
                date = date,
                label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                habits = activeHabits,
                completionsByHabit = completionsByHabit
            )
        }

        // Rolling 30-day progress series
        val monthlySeries = (29 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            buildDayPoint(
                date = date,
                label = date.dayOfMonth.toString(),
                habits = activeHabits,
                completionsByHabit = completionsByHabit
            )
        }

        // Heatmap lookup covering the last 18 weeks + full active month
        val heatmapStart = minOf(
            today.minusDays(126),
            activeMonth.atDay(1).minusDays(7)
        )
        val heatmapEnd = maxOf(today, activeMonth.atEndOfMonth())
        val heatmapDays = LinkedHashMap<Long, DailyActivityPoint>()
        var cursor = heatmapStart
        while (!cursor.isAfter(heatmapEnd)) {
            val epochDay = cursor.toEpochDay()
            heatmapDays[epochDay] = buildDayPoint(
                date = cursor,
                label = cursor.dayOfMonth.toString(),
                habits = activeHabits,
                completionsByHabit = completionsByHabit
            )
            cursor = cursor.plusDays(1)
        }

        val weeklyCompleted = weeklySeries.sumOf { it.completedCount }
        val weeklyScheduled = weeklySeries.sumOf { it.scheduledCount }
        val weeklyRate = if (weeklyScheduled == 0) 0f else (weeklyCompleted.toFloat() / weeklyScheduled).coerceIn(0f, 1f)

        val monthStart = activeMonth.atDay(1)
        val monthEnd = minOf(activeMonth.atEndOfMonth(), today)
        var monthlyCompleted = 0
        var monthlyScheduled = 0
        if (!monthStart.isAfter(monthEnd)) {
            var d = monthStart
            while (!d.isAfter(monthEnd)) {
                val p = heatmapDays[d.toEpochDay()]
                if (p != null) {
                    monthlyCompleted += p.completedCount
                    monthlyScheduled += p.scheduledCount
                }
                d = d.plusDays(1)
            }
        }
        val monthlyRate = if (monthlyScheduled == 0) 0f else (monthlyCompleted.toFloat() / monthlyScheduled).coerceIn(0f, 1f)

        return InsightsData(
            totalCompletedAllTime = totalCompletedAllTime,
            weeklyCompletionRate = weeklyRate,
            monthlyCompletionRate = monthlyRate,
            currentBestStreak = currentBestStreak,
            longestEverStreak = longestEverStreak,
            mostConsistentHabit = mostConsistent,
            weeklySeries = weeklySeries,
            monthlySeries = monthlySeries,
            heatmapDays = heatmapDays,
            habitRows = habitRows,
            activeMonth = activeMonth
        )
    }

    private fun buildDayPoint(
        date: LocalDate,
        label: String,
        habits: List<Habit>,
        completionsByHabit: Map<Long, Set<Long>>
    ): DailyActivityPoint {
        val epochDay = date.toEpochDay()
        var completed = 0
        var scheduled = 0
        for (habit in habits) {
            val done = completionsByHabit[habit.id]?.contains(epochDay) == true
            val isScheduled = ScheduleEngine.isScheduledOn(habit, date)
            if (isScheduled) {
                scheduled++
                if (done) completed++
            } else if (done) {
                scheduled++
                completed++
            }
        }
        return DailyActivityPoint(
            date = date,
            label = label,
            completedCount = completed,
            scheduledCount = scheduled
        )
    }
}
