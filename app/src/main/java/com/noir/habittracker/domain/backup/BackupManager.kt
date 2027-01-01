package com.noir.habittracker.domain.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.noir.habittracker.data.preferences.UserPreferencesRepository
import com.noir.habittracker.data.repository.HabitRepository
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCompletion
import com.noir.habittracker.domain.model.QuickNote
import com.noir.habittracker.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class BackupManager(
    private val context: Context,
    private val habitRepository: HabitRepository,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeBackupJson(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        notes: List<QuickNote> = emptyList(),
        preferences: UserPreferences? = null,
        exportDate: LocalDate = LocalDate.now()
    ): String {
        val payload = NoirBackupPayload(
            schemaVersion = NoirBackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = System.currentTimeMillis(),
            exportedDateIso = exportDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
            habits = habits.map { HabitBackupDto.fromDomain(it) },
            completions = completions.map { CompletionBackupDto.fromDomain(it) },
            notes = notes.map { QuickNoteBackupDto.fromDomain(it) },
            preferences = preferences?.let { PreferencesBackupDto.fromDomain(it) }
        )
        return json.encodeToString(NoirBackupPayload.serializer(), payload)
    }

    fun decodeAndValidateBackup(rawJson: String): Result<NoirBackupPayload> = runCatching {
        require(rawJson.isNotBlank()) { "Backup file is empty." }
        val payload = json.decodeFromString(NoirBackupPayload.serializer(), rawJson)
        require(payload.schemaVersion in 1..NoirBackupPayload.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version: ${payload.schemaVersion}."
        }
        val habitIds = payload.habits.map { it.id }.toSet()
        require(habitIds.size == payload.habits.size) {
            "Backup contains duplicate habit identifiers."
        }
        for (h in payload.habits) {
            require(h.name.isNotBlank()) { "Backup contains a habit with an empty name." }
        }
        val validCompletions = payload.completions.filter { it.habitId in habitIds }
        payload.copy(completions = validCompletions)
    }

    fun encodeHabitsCsv(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        notes: List<QuickNote> = emptyList()
    ): String {
        val countsByHabit = completions.groupingBy { it.habitId }.eachCount()
        val lastByHabit = completions.groupBy { it.habitId }
            .mapValues { (_, list) ->
                list.maxOfOrNull { it.dateEpochDay }?.let { LocalDate.ofEpochDay(it).toString() }.orEmpty()
            }

        val sb = StringBuilder()
        sb.appendLine("id,name,description,note,category,frequency,schedule,weekly_target,archived,reminder_enabled,reminder_time,created_date,total_completions,last_completed_date")
        for (h in habits) {
            val reminderTime = String.format("%02d:%02d", h.reminderHour, h.reminderMinute)
            sb.appendLine(
                listOf(
                    h.id.toString(),
                    csvEscape(h.name),
                    csvEscape(h.description),
                    csvEscape(h.note),
                    csvEscape(h.category.displayName),
                    csvEscape(h.frequency.displayName),
                    csvEscape(h.scheduleSummary),
                    h.weeklyTarget.toString(),
                    h.archived.toString(),
                    h.reminderEnabled.toString(),
                    reminderTime,
                    LocalDate.ofEpochDay(h.createdAtEpochDay).toString(),
                    (countsByHabit[h.id] ?: 0).toString(),
                    lastByHabit[h.id].orEmpty()
                ).joinToString(",")
            )
        }

        val notedCompletions = completions.filter { it.note.isNotBlank() }
        if (notedCompletions.isNotEmpty()) {
            val nameById = habits.associate { it.id to it.name }
            sb.appendLine()
            sb.appendLine("habit_id,habit_name,date,daily_note")
            for (c in notedCompletions.sortedWith(compareBy({ it.dateEpochDay }, { it.habitId }))) {
                sb.appendLine(
                    listOf(
                        c.habitId.toString(),
                        csvEscape(nameById[c.habitId].orEmpty()),
                        LocalDate.ofEpochDay(c.dateEpochDay).toString(),
                        csvEscape(c.note)
                    ).joinToString(",")
                )
            }
        }

        if (notes.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("note_id,title,content,updated_date")
            for (n in notes) {
                val date = Instant.ofEpochMilli(n.updatedAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                sb.appendLine(
                    listOf(
                        n.id.toString(),
                        csvEscape(n.title),
                        csvEscape(n.content),
                        date.toString()
                    ).joinToString(",")
                )
            }
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(',') || escaped.contains('"') || escaped.contains('\n')) {
            "\"$escaped\""
        } else {
            escaped
        }
    }

    /** Formats a human-readable folder name from a SAF tree URI. */
    fun readableFolderName(treeUri: Uri): String {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            // e.g. "primary:Documents/NOIR" -> "Documents/NOIR"
            val parts = docId.split(":")
            if (parts.size == 2 && parts[1].isNotBlank()) parts[1] else docId
        }.getOrElse { treeUri.lastPathSegment ?: "Selected Folder" }
    }

    suspend fun exportJson(date: LocalDate = LocalDate.now()): Result<BackupExportResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val habits = habitRepository.getAllHabits()
                val completions = habitRepository.getAllCompletions()
                val notes = habitRepository.getAllNotes()
                val prefs = preferencesRepository.preferences.first()
                val content = encodeBackupJson(habits, completions, notes, prefs, date)
                val fileName = "NOIR_Backup_${date.format(DateTimeFormatter.ISO_LOCAL_DATE)}.json"
                writeExportFile(fileName, "application/json", content, prefs)
            }
        }

    suspend fun exportCsv(date: LocalDate = LocalDate.now()): Result<BackupExportResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val habits = habitRepository.getAllHabits()
                val completions = habitRepository.getAllCompletions()
                val notes = habitRepository.getAllNotes()
                val prefs = preferencesRepository.preferences.first()
                val content = encodeHabitsCsv(habits, completions, notes)
                val fileName = "NOIR_Habits_${date.format(DateTimeFormatter.ISO_LOCAL_DATE)}.csv"
                writeExportFile(fileName, "text/csv", content, prefs)
            }
        }

    suspend fun exportExcel(date: LocalDate = LocalDate.now()): Result<BackupExportResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val habits = habitRepository.getAllHabits()
                val completions = habitRepository.getAllCompletions()
                val notes = habitRepository.getAllNotes()
                val runs = habitRepository.getAllRuns()
                val prefs = preferencesRepository.preferences.first()
                val bytes = ExcelReportGenerator.generateWorkbookBytes(
                    habits = habits,
                    completions = completions,
                    notes = notes,
                    runs = runs,
                    today = date,
                    zoneId = prefs.clockRegion.resolveZone()
                )
                val fileName = "NOIR_Dashboard_${date.format(DateTimeFormatter.ISO_LOCAL_DATE)}.xlsx"
                writeExportBytes(
                    fileName = fileName,
                    mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    bytes = bytes,
                    prefs = prefs
                )
            }
        }

    private fun writeExportFile(
        fileName: String,
        mimeType: String,
        content: String,
        prefs: UserPreferences
    ): BackupExportResult = writeExportBytes(fileName, mimeType, content.toByteArray(Charsets.UTF_8), prefs)

    private fun writeExportBytes(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        prefs: UserPreferences
    ): BackupExportResult {
        val customUriStr = prefs.customBackupFolderUri
        if (!customUriStr.isNullOrBlank()) {
            val customResult = runCatching {
                writeBytesToSafTree(Uri.parse(customUriStr), fileName, mimeType, bytes, prefs.displayBackupLocation)
            }
            if (customResult.isSuccess) return customResult.getOrThrow()
        }
        return writeBytesToNoirDownloads(fileName, mimeType, bytes)
    }

    private fun writeBytesToSafTree(
        treeUri: Uri,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        folderLabel: String
    ): BackupExportResult {
        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        val createdUri = DocumentsContract.createDocument(resolver, parentDocUri, mimeType, fileName)
            ?: error("Could not create $fileName in $folderLabel.")
        resolver.openOutputStream(createdUri, "w")?.use { out ->
            out.write(bytes)
        } ?: error("Could not write to $fileName.")
        return BackupExportResult(
            fileName = fileName,
            locationLabel = "$folderLabel/$fileName"
        )
    }

    suspend fun readBackupFromUri(uri: Uri): Result<NoirBackupPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: error("Unable to read selected backup file.")
                decodeAndValidateBackup(raw).getOrThrow()
            }
        }

    suspend fun applyImport(
        payload: NoirBackupPayload,
        mode: ImportMode
    ): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val habits = payload.habits.map { it.toDomain() }
            val completions = payload.completions.map { it.toDomain() }
            val notes = payload.notes.map { it.toDomain() }
            when (mode) {
                ImportMode.REPLACE_ALL -> {
                    habitRepository.replaceAllData(habits, completions, notes)
                    payload.preferences?.let { preferencesRepository.applyPreferences(it.toDomain()) }
                    BackupImportSummary(habits.size, completions.size, notes.size, mode)
                }

                ImportMode.MERGE_SKIP_DUPLICATES -> {
                    val (addedHabits, addedCompletions) = habitRepository.mergeData(
                        habits = habits,
                        completions = completions,
                        notes = notes,
                        skipDuplicatesByName = true
                    )
                    BackupImportSummary(addedHabits, addedCompletions, notes.size, mode)
                }

                ImportMode.MERGE_UPDATE_DUPLICATES -> {
                    val (addedHabits, addedCompletions) = habitRepository.mergeData(
                        habits = habits,
                        completions = completions,
                        notes = notes,
                        skipDuplicatesByName = false
                    )
                    BackupImportSummary(addedHabits, addedCompletions, notes.size, mode)
                }
            }
        }
    }

    private fun writeBytesToNoirDownloads(
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): BackupExportResult {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/NOIR"
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create file in Download/NOIR.")
            try {
                resolver.openOutputStream(uri)?.use { stream ->
                    stream.write(bytes)
                } ?: error("Could not write to Download/NOIR/$fileName.")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            BackupExportResult(
                fileName = fileName,
                locationLabel = "Download/NOIR/$fileName"
            )
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "NOIR")
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            outFile.writeBytes(bytes)
            BackupExportResult(
                fileName = fileName,
                locationLabel = outFile.absolutePath
            )
        }
    }
}
