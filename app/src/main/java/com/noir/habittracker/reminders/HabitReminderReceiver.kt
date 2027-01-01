package com.noir.habittracker.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.noir.habittracker.NoirApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

class HabitReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(ReminderConstants.EXTRA_HABIT_ID, -1L)
        if (habitId <= 0L) return

        val app = context.applicationContext as? NoirApplication ?: return
        val container = app.container
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ReminderConstants.ACTION_MARK_DONE -> {
                        container.habitRepository.setCompletion(
                            habitId = habitId,
                            dateEpochDay = LocalDate.now().toEpochDay(),
                            completed = true
                        )
                        NotificationHelper.dismiss(context, habitId)
                    }

                    ReminderConstants.ACTION_SNOOZE -> {
                        val name = intent.getStringExtra(ReminderConstants.EXTRA_HABIT_NAME) ?: "Habit"
                        NotificationHelper.dismiss(context, habitId)
                        container.reminderScheduler.scheduleSnooze(habitId, name)
                    }

                    ReminderConstants.ACTION_TRIGGER_REMINDER -> {
                        val prefs = container.preferencesRepository.preferences.first()
                        val habit = container.habitRepository.getHabitById(habitId)
                        if (habit != null && prefs.remindersGlobalEnabled && !habit.archived && habit.reminderEnabled) {
                            val todayDay = LocalDate.now().toEpochDay()
                            val alreadyDone = container.habitRepository.getAllCompletions()
                                .any { it.habitId == habitId && it.dateEpochDay == todayDay }
                            if (!alreadyDone) {
                                NotificationHelper.showHabitReminder(context, habit.id, habit.name)
                            }
                            // Schedule next occurrence
                            container.reminderScheduler.scheduleForHabit(habit, globalEnabled = true)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
