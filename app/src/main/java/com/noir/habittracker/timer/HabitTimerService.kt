package com.noir.habittracker.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.noir.habittracker.MainActivity
import com.noir.habittracker.NoirApplication
import com.noir.habittracker.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class HabitTimerStatus {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED
}

data class HabitTimerState(
    val status: HabitTimerStatus = HabitTimerStatus.IDLE,
    val totalSeconds: Long = 10 * 60L,
    val remainingSeconds: Long = 10 * 60L,
    val linkedHabitId: Long? = null,
    val linkedHabitName: String = "Focus Timer",
    val alarmRinging: Boolean = false
) {
    val progress: Float
        get() = if (totalSeconds <= 0L) 0f else ((totalSeconds - remainingSeconds).toFloat() / totalSeconds).coerceIn(0f, 1f)
}

/**
 * Process-scoped Habit & Focus Timer engine synced live with [HabitTimerService]
 * notifications, Pause/Resume/Stop notification buttons, and completion alarm ringtone.
 */
class HabitTimerEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(HabitTimerState())
    val state: StateFlow<HabitTimerState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    private var endElapsedMs: Long = 0L
    private var activeRingtone: Ringtone? = null
    private var ringLoopJob: Job? = null

    fun selectDuration(seconds: Long) {
        val clamped = seconds.coerceIn(10L, 12 * 3600L)
        if (_state.value.status == HabitTimerStatus.RUNNING || _state.value.status == HabitTimerStatus.PAUSED) {
            stop()
        }
        dismissAlarm()
        _state.update {
            it.copy(
                status = HabitTimerStatus.IDLE,
                totalSeconds = clamped,
                remainingSeconds = clamped,
                alarmRinging = false
            )
        }
    }

    fun selectHabit(habitId: Long?, habitName: String) {
        _state.update {
            it.copy(
                linkedHabitId = habitId,
                linkedHabitName = habitName.ifBlank { "Focus Timer" }
            )
        }
        if (_state.value.status == HabitTimerStatus.RUNNING || _state.value.status == HabitTimerStatus.PAUSED) {
            updateNotification()
        }
    }

    fun addSeconds(deltaSeconds: Long) {
        _state.update { cur ->
            val newRem = (cur.remainingSeconds + deltaSeconds).coerceIn(10L, 12 * 3600L)
            val newTotal = maxOf(cur.totalSeconds, newRem)
            if (cur.status == HabitTimerStatus.RUNNING) {
                endElapsedMs = SystemClock.elapsedRealtime() + newRem * 1000L
            }
            cur.copy(
                totalSeconds = if (cur.status == HabitTimerStatus.IDLE) newRem else newTotal,
                remainingSeconds = newRem
            )
        }
        if (_state.value.status == HabitTimerStatus.RUNNING || _state.value.status == HabitTimerStatus.PAUSED) {
            updateNotification()
        }
    }

    fun startOrResume() {
        val cur = _state.value
        if (cur.status == HabitTimerStatus.RUNNING) return
        dismissAlarm()
        val startRem = if (cur.remainingSeconds <= 0L || cur.status == HabitTimerStatus.FINISHED) {
            cur.totalSeconds
        } else {
            cur.remainingSeconds
        }
        endElapsedMs = SystemClock.elapsedRealtime() + startRem * 1000L
        _state.update {
            it.copy(
                status = HabitTimerStatus.RUNNING,
                remainingSeconds = startRem,
                alarmRinging = false
            )
        }
        HabitTimerService.startOrUpdate(context, _state.value, startForeground = true)
        startTicker()
    }

    fun pause() {
        if (_state.value.status != HabitTimerStatus.RUNNING) return
        tickerJob?.cancel()
        val rem = ((endElapsedMs - SystemClock.elapsedRealtime()) / 1000L).coerceAtLeast(0L)
        _state.update {
            it.copy(
                status = HabitTimerStatus.PAUSED,
                remainingSeconds = rem
            )
        }
        updateNotification()
    }

    fun togglePauseResume() {
        if (_state.value.status == HabitTimerStatus.RUNNING) pause() else startOrResume()
    }

    fun stop() {
        tickerJob?.cancel()
        dismissAlarm()
        HabitTimerService.stop(context)
        _state.update {
            it.copy(
                status = HabitTimerStatus.IDLE,
                remainingSeconds = it.totalSeconds,
                alarmRinging = false
            )
        }
    }

    fun dismissAlarm() {
        ringLoopJob?.cancel()
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(HabitTimerService.ALARM_NOTIFICATION_ID)
        _state.update {
            if (it.alarmRinging) it.copy(alarmRinging = false) else it
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            var lastShownSec = -1L
            while (_state.value.status == HabitTimerStatus.RUNNING) {
                val remMs = endElapsedMs - SystemClock.elapsedRealtime()
                val remSec = ((remMs + 999L) / 1000L).coerceAtLeast(0L)
                if (remSec != lastShownSec) {
                    lastShownSec = remSec
                    _state.update { it.copy(remainingSeconds = remSec) }
                    if (remSec > 0L) {
                        updateNotification()
                    }
                }
                if (remMs <= 0L) {
                    onTimerFinished()
                    break
                }
                delay(250L)
            }
        }
    }

    private fun onTimerFinished() {
        _state.update {
            it.copy(
                status = HabitTimerStatus.FINISHED,
                remainingSeconds = 0L,
                alarmRinging = true
            )
        }
        HabitTimerService.stop(context)
        HabitTimerService.showFinishedAlarmNotification(context, _state.value.linkedHabitName)
        triggerAlarmSoundAndVibration()
    }

    private fun triggerAlarmSoundAndVibration() {
        val soundEngine = (context.applicationContext as? NoirApplication)?.container?.soundEngine
        ringLoopJob?.cancel()
        ringLoopJob = scope.launch {
            // Play luxury synthesized bell chime first + gentle system alarm ringtone fallback
            soundEngine?.playAlarmRing(true)
            vibrateAlarmPulse()
            runCatching {
                val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val ringtone = RingtoneManager.getRingtone(context, alarmUri)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    ringtone?.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                }
                activeRingtone = ringtone
                ringtone?.play()
            }
            var repeats = 0
            while (_state.value.alarmRinging && repeats < 8) {
                delay(2_600L)
                if (!_state.value.alarmRinging) break
                vibrateAlarmPulse()
                soundEngine?.playAlarmRing(true)
                repeats++
            }
            if (_state.value.alarmRinging) {
                runCatching { activeRingtone?.stop() }
                activeRingtone = null
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrateAlarmPulse() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            val pattern = longArrayOf(0L, 280L, 160L, 280L, 160L, 380L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                vibrator.vibrate(pattern, -1)
            }
        }
    }

    private fun updateNotification() {
        HabitTimerService.startOrUpdate(context, _state.value, startForeground = false)
    }
}

