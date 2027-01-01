package com.noir.habittracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.noir.habittracker.domain.model.QuickNote

@Entity(tableName = "notes")
data class QuickNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val content: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): QuickNote = QuickNote(
        id = id,
        title = title,
        content = content,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(note: QuickNote): QuickNoteEntity = QuickNoteEntity(
            id = note.id,
            title = note.title.trim(),
            content = note.content.trim(),
            createdAtMillis = note.createdAtMillis,
            updatedAtMillis = note.updatedAtMillis
        )
    }
}
