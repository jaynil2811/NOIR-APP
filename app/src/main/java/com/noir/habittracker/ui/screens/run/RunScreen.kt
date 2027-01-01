package com.noir.habittracker.ui.screens.run

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.GpsOff
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.noir.habittracker.run.ShareCardStyle
import com.noir.habittracker.run.ShareRunCardGenerator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.noir.habittracker.domain.model.RoutePoint
import com.noir.habittracker.domain.model.RunLayoutMode
import com.noir.habittracker.domain.model.RunMode
import com.noir.habittracker.domain.model.RunSession
import com.noir.habittracker.domain.model.RunTimerOnStop
import com.noir.habittracker.domain.model.RunUiTheme
import com.noir.habittracker.domain.model.RunVisualStyle
import com.noir.habittracker.domain.model.RunnerGender
import com.noir.habittracker.domain.model.RunnerProfile
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.PI
import com.noir.habittracker.run.ActiveRunStatus
import com.noir.habittracker.run.formatDuration
import com.noir.habittracker.run.formatPace
import com.noir.habittracker.ui.components.GlassButton
import com.noir.habittracker.ui.components.GlassCard
import com.noir.habittracker.ui.components.GlassDialog
import com.noir.habittracker.ui.components.GlassSurface
import com.noir.habittracker.ui.components.NoirSectionHeader
import com.noir.habittracker.ui.theme.NoirFont
import com.noir.habittracker.ui.theme.NoirRadii
import com.noir.habittracker.ui.theme.NoirTheme
import com.noir.habittracker.ui.theme.SpaceGroteskFont
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RUN_DATE_FMT = DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a", Locale.ENGLISH)
private val DEFAULT_SAVE_TITLE_FMT = DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)
internal val STRAVA_ORANGE = Color(0xFFFC4C02)

private fun formatStravaPace(secPerKm: Int): String {
    if (secPerKm <= 0 || secPerKm > 3600) return "--:-- /km"
    val m = secPerKm / 60
    val s = secPerKm % 60
    return String.format(Locale.ENGLISH, "%d:%02d /km", m, s)
}

private fun formatStravaTime(totalSeconds: Long): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return when {
        hrs > 0 -> String.format(Locale.ENGLISH, "%dh %02dm", hrs, mins)
        else -> String.format(Locale.ENGLISH, "%dm %02ds", mins, secs)
    }
}