fun formatTimerClock(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hrs = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return if (hrs > 0L) {
        String.format(Locale.ENGLISH, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.ENGLISH, "%02d:%02d", mins, secs)
    }
}

/**
 * Offline foreground service displaying the live Habit Timer notification with
 * Pause/Resume, Stop & Alarm Dismiss actions. Zero INTERNET permission.
 */
class HabitTimerService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val engine = (application as NoirApplication).container.habitTimerEngine
        when (intent?.action) {
            ACTION_PAUSE_RESUME -> {
                engine.togglePauseResume()
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                engine.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_DISMISS_ALARM -> {
                engine.dismissAlarm()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_STOP_SERVICE -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE -> {
                ensureChannels(this)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Focus Timer"
                val text = intent.getStringExtra(EXTRA_TEXT) ?: "00:00"
                val isPaused = intent.getBooleanExtra(EXTRA_PAUSED, false)
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, buildLiveNotification(this, title, text, isPaused))
            }
            else -> {
                ensureChannels(this)
                val title = intent?.getStringExtra(EXTRA_TITLE) ?: "Focus Timer"
                val text = intent?.getStringExtra(EXTRA_TEXT) ?: "00:00"
                val isPaused = intent?.getBooleanExtra(EXTRA_PAUSED, false) ?: false
                val notif = buildLiveNotification(this, title, text, isPaused)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(
                        NOTIFICATION_ID,
                        notif,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notif)
                }
            }
        }
        return START_NOT_STICKY
    }

    companion object {
        const val CHANNEL_LIVE = "noir_habit_timer_live"
        const val CHANNEL_ALARM = "noir_habit_timer_alarm"
        const val NOTIFICATION_ID = 7801
        const val ALARM_NOTIFICATION_ID = 7802

        private const val ACTION_START = "com.noir.habittracker.timer.START"
        private const val ACTION_UPDATE = "com.noir.habittracker.timer.UPDATE"
        private const val ACTION_STOP_SERVICE = "com.noir.habittracker.timer.STOP_SERVICE"
        private const val ACTION_PAUSE_RESUME = "com.noir.habittracker.timer.PAUSE_RESUME"
        private const val ACTION_STOP = "com.noir.habittracker.timer.STOP"
        private const val ACTION_DISMISS_ALARM = "com.noir.habittracker.timer.DISMISS_ALARM"

        private const val EXTRA_TITLE = "title"
        private const val EXTRA_TEXT = "text"
        private const val EXTRA_PAUSED = "paused"

        fun ensureChannels(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val live = NotificationChannel(
                CHANNEL_LIVE,
                "Habit Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows your running focus or habit countdown."
                setShowBadge(false)
            }
            val alarm = NotificationChannel(
                CHANNEL_ALARM,
                "Timer Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Rings when your habit timer finishes."
                enableVibration(true)
            }
            nm.createNotificationChannel(live)
            nm.createNotificationChannel(alarm)
        }

        private fun buildLiveNotification(
            context: Context,
            title: String,
            text: String,
            isPaused: Boolean
        ): Notification {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context, 920, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val pauseResumePi = PendingIntent.getService(
                context, 921,
                Intent(context, HabitTimerService::class.java).apply { action = ACTION_PAUSE_RESUME },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val stopPi = PendingIntent.getService(
                context, 922,
                Intent(context, HabitTimerService::class.java).apply { action = ACTION_STOP },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Builder(context, CHANNEL_LIVE)
                .setSmallIcon(R.drawable.ic_stat_noir)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(openPi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .addAction(
                    if (isPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                    if (isPaused) "Resume" else "Pause",
                    pauseResumePi
                )
                .addAction(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Stop",
                    stopPi
                )
                .build()
        }

        fun startOrUpdate(context: Context, state: HabitTimerState, startForeground: Boolean) {
            runCatching {
                val isPaused = state.status == HabitTimerStatus.PAUSED
                val intent = Intent(context, HabitTimerService::class.java).apply {
                    action = if (startForeground) ACTION_START else ACTION_UPDATE
                    putExtra(EXTRA_TITLE, state.linkedHabitName)
                    putExtra(
                        EXTRA_TEXT,
                        "${formatTimerClock(state.remainingSeconds)}${if (isPaused) " · Paused" else " remaining"}"
                    )
                    putExtra(EXTRA_PAUSED, isPaused)
                }
                if (startForeground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, HabitTimerService::class.java).apply { action = ACTION_STOP_SERVICE }
                )
            }
        }

        fun showFinishedAlarmNotification(context: Context, habitName: String) {
            runCatching {
                ensureChannels(context)
                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val openPi = PendingIntent.getActivity(
                    context, 923, openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val dismissPi = PendingIntent.getService(
                    context, 924,
                    Intent(context, HabitTimerService::class.java).apply { action = ACTION_DISMISS_ALARM },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(context, CHANNEL_ALARM)
                    .setSmallIcon(R.drawable.ic_stat_noir)
                    .setContentTitle("$habitName Complete")
                    .setContentText("Your timer has finished.")
                    .setContentIntent(openPi)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .addAction(android.R.drawable.ic_lock_silent_mode_off, "Stop Alarm", dismissPi)
                    .build()
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(ALARM_NOTIFICATION_ID, notif)
            }
        }
    }
}
