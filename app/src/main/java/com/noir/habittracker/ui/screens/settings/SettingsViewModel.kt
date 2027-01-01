package com.noir.habittracker.ui.screens.settings

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noir.habittracker.data.preferences.UserPreferencesRepository
import com.noir.habittracker.data.repository.HabitRepository
import com.noir.habittracker.domain.backup.BackupManager
import com.noir.habittracker.domain.backup.ImportMode
import com.noir.habittracker.domain.backup.NoirBackupPayload
import com.noir.habittracker.domain.model.AccentPalette
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCompletion
import com.noir.habittracker.domain.model.NoirSurfaceTheme
import com.noir.habittracker.domain.model.QuickNote
import com.noir.habittracker.domain.model.UserPreferences
import com.noir.habittracker.reminders.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val habitCount: Int = 0,
    val completionCount: Int = 0,
    val notesCount: Int = 0,
    val statusMessage: String? = null,
    val isErrorStatus: Boolean = false,
    val pendingImportPayload: NoirBackupPayload? = null,
    val isBusy: Boolean = false
)

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val habitRepository: HabitRepository,
    private val backupManager: BackupManager,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val statusMessage = MutableStateFlow<Pair<String, Boolean>?>(null)
    private val pendingImport = MutableStateFlow<NoirBackupPayload?>(null)
    private val isBusy = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferences,
        habitRepository.observeHabits(),
        habitRepository.observeCompletions(),
        habitRepository.observeNotes(),
        statusMessage,
        pendingImport,
        isBusy
    ) { values ->
        val prefs = values[0] as UserPreferences
        @Suppress("UNCHECKED_CAST")
        val habits = values[1] as List<Habit>
        @Suppress("UNCHECKED_CAST")
        val completions = values[2] as List<HabitCompletion>
        @Suppress("UNCHECKED_CAST")
        val notes = values[3] as List<QuickNote>
        @Suppress("UNCHECKED_CAST")
        val status = values[4] as Pair<String, Boolean>?
        val pending = values[5] as NoirBackupPayload?
        val busy = values[6] as Boolean

        SettingsUiState(
            preferences = prefs,
            habitCount = habits.size,
            completionCount = completions.size,
            notesCount = notes.size,
            statusMessage = status?.first,
            isErrorStatus = status?.second ?: false,
            pendingImportPayload = pending,
            isBusy = busy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setSurfaceTheme(theme: NoirSurfaceTheme) {
        viewModelScope.launch { preferencesRepository.setSurfaceTheme(theme) }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch { preferencesRepository.setAccentPalette(palette) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticFeedbackEnabled(enabled) }
    }

    fun setSoundsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSoundsEnabled(enabled) }
    }

    fun setHomeTitle(title: String) {
        viewModelScope.launch { preferencesRepository.setHomeTitle(title) }
    }

    fun setSeasonEffect(season: com.noir.habittracker.domain.model.SeasonEffect) {
        viewModelScope.launch { preferencesRepository.setSeasonEffect(season) }
    }

    fun setProgressRingStyle(style: com.noir.habittracker.domain.model.ProgressRingStyle) {
        viewModelScope.launch { preferencesRepository.setProgressRingStyle(style) }
    }

    fun setFontStyle(style: com.noir.habittracker.domain.model.AppFontStyle) {
        viewModelScope.launch { preferencesRepository.setFontStyle(style) }
    }

    fun setHomeHeaderMode(mode: com.noir.habittracker.domain.model.HomeHeaderMode) {
        viewModelScope.launch { preferencesRepository.setHomeHeaderMode(mode) }
    }

    fun setDigitalWatchStyle(style: com.noir.habittracker.domain.model.DigitalWatchStyle) {
        viewModelScope.launch { preferencesRepository.setDigitalWatchStyle(style) }
    }

    fun setHeroCardTheme(theme: com.noir.habittracker.domain.model.HeroCardTheme) {
        viewModelScope.launch { preferencesRepository.setHeroCardTheme(theme) }
    }

    fun setClockRegion(region: com.noir.habittracker.domain.model.ClockRegion) {
        viewModelScope.launch { preferencesRepository.setClockRegion(region) }
    }

    fun setHeroPresetMode(mode: com.noir.habittracker.domain.model.HeroPresetMode) {
        viewModelScope.launch { preferencesRepository.setHeroPresetMode(mode) }
    }

    fun setHeroThemePreset(preset: com.noir.habittracker.domain.model.HeroThemePreset) {
        viewModelScope.launch { preferencesRepository.setHeroThemePreset(preset) }
    }

    fun setAppIconKey(key: String) {
        viewModelScope.launch {
            preferencesRepository.setAppIconKey(key)
            statusMessage.value = "App icon updated" to false
        }
    }

    fun setGlobalReminders(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRemindersGlobalEnabled(enabled)
            val habits = habitRepository.getAllHabits()
            reminderScheduler.rescheduleAll(habits, enabled)
        }
    }

    fun setCustomBackupFolder(uri: Uri) {
        val label = backupManager.readableFolderName(uri)
        viewModelScope.launch {
            preferencesRepository.setCustomBackupFolder(uri.toString(), label)
            statusMessage.value = "Export folder set to $label" to false
        }
    }

    fun resetBackupFolder() {
        viewModelScope.launch {
            preferencesRepository.setCustomBackupFolder(null, null)
            statusMessage.value = "Export folder reset to Download/NOIR/" to false
        }
    }

    fun exportJsonBackup() {
        viewModelScope.launch {
            isBusy.value = true
            val result = backupManager.exportJson()
            isBusy.value = false
            result.fold(
                onSuccess = { statusMessage.value = "Downloaded · ${it.fileName}" to false },
                onFailure = { statusMessage.value = (it.message ?: "Backup export failed.") to true }
            )
        }
    }

    fun exportExcel() {
        viewModelScope.launch {
            isBusy.value = true
            val result = backupManager.exportExcel()
            isBusy.value = false
            result.fold(
                onSuccess = { statusMessage.value = "Downloaded · ${it.fileName}" to false },
                onFailure = { statusMessage.value = (it.message ?: "Excel export failed.") to true }
            )
        }
    }

    fun loadImportFile(uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            val result = backupManager.readBackupFromUri(uri)
            isBusy.value = false
            result.fold(
                onSuccess = { pendingImport.value = it },
                onFailure = { statusMessage.value = (it.message ?: "Invalid backup file.") to true }
            )
        }
    }

    fun dismissImportDialog() {
        pendingImport.value = null
    }

    fun confirmImport(mode: ImportMode) {
        val payload = pendingImport.value ?: return
        pendingImport.value = null
        viewModelScope.launch {
            isBusy.value = true
            val result = backupManager.applyImport(payload, mode)
            val habits = habitRepository.getAllHabits()
            val prefs = uiState.value.preferences
            reminderScheduler.rescheduleAll(habits, prefs.remindersGlobalEnabled)
            isBusy.value = false
            result.fold(
                onSuccess = {
                    val label = when (it.mode) {
                        ImportMode.REPLACE_ALL -> "Restored ${it.habitsCount} habits, ${it.completionsCount} check-ins & ${it.notesCount} notes."
                        ImportMode.MERGE_SKIP_DUPLICATES -> "Merged ${it.habitsCount} new habits & ${it.completionsCount} check-ins."
                        ImportMode.MERGE_UPDATE_DUPLICATES -> "Updated ${it.habitsCount} habits & ${it.completionsCount} check-ins."
                    }
                    statusMessage.value = label to false
                },
                onFailure = {
                    statusMessage.value = (it.message ?: "Import failed.") to true
                }
            )
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            isBusy.value = true
            val habits = habitRepository.getAllHabits()
            habits.forEach { reminderScheduler.cancelForHabit(it.id) }
            habitRepository.clearAllData()
            isBusy.value = false
            statusMessage.value = "All local data cleared." to false
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }
}
