package com.noir.habittracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.noir.habittracker.data.local.entity.HabitCompletionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitCompletionDao {
    @Query("SELECT * FROM habit_completions ORDER BY dateEpochDay ASC")
    fun observeAll(): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions ORDER BY dateEpochDay ASC")
    suspend fun getAll(): List<HabitCompletionEntity>

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId ORDER BY dateEpochDay ASC")
    fun observeForHabit(habitId: Long): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId ORDER BY dateEpochDay ASC")
    suspend fun getForHabit(habitId: Long): List<HabitCompletionEntity>

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun get(habitId: Long, dateEpochDay: Long): HabitCompletionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HabitCompletionEntity)

    @Query("UPDATE habit_completions SET note = :note WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay")
    suspend fun updateNote(habitId: Long, dateEpochDay: Long, note: String)

    @Query("UPDATE habit_completions SET count = :count, completedAtMillis = :completedAtMillis WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay")
    suspend fun updateCount(habitId: Long, dateEpochDay: Long, count: Int, completedAtMillis: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(entities: List<HabitCompletionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(entities: List<HabitCompletionEntity>)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay")
    suspend fun delete(habitId: Long, dateEpochDay: Long)

    @Query("DELETE FROM habit_completions")
    suspend fun deleteAll()
}
