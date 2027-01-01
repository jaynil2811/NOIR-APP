package com.noir.habittracker.domain.engine

import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitFrequency
import com.noir.habittracker.domain.model.HabitStats
import java.time.LocalDate

/**
 * Computes accurate habit streaks and consistency using epoch-day integer keys so
 * timezone changes or daylight-saving transitions never corrupt historical records.
 *
 * Rules:
 * - Unscheduled days (for SPECIFIC_DAYS) are skipped and never break a streak or count as missed.
 * - For WEEKLY_TARGET habits, streaks count consecutive completed days OR weeks? Better:
 *   we measure consecutive weeks meeting the weekly target (so a 3x/week habit isn't unfairly
 *   reset on rest days). If the current week is still in progress and below target, the
 *   active streak from the previous completed week(s) is preserved!
 * - For DAILY & SPECIFIC_DAYS, if today is scheduled and not yet completed, the streak
 *   stays alive through the previous scheduled day until today passes uncompleted.
 */
object StreakEngine {

    fun calculate(
        habit: Habit,
        completedEpochDays: Set<Long>,
        today: LocalDate = LocalDate.now()
    ): HabitStats {
        val todayDay = today.toEpochDay()
        // Never allow future dates beyond today to inflate current/longest stats,
        // while keeping total unique days accurate up through today.
        val validCompletions = completedEpochDays.filter { it <= todayDay }.toSortedSet()
        val earliestDay = listOfNotNull(
            habit.createdAtEpochDay.takeIf { it <= todayDay },
            validCompletions.firstOrNull()
        ).minOrNull() ?: todayDay

        val weekStart = ScheduleEngine.startOfWeek(today).toEpochDay()
        val weekEnd = ScheduleEngine.endOfWeek(today).toEpochDay()
        val completedThisWeek = validCompletions.count { it in weekStart..weekEnd }
        val weeklyGoal = ScheduleEngine.weeklyGoalFor(habit)
        val lastCompleted = validCompletions.lastOrNull()

        return when (habit.frequency) {
            HabitFrequency.WEEKLY_TARGET -> calculateWeeklyTargetStats(
                habit = habit,
                validCompletions = validCompletions,
                earliestDay = earliestDay,
                today = today,
                completedThisWeek = completedThisWeek,
                weeklyGoal = weeklyGoal,
                lastCompleted = lastCompleted
            )

            HabitFrequency.DAILY, HabitFrequency.SPECIFIC_DAYS -> calculateDayBasedStats(
                habit = habit,
                validCompletions = validCompletions,
                earliestDay = earliestDay,
                today = today,
                completedThisWeek = completedThisWeek,
                weeklyGoal = weeklyGoal,
                lastCompleted = lastCompleted
            )
        }
    }

    private fun calculateDayBasedStats(
        habit: Habit,
        validCompletions: Set<Long>,
        earliestDay: Long,
        today: LocalDate,
        completedThisWeek: Int,
        weeklyGoal: Int,
        lastCompleted: Long?
    ): HabitStats {
        val todayDay = today.toEpochDay()
        val createdDay = minOf(habit.createdAtEpochDay, earliestDay)

        var scheduledCount = 0
        var completedOnScheduled = 0
        var missedCount = 0
        var longestStreak = 0
        var runningStreak = 0

        var cursor = createdDay
        while (cursor <= todayDay) {
            val date = LocalDate.ofEpochDay(cursor)
            val scheduled = isScheduledIgnoringCreation(habit, date)
            val completed = cursor in validCompletions

            if (scheduled) {
                scheduledCount++
                if (completed) {
                    completedOnScheduled++
                    runningStreak++
                    if (runningStreak > longestStreak) longestStreak = runningStreak
                } else {
                    // Today not completed yet is not yet a missed day.
                    if (cursor < todayDay) {
                        missedCount++
                        runningStreak = 0
                    }
                }
            } else if (completed) {
                // Completing on an off-day still adds a bonus day to streak without penalizing off-days.
                runningStreak++
                if (runningStreak > longestStreak) longestStreak = runningStreak
            }
            cursor++
        }

        // Compute current streak walking backwards from today.
        var currentStreak = 0
        var backCursor = todayDay
        // If today is scheduled and not yet completed, don't break streak until tomorrow.
        val todayDate = LocalDate.ofEpochDay(todayDay)
        if (todayDay !in validCompletions) {
            if (!isScheduledIgnoringCreation(habit, todayDate) || todayDay == createdDay) {
                backCursor = todayDay - 1
            } else {
                // Grace period for today still being open.
                backCursor = todayDay - 1
            }
        }
        while (backCursor >= createdDay) {
            val date = LocalDate.ofEpochDay(backCursor)
            val completed = backCursor in validCompletions
            val scheduled = isScheduledIgnoringCreation(habit, date)
            if (completed) {
                currentStreak++
            } else if (scheduled) {
                break
            }
            backCursor--
        }

        if (currentStreak > longestStreak) longestStreak = currentStreak

        // Completion rate uses completed scheduled days (excluding today if not completed yet when other past days exist).
        val denominator = if (todayDay !in validCompletions && isScheduledIgnoringCreation(habit, todayDate) && scheduledCount > 1) {
            scheduledCount - 1
        } else {
            scheduledCount
        }
        val rate = if (denominator <= 0) {
            if (completedOnScheduled > 0) 1f else 0f
        } else {
            (completedOnScheduled.toFloat() / denominator).coerceIn(0f, 1f)
        }

        return HabitStats(
            habitId = habit.id,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            totalCompletedDays = validCompletions.size,
            completionRate = rate,
            scheduledDaysCount = scheduledCount,
            missedDaysCount = missedCount,
            completedThisWeek = completedThisWeek,
            weeklyGoal = weeklyGoal,
            lastCompletedEpochDay = lastCompleted
        )
    }

