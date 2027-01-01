package com.noir.habittracker.domain.backup

import com.noir.habittracker.domain.model.AccentPalette
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCategory
import com.noir.habittracker.domain.model.HabitCompletion
import com.noir.habittracker.domain.model.HabitFrequency
import com.noir.habittracker.domain.model.HabitIcon
import com.noir.habittracker.domain.model.NoirSurfaceTheme
import com.noir.habittracker.domain.model.QuickNote
import com.noir.habittracker.domain.model.UserPreferences
import kotlinx.serialization.Serializable

@Serializable
data class NoirBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appName: String = "NOIR",
    val packageName: String = "com.noir.habittracker",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val exportedDateIso: String = "",
    val habits: List<HabitBackupDto> = emptyList(),
    val completions: List<CompletionBackupDto> = emptyList(),
    val notes: List<QuickNoteBackupDto> = emptyList(),
    val preferences: PreferencesBackupDto? = null
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 4
    }
}

@Serializable
data class HabitBackupDto(
    val id: Long,
    val name: String,
    val description: String = "",
    val note: String = "",
    val iconKey: String = HabitIcon.CHECK.key,
    val emoji: String? = null,
    val categoryKey: String = HabitCategory.LIFESTYLE.name,
    val colorHex: Long = 0xFFB7F7C2,
    val frequencyKey: String = HabitFrequency.DAILY.name,
    val weekdaysMask: Int = 0b1111111,
    val weeklyTarget: Int = 7,
    val dailyTargetCount: Int = 1,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val archived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtEpochDay: Long,
    val endDateEpochDay: Long? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): Habit {
        val isBuiltIn = HabitCategory.isBuiltIn(categoryKey)
        return Habit(
            id = id,
            name = name.trim(),
            description = description.trim(),
            note = note.trim(),
            icon = HabitIcon.fromKey(iconKey),
            emoji = null,
            category = HabitCategory.fromKey(categoryKey),
            customCategory = if (!isBuiltIn && categoryKey.isNotBlank()) categoryKey else null,
            colorHex = colorHex,
            frequency = HabitFrequency.fromKey(frequencyKey),
            weekdaysMask = weekdaysMask,
            weeklyTarget = weeklyTarget.coerceIn(1, 7),
            dailyTargetCount = dailyTargetCount.coerceIn(1, 20),
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
            archived = archived,
            sortOrder = sortOrder,
            createdAtEpochDay = createdAtEpochDay,
            endDateEpochDay = endDateEpochDay,
            updatedAtMillis = updatedAtMillis
        )
    }

    companion object {
        fun fromDomain(h: Habit): HabitBackupDto = HabitBackupDto(
            id = h.id,
            name = h.name,
            description = h.description,
            note = h.note,
            iconKey = h.icon.key,
            emoji = null,
            categoryKey = h.categoryStorageKey,
            colorHex = h.colorHex,
            frequencyKey = h.frequency.name,
            weekdaysMask = h.weekdaysMask,
            weeklyTarget = h.weeklyTarget,
            dailyTargetCount = h.dailyTargetCount.coerceIn(1, 20),
            reminderEnabled = h.reminderEnabled,
            reminderHour = h.reminderHour,
            reminderMinute = h.reminderMinute,
            archived = h.archived,
            sortOrder = h.sortOrder,
            createdAtEpochDay = h.createdAtEpochDay,
            endDateEpochDay = h.endDateEpochDay,
            updatedAtMillis = h.updatedAtMillis
        )
    }
}

@Serializable
data class CompletionBackupDto(
    val habitId: Long,
    val dateEpochDay: Long,
    val completedAtMillis: Long = System.currentTimeMillis(),
    val note: String = "",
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
        fun fromDomain(c: HabitCompletion): CompletionBackupDto = CompletionBackupDto(
            habitId = c.habitId,
            dateEpochDay = c.dateEpochDay,
            completedAtMillis = c.completedAtMillis,
            note = c.note,
            count = c.count.coerceAtLeast(1)
        )
    }
}

@Serializable
data class QuickNoteBackupDto(
    val id: Long = 0L,
    val title: String = "",
    val content: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): QuickNote = QuickNote(
        id = id,
        title = title.trim(),
        content = content.trim(),
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(n: QuickNote): QuickNoteBackupDto = QuickNoteBackupDto(
            id = n.id,
            title = n.title,
            content = n.content,
            createdAtMillis = n.createdAtMillis,
            updatedAtMillis = n.updatedAtMillis
        )
    }
}

@Serializable
data class PreferencesBackupDto(
    val surfaceThemeKey: String = NoirSurfaceTheme.AMOLED.key,
    val accentPaletteKey: String = AccentPalette.MINT.key,
    val hapticFeedbackEnabled: Boolean = true,
    val soundsEnabled: Boolean = true,
    val remindersGlobalEnabled: Boolean = true
) {
    fun toDomain(): UserPreferences = UserPreferences(
        surfaceTheme = NoirSurfaceTheme.fromKey(surfaceThemeKey),
        accentPalette = AccentPalette.fromKey(accentPaletteKey),
        hapticFeedbackEnabled = hapticFeedbackEnabled,
        soundsEnabled = soundsEnabled,
        remindersGlobalEnabled = remindersGlobalEnabled,
        seededInitialData = true
    )

    companion object {
        fun fromDomain(p: UserPreferences): PreferencesBackupDto = PreferencesBackupDto(
            surfaceThemeKey = p.surfaceTheme.key,
            accentPaletteKey = p.accentPalette.key,
            hapticFeedbackEnabled = p.hapticFeedbackEnabled,
            soundsEnabled = p.soundsEnabled,
            remindersGlobalEnabled = p.remindersGlobalEnabled
        )
    }
}

enum class ImportMode {
    MERGE_SKIP_DUPLICATES,
    MERGE_UPDATE_DUPLICATES,
    REPLACE_ALL
}

data class BackupExportResult(
    val fileName: String,
    val locationLabel: String
)

data class BackupImportSummary(
    val habitsCount: Int,
    val completionsCount: Int,
    val notesCount: Int,
    val mode: ImportMode
)
