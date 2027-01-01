package com.noir.habittracker.data.repository

import androidx.room.withTransaction
import com.noir.habittracker.data.local.NoirDatabase
import com.noir.habittracker.data.local.entity.HabitCompletionEntity
import com.noir.habittracker.data.local.entity.HabitEntity
import com.noir.habittracker.data.local.entity.QuickNoteEntity
import com.noir.habittracker.data.local.entity.RunSessionEntity
import com.noir.habittracker.data.preferences.UserPreferencesRepository
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCompletion
import com.noir.habittracker.domain.model.HabitPresets
import com.noir.habittracker.domain.model.QuickNote
import com.noir.habittracker.domain.model.RunSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class HabitRepository(
    private val database: NoirDatabase,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val habitDao = database.habitDao()
    private val completionDao = database.completionDao()
    private val noteDao = database.noteDao()
    private val runDao = database.runDao()

    fun observeHabits(): Flow<List<Habit>> =
        habitDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeHabit(id: Long): Flow<Habit?> =
        habitDao.observeById(id).map { it?.toDomain() }

    fun observeCompletions(): Flow<List<HabitCompletion>> =
        completionDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeCompletionsForHabit(habitId: Long): Flow<List<HabitCompletion>> =
        completionDao.observeForHabit(habitId).map { list -> list.map { it.toDomain() } }

    fun observeNotes(): Flow<List<QuickNote>> =
        noteDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAllHabits(): List<Habit> =
        habitDao.getAll().map { it.toDomain() }

    suspend fun getHabitById(id: Long): Habit? =
        habitDao.getById(id)?.toDomain()

    suspend fun getAllCompletions(): List<HabitCompletion> =
        completionDao.getAll().map { it.toDomain() }

    suspend fun getAllNotes(): List<QuickNote> =
        noteDao.getAll().map { it.toDomain() }

    suspend fun saveNote(note: QuickNote): Long {
        val now = System.currentTimeMillis()
        return if (note.id == 0L) {
            noteDao.insert(QuickNoteEntity.fromDomain(note.copy(createdAtMillis = now, updatedAtMillis = now)))
        } else {
            noteDao.update(QuickNoteEntity.fromDomain(note.copy(updatedAtMillis = now)))
            note.id
        }
    }

    suspend fun deleteNote(id: Long) {
        noteDao.deleteById(id)
    }

    fun observeRuns(): Flow<List<RunSession>> =
        runDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAllRuns(): List<RunSession> =
        runDao.getAll().map { it.toDomain() }

    suspend fun saveRun(run: RunSession): Long =
        runDao.insert(RunSessionEntity.fromDomain(run))

    suspend fun deleteRun(id: Long) {
        runDao.deleteById(id)
    }

    suspend fun ensureSeededIfFirstLaunch() {
        val prefs = preferencesRepository.preferences.first()
        if (prefs.seededInitialData) return
        val existingCount = habitDao.count()
        if (existingCount == 0) {
            val today = LocalDate.now()
            val starters = HabitPresets.starterHabits(today.toEpochDay())
            habitDao.insertAll(starters.map { HabitEntity.fromDomain(it) })
        }
        preferencesRepository.markSeeded()
    }

    suspend fun saveHabit(habit: Habit): Long {
        val now = System.currentTimeMillis()
        return if (habit.id == 0L) {
            val order = habitDao.nextSortOrder()
            val entity = HabitEntity.fromDomain(
                habit.copy(
                    sortOrder = order,
                    updatedAtMillis = now
                )
            )
            habitDao.insert(entity)
        } else {
            val entity = HabitEntity.fromDomain(habit.copy(updatedAtMillis = now))
            habitDao.update(entity)
            habit.id
        }
    }

    suspend fun setArchived(habitId: Long, archived: Boolean) {
        habitDao.setArchived(habitId, archived, System.currentTimeMillis())
    }

    suspend fun deleteHabit(habitId: Long) {
        habitDao.deleteById(habitId)
    }

    suspend fun setCompletion(habitId: Long, dateEpochDay: Long, completed: Boolean, note: String = "") {
        if (completed) {
            val existing = completionDao.get(habitId, dateEpochDay)
            completionDao.upsert(
                HabitCompletionEntity(
                    habitId = habitId,
                    dateEpochDay = dateEpochDay,
                    completedAtMillis = existing?.completedAtMillis ?: System.currentTimeMillis(),
                    note = note.ifEmpty { existing?.note.orEmpty() }
                )
            )
        } else {
            completionDao.delete(habitId, dateEpochDay)
        }
    }

    suspend fun saveCompletionNote(habitId: Long, dateEpochDay: Long, note: String) {
        val trimmed = note.trim()
        val existing = completionDao.get(habitId, dateEpochDay)
        if (existing != null) {
            completionDao.updateNote(habitId, dateEpochDay, trimmed)
        } else if (trimmed.isNotEmpty()) {
            completionDao.upsert(
                HabitCompletionEntity(
                    habitId = habitId,
                    dateEpochDay = dateEpochDay,
                    completedAtMillis = System.currentTimeMillis(),
                    note = trimmed
                )
            )
        }
    }

    suspend fun toggleCompletion(habitId: Long, dateEpochDay: Long): Boolean {
        val existing = completionDao.get(habitId, dateEpochDay)
        return if (existing == null) {
            completionDao.upsert(
                HabitCompletionEntity(
                    habitId = habitId,
                    dateEpochDay = dateEpochDay,
                    completedAtMillis = System.currentTimeMillis(),
                    count = 1
                )
            )
            true
        } else {
            completionDao.delete(habitId, dateEpochDay)
            false
        }
    }

    /**
     * Multi-count step increment for habits with dailyTargetCount > 1.
     * Returns the new count (0 when reset back to uncompleted after reaching target).
     */
    suspend fun incrementOrCycleCompletion(
        habitId: Long,
        dateEpochDay: Long,
        dailyTargetCount: Int
    ): Int {
        val target = dailyTargetCount.coerceAtLeast(1)
        val existing = completionDao.get(habitId, dateEpochDay)
        if (target == 1) {
            return if (existing == null) {
                completionDao.upsert(
                    HabitCompletionEntity(
                        habitId = habitId,
                        dateEpochDay = dateEpochDay,
                        completedAtMillis = System.currentTimeMillis(),
                        count = 1
                    )
                )
                1
            } else {
                completionDao.delete(habitId, dateEpochDay)
                0
            }
        }
        val currentCount = existing?.count?.coerceAtLeast(0) ?: 0
        return if (currentCount >= target) {
            completionDao.delete(habitId, dateEpochDay)
            0
        } else {
            val next = currentCount + 1
            if (existing == null) {
                completionDao.upsert(
                    HabitCompletionEntity(
                        habitId = habitId,
                        dateEpochDay = dateEpochDay,
                        completedAtMillis = System.currentTimeMillis(),
                        count = next
                    )
                )
            } else {
                completionDao.updateCount(habitId, dateEpochDay, next, System.currentTimeMillis())
            }
            next
        }
    }

    suspend fun setCompletionCount(habitId: Long, dateEpochDay: Long, count: Int) {
        if (count <= 0) {
            completionDao.delete(habitId, dateEpochDay)
        } else {
            val existing = completionDao.get(habitId, dateEpochDay)
            completionDao.upsert(
                HabitCompletionEntity(
                    habitId = habitId,
                    dateEpochDay = dateEpochDay,
                    completedAtMillis = existing?.completedAtMillis ?: System.currentTimeMillis(),
                    note = existing?.note.orEmpty(),
                    count = count
                )
            )
        }
    }

    suspend fun replaceAllData(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        notes: List<QuickNote> = emptyList()
    ) {
        database.withTransaction {
            completionDao.deleteAll()
            habitDao.deleteAll()
            noteDao.deleteAll()
            val idMap = mutableMapOf<Long, Long>()
            habits.forEach { habit ->
                val newId = habitDao.insert(HabitEntity.fromDomain(habit.copy(id = 0L)))
                idMap[habit.id] = newId
            }
            val remappedCompletions = completions.mapNotNull { c ->
                val newHabitId = idMap[c.habitId] ?: return@mapNotNull null
                HabitCompletionEntity(
                    habitId = newHabitId,
                    dateEpochDay = c.dateEpochDay,
                    completedAtMillis = c.completedAtMillis,
                    note = c.note,
                    count = c.count.coerceAtLeast(1)
                )
            }
            if (remappedCompletions.isNotEmpty()) {
                completionDao.insertAllReplace(remappedCompletions)
            }
            if (notes.isNotEmpty()) {
                noteDao.insertAll(notes.map { QuickNoteEntity.fromDomain(it.copy(id = 0L)) })
            }
        }
    }

    suspend fun mergeData(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        notes: List<QuickNote> = emptyList(),
        skipDuplicatesByName: Boolean
    ): Pair<Int, Int> {
        var habitsAdded = 0
        var completionsAdded = 0
        database.withTransaction {
            val existing = habitDao.getAll()
            val existingByName = existing.associateBy { it.name.trim().lowercase() }.toMutableMap()
            val idMap = mutableMapOf<Long, Long>()
            var nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1

            for (habit in habits) {
                val key = habit.name.trim().lowercase()
                val match = existingByName[key]
                if (match != null) {
                    idMap[habit.id] = match.id
                    if (!skipDuplicatesByName) {
                        val updated = HabitEntity.fromDomain(
                            habit.copy(id = match.id, sortOrder = match.sortOrder)
                        )
                        habitDao.update(updated)
                    }
                } else {
                    val insertedId = habitDao.insert(
                        HabitEntity.fromDomain(habit.copy(id = 0L, sortOrder = nextOrder++))
                    )
                    idMap[habit.id] = insertedId
                    existingByName[key] = HabitEntity.fromDomain(habit.copy(id = insertedId))
                    habitsAdded++
                }
            }

            val existingCompletions = completionDao.getAll()
                .mapTo(hashSetOf()) { it.habitId to it.dateEpochDay }
            val toInsert = completions.mapNotNull { c ->
                val mappedId = idMap[c.habitId] ?: return@mapNotNull null
                if ((mappedId to c.dateEpochDay) in existingCompletions) return@mapNotNull null
                existingCompletions.add(mappedId to c.dateEpochDay)
                HabitCompletionEntity(
                    habitId = mappedId,
                    dateEpochDay = c.dateEpochDay,
                    completedAtMillis = c.completedAtMillis,
                    note = c.note,
                    count = c.count.coerceAtLeast(1)
                )
            }
            if (toInsert.isNotEmpty()) {
                completionDao.insertAllIgnore(toInsert)
                completionsAdded = toInsert.size
            }

            if (notes.isNotEmpty()) {
                val existingNoteKeys = noteDao.getAll()
                    .mapTo(hashSetOf()) { "${it.title.trim().lowercase()}|${it.content.trim().lowercase()}" }
                val newNotes = notes.filter { n ->
                    "${n.title.trim().lowercase()}|${n.content.trim().lowercase()}" !in existingNoteKeys
                }
                if (newNotes.isNotEmpty()) {
                    noteDao.insertAll(newNotes.map { QuickNoteEntity.fromDomain(it.copy(id = 0L)) })
                }
            }
        }
        return habitsAdded to completionsAdded
    }

    suspend fun clearAllData() {
        database.withTransaction {
            completionDao.deleteAll()
            habitDao.deleteAll()
            noteDao.deleteAll()
            runDao.deleteAll()
        }
        preferencesRepository.resetPreferencesKeepSeeded()
    }
}
