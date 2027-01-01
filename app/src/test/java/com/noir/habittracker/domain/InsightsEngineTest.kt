package com.noir.habittracker.domain

import com.noir.habittracker.domain.engine.InsightsEngine
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCompletion
import com.noir.habittracker.domain.model.HabitFrequency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class InsightsEngineTest {

    @Test
    fun computeInsights_calculatesRatesAndMostConsistentHabit() {
        val today = LocalDate.of(2026, 12, 21)
        val start = today.minusDays(6)
        val h1 = Habit(id = 1L, name = "Meditate", frequency = HabitFrequency.DAILY, createdAtEpochDay = start.toEpochDay())
        val h2 = Habit(id = 2L, name = "Workout", frequency = HabitFrequency.DAILY, createdAtEpochDay = start.toEpochDay())

        // h1 completed all 7 days, h2 completed 3 days
        val completions = buildList {
            for (i in 0..6) add(HabitCompletion(1L, start.plusDays(i.toLong()).toEpochDay()))
            for (i in 0..2) add(HabitCompletion(2L, start.plusDays(i.toLong()).toEpochDay()))
        }

        val data = InsightsEngine.compute(
            habits = listOf(h1, h2),
            completions = completions,
            activeMonth = YearMonth.from(today),
            today = today
        )

        assertEquals(10, data.totalCompletedAllTime)
        assertEquals(10f / 14f, data.weeklyCompletionRate, 0.001f)
        assertEquals(7, data.currentBestStreak)
        assertEquals(7, data.longestEverStreak)
        assertNotNull(data.mostConsistentHabit)
        assertEquals("Meditate", data.mostConsistentHabit?.habit?.name)
        assertEquals(7, data.weeklySeries.size)
        assertEquals(30, data.monthlySeries.size)
    }
}
