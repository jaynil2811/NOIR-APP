package com.noir.habittracker.domain.engine

import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitFrequency
import com.noir.habittracker.domain.model.WeekdayMask
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Pure, timezone-safe scheduling helper anchored on integer epoch days.
 */
object ScheduleEngine {

    /** Strict retroactive editing limit: users can backfill/toggle completions up to 7 days ago. */
    const val MAX_BACKFILL_DAYS = 7L

    fun earliestEditableDate(today: LocalDate = LocalDate.now()): LocalDate =
        today.minusDays(MAX_BACKFILL_DAYS)

    fun canModifyDate(date: LocalDate, today: LocalDate = LocalDate.now()): Boolean =
        !date.isAfter(today) && !date.isBefore(earliestEditableDate(today))

    /**
     * Whether a habit is explicitly scheduled on [date] within its optional [start, end] goal range.
     */
    fun isScheduledOn(habit: Habit, date: LocalDate): Boolean {
        val epochDay = date.toEpochDay()
        if (epochDay < habit.createdAtEpochDay) return false
        val end = habit.endDateEpochDay
        if (end != null && epochDay > end) return false
        return when (habit.frequency) {
            HabitFrequency.DAILY -> true
            HabitFrequency.SPECIFIC_DAYS -> WeekdayMask.contains(habit.weekdaysMask, date.dayOfWeek)
            HabitFrequency.WEEKLY_TARGET -> true
        }
    }

    /** Whether a habit should appear on Today's checklist (respects goal end date unless already done). */
    fun shouldShowOnDate(habit: Habit, date: LocalDate, isCompletedOnDate: Boolean): Boolean {
        if (habit.archived) return false
        if (isCompletedOnDate) return true
        val epochDay = date.toEpochDay()
        val end = habit.endDateEpochDay
        if (end != null && epochDay > end) return false
        return when (habit.frequency) {
            HabitFrequency.DAILY -> true
            HabitFrequency.SPECIFIC_DAYS -> WeekdayMask.contains(habit.weekdaysMask, date.dayOfWeek)
            HabitFrequency.WEEKLY_TARGET -> true
        }
    }

    fun weeklyGoalFor(habit: Habit): Int = when (habit.frequency) {
        HabitFrequency.DAILY -> 7
        HabitFrequency.SPECIFIC_DAYS -> WeekdayMask.fromMask(habit.weekdaysMask).size.coerceAtLeast(1)
        HabitFrequency.WEEKLY_TARGET -> habit.weeklyTarget.coerceIn(1, 7)
    }

    fun startOfWeek(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun endOfWeek(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
}
