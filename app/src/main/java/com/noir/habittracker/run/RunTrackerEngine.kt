package com.noir.habittracker.run

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.noir.habittracker.domain.model.KmSplit
import com.noir.habittracker.domain.model.RoutePoint
import com.noir.habittracker.domain.model.RunMode
import com.noir.habittracker.domain.model.RunSession
import com.noir.habittracker.domain.model.RunTimerOnStop
import com.noir.habittracker.domain.model.RunnerProfile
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
import kotlin.math.roundToInt

enum class ActiveRunStatus {
    IDLE,
    RUNNING,
    PAUSED
}

data class ActiveRunSnapshot(
    val status: ActiveRunStatus = ActiveRunStatus.IDLE,
    val activityMode: RunMode = RunMode.OUTDOOR,
    val startedAtMillis: Long = 0L,
    val durationSeconds: Long = 0L,
    val movingDurationSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val currentSpeedMps: Float = 0f,
    val currentPaceWindowSecPerKm: Int = 0,
    val elevationGainMeters: Double = 0.0,
    val usingBarometer: Boolean = false,
    val hardwareSteps: Int = 0,
    val usingHardwareSteps: Boolean = false,
    val pdrBridgedMeters: Double = 0.0,
    val autoPaused: Boolean = false,
    val splits: List<KmSplit> = emptyList(),
    val routePoints: List<RoutePoint> = emptyList(),
    val gpsActive: Boolean = false,
    val gpsAccuracyMeters: Float = 0f,
    val gpsStatusText: String = "Ready",
    val activeProfile: RunnerProfile = RunnerProfile()
) {
    val distanceKm: Double get() = distanceMeters / 1000.0

    /**
     * Self-calibrated stride length measured directly from actual GPS distance ÷ hardware steps
     * (zero guessing from name, age, height, or gender). Uses neutral fallback only until 25 steps lock.
     */
    val measuredStrideMeters: Double
        get() = if (usingHardwareSteps && hardwareSteps >= 25 && distanceMeters >= 15.0) {
            (distanceMeters / hardwareSteps.toDouble()).coerceIn(0.45, 1.45)
        } else {
            if (activityMode == RunMode.INDOOR) 0.78 else 1.00
        }

    val estimatedSteps: Int
        get() = if (usingHardwareSteps && hardwareSteps > 0) {
            hardwareSteps
        } else {
            val fallbackStride = if (activityMode == RunMode.INDOOR) 0.78 else 1.00
            (distanceMeters / fallbackStride).roundToInt()
        }

    val gradeAdjustedPaceSecPerKm: Int
        get() = StravaGpsMath.computeGradeAdjustedPaceSecPerKm(
            distanceMeters = distanceMeters,
            movingSeconds = movingDurationSeconds.takeIf { it > 0L } ?: durationSeconds,
            elevationGainMeters = elevationGainMeters
        )

    val caloriesKcal: Int
        get() = StravaGpsMath.computeCaloriesKcal(
            distanceMeters = distanceMeters,
            movingSeconds = movingDurationSeconds.coerceAtLeast(durationSeconds),
            mode = activityMode,
            profile = activeProfile,
            elevationGainMeters = elevationGainMeters
        )

    val avgPaceSecPerKm: Int
        get() {
            if (distanceMeters < 20.0) return 0
            val sec = movingDurationSeconds.takeIf { it > 0L } ?: durationSeconds
            val pace = (sec / distanceKm).roundToInt()
            return if (pace in 120..3600) pace else 0
        }

    val currentPaceSecPerKm: Int
        get() = when {
            autoPaused -> 0
            currentPaceWindowSecPerKm in 120..2400 -> currentPaceWindowSecPerKm
            currentSpeedMps >= 0.45f -> (1000f / currentSpeedMps).roundToInt().coerceIn(120, 2400)
            else -> avgPaceSecPerKm
        }

    val isActive: Boolean get() = status != ActiveRunStatus.IDLE
}

/**
 * Offline Pro-Grade Run/Walk Tracking Engine (zero INTERNET permission):
 * - WGS-84 Vincenty geodesic distance + Adaptive 2D Kalman filter + Multipath spike guard
 * - Hardware Barometer (`Sensor.TYPE_PRESSURE`) elevation fusion with tight 1.0 m hysteresis (GPS fallback)
 * - Hardware Step Counter (`Sensor.TYPE_STEP_COUNTER`) + PDR tunnel/weak-GPS step bridging
 * - Personalized stride length & ACSM calorie calculation from [RunnerProfile]
 * - Automatic 1 km splits & lock-screen safe [RunTrackingService]
 */
class RunTrackerEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val locationManager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val _snapshot = MutableStateFlow(ActiveRunSnapshot())
    val snapshot: StateFlow<ActiveRunSnapshot> = _snapshot.asStateFlow()

    private val processor = RunSignalProcessor(RunMode.OUTDOOR)

    private var timerJob: Job? = null
    private var runStartElapsedMs: Long = 0L
    private var accumulatedElapsedMs: Long = 0L
    private var accumulatedMovingMs: Long = 0L
    private var lastTickElapsedMs: Long = 0L
    private var lastGoodGpsElapsedMs: Long = 0L
    private var lastAutoPausedState: Boolean = false
    private var lastAutoPauseBuzzElapsedMs: Long = 0L
    private var timerOnStop: RunTimerOnStop = RunTimerOnStop.PAUSE
    private var listeningForGps = false
    private var listeningForSteps = false
    private var listeningForBaro = false
    private var stepCounterBaseline: Float? = null
    private var lastStepTotal: Int = 0
    private var stepsBeforePause: Int = 0
    private var lastNotifSec: Long = -1L

    // Barometer smoothing state (1.0m hysteresis)
    private var baroSmoothedAltM: Double? = null
    private var baroRefAltM: Double? = null

    // 1 km split tracking
    private var nextSplitKm: Int = 1
    private var lastSplitElapsedSec: Long = 0L

    private val stepListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val totalSinceBoot = event?.values?.firstOrNull() ?: return
            if (_snapshot.value.status != ActiveRunStatus.RUNNING) return
            val base = stepCounterBaseline
            if (base == null) {
                stepCounterBaseline = totalSinceBoot
                lastStepTotal = stepsBeforePause
                return
            }
            val currentSteps = stepsBeforePause + (totalSinceBoot - base).roundToInt().coerceAtLeast(0)
            val deltaSteps = (currentSteps - lastStepTotal).coerceAtLeast(0)
            lastStepTotal = currentSteps

            // Pedestrian Dead-Reckoning (PDR) bridge when GPS signal drops >3.5s (tunnels / bridges / heavy trees)
            val nowElapsed = SystemClock.elapsedRealtime()
            val gpsGapMs = nowElapsed - lastGoodGpsElapsedMs
            val snap = _snapshot.value
            val shouldBridge = deltaSteps in 1..6 && lastGoodGpsElapsedMs > 0L && gpsGapMs > 3_500L
            var bridgedMeters = 0.0
            if (shouldBridge) {
                // Uses real GPS-calibrated stride length (never guessed from age/gender/height!)
                bridgedMeters = deltaSteps * snap.measuredStrideMeters
                processor.registerExternalStepBridge(nowElapsed, bridgedMeters)
            }

            _snapshot.update { cur ->
                val newDist = cur.distanceMeters + bridgedMeters
                val (updatedSplits, nextK, lastS) = checkKmSplit(cur.splits, newDist, cur.movingDurationSeconds.coerceAtLeast(cur.durationSeconds))
                nextSplitKm = nextK
                lastSplitElapsedSec = lastS
                cur.copy(
                    hardwareSteps = currentSteps,
                    usingHardwareSteps = true,
                    distanceMeters = newDist,
                    pdrBridgedMeters = cur.pdrBridgedMeters + bridgedMeters,
                    splits = updatedSplits
                )
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val baroListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val hpa = event?.values?.firstOrNull()?.toDouble() ?: return
            if (_snapshot.value.status != ActiveRunStatus.RUNNING) return
            val rawAlt = StravaGpsMath.pressureHpaToAltitudeMeters(hpa)
            val prev = baroSmoothedAltM
            val ema = if (prev == null) rawAlt else (prev * 0.85 + rawAlt * 0.15)
            baroSmoothedAltM = ema
            val ref = baroRefAltM
            var gain = 0.0
            if (ref == null) {
                baroRefAltM = ema
            } else if (ema - ref >= 1.0) {
                gain = ema - ref
                baroRefAltM = ema
            } else if (ref - ema >= 1.0) {
                baroRefAltM = ema
            }
            _snapshot.update {
                it.copy(
                    usingBarometer = true,
                    elevationGainMeters = it.elevationGainMeters + gain
                )
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (_snapshot.value.status != ActiveRunStatus.RUNNING) return

            val fixElapsedMs = location.elapsedRealtimeNanos / 1_000_000L
            val fixAgeMs = SystemClock.elapsedRealtime() - fixElapsedMs
            if (fixAgeMs > 5_000L) return

            val accuracy = if (location.hasAccuracy()) location.accuracy else 20f
            val output = processor.onSample(
                GpsSampleInput(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracyMeters = accuracy,
                    speedMps = if (location.hasSpeed()) location.speed else null,
                    altitudeMeters = if (location.hasAltitude()) location.altitude else null,
                    elapsedRealtimeMs = fixElapsedMs
                )
            )

            if (!output.weakSignal) {
                lastGoodGpsElapsedMs = fixElapsedMs
            }

            _snapshot.update { current ->
                val updatedPoints = if (output.shouldAppendRoutePoint && output.filteredPoint != null) {
                    current.routePoints + output.filteredPoint
                } else {
                    current.routePoints
                }
                val newDist = current.distanceMeters + output.addedDistanceMeters
                val (updatedSplits, nextK, lastS) = checkKmSplit(
                    current.splits,
                    newDist,
                    current.movingDurationSeconds.coerceAtLeast(current.durationSeconds)
                )
                nextSplitKm = nextK
                lastSplitElapsedSec = lastS

                val statusLabel = when {
                    output.autoPaused -> "AUTO-PAUSED"
                    output.weakSignal -> "Weak GPS ±${output.accuracyMeters.roundToInt()}m"
                    else -> "GPS ±${output.accuracyMeters.roundToInt()}m"
                }
                // Prefer hardware barometer elevation when available!
                val elevDelta = if (current.usingBarometer) 0.0 else output.elevationGainAddedMeters
                current.copy(
                    distanceMeters = newDist,
                    elevationGainMeters = current.elevationGainMeters + elevDelta,
                    currentSpeedMps = output.smoothedSpeedMps,
                    currentPaceWindowSecPerKm = output.currentPaceSecPerKm,
                    autoPaused = output.autoPaused,
                    splits = updatedSplits,
                    routePoints = updatedPoints,
                    gpsActive = !output.weakSignal,
                    gpsAccuracyMeters = output.accuracyMeters,
                    gpsStatusText = statusLabel
                )
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) {
            if (provider == LocationManager.GPS_PROVIDER) {
                vibrateWarning()
                _snapshot.update { it.copy(gpsActive = false, gpsStatusText = "GPS Off") }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerVibration(timingsMs: LongArray, amplitudes: IntArray? = null) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator == null || !vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (amplitudes != null && vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timingsMs, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timingsMs, -1)
                }
                vibrator.vibrate(effect)
            } else {
                vibrator.vibrate(timingsMs, -1)
            }
        }
    }

    private fun vibratePauseDouble() {
        // Crisp unmistakable double-pulse when pausing manually
        triggerVibration(longArrayOf(0L, 90L, 70L, 90L), intArrayOf(0, 220, 0, 220))
    }

    private fun vibrateAutoPause() {
        // Distinct short buzz when auto-pause triggers
        triggerVibration(longArrayOf(0L, 75L), intArrayOf(0, 200))
    }

    private fun vibrateResume() {
        // Crisp quick confirmation buzz on resume / auto-resume
        triggerVibration(longArrayOf(0L, 60L), intArrayOf(0, 180))
    }

    private fun vibrateWarning() {
        triggerVibration(longArrayOf(0L, 120L, 60L, 120L), intArrayOf(0, 255, 0, 255))
    }

    private fun checkKmSplit(
        existing: List<KmSplit>,
        distanceMeters: Double,
        elapsedMovingSec: Long
    ): Triple<List<KmSplit>, Int, Long> {
        var splits = existing
        var targetKm = nextSplitKm
        var prevSec = lastSplitElapsedSec
        while (distanceMeters >= targetKm * 1000.0) {
            val splitDuration = (elapsedMovingSec - prevSec).coerceAtLeast(1L)
            splits = splits + KmSplit(kmNumber = targetKm, splitSeconds = splitDuration)
            prevSec = elapsedMovingSec
            targetKm += 1
        }
        return Triple(splits, targetKm, prevSec)
    }

    /**
     * Strict hardware GPS check: returns true ONLY when real GPS_PROVIDER is enabled
     * (prevents starting a workout with location OFF or Network-only battery-saving mode).
     */
    fun isDeviceLocationEnabled(): Boolean {
        val lm = locationManager ?: return false
        return runCatching {
            val locationOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm.isLocationEnabled
            } else {
                true
            }
            locationOn && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
    }

    fun setIdleActivityMode(mode: RunMode) {
        if (_snapshot.value.status != ActiveRunStatus.IDLE) return
        _snapshot.update { it.copy(activityMode = mode) }
    }

    fun updateProfile(profile: RunnerProfile) {
        _snapshot.update { it.copy(activeProfile = profile) }
    }

    fun updateTimerOnStop(mode: RunTimerOnStop) {
        timerOnStop = mode
    }

    fun togglePauseResumeFromNotification() {
        when (_snapshot.value.status) {
            ActiveRunStatus.RUNNING -> pause()
            ActiveRunStatus.PAUSED -> {
                val hasPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                resume(hasPerm)
            }
            ActiveRunStatus.IDLE -> Unit
        }
    }

    fun start(
        hasLocationPermission: Boolean,
        mode: RunMode = _snapshot.value.activityMode,
        profile: RunnerProfile = _snapshot.value.activeProfile
    ): Boolean {
        if (_snapshot.value.status != ActiveRunStatus.IDLE) return false
        // Hard engine-level lock: NEVER start the Run/Walk timer unless permission & real GPS are ON!
        if (!hasLocationPermission || !isDeviceLocationEnabled()) {
            vibrateWarning()
            return false
        }
        val nowElapsed = SystemClock.elapsedRealtime()
        runStartElapsedMs = nowElapsed
        accumulatedElapsedMs = 0L
        accumulatedMovingMs = 0L
        lastTickElapsedMs = nowElapsed
        lastGoodGpsElapsedMs = 0L
        lastAutoPausedState = false
        lastAutoPauseBuzzElapsedMs = 0L
        stepCounterBaseline = null
        lastStepTotal = 0
        stepsBeforePause = 0
        baroSmoothedAltM = null
        baroRefAltM = null
        nextSplitKm = 1
        lastSplitElapsedSec = 0L
        lastNotifSec = -1L
        processor.reset(mode)

        _snapshot.value = ActiveRunSnapshot(
            status = ActiveRunStatus.RUNNING,
            activityMode = mode,
            startedAtMillis = System.currentTimeMillis(),
            activeProfile = profile,
            gpsActive = false,
            gpsStatusText = "Acquiring GPS…"
        )

        vibrateResume()
        RunTrackingService.start(
            context = context,
            title = if (mode == RunMode.INDOOR) "NOIR Walk" else "NOIR Run",
            text = "Acquiring GPS…"
        )
        startTimer()
        startLocationUpdates()
        startStepSensor()
        startBarometerSensor()
        return true
    }

    fun pause() {
        if (_snapshot.value.status != ActiveRunStatus.RUNNING) return
        stepsBeforePause = _snapshot.value.hardwareSteps
        stepCounterBaseline = null
        // Keep timerJob RUNNING so elapsed time continues uninterrupted while paused!
        stopLocationUpdates()
        stopStepSensor()
        stopBarometerSensor()
        vibratePauseDouble()
        lastAutoPausedState = false
        val elapsedSec = (
            if (timerOnStop == RunTimerOnStop.PAUSE) accumulatedElapsedMs
            else (SystemClock.elapsedRealtime() - runStartElapsedMs).coerceAtLeast(0L)
        ) / 1000L
        _snapshot.update {
            it.copy(
                status = ActiveRunStatus.PAUSED,
                durationSeconds = elapsedSec,
                movingDurationSeconds = accumulatedMovingMs / 1000L,
                currentSpeedMps = 0f,
                currentPaceWindowSecPerKm = 0,
                autoPaused = false,
                gpsActive = false,
                gpsStatusText = "PAUSED"
            )
        }
        RunTrackingService.update(
            context,
            if (_snapshot.value.activityMode == RunMode.INDOOR) "NOIR Walk · Paused" else "NOIR Run · Paused",
            String.format(Locale.ENGLISH, "%.2f km  ·  %s", _snapshot.value.distanceKm, formatDuration(elapsedSec)),
            isPaused = true
        )
    }

    fun resume(hasLocationPermission: Boolean): Boolean {
        if (_snapshot.value.status != ActiveRunStatus.PAUSED) return false
        if (!hasLocationPermission || !isDeviceLocationEnabled()) {
            vibrateWarning()
            return false
        }
        val nowElapsed = SystemClock.elapsedRealtime()
        lastTickElapsedMs = nowElapsed
        lastGoodGpsElapsedMs = 0L
        lastAutoPausedState = false
        stepCounterBaseline = null
        baroSmoothedAltM = null
        baroRefAltM = null
        processor.reset(_snapshot.value.activityMode)
        vibrateResume()
        _snapshot.update {
            it.copy(
                status = ActiveRunStatus.RUNNING,
                autoPaused = false,
                gpsStatusText = "Acquiring GPS…"
            )
        }
        startTimer()
        startLocationUpdates()
        startStepSensor()
        startBarometerSensor()
        return true
    }

    fun finishAndBuildSession(note: String = ""): Pair<RunSession, List<KmSplit>>? {
        val current = _snapshot.value
        if (current.status == ActiveRunStatus.IDLE) return null
        val totalMs = if (timerOnStop == RunTimerOnStop.PAUSE) {
            accumulatedElapsedMs
        } else {
            (SystemClock.elapsedRealtime() - runStartElapsedMs).coerceAtLeast(0L)
        }
        timerJob?.cancel()
        stopLocationUpdates()
        stopStepSensor()
        stopBarometerSensor()
        RunTrackingService.stop(context)
        runStartElapsedMs = 0L
        accumulatedElapsedMs = 0L
        accumulatedMovingMs = 0L
        lastAutoPausedState = false
        lastAutoPauseBuzzElapsedMs = 0L
        stepCounterBaseline = null
        stepsBeforePause = 0
        lastStepTotal = 0
        lastNotifSec = -1L

        val durationSec = (totalMs / 1000L).coerceAtLeast(1L)
        val finalSnapshot = current.copy(durationSeconds = durationSec)
        val cleanRoute = StravaGpsMath.simplifyRoute(finalSnapshot.routePoints, epsilonMeters = 2.0)
        val session = RunSession(
            mode = finalSnapshot.activityMode,
            startedAtMillis = finalSnapshot.startedAtMillis,
            durationSeconds = durationSec,
            distanceMeters = finalSnapshot.distanceMeters,
            caloriesKcal = finalSnapshot.caloriesKcal,
            steps = finalSnapshot.estimatedSteps,
            avgPaceSecPerKm = finalSnapshot.avgPaceSecPerKm,
            routePoints = cleanRoute,
            note = note.trim()
        )
        val recordedSplits = finalSnapshot.splits
        _snapshot.value = ActiveRunSnapshot(
            activityMode = finalSnapshot.activityMode,
            activeProfile = finalSnapshot.activeProfile
        )
        return session to recordedSplits
    }

    fun discard() {
        val prevMode = _snapshot.value.activityMode
        val prevProfile = _snapshot.value.activeProfile
        timerJob?.cancel()
        stopLocationUpdates()
        stopStepSensor()
        stopBarometerSensor()
        RunTrackingService.stop(context)
        runStartElapsedMs = 0L
        accumulatedMovingMs = 0L
        lastAutoPausedState = false
        stepCounterBaseline = null
        stepsBeforePause = 0
        lastStepTotal = 0
        lastNotifSec = -1L
        _snapshot.value = ActiveRunSnapshot(activityMode = prevMode, activeProfile = prevProfile)
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (_snapshot.value.status != ActiveRunStatus.IDLE) {
                val nowElapsed = SystemClock.elapsedRealtime()
                val stepMs = (nowElapsed - lastTickElapsedMs).coerceAtLeast(0L)
                lastTickElapsedMs = nowElapsed
                val elapsedMs = (nowElapsed - runStartElapsedMs).coerceAtLeast(0L)
                val status = _snapshot.value.status
                val autoPaused = if (status == ActiveRunStatus.RUNNING) {
                    processor.checkAutoPause(nowElapsed)
                } else {
                    false
                }

                // Nike-smooth Auto-Pause buzz with >= 10s cooldown so strolling never spams vibrations!
                if (status == ActiveRunStatus.RUNNING && autoPaused != lastAutoPausedState) {
                    lastAutoPausedState = autoPaused
                    if (nowElapsed - lastAutoPauseBuzzElapsedMs >= 10_000L) {
                        lastAutoPauseBuzzElapsedMs = nowElapsed
                        if (autoPaused) vibrateAutoPause() else vibrateResume()
                    }
                }

                // Respect user's Timer on Stop setting (default = PAUSE)
                if (status == ActiveRunStatus.RUNNING && !autoPaused) {
                    accumulatedMovingMs += stepMs
                    accumulatedElapsedMs += stepMs
                } else if (timerOnStop == RunTimerOnStop.CONTINUE) {
                    accumulatedElapsedMs += stepMs
                }

                val durSec = (
                    if (timerOnStop == RunTimerOnStop.PAUSE) accumulatedElapsedMs
                    else elapsedMs
                ) / 1000L
                val movSec = accumulatedMovingMs / 1000L
                _snapshot.update { cur ->
                    cur.copy(
                        durationSeconds = durSec,
                        movingDurationSeconds = movSec,
                        autoPaused = autoPaused,
                        gpsStatusText = when {
                            status == ActiveRunStatus.PAUSED -> "PAUSED"
                            autoPaused -> "AUTO-PAUSED"
                            else -> cur.gpsStatusText
                        }
                    )
                }
                if (durSec != lastNotifSec && durSec % 3L == 0L) {
                    lastNotifSec = durSec
                    val snap = _snapshot.value
                    val label = if (snap.activityMode == RunMode.INDOOR) "NOIR Walk" else "NOIR Run"
                    val stateTag = when {
                        status == ActiveRunStatus.PAUSED -> " · Paused"
                        autoPaused -> " · Auto-Paused"
                        else -> ""
                    }
                    RunTrackingService.update(
                        context,
                        "$label$stateTag",
                        String.format(Locale.ENGLISH, "%.2f km  ·  %s  ·  %s", snap.distanceKm, formatPace(snap.currentPaceSecPerKm), formatDuration(durSec)),
                        isPaused = status == ActiveRunStatus.PAUSED || autoPaused
                    )
                }
                delay(500L)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val lm = locationManager ?: return
        if (listeningForGps) return
        var registered = false
        runCatching {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1_000L,
                    0.5f,
                    locationListener,
                    Looper.getMainLooper()
                )
                registered = true
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2_000L,
                    2.0f,
                    locationListener,
                    Looper.getMainLooper()
                )
                registered = true
            }
        }
        listeningForGps = registered
        if (!registered) {
            _snapshot.update { it.copy(gpsActive = false, gpsStatusText = "Enable GPS") }
        }
    }

    private fun stopLocationUpdates() {
        if (!listeningForGps) return
        runCatching { locationManager?.removeUpdates(locationListener) }
        listeningForGps = false
    }

    private fun startStepSensor() {
        if (listeningForSteps) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val sm = sensorManager ?: return
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return
        runCatching {
            listeningForSteps = sm.registerListener(stepListener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    private fun stopStepSensor() {
        if (!listeningForSteps) return
        runCatching { sensorManager?.unregisterListener(stepListener) }
        listeningForSteps = false
    }

    private fun startBarometerSensor() {
        if (listeningForBaro) return
        val sm = sensorManager ?: return
        val sensor = sm.getDefaultSensor(Sensor.TYPE_PRESSURE) ?: return
        runCatching {
            listeningForBaro = sm.registerListener(baroListener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    private fun stopBarometerSensor() {
        if (!listeningForBaro) return
        runCatching { sensorManager?.unregisterListener(baroListener) }
        listeningForBaro = false
    }
}

fun formatDuration(totalSeconds: Long): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return if (hrs > 0) "%d:%02d:%02d".format(hrs, mins, secs) else "%02d:%02d".format(mins, secs)
}

fun formatPace(secPerKm: Int): String {
    if (secPerKm <= 0 || secPerKm > 3600) return "--'--\""
    val m = secPerKm / 60
    val s = secPerKm % 60
    return "%d'%02d\"".format(m, s)
}
