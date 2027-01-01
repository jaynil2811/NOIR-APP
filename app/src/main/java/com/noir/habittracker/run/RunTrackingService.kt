package com.noir.habittracker.run

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.noir.habittracker.MainActivity
import com.noir.habittracker.NoirApplication
import com.noir.habittracker.R

/**
 * Lightweight offline foreground service keeping GPS & step tracking rock-solid
 * while the screen is locked or the user switches apps.
 * Includes live Pause/Resume & Save action icons directly in the notification panel.
 */
class RunTrackingService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val engine = (application as NoirApplication).container.runTrackerEngine
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_RESUME -> {
                engine.togglePauseResumeFromNotification()
                return START_STICKY
            }
            ACTION_UPDATE -> {
                ensureChannel()
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "NOIR Run"
                val text = intent.getStringExtra(EXTRA_TEXT) ?: "Tracking GPS…"
                val isPaused = intent.getBooleanExtra(EXTRA_PAUSED, false)
                val notification = buildNotification(title, text, isPaused)
                val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, notification)
            }
            else -> {
                ensureChannel()
                val title = intent?.getStringExtra(EXTRA_TITLE) ?: "NOIR Run"
                val text = intent?.getStringExtra(EXTRA_TEXT) ?: "Tracking GPS…"
                val isPaused = intent?.getBooleanExtra(EXTRA_PAUSED, false) ?: false
                val notification = buildNotification(title, text, isPaused)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            }
        }
        return START_STICKY
    }

    private fun ensureChannel() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Active Run & Walk Tracking",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps GPS tracking accurate while your screen is locked."
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(title: String, text: String, isPaused: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this, 901, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseResumePi = PendingIntent.getService(
            this, 902,
            Intent(this, RunTrackingService::class.java).apply { action = ACTION_PAUSE_RESUME },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val saveIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_RUN_SAVE, true)
        }
        val savePi = PendingIntent.getActivity(
            this, 903, saveIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_noir)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openPi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .addAction(
                if (isPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                if (isPaused) "Resume" else "Pause",
                pauseResumePi
            )
            .addAction(
                android.R.drawable.ic_menu_save,
                "Save",
                savePi
            )
            .build()
    }

    companion object {
        const val EXTRA_OPEN_RUN_SAVE = "com.noir.habittracker.EXTRA_OPEN_RUN_SAVE"

        private const val CHANNEL_ID = "noir_run_tracking"
        private const val NOTIFICATION_ID = 7701
        private const val ACTION_START = "com.noir.habittracker.run.START"
        private const val ACTION_UPDATE = "com.noir.habittracker.run.UPDATE"
        private const val ACTION_STOP = "com.noir.habittracker.run.STOP"
        private const val ACTION_PAUSE_RESUME = "com.noir.habittracker.run.PAUSE_RESUME"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_TEXT = "text"
        private const val EXTRA_PAUSED = "paused"

        fun start(context: Context, title: String, text: String, isPaused: Boolean = false) {
            runCatching {
                val intent = Intent(context, RunTrackingService::class.java).apply {
                    action = ACTION_START
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_TEXT, text)
                    putExtra(EXTRA_PAUSED, isPaused)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun update(context: Context, title: String, text: String, isPaused: Boolean = false) {
            runCatching {
                val intent = Intent(context, RunTrackingService::class.java).apply {
                    action = ACTION_UPDATE
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_TEXT, text)
                    putExtra(EXTRA_PAUSED, isPaused)
                }
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context, RunTrackingService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            }
        }
    }
}
