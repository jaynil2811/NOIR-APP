package com.noir.habittracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.noir.habittracker.data.local.entity.RunSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RunSessionDao {
    @Query("SELECT * FROM runs ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<RunSessionEntity>>

    @Query("SELECT * FROM runs ORDER BY startedAtMillis DESC")
    suspend fun getAll(): List<RunSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RunSessionEntity): Long

    @Query("DELETE FROM runs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM runs")
    suspend fun deleteAll()
}
