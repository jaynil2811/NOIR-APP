package com.noir.habittracker.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitFrequency
import com.noir.habittracker.domain.model.WeekdayMask
import java.time.ZonedDateTime

class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleForHabit(habit: Habit, globalEnabled: Boolean = true) {
        cancelForHabit(habit.id)
        if (!globalEnabled || habit.archived || !habit.reminderEnabled) return

        val triggerAtMillis = computeNextTriggerMillis(habit, ZonedDateTime.now()) ?: return
        scheduleAlarm(habit.id, habit.name, triggerAtMillis)
    }

    fun scheduleSnooze(habitId: Long, habitName: String, minutes: Long = ReminderConstants.SNOOZE_MINUTES) {
        val triggerAtMillis = System.currentTimeMillis() + minutes * 60_000L
        scheduleAlarm(habitId, habitName, triggerAtMillis)
    }

    fun cancelForHabit(habitId: Long) {
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            action = ReminderConstants.ACTION_TRIGGER_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            habitId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun rescheduleAll(habits: List<Habit>, globalEnabled: Boolean) {
        habits.forEach { habit ->
            if (globalEnabled && !habit.archived && habit.reminderEnabled) {
                scheduleForHabit(habit, globalEnabled = true)
            } else {
                cancelForHabit(habit.id)
            }
        }
    }

    private fun scheduleAlarm(habitId: Long, habitName: String, triggerAtMillis: Long) {
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            action = ReminderConstants.ACTION_TRIGGER_REMINDER
            putExtra(ReminderConstants.EXTRA_HABIT_ID, habitId)
            putExtra(ReminderConstants.EXTRA_HABIT_NAME, habitName)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            habitId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    companion object {
        /** Computes the next valid reminder timestamp honoring DAILY, SPECIFIC_DAYS, and WEEKLY_TARGET. */
        fun computeNextTriggerMillis(habit: Habit, now: ZonedDateTime): Long? {
            if (!habit.reminderEnabled || habit.archived) return null
            var candidate = now
                .withHour(habit.reminderHour.coerceIn(0, 23))
                .withMinute(habit.reminderMinute.coerceIn(0, 59))
                .withSecond(0)
                .withNano(0)

            if (!candidate.isAfter(now)) {
                candidate = candidate.plusDays(1)
            }

            if (habit.frequency == HabitFrequency.SPECIFIC_DAYS) {
                var attempts = 0
                while (!WeekdayMask.contains(habit.weekdaysMask, candidate.dayOfWeek) && attempts < 8) {
                    candidate = candidate.plusDays(1)
                    attempts++
                }
            }
            return candidate.toInstant().toEpochMilli()
        }
    }
}
