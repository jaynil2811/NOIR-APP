package com.noir.habittracker.domain.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate

@Immutable
data class HabitPreset(
    val name: String,
    val description: String,
    val icon: HabitIcon,
    val category: HabitCategory,
    val colorHex: Long,
    val frequency: HabitFrequency = HabitFrequency.DAILY,
    val weeklyTarget: Int = 7,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0
)

object HabitPresets {
    val all: List<HabitPreset> = listOf(
        HabitPreset(
            name = "Drink Water",
            description = "Stay hydrated daily",
            icon = HabitIcon.WATER,
            category = HabitCategory.HEALTH,
            colorHex = 0xFFAEE2FF,
            reminderHour = 10,
            reminderMinute = 0
        ),
        HabitPreset(
            name = "Read 20 Min",
            description = "Daily reading block",
            icon = HabitIcon.BOOK,
            category = HabitCategory.LEARNING,
            colorHex = 0xFFF3C879,
            reminderHour = 21,
            reminderMinute = 0
        ),
        HabitPreset(
            name = "Meditate",
            description = "Quiet breathing session",
            icon = HabitIcon.MEDITATE,
            category = HabitCategory.MINDFULNESS,
            colorHex = 0xFFD4C4FF,
            reminderHour = 8,
            reminderMinute = 0
        ),
        HabitPreset(
            name = "Walk 10k Steps",
            description = "Daily outdoor movement",
            icon = HabitIcon.WALK,
            category = HabitCategory.FITNESS,
            colorHex = 0xFF8DE5A5,
            reminderHour = 18,
            reminderMinute = 0
        ),
        HabitPreset(
            name = "Sleep Early",
            description = "Lights out before 11 PM",
            icon = HabitIcon.SLEEP,
            category = HabitCategory.HEALTH,
            colorHex = 0xFF9AC5FF,
            reminderHour = 22,
            reminderMinute = 30
        ),
        HabitPreset(
            name = "Journal",
            description = "Short daily reflection",
            icon = HabitIcon.JOURNAL,
            category = HabitCategory.MINDFULNESS,
            colorHex = 0xFFE5E5EA,
            reminderHour = 21,
            reminderMinute = 30
        )
    )

    /** Only 3 minimal starter habits on first launch: Gym, Food, Learning. Zero emojis. */
    fun starterHabits(todayEpochDay: Long = LocalDate.now().toEpochDay()): List<Habit> = listOf(
        Habit(
            name = "Gym",
            description = "Training & mobility",
            icon = HabitIcon.WORKOUT,
            emoji = null,
            category = HabitCategory.FITNESS,
            colorHex = 0xFFB7F7C2,
            frequency = HabitFrequency.DAILY,
            reminderHour = 7,
            reminderMinute = 30,
            sortOrder = 0,
            createdAtEpochDay = todayEpochDay
        ),
        Habit(
            name = "Food",
            description = "Clean, balanced meals",
            icon = HabitIcon.NUTRITION,
            emoji = null,
            category = HabitCategory.HEALTH,
            colorHex = 0xFFAEE2FF,
            frequency = HabitFrequency.DAILY,
            reminderHour = 13,
            reminderMinute = 0,
            sortOrder = 1,
            createdAtEpochDay = todayEpochDay
        ),
        Habit(
            name = "Learning",
            description = "Focused study or reading",
            icon = HabitIcon.BOOK,
            emoji = null,
            category = HabitCategory.LEARNING,
            colorHex = 0xFFF3C879,
            frequency = HabitFrequency.DAILY,
            reminderHour = 20,
            reminderMinute = 0,
            sortOrder = 2,
            createdAtEpochDay = todayEpochDay
        )
    )
}
