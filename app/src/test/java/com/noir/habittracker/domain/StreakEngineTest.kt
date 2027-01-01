package com.noir.habittracker.domain

import com.noir.habittracker.domain.engine.StreakEngine
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitFrequency
import com.noir.habittracker.domain.model.WeekdayMask
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class StreakEngineTest {

    @Test
    fun dailyHabit_consecutiveDaysAndTodayGracePeriod() {
        val today = LocalDate.of(2026, 12, 21) // Monday
        val created = today.minusDays(5)
        val habit = Habit(
            id = 1L,
            name = "Read",
            frequency = HabitFrequency.DAILY,
            createdAtEpochDay = created.toEpochDay()
        )
        // Completed 5 consecutive past days; today not completed yet.
        val done = (1..5).map { today.minusDays(it.toLong()).toEpochDay() }.toSet()

        val stats = StreakEngine.calculate(habit, done, today)
        assertEquals(5, stats.currentStreak)
        assertEquals(5, stats.longestStreak)
        assertEquals(5, stats.totalCompletedDays)
        assertEquals(0, stats.missedDaysCount)
        assertEquals(1f, stats.completionRate, 0.001f)
    }

    @Test
    fun dailyHabit_missedYesterdayBreaksCurrentStreak() {
        val today = LocalDate.of(2026, 12, 21)
        val created = today.minusDays(6)
        val habit = Habit(
            id = 2L,
            name = "Water",
            frequency = HabitFrequency.DAILY,
            createdAtEpochDay = created.toEpochDay()
        )
        // Completed days -6,-5,-4,-3; missed -2 and -1; completed today
        val done = setOf(
            today.minusDays(6).toEpochDay(),
            today.minusDays(5).toEpochDay(),
            today.minusDays(4).toEpochDay(),
            today.minusDays(3).toEpochDay(),
            today.toEpochDay()
        )
        val stats = StreakEngine.calculate(habit, done, today)
        assertEquals(1, stats.currentStreak)
        assertEquals(4, stats.longestStreak)
        assertEquals(2, stats.missedDaysCount)
        assertEquals(5, stats.totalCompletedDays)
    }

    @Test
    fun specificWeekdays_unscheduledDaysNeverBreakStreak() {
        // Mon, Wed, Fri schedule
        val mask = WeekdayMask.toMask(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY))
        val mon1 = LocalDate.of(2026, 12, 7)
        val wed1 = LocalDate.of(2026, 12, 9)
        val fri1 = LocalDate.of(2026, 12, 11)
        val mon2 = LocalDate.of(2026, 12, 14)

        val habit = Habit(
            id = 3L,
            name = "Gym",
            frequency = HabitFrequency.SPECIFIC_DAYS,
            weekdaysMask = mask,
            createdAtEpochDay = mon1.toEpochDay()
        )
        val done = setOf(mon1.toEpochDay(), wed1.toEpochDay(), fri1.toEpochDay(), mon2.toEpochDay())

        // Checking on Tuesday Dec 15 (off-day): streak must remain 4, missed must be 0
        val tue2 = LocalDate.of(2026, 12, 15)
        val stats = StreakEngine.calculate(habit, done, tue2)
        assertEquals(4, stats.currentStreak)
        assertEquals(4, stats.longestStreak)
        assertEquals(0, stats.missedDaysCount)
        assertEquals(1f, stats.completionRate, 0.001f)
    }

    @Test
    fun weeklyTarget_preservesStreakAcrossCompletedWeeks() {
        // Week 1: Mon Dec 7 - Sun Dec 13 (3 completions -> meets 3x target)
        // Week 2: Mon Dec 14 - Sun Dec 20 (3 completions -> meets 3x target)
        // Week 3 (current): Mon Dec 21 (1 completion so far -> still in progress)
        val start = LocalDate.of(2026, 12, 7)
        val today = LocalDate.of(2026, 12, 21)
        val habit = Habit(
            id = 4L,
            name = "Run",
            frequency = HabitFrequency.WEEKLY_TARGET,
            weeklyTarget = 3,
            createdAtEpochDay = start.toEpochDay()
        )
        val done = setOf(
            LocalDate.of(2026, 12, 7).toEpochDay(),
            LocalDate.of(2026, 12, 9).toEpochDay(),
            LocalDate.of(2026, 12, 12).toEpochDay(),
            LocalDate.of(2026, 12, 14).toEpochDay(),
            LocalDate.of(2026, 12, 16).toEpochDay(),
            LocalDate.of(2026, 12, 19).toEpochDay(),
            LocalDate.of(2026, 12, 21).toEpochDay()
        )
        val stats = StreakEngine.calculate(habit, done, today)
        assertEquals(2, stats.currentStreak) // 2 full completed weeks
        assertEquals(2, stats.longestStreak)
        assertEquals(1, stats.completedThisWeek)
        assertEquals(3, stats.weeklyGoal)
        assertEquals(7, stats.totalCompletedDays)
        assertEquals(0, stats.missedDaysCount)
    }
}
