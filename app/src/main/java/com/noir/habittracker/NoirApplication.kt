package com.noir.habittracker

import android.app.Application
import com.noir.habittracker.di.AppContainer
import com.noir.habittracker.reminders.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NoirApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannel(this)

        // Seed starter habits once on first launch & ensure reminders are synchronized.
        appScope.launch {
            container.habitRepository.ensureSeededIfFirstLaunch()
            val prefs = container.preferencesRepository.preferences.first()
            val habits = container.habitRepository.getAllHabits()
            container.reminderScheduler.rescheduleAll(habits, prefs.remindersGlobalEnabled)
        }
    }
}
