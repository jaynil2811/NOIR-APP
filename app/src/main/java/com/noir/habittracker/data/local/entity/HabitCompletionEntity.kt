package com.noir.habittracker.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.noir.habittracker.domain.model.HabitCompletion

@Entity(
    tableName = "habit_completions",
    primaryKeys = ["habitId", "dateEpochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["dateEpochDay"]),
        Index(value = ["habitId"])
    ]
)
data class HabitCompletionEntity(
    val habitId: Long,
    val dateEpochDay: Long,
    val completedAtMillis: Long,
    val note: String = "",
    @ColumnInfo(defaultValue = "1")
    val count: Int = 1
) {
    fun toDomain(): HabitCompletion = HabitCompletion(
        habitId = habitId,
        dateEpochDay = dateEpochDay,
        completedAtMillis = completedAtMillis,
        note = note,
        count = count.coerceAtLeast(1)
    )

    companion object {
        fun fromDomain(c: HabitCompletion): HabitCompletionEntity = HabitCompletionEntity(
            habitId = c.habitId,
            dateEpochDay = c.dateEpochDay,
            completedAtMillis = c.completedAtMillis,
            note = c.note,
            count = c.count.coerceAtLeast(1)
        )
    }
}
