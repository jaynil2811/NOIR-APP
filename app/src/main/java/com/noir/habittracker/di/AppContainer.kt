package com.noir.habittracker.di

import android.content.Context
import com.noir.habittracker.audio.NoirSoundEngine
import com.noir.habittracker.data.local.NoirDatabase
import com.noir.habittracker.data.preferences.UserPreferencesRepository
import com.noir.habittracker.data.repository.HabitRepository
import com.noir.habittracker.domain.backup.BackupManager
import com.noir.habittracker.reminders.ReminderScheduler
import com.noir.habittracker.run.RunTrackerEngine
import com.noir.habittracker.timer.HabitTimerEngine

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: NoirDatabase by lazy {
        NoirDatabase.build(appContext)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val habitRepository: HabitRepository by lazy {
        HabitRepository(database, preferencesRepository)
    }

    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(appContext)
    }

    val soundEngine: NoirSoundEngine by lazy {
        NoirSoundEngine(appContext)
    }

    val runTrackerEngine: RunTrackerEngine by lazy {
        RunTrackerEngine(appContext)
    }

    val habitTimerEngine: HabitTimerEngine by lazy {
        HabitTimerEngine(appContext)
    }

    val backupManager: BackupManager by lazy {
        BackupManager(appContext, habitRepository, preferencesRepository)
    }
}