@Composable
fun RunScreen(
    state: RunUiState,
    onSelectLayoutMode: (RunLayoutMode) -> Unit,
    onSelectVisualStyle: (RunVisualStyle) -> Unit,
    onSelectUiTheme: (RunUiTheme) -> Unit,
    onSelectTimerOnStop: (RunTimerOnStop) -> Unit = {},
    onSelectActivityMode: (RunMode) -> Unit = {},
    onSaveProfile: (RunnerProfile) -> Unit = {},
    autoOpenSaveTrigger: Int = 0,
    onStartRun: (hasLocationPermission: Boolean) -> Unit,
    onPauseRun: () -> Unit,
    onResumeRun: (hasLocationPermission: Boolean) -> Unit,
    onFinishRun: (title: String) -> Unit,
    onDiscardRun: () -> Unit,
    onDismissSummary: () -> Unit,
    onDeleteRun: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val isStrava = state.uiTheme == RunUiTheme.STRAVA
    val runAccent = if (isStrava) STRAVA_ORANGE else palette.accent
    val soundEngine = NoirTheme.soundEngine
    val soundsEnabled = NoirTheme.soundsEnabled
    val hapticsEnabled = NoirTheme.hapticsEnabled
    val zone = NoirTheme.clockRegion.resolveZone()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    fun checkFineLocation(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasLocationPermission(): Boolean {
        val fine = checkFineLocation()
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isDeviceLocationEnabled(): Boolean {
        val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return runCatching {
            val locationOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lm.isLocationEnabled else true
            locationOn && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
    }

    fun missingRuntimePermissions(): Array<String> = buildList {
        if (!checkFineLocation()) {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val stepsGranted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
            if (!stepsGranted) add(Manifest.permission.ACTIVITY_RECOGNITION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    var runPendingDelete by remember { mutableStateOf<RunSession?>(null) }
    var selectedHistoryRun by remember { mutableStateOf<RunSession?>(null) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showRunSettings by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var dismissedProfilePrompt by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSavingReveal by remember { mutableStateOf(false) }
    var saveTitleDraft by remember { mutableStateOf("") }
    var selectedShareStyle by remember { mutableStateOf(ShareCardStyle.DEFAULT) }
    var lastHandledSaveTrigger by remember { mutableStateOf(0) }

    LaunchedEffect(autoOpenSaveTrigger) {
        if (autoOpenSaveTrigger > lastHandledSaveTrigger && state.active.isActive) {
            lastHandledSaveTrigger = autoOpenSaveTrigger
            showSavingReveal = true
        }
    }

    val shouldShowInitialProfile = state.prefsLoaded &&
        !state.runnerProfile.isConfigured &&
        !dismissedProfilePrompt &&
        !state.active.isActive

    var locationEnabled by remember { mutableStateOf(isDeviceLocationEnabled()) }
    var fineLocationGranted by remember { mutableStateOf(checkFineLocation()) }
    var showLocationOffDialog by remember { mutableStateOf(false) }
    var showPreciseLocationDialog by remember { mutableStateOf(false) }
    var showPermissionDeniedDialog by remember { mutableStateOf(false) }
    var startAfterLocationFix by remember { mutableStateOf(false) }

    // Re-check device GPS & permissions every time user returns from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val locOn = isDeviceLocationEnabled()
                val fineOn = checkFineLocation()
                locationEnabled = locOn
                fineLocationGranted = fineOn
                if (locOn) showLocationOffDialog = false
                if (fineOn) showPreciseLocationDialog = false
                if (locOn && hasLocationPermission() && startAfterLocationFix) {
                    startAfterLocationFix = false
                    if (state.active.status == ActiveRunStatus.PAUSED) {
                        onResumeRun(true)
                    } else if (state.active.status == ActiveRunStatus.IDLE) {
                        onStartRun(true)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun tapHaptic() {
        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun impactHaptic() {
        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun openLocationSettings() {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        }
    }

    fun openAppSettings() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
            context.startActivity(intent)
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fineNow = results[Manifest.permission.ACCESS_FINE_LOCATION] == true || checkFineLocation()
        val coarseNow = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true || hasLocationPermission()
        fineLocationGranted = fineNow
        locationEnabled = isDeviceLocationEnabled()

        when {
            !coarseNow -> {
                showPermissionDeniedDialog = true
            }
            !fineNow -> {
                // Only approximate granted: prompt for precise GPS accuracy
                showPreciseLocationDialog = true
            }
            !locationEnabled -> {
                startAfterLocationFix = true
                showLocationOffDialog = true
            }
            else -> {
                if (state.active.status == ActiveRunStatus.PAUSED) {
                    onResumeRun(true)
                } else {
                    onStartRun(true)
                }
            }
        }
    }

    fun triggerStart() {
        impactHaptic()
        soundEngine?.playStart(soundsEnabled)
        locationEnabled = isDeviceLocationEnabled()
        fineLocationGranted = checkFineLocation()

        val missing = missingRuntimePermissions()
        when {
            !locationEnabled -> {
                // Hard lock: timer NEVER starts while hardware GPS is OFF!
                startAfterLocationFix = true
                showLocationOffDialog = true
            }
            missing.isNotEmpty() && !checkFineLocation() -> {
                permissionsLauncher.launch(missing)
            }
            missing.isNotEmpty() -> {
                // Request ACTIVITY_RECOGNITION / POST_NOTIFICATIONS, then start (only if GPS is still ON)
                permissionsLauncher.launch(missing)
            }
            else -> {
                onStartRun(true)
            }
        }
    }

    fun triggerResume() {
        impactHaptic()
        soundEngine?.playStart(soundsEnabled)
        locationEnabled = isDeviceLocationEnabled()
        if (!hasLocationPermission()) {
            permissionsLauncher.launch(missingRuntimePermissions())
        } else if (!locationEnabled) {
            startAfterLocationFix = true
            showLocationOffDialog = true
        } else {
            onResumeRun(true)
        }
    }

    fun openSaveDialog() {
        saveTitleDraft = ZonedDateTime.now(zone).format(DEFAULT_SAVE_TITLE_FMT)
        showSaveDialog = true
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (isStrava && state.active.isActive) {
            StravaRunningBackdrop(
                isRunning = state.active.status == ActiveRunStatus.RUNNING,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            AnimatedContent(
                targetState = state.active.isActive,
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.96f)) togetherWith
                        (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.97f))
                },
                label = "runScreenTransition"
            ) { isActive ->
                if (isActive) {
                    if (isStrava) {
                        StravaActiveRunOverlay(
                            state = state,
                            onPause = {
                                tapHaptic()
                                soundEngine?.playPause(soundsEnabled)
                                onPauseRun()
                            },
                            onResume = ::triggerResume,
                            onFinishRequest = {
                                tapHaptic()
                                soundEngine?.playPause(soundsEnabled)
                                openSaveDialog()
                            },
                            onOpenSettings = {
                                tapHaptic()
                                soundEngine?.playTick(soundsEnabled)
                                showRunSettings = true
                            },
                            onDiscardClick = {
                                tapHaptic()
                                soundEngine?.playUndo(soundsEnabled)
                                showDiscardConfirm = true
                            },
                            onBack = {
                                tapHaptic()
                                soundEngine?.playTick(soundsEnabled)
                                onBack()
                            }
                        )
                    } else {
                        ActiveRunContent(
                            state = state,
                            onPause = {
                                tapHaptic()
                                soundEngine?.playPause(soundsEnabled)
                                onPauseRun()
                            },
                            onResume = ::triggerResume,
                            onFinishRequest = {
                                tapHaptic()
                                soundEngine?.playPause(soundsEnabled)
                                showSavingReveal = true
                            },
                            onOpenSettings = {
                                tapHaptic()
                                soundEngine?.playTick(soundsEnabled)
                                showRunSettings = true
                            },
                            onDiscardClick = {
                                tapHaptic()
                                soundEngine?.playUndo(soundsEnabled)
                                showDiscardConfirm = true
                            },
                            onBack = {
                                tapHaptic()
                                soundEngine?.playTick(soundsEnabled)
                                onBack()
                            }
                        )
                    }
                } else {
                    RunLobbyContent(
                        state = state,
                        locationEnabled = locationEnabled,
                        fineLocationGranted = fineLocationGranted,
                        onOpenLocationSettings = ::openLocationSettings,
                        onSelectActivityMode = { mode ->
                            tapHaptic()
                            soundEngine?.playToggle(soundsEnabled)
                            onSelectActivityMode(mode)
                        },
                        onOpenProfile = {
                            tapHaptic()
                            soundEngine?.playTick(soundsEnabled)
                            showProfileDialog = true
                        },
                        onOpenSettings = {
                            tapHaptic()
                            soundEngine?.playTick(soundsEnabled)
                            showRunSettings = true
                        },
                        onStart = ::triggerStart,
                        onDeleteRequest = { run ->
                            tapHaptic()
                            soundEngine?.playTick(soundsEnabled)
                            runPendingDelete = run
                        },
                        onSelectRun = { run ->
                            tapHaptic()
                            soundEngine?.playTick(soundsEnabled)
                            selectedHistoryRun = run
                        },
                        onBack = {
                            tapHaptic()
                            soundEngine?.playTick(soundsEnabled)
                            onBack()
                        }
                    )
                }
            }
        }
    }

    // ── Dedicated Run Settings (Layout: KM Focus / All-In-One + 12 Visuals / Strava Map) ──
    if (showRunSettings) {
        GlassDialog(
            onDismissRequest = { showRunSettings = false },
            title = "Run Settings",
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Quick access to edit saved Athlete Profile anytime
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        fillColor = palette.glassFill,
                        topBorderColor = palette.borderSubtle,
                        bottomBorderColor = Color(0x10FFFFFF),
                        shadowElevation = 0.dp,
                        onClick = {
                            tapHaptic()
                            soundEngine?.playTick(soundsEnabled)
                            showRunSettings = false
                            showProfileDialog = true
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.PersonOutline, null, tint = runAccent, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Athlete Profile", color = palette.textPrimary, fontFamily = NoirFont, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                val p = state.runnerProfile
                                Text(
                                    text = if (p.isConfigured) {
                                        "${p.name.ifBlank { p.gender.displayName }} · ${p.age}y · ${p.weightKg.toInt()} kg · ${p.heightCm} cm"
                                    } else "Name, Age, Height, Weight",
                                    color = palette.textMuted,
                                    fontFamily = NoirFont,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            text = "THEME",
                            color = palette.textMuted,
                            fontFamily = NoirFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RunUiTheme.entries.forEach { t ->
                                val selected = state.uiTheme == t
                                val chipAccent = if (t == RunUiTheme.STRAVA) Color(0xFFFC4C02) else palette.accent
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) chipAccent.copy(alpha = 0.22f) else palette.glassFill)
                                        .border(1.dp, if (selected) chipAccent else palette.borderSubtle, RoundedCornerShape(12.dp))
                                        .clickable {
                                            tapHaptic()
                                            soundEngine?.playToggle(soundsEnabled)
                                            onSelectUiTheme(t)
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = t.displayName,
                                        color = if (selected) chipAccent else palette.textSecondary,
                                        fontFamily = NoirFont,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            text = "TIMER ON STOP",
                            color = palette.textMuted,
                            fontFamily = NoirFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RunTimerOnStop.entries.forEach { stopMode ->
                                val selected = state.timerOnStop == stopMode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) runAccent.copy(alpha = 0.22f) else palette.glassFill)
                                        .border(1.dp, if (selected) runAccent else palette.borderSubtle, RoundedCornerShape(12.dp))
                                        .clickable {
                                            tapHaptic()
                                            soundEngine?.playToggle(soundsEnabled)
                                            onSelectTimerOnStop(stopMode)
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stopMode.displayName,
                                        color = if (selected) runAccent else palette.textSecondary,
                                        fontFamily = NoirFont,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            text = "DISPLAY",
                            color = palette.textMuted,
                            fontFamily = NoirFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RunLayoutMode.entries.forEach { mode ->
                                val selected = state.layoutMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) palette.accent.copy(alpha = 0.20f) else palette.glassFill)
                                        .border(1.dp, if (selected) palette.accent else palette.borderSubtle, RoundedCornerShape(12.dp))
                                        .clickable {
                                            tapHaptic()
                                            soundEngine?.playToggle(soundsEnabled)
                                            onSelectLayoutMode(mode)
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.displayName,
                                        color = if (selected) palette.accent else palette.textSecondary,
                                        fontFamily = NoirFont,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            text = "MAP & ANIMATION (12)",
                            color = palette.textMuted,
                            fontFamily = NoirFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp
                        )
                        RunVisualStyle.entries.forEach { style ->
                            val selected = state.visualStyle == style
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                fillColor = if (selected) palette.accent.copy(alpha = 0.16f) else palette.glassFill,
                                topBorderColor = if (selected) palette.accent else palette.borderSubtle,
                                bottomBorderColor = Color(0x10FFFFFF),
                                shadowElevation = 0.dp,
                                onClick = {
                                    tapHaptic()
                                    soundEngine?.playComplete(soundsEnabled)
                                    onSelectVisualStyle(style)
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 38.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color(0xFF07090C))
                                            .border(0.8.dp, Color(0x25FFFFFF), RoundedCornerShape(9.dp))
                                    ) {
                                        RunVisualSurface(
                                            style = style,
                                            routePoints = emptyList(),
                                            isRunning = true,
                                            accent = runAccent,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(Modifier.width(11.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = style.displayName,
                                            color = if (selected) runAccent else palette.textPrimary,
                                            fontFamily = NoirFont,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, "Selected", tint = runAccent, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            actions = {
                TextButton(onClick = { showRunSettings = false }) {
                    Text("Done", color = palette.accent, fontFamily = NoirFont, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    // ── Save & Rename Session Dialog (shows real GPS route shape when stopped!) ──
    if (showSaveDialog) {
        GlassDialog(
            onDismissRequest = { showSaveDialog = false },
            title = "Save Run",
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (isStrava || state.active.routePoints.size >= 2) {
                        StravaRouteSummaryBox(
                            routePoints = state.active.routePoints,
                            accent = runAccent,
                            height = 152.dp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        RunMiniStat("KM", String.format(Locale.ENGLISH, "%.2f", state.active.distanceKm), runAccent)
                        RunMiniStat("PACE", if (isStrava) formatStravaPace(state.active.avgPaceSecPerKm) else formatPace(state.active.avgPaceSecPerKm), palette.textPrimary)
                        RunMiniStat("KCAL", "${state.active.caloriesKcal}", palette.textPrimary)
                    }
                    OutlinedTextField(
                        value = saveTitleDraft,
                        onValueChange = { saveTitleDraft = it.take(40) },
                        label = { Text("Run name", color = palette.textMuted, fontFamily = NoirFont) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = runAccent,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            cursorColor = runAccent
                        )
                    )
                }
            },
            actions = {
                TextButton(onClick = {
                    showSaveDialog = false
                    soundEngine?.playUndo(soundsEnabled)
                    onDiscardRun()
                }) {
                    Text("Discard", color = palette.error, fontFamily = NoirFont)
                }
                GlassButton(
                    text = "Save",
                    onClick = {
                        val finalTitle = saveTitleDraft.trim().ifEmpty {
                            ZonedDateTime.now(zone).format(DEFAULT_SAVE_TITLE_FMT)
                        }
                        showSaveDialog = false
                        impactHaptic()
                        soundEngine?.playFinish(soundsEnabled)
                        onFinishRun(finalTitle)
                    }
                )
            }
        )
    }

    val summaryToShow = state.savedSummary ?: selectedHistoryRun
    summaryToShow?.let { summary ->
        val isFromHistory = state.savedSummary == null
        GlassDialog(
            onDismissRequest = {
                if (isFromHistory) selectedHistoryRun = null else onDismissSummary()
            },
            title = summary.note.ifBlank { "Run Summary" },
            content = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    StravaRouteSummaryBox(
                        routePoints = summary.routePoints,
                        accent = if (isStrava) STRAVA_ORANGE else runAccent,
                        height = 176.dp,
                        showWordmark = true
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = String.format(Locale.ENGLISH, "%.2f", summary.distanceKm),
                            color = if (isStrava) STRAVA_ORANGE else palette.accent,
                            fontFamily = SpaceGroteskFont,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.8).sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("KM", color = palette.textSecondary, fontFamily = SpaceGroteskFont, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.6.sp, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        RunMiniStat("TIME", if (isStrava) formatStravaTime(summary.durationSeconds) else formatDuration(summary.durationSeconds), palette.textPrimary)
                        RunMiniStat("PACE", if (isStrava) formatStravaPace(summary.avgPaceSecPerKm) else formatPace(summary.avgPaceSecPerKm), palette.textPrimary)
                        RunMiniStat("KCAL", "${summary.caloriesKcal}", if (isStrava) STRAVA_ORANGE else palette.accent)
                        if (summary.steps > 0) {
                            RunMiniStat("STEPS", "${summary.steps}", palette.textPrimary)
                        }
                    }
                    if (!isFromHistory && state.savedSummaryGapSecPerKm > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Grade Adjusted Pace (GAP)", color = palette.textMuted, fontFamily = NoirFont, fontSize = 11.5.sp)
                            Text(
                                text = if (isStrava) formatStravaPace(state.savedSummaryGapSecPerKm) else formatPace(state.savedSummaryGapSecPerKm),
                                color = runAccent,
                                fontFamily = SpaceGroteskFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (!isFromHistory && state.savedSummarySplits.isNotEmpty()) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.divider))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 120.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "SPLITS",
                                color = palette.textMuted,
                                fontFamily = NoirFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.3.sp
                            )
                            state.savedSummarySplits.forEach { split ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("KM ${split.kmNumber}", color = palette.textSecondary, fontFamily = NoirFont, fontSize = 12.5.sp)
                                    Text(
                                        text = if (isStrava) formatStravaPace(split.splitSeconds.toInt()) else formatPace(split.splitSeconds.toInt()),
                                        color = palette.textPrimary,
                                        fontFamily = SpaceGroteskFont,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Scrollable 9-style Share Card PNG gallery (Default = Minimal Black)
                    val gapForCard = if (!isFromHistory) state.savedSummaryGapSecPerKm else 0
                    val thumbMap = remember(summary.id, summary.distanceMeters, summary.routePoints.size) {
                        mutableStateMapOf<ShareCardStyle, Bitmap>()
                    }
                    LaunchedEffect(summary.id, summary.distanceMeters) {
                        ShareCardStyle.entries.forEach { st ->
                            if (!thumbMap.containsKey(st)) {
                                val bmp = withContext(Dispatchers.IO) {
                                    ShareRunCardGenerator.renderCardBitmap(
                                        session = summary,
                                        style = st,
                                        zoneId = zone,
                                        gapSecPerKm = gapForCard,
                                        scale = 0.16f
                                    )
                                }
                                thumbMap[st] = bmp
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "SHARE STYLE (${ShareCardStyle.entries.size})",
                            color = palette.textMuted,
                            fontFamily = NoirFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.3.sp
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(ShareCardStyle.entries, key = { it.name }) { style ->
                                val selected = selectedShareStyle == style
                                val bmp = thumbMap[style]
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        tapHaptic()
                                        soundEngine?.playPop(soundsEnabled)
                                        selectedShareStyle = style
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 62.dp, height = 110.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (style.isTransparent) Color(0xFF2B2F36) else Color.Black
                                            )
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) runAccent else Color(0x28FFFFFF),
                                                shape = RoundedCornerShape(10.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = style.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = style.displayName,
                                        color = if (selected) runAccent else palette.textMuted,
                                        fontFamily = NoirFont,
                                        fontSize = 9.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassSurface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            fillColor = palette.glassFill,
                            topBorderColor = palette.borderSubtle,
                            bottomBorderColor = Color(0x10FFFFFF),
                            shadowElevation = 0.dp,
                            onClick = {
                                tapHaptic()
                                soundEngine?.playComplete(soundsEnabled)
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        ShareRunCardGenerator.saveToGallery(context, summary, zone, gapForCard, selectedShareStyle)
                                    }
                                    val msg = res.getOrElse { "Save failed" }
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Download, "Download Image", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Save Image", color = palette.textPrimary, fontFamily = NoirFont, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        GlassSurface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            fillColor = runAccent.copy(alpha = 0.18f),
                            topBorderColor = runAccent.copy(alpha = 0.65f),
                            bottomBorderColor = Color(0x18FFFFFF),
                            shadowElevation = 0.dp,
                            onClick = {
                                impactHaptic()
                                soundEngine?.playComplete(soundsEnabled)
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        ShareRunCardGenerator.shareRunCard(context, summary, zone, gapForCard, selectedShareStyle)
                                    }
                                    if (res.isFailure) {
                                        Toast.makeText(context, "Could not share image", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Share, "Share", tint = runAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Share", color = runAccent, fontFamily = NoirFont, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            actions = {
                GlassButton(text = "Done", onClick = {
                    tapHaptic()
                    soundEngine?.playComplete(soundsEnabled)
                    if (isFromHistory) selectedHistoryRun = null else onDismissSummary()
                })
            }
        )
    }

    runPendingDelete?.let { run ->
        GlassDialog(
            onDismissRequest = { runPendingDelete = null },
            title = "Delete Run?",
            content = {
                Text(
                    "Remove \"${run.note.ifBlank { String.format(Locale.ENGLISH, "%.2f km", run.distanceKm) }}\" permanently?",
                    color = palette.textSecondary,
                    fontFamily = NoirFont,
                    fontSize = 13.5.sp
                )
            },
            actions = {
                TextButton(onClick = { runPendingDelete = null }) {
                    Text("Cancel", color = palette.textSecondary, fontFamily = NoirFont)
                }
                TextButton(onClick = {
                    soundEngine?.playUndo(soundsEnabled)
                    onDeleteRun(run.id)
                    runPendingDelete = null
                }) {
                    Text("Delete", color = palette.error, fontFamily = NoirFont, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showLocationOffDialog) {
        GlassDialog(
            onDismissRequest = {
                startAfterLocationFix = false
                showLocationOffDialog = false
            },
            title = "Turn On Location",
            content = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(STRAVA_ORANGE.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.LocationOff, null, tint = STRAVA_ORANGE, modifier = Modifier.size(21.dp))
                    }
                    Text(
                        "GPS must be turned on for accurate distance, pace & route shape.",
                        color = palette.textSecondary,
                        fontFamily = NoirFont,
                        fontSize = 13.5.sp
                    )
                }
            },
            actions = {
                TextButton(onClick = {
                    startAfterLocationFix = false
                    showLocationOffDialog = false
                }) {
                    Text("Cancel", color = palette.textMuted, fontFamily = NoirFont)
                }
                GlassButton(
                    text = "Turn On",
                    onClick = {
                        tapHaptic()
                        openLocationSettings()
                    }
                )
            }
        )
    }

    if (showPreciseLocationDialog) {
        GlassDialog(
            onDismissRequest = { showPreciseLocationDialog = false },
            title = "Precise Location",
            content = {
                Text(
                    "Enable Precise Location in app settings for Strava-level GPS accuracy.",
                    color = palette.textSecondary,
                    fontFamily = NoirFont,
                    fontSize = 13.5.sp
                )
            },
            actions = {
                TextButton(onClick = {
                    showPreciseLocationDialog = false
                    if (isDeviceLocationEnabled()) onStartRun(true) else showLocationOffDialog = true
                }) {
                    Text("Continue", color = palette.textMuted, fontFamily = NoirFont)
                }
                GlassButton(
                    text = "Settings",
                    onClick = {
                        showPreciseLocationDialog = false
                        startAfterLocationFix = true
                        openAppSettings()
                    }
                )
            }
        )
    }

    if (showPermissionDeniedDialog) {
        GlassDialog(
            onDismissRequest = { showPermissionDeniedDialog = false },
            title = "Location Permission",
            content = {
                Text(
                    "Allow Location & Physical Activity permissions to measure distance and steps accurately.",
                    color = palette.textSecondary,
                    fontFamily = NoirFont,
                    fontSize = 13.5.sp
                )
            },
            actions = {
                TextButton(onClick = { showPermissionDeniedDialog = false }) {
                    Text("Cancel", color = palette.textMuted, fontFamily = NoirFont)
                }
                GlassButton(
                    text = "Settings",
                    onClick = {
                        showPermissionDeniedDialog = false
                        startAfterLocationFix = true
                        openAppSettings()
                    }
                )
            }
        )
    }

    // ── First-time or Editable Athlete Profile Dialog ──
    if (showProfileDialog || shouldShowInitialProfile) {
        RunnerProfileDialog(
            initial = state.runnerProfile,
            accent = runAccent,
            isFirstTime = !state.runnerProfile.isConfigured,
            onDismiss = {
                showProfileDialog = false
                dismissedProfilePrompt = true
            },
            onSave = { updated ->
                showProfileDialog = false
                dismissedProfilePrompt = true
                impactHaptic()
                soundEngine?.playComplete(soundsEnabled)
                onSaveProfile(updated)
            }
        )
    }

    if (showDiscardConfirm) {
        GlassDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = "Discard Run?",
            content = {
                Text("Your current GPS run won't be saved.", color = palette.textSecondary, fontFamily = NoirFont, fontSize = 13.5.sp)
            },
            actions = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Keep Going", color = palette.accent, fontFamily = NoirFont, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = {
                    showDiscardConfirm = false
                    soundEngine?.playUndo(soundsEnabled)
                    onDiscardRun()
                }) {
                    Text("Discard", color = palette.error, fontFamily = NoirFont)
                }
            }
        )
    }

    // 5-second Strava-inspired animated finish reveal before Save dialog
    if (showSavingReveal) {
        SavingRunRevealOverlay(
            distanceKm = state.active.distanceKm,
            avgPaceSecPerKm = state.active.avgPaceSecPerKm,
            durationSeconds = state.active.durationSeconds,
            caloriesKcal = state.active.caloriesKcal,
            steps = state.active.estimatedSteps,
            routePoints = state.active.routePoints,
            accent = runAccent,
            isWalk = state.active.activityMode == RunMode.INDOOR,
            onRevealComplete = {
                showSavingReveal = false
                soundEngine?.playFinish(soundsEnabled)
                openSaveDialog()
            }
        )
    }
}

@Composable
private fun RunLobbyContent(
    state: RunUiState,
    locationEnabled: Boolean,
    fineLocationGranted: Boolean,
    onOpenLocationSettings: () -> Unit,
    onSelectActivityMode: (RunMode) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onStart: () -> Unit,
    onDeleteRequest: (RunSession) -> Unit,
    onSelectRun: (RunSession) -> Unit,
    onBack: () -> Unit
) {
    val palette = NoirTheme.palette
    val isStrava = state.uiTheme == RunUiTheme.STRAVA
    val runAccent = if (isStrava) STRAVA_ORANGE else palette.accent
    val onRunAccent = if (isStrava) Color.White else palette.onAccent
    val selectedMode = state.active.activityMode

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassSurface(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(onClick = onBack),
                        shape = CircleShape,
                        fillColor = palette.glassFill,
                        shadowElevation = 0.dp
                    ) {
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "NOIR RUN",
                        color = palette.textPrimary,
                        fontFamily = SpaceGroteskFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.8.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassSurface(
                        modifier = Modifier
                            .size(42.dp)
                            .clickable(onClick = onOpenProfile),
                        shape = CircleShape,
                        fillColor = palette.glassFill,
                        shadowElevation = 0.dp
                    ) {
                        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.PersonOutline, "Athlete Profile", tint = palette.textPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                    GlassSurface(
                        modifier = Modifier
                            .size(42.dp)
                            .clickable(onClick = onOpenSettings),
                        shape = CircleShape,
                        fillColor = palette.glassFill,
                        shadowElevation = 0.dp
                    ) {
                        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Tune, "Run Settings", tint = palette.textPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        item(key = "stats_strip") {
            GlassCard(elevated = true, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        RunMiniStat("TOTAL KM", String.format(Locale.ENGLISH, "%.2f", state.totalKm), runAccent)
                        RunMiniStat("SESSIONS", "${state.totalRuns}", palette.textPrimary)
                        RunMiniStat("BEST PACE", formatPace(state.bestPaceSecPerKm), palette.textPrimary)
                    }
                    if (state.runnerProfile.isConfigured) {
                        val p = state.runnerProfile
                        val namePrefix = p.name.takeIf { it.isNotBlank() }?.let { "$it  ·  " } ?: ""
                        Text(
                            text = "${namePrefix}${p.weightKg.toInt()} kg  ·  ${p.heightCm} cm",
                            color = palette.textMuted,
                            fontFamily = NoirFont,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Minimal Run / Walk mode toggle + GPS off prompt strip
        item(key = "mode_and_gps") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    fillColor = palette.glassFill,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RunMode.entries.forEach { mode ->
                            val selected = selectedMode == mode
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (selected) runAccent else Color.Transparent)
                                    .clickable { onSelectActivityMode(mode) }
                                    .padding(vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (mode == RunMode.INDOOR) {
                                        Icons.AutoMirrored.Outlined.DirectionsWalk
                                    } else {
                                        Icons.AutoMirrored.Outlined.DirectionsRun
                                    },
                                    contentDescription = null,
                                    tint = if (selected) onRunAccent else palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = mode.displayName,
                                    color = if (selected) onRunAccent else palette.textSecondary,
                                    fontFamily = NoirFont,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                if (!locationEnabled) {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        fillColor = STRAVA_ORANGE.copy(alpha = 0.14f),
                        topBorderColor = STRAVA_ORANGE.copy(alpha = 0.55f),
                        bottomBorderColor = Color(0x18FFFFFF),
                        shadowElevation = 0.dp,
                        onClick = onOpenLocationSettings
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.GpsOff, null, tint = STRAVA_ORANGE, modifier = Modifier.size(18.dp))
                            Text(
                                text = "GPS is off · Tap to turn on",
                                color = palette.textPrimary,
                                fontFamily = NoirFont,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else if (!fineLocationGranted) {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        fillColor = palette.warning.copy(alpha = 0.12f),
                        topBorderColor = palette.warning.copy(alpha = 0.45f),
                        bottomBorderColor = Color(0x18FFFFFF),
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.GpsFixed, null, tint = palette.warning, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Precise GPS improves accuracy",
                                color = palette.textSecondary,
                                fontFamily = NoirFont,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        item(key = "start_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                val pulse = rememberInfiniteTransition(label = "nikeStartPulse")
                val halo by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "halo")
                val breath by pulse.animateFloat(0.985f, 1.018f, infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Reverse), label = "breath")

                Canvas(modifier = Modifier.size(230.dp)) {
                    val base = size.minDimension * 0.34f
                    drawCircle(runAccent.copy(alpha = (1f - halo) * 0.28f), base + halo * size.minDimension * 0.16f, style = Stroke(width = 1.8.dp.toPx()))
                    val h2 = (halo + 0.5f) % 1f
                    drawCircle(runAccent.copy(alpha = (1f - h2) * 0.18f), base + h2 * size.minDimension * 0.16f, style = Stroke(width = 1.3.dp.toPx()))
                }

                SpringCircleButton(
                    size = 156.dp,
                    fillBrush = Brush.radialGradient(listOf(runAccent, runAccent.copy(alpha = 0.82f))),
                    borderColor = Color.White.copy(alpha = 0.45f),
                    onClick = onStart,
                    modifier = Modifier.graphicsLayer {
                        scaleX = breath
                        scaleY = breath
                    }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            if (selectedMode == RunMode.INDOOR) Icons.AutoMirrored.Outlined.DirectionsWalk else Icons.AutoMirrored.Outlined.DirectionsRun,
                            "Start",
                            tint = onRunAccent,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("START", color = onRunAccent, fontFamily = SpaceGroteskFont, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.4.sp)
                    }
                }
            }
        }

        item(key = "history_header") {
            NoirSectionHeader(title = "Recent")
        }

        if (state.history.isEmpty()) {
            item(key = "empty_runs") {
                GlassCard(contentPadding = PaddingValues(26.dp)) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Ready when you are", color = palette.textPrimary, fontFamily = NoirFont, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Text("GPS measures your distance automatically.", color = palette.textMuted, fontFamily = NoirFont, fontSize = 12.5.sp)
                    }
                }
            }
        } else {
            items(state.history, key = { it.id }) { run ->
                RunHistoryCard(
                    run = run,
                    accent = runAccent,
                    onClick = { onSelectRun(run) },
                    onDelete = { onDeleteRequest(run) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
internal fun StravaRunningBackdrop(
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    // Pure pitch-black minimal sporty canvas (zero images, zero distracting animations)
    Box(modifier = modifier.background(Color.Black))
}

@Composable
internal fun StravaActiveRunOverlay(
    state: RunUiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinishRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onDiscardClick: () -> Unit,
    onBack: () -> Unit
) {
    val active = state.active
    val isRunning = active.status == ActiveRunStatus.RUNNING
    val kmScale by animateFloatAsState(
        targetValue = if (isRunning) 1f else 0.95f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "stravaKmScale"
    )
    val statShadow = remember {
        Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 3f), blurRadius = 10f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal translucent top controls
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Minimize", tint = Color.White, modifier = Modifier.size(19.dp))
            }

            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(NoirRadii.Pill))
                    .background(if (active.gpsActive && isRunning) STRAVA_ORANGE.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f))
                    .border(0.8.dp, if (active.gpsActive && isRunning) STRAVA_ORANGE.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.18f), RoundedCornerShape(NoirRadii.Pill))
                    .padding(horizontal = 13.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Outlined.GpsFixed,
                    null,
                    tint = if (active.gpsActive && isRunning) STRAVA_ORANGE else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (isRunning) {
                        if (active.usingBarometer && active.gpsActive) "${active.gpsStatusText} · BARO" else active.gpsStatusText
                    } else "PAUSED",
                    color = Color.White,
                    fontFamily = NoirFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp
                )
            }

            Row(modifier = Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.Tune, "Run Settings", tint = Color.White.copy(alpha = 0.82f), modifier = Modifier.size(18.dp))
                }
                TextButton(onClick = onDiscardClick, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("End", color = Color.White.copy(alpha = 0.70f), fontFamily = NoirFont, fontSize = 13.sp)
                }
            }
        }

        // Exact centered Strava transparent overlay stack (no boxy cards)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = kmScale
                    scaleY = kmScale
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StravaOverlayStat(
                label = "Distance",
                value = String.format(Locale.ENGLISH, "%.2f km", active.distanceKm),
                valueSizeSp = if (state.layoutMode == RunLayoutMode.FOCUS) 52f else 42f,
                shadow = statShadow
            )
            if (state.layoutMode == RunLayoutMode.ALL_IN_ONE) {
                StravaOverlayStat(
                    label = "Pace",
                    value = formatStravaPace(active.currentPaceSecPerKm),
                    valueSizeSp = 36f,
                    shadow = statShadow
                )
                StravaOverlayStat(
                    label = "Time",
                    value = formatStravaTime(active.durationSeconds),
                    valueSizeSp = 36f,
                    shadow = statShadow
                )
                if (active.durationSeconds - active.movingDurationSeconds >= 2L) {
                    Text(
                        text = "Moving ${formatStravaTime(active.movingDurationSeconds)}",
                        color = STRAVA_ORANGE.copy(alpha = 0.88f),
                        fontFamily = NoirFont,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                StravaOverlayStat(
                    label = "Calories",
                    value = "${active.caloriesKcal} Cal",
                    valueSizeSp = 28f,
                    shadow = statShadow
                )
                if (active.estimatedSteps > 0 || active.elevationGainMeters >= 1.0) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (active.estimatedSteps > 0) {
                            StravaOverlayStat(
                                label = "Steps",
                                value = "${active.estimatedSteps}",
                                valueSizeSp = 20f,
                                shadow = statShadow
                            )
                        }
                        if (active.elevationGainMeters >= 1.0) {
                            StravaOverlayStat(
                                label = "Elev Gain",
                                value = "${active.elevationGainMeters.toInt()} m",
                                valueSizeSp = 20f,
                                shadow = statShadow
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // NO fake animation! Only display real recorded GPS path when 2+ points exist;
            // full glowing route shape is revealed on Stop / Save Summary.
            if (active.routePoints.size >= 2) {
                StravaRealRouteShape(
                    routePoints = active.routePoints,
                    accent = STRAVA_ORANGE,
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(132.dp)
                )
            } else {
                Text(
                    text = if (isRunning) "Map shape saves on stop" else "Press Stop to view map shape",
                    color = Color.White.copy(alpha = 0.45f),
                    fontFamily = NoirFont,
                    fontSize = 12.sp,
                    letterSpacing = 0.4.sp,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            }

            // Crisp geometric bold NOIR RUN wordmark under orange route line
            Text(
                text = "NOIR RUN",
                color = Color.White,
                style = TextStyle(
                    fontFamily = SpaceGroteskFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.2.sp,
                    shadow = statShadow
                ),
                textAlign = TextAlign.Center
            )
        }

        // Bottom controls
        AnimatedContent(
            targetState = isRunning,
            transitionSpec = {
                (fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.72f), initialScale = 0.85f)) togetherWith
                    (fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.85f))
            },
            label = "stravaControlsTransition",
            modifier = Modifier.padding(bottom = 18.dp)
        ) { running ->
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                if (running) {
                    SpringCircleButton(
                        size = 82.dp,
                        fillBrush = Brush.radialGradient(listOf(STRAVA_ORANGE, Color(0xFFD93F00))),
                        borderColor = Color.White.copy(alpha = 0.35f),
                        onClick = onPause
                    ) {
                        Icon(Icons.Rounded.Pause, "Pause", tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                } else {
                    SpringCircleButton(
                        size = 76.dp,
                        fillBrush = Brush.radialGradient(listOf(STRAVA_ORANGE, Color(0xFFD93F00))),
                        borderColor = Color.White.copy(alpha = 0.35f),
                        onClick = onResume
                    ) {
                        Icon(Icons.Rounded.PlayArrow, "Resume", tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                    Spacer(Modifier.width(28.dp))
                    SpringCircleButton(
                        size = 76.dp,
                        fillBrush = Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE5E5E5))),
                        borderColor = Color.White.copy(alpha = 0.45f),
                        onClick = onFinishRequest
                    ) {
                        Icon(Icons.Rounded.Stop, "Save Run", tint = STRAVA_ORANGE, modifier = Modifier.size(34.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StravaOverlayStat(
    label: String,
    value: String,
    valueSizeSp: Float,
    shadow: Shadow
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.78f),
            style = TextStyle(
                fontFamily = NoirFont,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
                shadow = shadow
            ),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = value,
            color = Color.White,
            style = TextStyle(
                fontFamily = SpaceGroteskFont,
                fontSize = valueSizeSp.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
                shadow = shadow
            ),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Clean container card displaying the exact real recorded GPS route shape on Stop/Summary/History.
 * Never fabricates a fake loop when fewer than 2 GPS points were recorded.
 */
@Composable
internal fun StravaRouteSummaryBox(
    routePoints: List<RoutePoint>,
    accent: Color,
    height: Dp = 160.dp,
    showWordmark: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0E15), Color(0xFF131110), Color(0xFF090A0D))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (routePoints.size >= 2) {
            StravaRealRouteShape(
                routePoints = routePoints,
                accent = accent,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = if (showWordmark) 32.dp else 14.dp
                    )
            )
            if (showWordmark) {
                Text(
                    text = "NOIR RUN",
                    color = Color.White.copy(alpha = 0.85f),
                    fontFamily = SpaceGroteskFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.2.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                )
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.GpsFixed, null, tint = Color.White.copy(alpha = 0.32f), modifier = Modifier.size(22.dp))
                Text(
                    text = "No GPS route recorded",
                    color = Color.White.copy(alpha = 0.45f),
                    fontFamily = NoirFont,
                    fontSize = 12.sp
                )
            }
        }
    }
}

/**
 * Draws the runner's exact GPS polyline preserving true North-up aspect ratio
 * using cos(avgLat) longitude scaling — zero fake loops, zero animation.
 */
@Composable
internal fun StravaRealRouteShape(
    routePoints: List<RoutePoint>,
    accent: Color,
    strokeDp: Float = 4.0f,
    showEndpoints: Boolean = true,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (routePoints.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val pad = (strokeDp * 2.5f).dp.toPx()

        val avgLat = routePoints.map { it.lat }.average()
        val lngScale = cos(avgLat * PI / 180.0).coerceAtLeast(0.2)

        val xs = routePoints.map { it.lng * lngScale }
        val ys = routePoints.map { it.lat }
        val minX = xs.min()
        val maxX = xs.max()
        val minY = ys.min()
        val maxY = ys.max()

        val spanX = max(maxX - minX, 1e-6)
        val spanY = max(maxY - minY, 1e-6)
        val uw = (w - pad * 2f).coerceAtLeast(1f)
        val uh = (h - pad * 2f).coerceAtLeast(1f)
        val scale = min(uw / spanX, uh / spanY)

        val drawW = (spanX * scale).toFloat()
        val drawH = (spanY * scale).toFloat()
        val offsetX = (w - drawW) / 2f
        val offsetY = (h - drawH) / 2f

        val pts = routePoints.indices.map { i ->
            Offset(
                offsetX + ((xs[i] - minX) * scale).toFloat(),
                offsetY + drawH - ((ys[i] - minY) * scale).toFloat()
            )
        }

        val path = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) {
                val prev = pts[i - 1]
                val curr = pts[i]
                val mid = Offset((prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
                quadraticTo(prev.x, prev.y, mid.x, mid.y)
            }
            lineTo(pts.last().x, pts.last().y)
        }

        // Crisp Strava glow + core route stroke
        drawPath(path, accent.copy(alpha = 0.24f), style = Stroke((strokeDp * 2.8f).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, accent, style = Stroke(strokeDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        if (showEndpoints) {
            // Start marker (white core with accent ring)
            drawCircle(accent, 5.dp.toPx(), pts.first())
            drawCircle(Color.White, 2.6.dp.toPx(), pts.first())
            // Finish marker (accent halo + crisp white core)
            drawCircle(accent.copy(alpha = 0.36f), 8.5.dp.toPx(), pts.last())
            drawCircle(accent, 4.8.dp.toPx(), pts.last())
            drawCircle(Color.White, 2.2.dp.toPx(), pts.last())
        }
    }
}

@Composable
private fun ActiveRunContent(
    state: RunUiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinishRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onDiscardClick: () -> Unit,
    onBack: () -> Unit
) {
    val palette = NoirTheme.palette
    val isStrava = state.uiTheme == RunUiTheme.STRAVA
    val runAccent = if (isStrava) STRAVA_ORANGE else palette.accent
    val onRunAccent = if (isStrava) Color.White else palette.onAccent
    val active = state.active
    val isRunning = active.status == ActiveRunStatus.RUNNING
    val kmScale by animateFloatAsState(
        targetValue = if (isRunning) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "kmScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Perfectly centered top bar
        Box(modifier = Modifier.fillMaxWidth()) {
            GlassSurface(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .clickable(onClick = onBack),
                shape = CircleShape,
                fillColor = palette.glassFill,
                shadowElevation = 0.dp
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Minimize", tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                }
            }

            GlassSurface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(NoirRadii.Pill),
                fillColor = if (active.gpsActive && isRunning) palette.accent.copy(alpha = 0.16f) else palette.glassFill,
                topBorderColor = if (active.gpsActive && isRunning) palette.accent.copy(alpha = 0.55f) else palette.borderSubtle,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.GpsFixed, null, tint = if (active.gpsActive && isRunning) palette.accent else palette.textSecondary, modifier = Modifier.size(13.dp))
                    Text(
                        text = if (isRunning) active.gpsStatusText else "PAUSED",
                        color = if (active.gpsActive && isRunning) palette.accent else palette.textPrimary,
                        fontFamily = NoirFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.1.sp
                    )
                }
            }

            Row(modifier = Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.Tune, "Run Settings", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
                TextButton(onClick = onDiscardClick, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("End", color = palette.textMuted, fontFamily = NoirFont, fontSize = 13.sp)
                }
            }
        }

        // ── Main Display: KM Focus (ONLY KM) OR All-In-One (KM + Pace + Calories) ──
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state.layoutMode == RunLayoutMode.FOCUS) {
                Text(
                    text = String.format(Locale.ENGLISH, "%.2f", active.distanceKm),
                    color = if (isRunning) runAccent else palette.textPrimary,
                    fontFamily = SpaceGroteskFont,
                    fontSize = 104.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-4.2).sp,
                    modifier = Modifier.graphicsLayer {
                        scaleX = kmScale
                        scaleY = kmScale
                    }
                )
                Text(
                    text = "KILOMETERS",
                    color = palette.textSecondary,
                    fontFamily = SpaceGroteskFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.2.sp
                )
            } else {
                // All-In-One: 3 clean stats together (KM, PACE, KCAL)
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = String.format(Locale.ENGLISH, "%.2f", active.distanceKm),
                            color = if (isRunning) palette.accent else palette.textPrimary,
                            fontFamily = SpaceGroteskFont,
                            fontSize = 68.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-2.8).sp
                        )
                        Text("KILOMETERS", color = palette.textMuted, fontFamily = SpaceGroteskFont, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.4.sp)
                        Spacer(Modifier.height(16.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.divider))
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(formatPace(active.currentPaceSecPerKm), color = palette.textPrimary, fontFamily = SpaceGroteskFont, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Text("PACE /KM", color = palette.textMuted, fontFamily = NoirFont, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${active.caloriesKcal}", color = palette.accent, fontFamily = SpaceGroteskFont, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Text("CALORIES", color = palette.textMuted, fontFamily = NoirFont, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // ── Selected Map / Running Animation Card (12 styles!) ──
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (state.layoutMode == RunLayoutMode.FOCUS) 210.dp else 175.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                RunVisualSurface(
                    style = state.visualStyle,
                    routePoints = active.routePoints,
                    isRunning = isRunning,
                    accent = runAccent,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Smooth Spring Controls
        AnimatedContent(
            targetState = isRunning,
            transitionSpec = {
                (fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.72f), initialScale = 0.85f)) togetherWith
                    (fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.85f))
            },
            label = "runControlsTransition",
            modifier = Modifier.padding(bottom = 18.dp)
        ) { running ->
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                if (running) {
                    SpringCircleButton(
                        size = 86.dp,
                        fillBrush = Brush.radialGradient(listOf(runAccent, runAccent.copy(alpha = 0.84f))),
                        borderColor = Color.White.copy(alpha = 0.35f),
                        onClick = onPause
                    ) {
                        Icon(Icons.Rounded.Pause, "Pause", tint = onRunAccent, modifier = Modifier.size(38.dp))
                    }
                } else {
                    SpringCircleButton(
                        size = 78.dp,
                        fillBrush = Brush.radialGradient(listOf(palette.accent, palette.accentSoft)),
                        borderColor = Color.White.copy(alpha = 0.35f),
                        onClick = onResume
                    ) {
                        Icon(Icons.Rounded.PlayArrow, "Resume", tint = palette.onAccent, modifier = Modifier.size(36.dp))
                    }
                    Spacer(Modifier.width(30.dp))
                    SpringCircleButton(
                        size = 78.dp,
                        fillBrush = Brush.radialGradient(listOf(palette.error, palette.error.copy(alpha = 0.82f))),
                        borderColor = Color.White.copy(alpha = 0.25f),
                        onClick = onFinishRequest
                    ) {
                        Icon(Icons.Rounded.Stop, "Save Run", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SpringCircleButton(
    size: Dp,
    fillBrush: Brush,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "springCircleScale"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(fillBrush)
            .border(1.5.dp, borderColor, CircleShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun RunHistoryCard(
    run: RunSession,
    accent: Color,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val zone = NoirTheme.clockRegion.resolveZone()
    val dateStr = remember(run.startedAtMillis, zone) {
        Instant.ofEpochMilli(run.startedAtMillis).atZone(zone).format(RUN_DATE_FMT)
    }
    GlassCard(
        modifier = modifier.clickable(onClick = onClick),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (run.routePoints.size >= 2) Color(0xFF0A0D12) else accent.copy(alpha = 0.14f))
                    .border(0.8.dp, if (run.routePoints.size >= 2) accent.copy(alpha = 0.30f) else Color.Transparent, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (run.routePoints.size >= 2) {
                    StravaRealRouteShape(
                        routePoints = run.routePoints,
                        accent = accent,
                        strokeDp = 2.0f,
                        showEndpoints = false,
                        modifier = Modifier.fillMaxSize().padding(3.dp)
                    )
                } else {
                    Icon(Icons.AutoMirrored.Outlined.DirectionsRun, null, tint = accent, modifier = Modifier.size(21.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = run.note.ifBlank { String.format(Locale.ENGLISH, "%.2f km", run.distanceKm) },
                    color = palette.textPrimary,
                    fontFamily = NoirFont,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${String.format(Locale.ENGLISH, "%.2f km", run.distanceKm)}  ·  ${formatPace(run.avgPaceSecPerKm)}  ·  ${run.caloriesKcal} kcal  ·  $dateStr",
                    color = palette.textMuted,
                    fontFamily = NoirFont,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.DeleteOutline, "Delete", tint = palette.textMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun RunnerProfileDialog(
    initial: RunnerProfile,
    accent: Color,
    isFirstTime: Boolean,
    onDismiss: () -> Unit,
    onSave: (RunnerProfile) -> Unit
) {
    val palette = NoirTheme.palette
    var name by remember(initial) { mutableStateOf(initial.name) }
    var ageText by remember(initial) { mutableStateOf(initial.age.toString()) }
    var heightText by remember(initial) { mutableStateOf(initial.heightCm.toString()) }
    var weightText by remember(initial) { mutableStateOf(initial.weightKg.toInt().toString()) }
    var gender by remember(initial) { mutableStateOf(initial.gender) }

    val parsedAge = ageText.toIntOrNull()?.coerceIn(10, 100) ?: initial.age
    val parsedHeight = heightText.toIntOrNull()?.coerceIn(100, 230) ?: initial.heightCm
    val parsedWeight = weightText.toFloatOrNull()?.coerceIn(25f, 220f) ?: initial.weightKg
    val previewProfile = RunnerProfile(
        name = name.trim(),
        age = parsedAge,
        gender = gender,
        heightCm = parsedHeight,
        weightKg = parsedWeight,
        isConfigured = true
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accent,
        unfocusedBorderColor = palette.borderSubtle,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        cursorColor = accent
    )

    GlassDialog(
        onDismissRequest = onDismiss,
        title = if (isFirstTime) "Your Athlete Profile" else "Athlete Profile",
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Saved locally on this device. Edit anytime from your Profile button.",
                    color = palette.textSecondary,
                    fontFamily = NoirFont,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32) },
                    label = { Text("Name", color = palette.textMuted, fontFamily = NoirFont) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = fieldColors
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { v -> ageText = v.filter { it.isDigit() }.take(3) },
                        label = { Text("Age", color = palette.textMuted, fontFamily = NoirFont) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { v -> weightText = v.filter { it.isDigit() || it == '.' }.take(5) },
                        label = { Text("Weight (kg)", color = palette.textMuted, fontFamily = NoirFont) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        colors = fieldColors
                    )
                }
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { v -> heightText = v.filter { it.isDigit() }.take(3) },
                    label = { Text("Height (cm)", color = palette.textMuted, fontFamily = NoirFont) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = fieldColors
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(RunnerGender.MALE, RunnerGender.FEMALE).forEach { g ->
                        val selected = gender == g
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (selected) accent else palette.glassFill)
                                .border(1.dp, if (selected) accent else palette.borderSubtle, RoundedCornerShape(11.dp))
                                .clickable { gender = g }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = g.displayName,
                                color = if (selected) Color.White else palette.textSecondary,
                                fontFamily = NoirFont,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        actions = {
            TextButton(onClick = onDismiss) {
                Text(if (isFirstTime) "Later" else "Cancel", color = palette.textMuted, fontFamily = NoirFont)
            }
            GlassButton(
                text = "Save",
                onClick = { onSave(previewProfile) }
            )
        }
    )
}

@Composable
private fun RunMiniStat(label: String, value: String, color: Color) {
    val palette = NoirTheme.palette
    Column {
        Text(label, color = palette.textMuted, fontFamily = NoirFont, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, color = color, fontFamily = SpaceGroteskFont, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}
