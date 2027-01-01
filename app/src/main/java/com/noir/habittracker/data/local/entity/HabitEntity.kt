package com.noir.habittracker.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCategory
import com.noir.habittracker.domain.model.HabitFrequency
import com.noir.habittracker.domain.model.HabitIcon

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String,
    @ColumnInfo(defaultValue = "")
    val note: String = "",
    val iconKey: String,
    val emoji: String? = null,
    val categoryKey: String,
    val colorHex: Long,
    val frequencyKey: String,
    val weekdaysMask: Int,
    val weeklyTarget: Int,
    @ColumnInfo(defaultValue = "1")
    val dailyTargetCount: Int = 1,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val archived: Boolean,
    val sortOrder: Int,
    val createdAtEpochDay: Long,
    val endDateEpochDay: Long? = null,
    val updatedAtMillis: Long
) {
    fun toDomain(): Habit {
        val isBuiltIn = HabitCategory.isBuiltIn(categoryKey)
        return Habit(
            id = id,
            name = name,
            description = description,
            note = note,
            icon = HabitIcon.fromKey(iconKey),
            emoji = null,
            category = HabitCategory.fromKey(categoryKey),
            customCategory = if (!isBuiltIn && categoryKey.isNotBlank()) categoryKey else null,
            colorHex = colorHex,
            frequency = HabitFrequency.fromKey(frequencyKey),
            weekdaysMask = weekdaysMask,
            weeklyTarget = weeklyTarget,
            dailyTargetCount = dailyTargetCount.coerceIn(1, 20),
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            archived = archived,
            sortOrder = sortOrder,
            createdAtEpochDay = createdAtEpochDay,
            endDateEpochDay = endDateEpochDay,
            updatedAtMillis = updatedAtMillis
        )
    }

    companion object {
        fun fromDomain(habit: Habit): HabitEntity = HabitEntity(
            id = habit.id,
            name = habit.name.trim(),
            description = habit.description.trim(),
            note = habit.note.trim(),
            iconKey = habit.icon.key,
            emoji = null,
            categoryKey = habit.categoryStorageKey,
            colorHex = habit.colorHex,
            frequencyKey = habit.frequency.name,
            weekdaysMask = habit.weekdaysMask,
            weeklyTarget = habit.weeklyTarget.coerceIn(1, 7),
            dailyTargetCount = habit.dailyTargetCount.coerceIn(1, 20),
            reminderEnabled = habit.reminderEnabled,
            reminderHour = habit.reminderHour.coerceIn(0, 23),
            reminderMinute = habit.reminderMinute.coerceIn(0, 59),
            archived = habit.archived,
            sortOrder = habit.sortOrder,
            createdAtEpochDay = habit.createdAtEpochDay,
            endDateEpochDay = habit.endDateEpochDay,
            updatedAtMillis = habit.updatedAtMillis
        )
    }
}
