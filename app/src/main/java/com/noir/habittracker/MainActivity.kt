package com.noir.habittracker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.noir.habittracker.reminders.ReminderConstants
import com.noir.habittracker.run.RunTrackingService
import com.noir.habittracker.ui.NoirApp

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result respected gracefully; reminders check before posting */ }

    private val openRunSaveTrigger = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        requestNotificationPermissionIfNeeded()

        val habitIdFromNotification = intent
            ?.getLongExtra(ReminderConstants.EXTRA_HABIT_ID, -1L)
            ?.takeIf { it > 0L }

        if (intent?.getBooleanExtra(RunTrackingService.EXTRA_OPEN_RUN_SAVE, false) == true) {
            openRunSaveTrigger.intValue += 1
        }

        val container = (application as NoirApplication).container

        setContent {
            NoirApp(
                container = container,
                initialHabitIdToOpen = habitIdFromNotification,
                openRunSaveTrigger = openRunSaveTrigger.intValue
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(RunTrackingService.EXTRA_OPEN_RUN_SAVE, false)) {
            openRunSaveTrigger.intValue += 1
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
