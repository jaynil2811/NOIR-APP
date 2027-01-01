package com.noir.habittracker.domain

import com.noir.habittracker.domain.backup.CompletionBackupDto
import com.noir.habittracker.domain.backup.HabitBackupDto
import com.noir.habittracker.domain.backup.NoirBackupPayload
import com.noir.habittracker.domain.backup.QuickNoteBackupDto
import com.noir.habittracker.domain.model.AccentPalette
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCategory
import com.noir.habittracker.domain.model.HabitCompletion
import com.noir.habittracker.domain.model.HabitFrequency
import com.noir.habittracker.domain.model.HabitIcon
import com.noir.habittracker.domain.model.HabitPresets
import com.noir.habittracker.domain.model.NoirSurfaceTheme
import com.noir.habittracker.domain.model.QuickNote
import com.noir.habittracker.domain.model.UserPreferences
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupSerializationTest {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun starterHabits_containsOnlyGymFoodLearningWithoutEmojis() {
        val starters = HabitPresets.starterHabits()
        assertEquals(3, starters.size)
        assertEquals(listOf("Gym", "Food", "Learning"), starters.map { it.name })
        assertTrue(starters.all { it.emoji == null })
    }

    @Test
    fun backupPayload_v3JsonRoundTripPreservesNotes() {
        val date = LocalDate.of(2026, 12, 21)
        val habit = Habit(
            id = 42L,
            name = "Learning",
            description = "Focused study",
            note = "System design chapters",
            icon = HabitIcon.BOOK,
            category = HabitCategory.LEARNING,
            colorHex = 0xFFB7F7C2,
            frequency = HabitFrequency.WEEKLY_TARGET,
            weeklyTarget = 5,
            reminderEnabled = true,
            reminderHour = 8,
            reminderMinute = 30,
            createdAtEpochDay = date.minusDays(10).toEpochDay()
        )
        val completion = HabitCompletion(
            habitId = 42L,
            dateEpochDay = date.toEpochDay(),
            note = "Chapter 4 done"
        )
        val quickNote = QuickNote(
            id = 7L,
            title = "Weekly focus",
            content = "Train hard, eat simple, read nightly."
        )
        val payload = NoirBackupPayload(
            schemaVersion = NoirBackupPayload.CURRENT_SCHEMA_VERSION,
            exportedDateIso = date.toString(),
            habits = listOf(HabitBackupDto.fromDomain(habit)),
            completions = listOf(CompletionBackupDto.fromDomain(completion)),
            notes = listOf(QuickNoteBackupDto.fromDomain(quickNote))
        )

        val encoded = json.encodeToString(NoirBackupPayload.serializer(), payload)
        val decoded = json.decodeFromString(NoirBackupPayload.serializer(), encoded)

        assertEquals(4, decoded.schemaVersion)
        assertEquals(1, decoded.habits.size)
        val decodedHabit = decoded.habits.first().toDomain()
        assertEquals("Learning", decodedHabit.name)
        assertNull(decodedHabit.emoji)
        assertEquals("System design chapters", decodedHabit.note)
        assertEquals("Chapter 4 done", decoded.completions.first().note)
        assertEquals(1, decoded.notes.size)
        assertEquals("Weekly focus", decoded.notes.first().title)
        assertEquals("Train hard, eat simple, read nightly.", decoded.notes.first().content)
    }

    @Test
    fun backupPayload_v1JsonWithoutNotesStillDecodes() {
        val legacyJson = """
            {
              "schemaVersion": 1,
              "habits": [
                {
                  "id": 1,
                  "name": "Gym",
                  "createdAtEpochDay": 20440
                }
              ],
              "completions": [
                {
                  "habitId": 1,
                  "dateEpochDay": 20440,
                  "note": "PR bench"
                }
              ]
            }
        """.trimIndent()

        val decoded = json.decodeFromString(NoirBackupPayload.serializer(), legacyJson)
        assertEquals(1, decoded.habits.size)
        assertEquals("", decoded.habits.first().toDomain().note)
        assertTrue(decoded.notes.isEmpty())
        assertEquals("PR bench", decoded.completions.first().note)
    }

    @Test
    fun userPreferences_defaultBackupLocationIsDownloadNoir() {
        val prefs = UserPreferences()
        assertEquals(NoirSurfaceTheme.AMOLED, prefs.surfaceTheme)
        assertEquals(AccentPalette.MINT, prefs.accentPalette)
        assertEquals("Download/NOIR/", prefs.displayBackupLocation)
    }
}