    private fun calculateWeeklyTargetStats(
        habit: Habit,
        validCompletions: Set<Long>,
        earliestDay: Long,
        today: LocalDate,
        completedThisWeek: Int,
        weeklyGoal: Int,
        lastCompleted: Long?
    ): HabitStats {
        val firstWeekStart = ScheduleEngine.startOfWeek(LocalDate.ofEpochDay(earliestDay))
        val currentWeekStart = ScheduleEngine.startOfWeek(today)

        var totalExpected = 0
        var totalMet = 0
        var missedOpportunities = 0
        var longestWeekStreak = 0
        var runningWeekStreak = 0

        val weekResults = mutableListOf<Pair<LocalDate, Boolean>>()
        var weekCursor = firstWeekStart
        while (!weekCursor.isAfter(currentWeekStart)) {
            val wStart = weekCursor.toEpochDay()
            val wEnd = weekCursor.plusDays(6).toEpochDay()
            val countInWeek = validCompletions.count { it in wStart..wEnd }
            val met = countInWeek >= weeklyGoal
            weekResults.add(weekCursor to met)

            if (weekCursor.isBefore(currentWeekStart)) {
                totalExpected += weeklyGoal
                totalMet += countInWeek.coerceAtMost(weeklyGoal)
                missedOpportunities += (weeklyGoal - countInWeek).coerceAtLeast(0)
            } else {
                // Current week: include completed so far, don't penalize remaining target before Sunday ends.
                totalExpected += if (met) weeklyGoal else countInWeek
                totalMet += countInWeek.coerceAtMost(weeklyGoal)
            }

            if (met) {
                runningWeekStreak++
                if (runningWeekStreak > longestWeekStreak) longestWeekStreak = runningWeekStreak
            } else if (weekCursor.isBefore(currentWeekStart)) {
                runningWeekStreak = 0
            }
            weekCursor = weekCursor.plusWeeks(1)
        }

        // Current streak (in consecutive completed weeks, preserving prior streak while current week is open).
        var currentWeekStreak = 0
        for (i in weekResults.indices.reversed()) {
            val (wDate, met) = weekResults[i]
            if (met) {
                currentWeekStreak++
            } else if (wDate == currentWeekStart) {
                continue
            } else {
                break
            }
        }

        val rate = if (totalExpected <= 0) {
            if (validCompletions.isNotEmpty()) 1f else 0f
        } else {
            (totalMet.toFloat() / totalExpected).coerceIn(0f, 1f)
        }

        return HabitStats(
            habitId = habit.id,
            currentStreak = currentWeekStreak,
            longestStreak = maxOf(longestWeekStreak, currentWeekStreak),
            totalCompletedDays = validCompletions.size,
            completionRate = rate,
            scheduledDaysCount = totalExpected,
            missedDaysCount = missedOpportunities,
            completedThisWeek = completedThisWeek,
            weeklyGoal = weeklyGoal,
            lastCompletedEpochDay = lastCompleted
        )
    }

    private fun isScheduledIgnoringCreation(habit: Habit, date: LocalDate): Boolean =
        when (habit.frequency) {
            HabitFrequency.DAILY -> true
            HabitFrequency.SPECIFIC_DAYS ->
                com.noir.habittracker.domain.model.WeekdayMask.contains(habit.weekdaysMask, date.dayOfWeek)
            HabitFrequency.WEEKLY_TARGET -> true
        }
}
