package com.noir.habittracker.domain

import com.noir.habittracker.domain.engine.ScheduleEngine
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitFrequency
import com.noir.habittracker.domain.model.WeekdayMask
import com.noir.habittracker.reminders.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderAndScheduleTest {

    @Test
    fun weekdayMask_roundTripAndFormatting() {
        val weekdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY
        )
        val mask = WeekdayMask.toMask(weekdays)
        assertEquals(weekdays, WeekdayMask.fromMask(mask))
        assertEquals("Weekdays", WeekdayMask.formatShort(mask))
        assertTrue(WeekdayMask.contains(mask, DayOfWeek.WEDNESDAY))
        assertFalse(WeekdayMask.contains(mask, DayOfWeek.SUNDAY))
    }

    @Test
    fun scheduleEngine_respectsCreationAndEndDate() {
        val created = LocalDate.of(2026, 12, 10)
        val ended = LocalDate.of(2026, 12, 20)
        val habit = Habit(
            id = 1L,
            name = "Read",
            createdAtEpochDay = created.toEpochDay(),
            endDateEpochDay = ended.toEpochDay()
        )
        assertFalse(ScheduleEngine.isScheduledOn(habit, created.minusDays(1)))
        assertTrue(ScheduleEngine.isScheduledOn(habit, created))
        assertTrue(ScheduleEngine.isScheduledOn(habit, ended))
        assertFalse(ScheduleEngine.isScheduledOn(habit, ended.plusDays(1)))
    }

    @Test
    fun scheduleEngine_enforcesSevenDayBackfillLimit() {
        val today = LocalDate.of(2026, 12, 21)
        assertTrue(ScheduleEngine.canModifyDate(today, today))
        assertTrue(ScheduleEngine.canModifyDate(today.minusDays(7), today))
        assertFalse(ScheduleEngine.canModifyDate(today.minusDays(8), today))
        assertFalse(ScheduleEngine.canModifyDate(today.plusDays(1), today))
    }

    @Test
    fun reminderScheduler_skipsUnscheduledDays() {
        val zone = ZoneId.of("UTC")
        // Monday Dec 21, 2026 at 10:00 AM
        val now = ZonedDateTime.of(2026, 12, 21, 10, 0, 0, 0, zone)
        // Only scheduled on Wednesday & Friday at 09:00 AM
        val habit = Habit(
            id = 9L,
            name = "Strength",
            frequency = HabitFrequency.SPECIFIC_DAYS,
            weekdaysMask = WeekdayMask.toMask(setOf(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)),
            reminderEnabled = true,
            reminderHour = 9,
            reminderMinute = 0
        )
        val nextMillis = ReminderScheduler.computeNextTriggerMillis(habit, now)
        assertNotNull(nextMillis)
        val nextDateTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextMillis!!), zone)
        assertEquals(DayOfWeek.WEDNESDAY, nextDateTime.dayOfWeek)
        assertEquals(9, nextDateTime.hour)
        assertEquals(0, nextDateTime.minute)
    }
}
