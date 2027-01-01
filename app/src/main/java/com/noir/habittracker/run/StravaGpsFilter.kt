package com.noir.habittracker.run

import com.noir.habittracker.domain.model.RoutePoint
import com.noir.habittracker.domain.model.RunMode
import com.noir.habittracker.domain.model.RunnerGender
import com.noir.habittracker.domain.model.RunnerProfile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure Kotlin Pro-Grade Geodesic, Kalman, Multipath & Metabolic Engine (100% offline & JVM unit-testable).
 *
 * Implements:
 * 1. WGS-84 Vincenty Ellipsoid distance (sub-millimeter geodesic accuracy) with Haversine fallback
 * 2. Adaptive speed-aware 2D Kalman filter (ultra-tight when stationary, lag-free when sprinting)
 * 3. Urban-canyon multipath bounce rejection (detects sudden sharp spike-and-return glitches)
 * 4. Doppler + displacement speed fusion & 2-sample motion confirmation
 * 5. 15-second rolling moving pace window + automatic pause detection
 * 6. Barometric pressure -> altitude conversion with tight EMA hysteresis (GPS fallback)
 * 7. Personalized ACSM / Compendium calorie model using real weight, age, gender & speed
 */
object StravaGpsMath {
    private const val EARTH_RADIUS_METERS = 6_371_008.8

    // WGS-84 ellipsoid constants
    private const val WGS84_A = 6_378_137.0
    private const val WGS84_F = 1.0 / 298.257223563
    private const val WGS84_B = WGS84_A * (1.0 - WGS84_F)

    /**
     * Sub-millimeter WGS-84 Vincenty geodesic distance with safe Haversine fallback.
     */
    fun geodesicDistanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        if (lat1 == lat2 && lng1 == lng2) return 0.0
        val phi1 = lat1 * PI / 180.0
        val phi2 = lat2 * PI / 180.0
        val u1 = atan((1.0 - WGS84_F) * tan(phi1))
        val u2 = atan((1.0 - WGS84_F) * tan(phi2))
        val l = (lng2 - lng1) * PI / 180.0
        val sinU1 = sin(u1)
        val cosU1 = cos(u1)
        val sinU2 = sin(u2)
        val cosU2 = cos(u2)

        var lambda = l
        var lambdaPrev: Double
        var iter = 0
        var sinSigma: Double
        var cosSigma: Double
        var sigma: Double
        var sinAlpha: Double
        var cosSqAlpha: Double
        var cos2SigmaM: Double

        do {
            val sinLambda = sin(lambda)
            val cosLambda = cos(lambda)
            val t1 = cosU2 * sinLambda
            val t2 = cosU1 * sinU2 - sinU1 * cosU2 * cosLambda
            sinSigma = sqrt(t1 * t1 + t2 * t2)
            if (sinSigma == 0.0) return 0.0
            cosSigma = sinU1 * sinU2 + cosU1 * cosU2 * cosLambda
            sigma = atan2(sinSigma, cosSigma)
            sinAlpha = cosU1 * cosU2 * sinLambda / sinSigma
            cosSqAlpha = 1.0 - sinAlpha * sinAlpha
            cos2SigmaM = if (cosSqAlpha == 0.0) 0.0 else cosSigma - 2.0 * sinU1 * sinU2 / cosSqAlpha
            val c = WGS84_F / 16.0 * cosSqAlpha * (4.0 + WGS84_F * (4.0 - 3.0 * cosSqAlpha))
            lambdaPrev = lambda
            lambda = l + (1.0 - c) * WGS84_F * sinAlpha * (
                sigma + c * sinSigma * (cos2SigmaM + c * cosSigma * (-1.0 + 2.0 * cos2SigmaM * cos2SigmaM))
                )
            iter += 1
        } while (abs(lambda - lambdaPrev) > 1e-12 && iter < 40)

        if (iter >= 40) return haversineMeters(lat1, lng1, lat2, lng2)

        val uSq = cosSqAlpha * (WGS84_A * WGS84_A - WGS84_B * WGS84_B) / (WGS84_B * WGS84_B)
        val aCoeff = 1.0 + uSq / 16384.0 * (4096.0 + uSq * (-768.0 + uSq * (320.0 - 175.0 * uSq)))
        val bCoeff = uSq / 1024.0 * (256.0 + uSq * (-128.0 + uSq * (74.0 - 47.0 * uSq)))
        val deltaSigma = bCoeff * sinSigma * (
            cos2SigmaM + bCoeff / 4.0 * (
                cosSigma * (-1.0 + 2.0 * cos2SigmaM * cos2SigmaM) -
                    bCoeff / 6.0 * cos2SigmaM * (-3.0 + 4.0 * sinSigma * sinSigma) *
                    (-3.0 + 4.0 * cos2SigmaM * cos2SigmaM)
                )
            )
        return WGS84_B * aCoeff * (sigma - deltaSigma)
    }

    private fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = (lat2 - lat1) * PI / 180.0
        val dLng = (lng2 - lng1) * PI / 180.0
        val rLat1 = lat1 * PI / 180.0
        val rLat2 = lat2 * PI / 180.0
        val sinLat = sin(dLat / 2.0)
        val sinLng = sin(dLng / 2.0)
        val a = sinLat * sinLat + cos(rLat1) * cos(rLat2) * sinLng * sinLng
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_METERS * c
    }

    fun bearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val rLat1 = lat1 * PI / 180.0
        val rLat2 = lat2 * PI / 180.0
        val dLng = (lng2 - lng1) * PI / 180.0
        val y = sin(dLng) * cos(rLat2)
        val x = cos(rLat1) * sin(rLat2) - sin(rLat1) * cos(rLat2) * cos(dLng)
        return ((atan2(y, x) * 180.0 / PI) + 360.0) % 360.0
    }

    fun angleDiffDegrees(a: Double, b: Double): Double {
        val diff = abs(a - b) % 360.0
        return if (diff > 180.0) 360.0 - diff else diff
    }

    /**
     * Converts atmospheric pressure (hPa) to altitude (m) using the International Barometric Formula.
     */
    fun pressureHpaToAltitudeMeters(pressureHpa: Double, seaLevelHpa: Double = 1013.25): Double {
        if (pressureHpa <= 0.0) return 0.0
        return 44330.0 * (1.0 - (pressureHpa / seaLevelHpa).pow(0.190295))
    }

    /**
     * Physics-based calorie model using only real measured distance, moving speed,
     * elevation gain, activity mode & entered body weight (zero guessing from name/age/gender).
     */
    fun computeCaloriesKcal(
        distanceMeters: Double,
        movingSeconds: Long,
        mode: RunMode,
        bodyWeightKg: Double = 70.0,
        elevationGainMeters: Double = 0.0
    ): Int {
        if (distanceMeters <= 1.0) return 0
        val km = distanceMeters / 1000.0
        val weight = bodyWeightKg.coerceIn(25.0, 220.0)
        val avgSpeedMps = if (movingSeconds > 0L) distanceMeters / movingSeconds.toDouble() else 0.0

        val baseCostPerKgPerKm = when (mode) {
            RunMode.INDOOR -> when {
                avgSpeedMps < 1.0 -> 0.56
                avgSpeedMps < 1.45 -> 0.64
                avgSpeedMps < 1.85 -> 0.72
                else -> 0.80
            }
            RunMode.OUTDOOR -> when {
                avgSpeedMps < 2.2 -> 0.90
                avgSpeedMps < 3.0 -> 0.98
                avgSpeedMps < 3.8 -> 1.04
                else -> 1.09
            }
        }

        // Extra vertical climbing mechanical work (~0.012 kcal / kg / meter climbed)
        val climbKcal = elevationGainMeters.coerceAtLeast(0.0) * weight * 0.012
        return (km * weight * baseCostPerKgPerKm + climbKcal).roundToInt().coerceAtLeast(0)
    }

    fun computeCaloriesKcal(
        distanceMeters: Double,
        movingSeconds: Long,
        mode: RunMode,
        profile: RunnerProfile,
        elevationGainMeters: Double = 0.0
    ): Int = computeCaloriesKcal(
        distanceMeters = distanceMeters,
        movingSeconds = movingSeconds,
        mode = mode,
        bodyWeightKg = profile.weightKg.toDouble(),
        elevationGainMeters = elevationGainMeters
    )

    /**
     * Strava-style Grade Adjusted Pace (GAP): equivalent flat-ground pace accounting for net climb.
     */
    fun computeGradeAdjustedPaceSecPerKm(
        distanceMeters: Double,
        movingSeconds: Long,
        elevationGainMeters: Double
    ): Int {
        if (distanceMeters < 50.0 || movingSeconds <= 0L) return 0
        val flatPace = movingSeconds / (distanceMeters / 1000.0)
        // Average uphill grade adjustment (~4.5% faster equivalent flat pace per 1% avg climb)
        val avgGradePct = ((elevationGainMeters.coerceAtLeast(0.0) / distanceMeters) * 100.0).coerceAtMost(15.0)
        val equivalentFlatPace = flatPace / (1.0 + avgGradePct * 0.045)
        val secPerKm = equivalentFlatPace.roundToInt()
        return if (secPerKm in 120..3600) secPerKm else 0
    }

    /**
     * Ramer-Douglas-Peucker trajectory simplification executed locally on Finish
     * to strip redundant collinear GPS jitter while preserving every sharp corner.
     */
    fun simplifyRoute(points: List<RoutePoint>, epsilonMeters: Double = 2.0): List<RoutePoint> {
        if (points.size <= 2) return points
        var maxDist = 0.0
        var index = 0
        val start = points.first()
        val end = points.last()
        for (i in 1 until points.lastIndex) {
            val d = perpendicularDistanceMeters(points[i], start, end)
            if (d > maxDist) {
                maxDist = d
                index = i
            }
        }
        return if (maxDist > epsilonMeters) {
            val left = simplifyRoute(points.subList(0, index + 1), epsilonMeters)
            val right = simplifyRoute(points.subList(index, points.size), epsilonMeters)
            left.dropLast(1) + right
        } else {
            listOf(start, end)
        }
    }

    private fun perpendicularDistanceMeters(pt: RoutePoint, lineStart: RoutePoint, lineEnd: RoutePoint): Double {
        val avgLat = (lineStart.lat + lineEnd.lat) / 2.0
        val cosLat = cos(avgLat * PI / 180.0).coerceAtLeast(0.2)
        val metersPerDegLat = 111_132.92
        val metersPerDegLng = 111_319.49 * cosLat

        val x = (pt.lng - lineStart.lng) * metersPerDegLng
        val y = (pt.lat - lineStart.lat) * metersPerDegLat
        val dx = (lineEnd.lng - lineStart.lng) * metersPerDegLng
        val dy = (lineEnd.lat - lineStart.lat) * metersPerDegLat

        val magSq = dx * dx + dy * dy
        if (magSq < 1e-6) return sqrt(x * x + y * y)
        val t = ((x * dx + y * dy) / magSq).coerceIn(0.0, 1.0)
        val px = x - t * dx
        val py = y - t * dy
        return sqrt(px * px + py * py)
    }
}

/**
 * Adaptive speed-aware 2D accuracy-weighted Kalman filter.
 * Keeps variance tight while standing still (zero drift) and expands cleanly while running/sprinting (zero lag).
 */
class GpsKalmanFilter(
    private val baseProcessNoiseMps: Double
) {
    private var initialized = false
    private var lat = 0.0
    private var lng = 0.0
    private var varianceMetersSq = -1.0
    private var lastTimeMs = 0L

    val hasState: Boolean get() = initialized

    fun reset() {
        initialized = false
        varianceMetersSq = -1.0
        lastTimeMs = 0L
    }

    fun process(
        measuredLat: Double,
        measuredLng: Double,
        accuracyMeters: Float,
        timestampMs: Long,
        hintSpeedMps: Double? = null
    ): RoutePoint {
        val clampedAcc = accuracyMeters.toDouble().coerceIn(1.5, 50.0)
        val measVar = clampedAcc * clampedAcc

        if (!initialized) {
            lat = measuredLat
            lng = measuredLng
            varianceMetersSq = measVar
            lastTimeMs = timestampMs
            initialized = true
            return RoutePoint(lat, lng)
        }

        val dtMs = (timestampMs - lastTimeMs).coerceAtLeast(0L)
        if (dtMs > 0L) {
            val dtSec = (dtMs / 1000.0).coerceAtMost(30.0)
            // Dynamic Q: tight when stopped, responsive when moving quickly
            val dynamicQ = when {
                hintSpeedMps == null -> baseProcessNoiseMps
                hintSpeedMps < 0.45 -> 0.65
                hintSpeedMps < 1.8 -> 1.55
                hintSpeedMps < 3.6 -> 2.55
                else -> 3.60
            }
            varianceMetersSq = (varianceMetersSq + dtSec * dynamicQ * dynamicQ).coerceAtMost(900.0)
            lastTimeMs = timestampMs
        }

        val kalmanGain = varianceMetersSq / (varianceMetersSq + measVar)
        lat += kalmanGain * (measuredLat - lat)
        lng += kalmanGain * (measuredLng - lng)
        varianceMetersSq *= (1.0 - kalmanGain)
        return RoutePoint(lat, lng)
    }
}

data class GpsSampleInput(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val speedMps: Float?,
    val altitudeMeters: Double?,
    val elapsedRealtimeMs: Long
)

data class GpsProcessOutput(
    val accepted: Boolean,
    val weakSignal: Boolean,
    val addedDistanceMeters: Double,
    val elevationGainAddedMeters: Double,
    val currentPaceSecPerKm: Int,
    val smoothedSpeedMps: Float,
    val autoPaused: Boolean,
    val filteredPoint: RoutePoint?,
    val shouldAppendRoutePoint: Boolean,
    val accuracyMeters: Float
)

/**
 * Full Strava-grade+ signal processor:
 * - Vincenty WGS-84 ellipsoid distances
 * - Adaptive speed-aware 2D Kalman smoothing
 * - Urban-canyon multipath spike-and-return filter
 * - Two-sample motion confirmation & smart auto-pause
 * - 15-second rolling pace window
 * - GPS altitude EMA fallback (when device has no hardware barometer)
 */
class RunSignalProcessor(
    private var mode: RunMode = RunMode.OUTDOOR
) {
    private val maxAccuracyMeters: Float = 22f
    private val maxSpeedMps: Double get() = if (mode == RunMode.INDOOR) 4.2 else 12.5
    private val minMovingSpeedMps: Double get() = if (mode == RunMode.INDOOR) 0.45 else 0.70
    private val minDisplacementBase: Double get() = if (mode == RunMode.INDOOR) 1.8 else 2.2

    private var kalman = GpsKalmanFilter(if (mode == RunMode.INDOOR) 1.55 else 2.55)

    private var lastAcceptedPoint: RoutePoint? = null
    private var lastAcceptedTimeMs: Long = 0L
    private var lastAppendedPoint: RoutePoint? = null
    private var lastBearingDeg: Double? = null

    private var consecutiveMotionHits: Int = 0
    private var consecutiveIdleHits: Int = 0
    private var lastMovementTimeMs: Long = 0L
    private var cumulativeDistanceM: Double = 0.0
    private var pdrBridgedSinceLastGpsM: Double = 0.0
    private var autoPaused: Boolean = false

    // Tracks recent short segment to detect multipath "jump out then snap back" spikes
    private var prevSegmentBearingDeg: Double? = null
    private var prevSegmentDistM: Double = 0.0

    // Rolling 15-second window for smooth current pace
    private val paceWindow = ArrayDeque<Pair<Long, Double>>()

    // GPS altitude fallback EMA + 2.5m gain hysteresis
    private var smoothedAltitudeM: Double? = null
    private var refElevationM: Double? = null

    fun reset(newMode: RunMode = mode) {
        mode = newMode
        kalman = GpsKalmanFilter(if (newMode == RunMode.INDOOR) 1.55 else 2.55)
        lastAcceptedPoint = null
        lastAcceptedTimeMs = 0L
        lastAppendedPoint = null
        lastBearingDeg = null
        prevSegmentBearingDeg = null
        prevSegmentDistM = 0.0
        consecutiveMotionHits = 0
        consecutiveIdleHits = 0
        lastMovementTimeMs = 0L
        cumulativeDistanceM = 0.0
        pdrBridgedSinceLastGpsM = 0.0
        autoPaused = false
        paceWindow.clear()
        smoothedAltitudeM = null
        refElevationM = null
    }

    /**
     * Nike/Strava-smooth Auto-Pause: waits 5.0s (Walk) / 4.0s (Run) of genuine stillness
     * so normal strolling or brief pauses never spam false auto-pauses.
     */
    fun checkAutoPause(nowElapsedMs: Long): Boolean {
        if (lastMovementTimeMs <= 0L) return false
        val idleThresholdMs = if (mode == RunMode.INDOOR) 5_000L else 4_000L
        if ((nowElapsedMs - lastMovementTimeMs) >= idleThresholdMs && cumulativeDistanceM >= 5.0) {
            autoPaused = true
        }
        return autoPaused
    }

    /** Records PDR-bridged distance while GPS is temporarily weak (e.g. tunnel/bridge). */
    fun registerExternalStepBridge(nowElapsedMs: Long, bridgedMeters: Double) {
        if (bridgedMeters <= 0.0) return
        cumulativeDistanceM += bridgedMeters
        pdrBridgedSinceLastGpsM += bridgedMeters
        lastMovementTimeMs = nowElapsedMs
        autoPaused = false
        paceWindow.addLast(nowElapsedMs to cumulativeDistanceM)
        trimPaceWindow(nowMs = nowElapsedMs)
    }

    fun onSample(sample: GpsSampleInput): GpsProcessOutput {
        val acc = sample.accuracyMeters.coerceAtLeast(1f)
        val limit = if (lastAcceptedPoint == null) 30f else maxAccuracyMeters

        if (acc > limit) {
            return GpsProcessOutput(
                accepted = false,
                weakSignal = true,
                addedDistanceMeters = 0.0,
                elevationGainAddedMeters = 0.0,
                currentPaceSecPerKm = currentRollingPace(sample.elapsedRealtimeMs),
                smoothedSpeedMps = 0f,
                autoPaused = checkAutoPause(sample.elapsedRealtimeMs),
                filteredPoint = null,
                shouldAppendRoutePoint = false,
                accuracyMeters = acc
            )
        }

        val prevPt = lastAcceptedPoint
        if (prevPt == null) {
            val anchored = kalman.process(
                sample.latitude, sample.longitude, acc, sample.elapsedRealtimeMs,
                sample.speedMps?.toDouble()
            )
            lastAcceptedPoint = anchored
            lastAcceptedTimeMs = sample.elapsedRealtimeMs
            lastAppendedPoint = anchored
            lastMovementTimeMs = sample.elapsedRealtimeMs
            paceWindow.addLast(sample.elapsedRealtimeMs to 0.0)
            sample.altitudeMeters?.let {
                smoothedAltitudeM = it
                refElevationM = it
            }
            return GpsProcessOutput(
                accepted = true,
                weakSignal = false,
                addedDistanceMeters = 0.0,
                elevationGainAddedMeters = 0.0,
                currentPaceSecPerKm = 0,
                smoothedSpeedMps = sample.speedMps?.coerceAtLeast(0f) ?: 0f,
                autoPaused = false,
                filteredPoint = anchored,
                shouldAppendRoutePoint = true,
                accuracyMeters = acc
            )
        }

        val dtSec = (sample.elapsedRealtimeMs - lastAcceptedTimeMs) / 1000.0
        if (dtSec < 0.35) {
            return GpsProcessOutput(
                accepted = false,
                weakSignal = false,
                addedDistanceMeters = 0.0,
                elevationGainAddedMeters = 0.0,
                currentPaceSecPerKm = currentRollingPace(sample.elapsedRealtimeMs),
                smoothedSpeedMps = sample.speedMps?.coerceAtLeast(0f) ?: 0f,
                autoPaused = autoPaused,
                filteredPoint = null,
                shouldAppendRoutePoint = false,
                accuracyMeters = acc
            )
        }

        // Clean tunnel exit handoff: PDR steps already counted the blackout distance,
        // so re-anchor Kalman & lastAcceptedPoint cleanly with ZERO double-counting!
        if (pdrBridgedSinceLastGpsM > 0.0) {
            val reAnchored = kalman.process(
                sample.latitude, sample.longitude, acc, sample.elapsedRealtimeMs,
                sample.speedMps?.toDouble()
            )
            pdrBridgedSinceLastGpsM = 0.0
            lastAcceptedPoint = reAnchored
            lastAcceptedTimeMs = sample.elapsedRealtimeMs
            lastAppendedPoint = reAnchored
            lastMovementTimeMs = sample.elapsedRealtimeMs
            autoPaused = false
            return GpsProcessOutput(
                accepted = true,
                weakSignal = false,
                addedDistanceMeters = 0.0,
                elevationGainAddedMeters = 0.0,
                currentPaceSecPerKm = currentRollingPace(sample.elapsedRealtimeMs),
                smoothedSpeedMps = sample.speedMps?.coerceAtLeast(0f) ?: 0f,
                autoPaused = false,
                filteredPoint = reAnchored,
                shouldAppendRoutePoint = true,
                accuracyMeters = acc
            )
        }

        // Reject raw impossible teleport spikes before entering Kalman filter
        val rawDist = StravaGpsMath.geodesicDistanceMeters(
            prevPt.lat, prevPt.lng, sample.latitude, sample.longitude
        )
        val rawSpeed = rawDist / dtSec
        if (rawSpeed > maxSpeedMps && rawDist > 25.0) {
            return GpsProcessOutput(
                accepted = false,
                weakSignal = true,
                addedDistanceMeters = 0.0,
                elevationGainAddedMeters = 0.0,
                currentPaceSecPerKm = currentRollingPace(sample.elapsedRealtimeMs),
                smoothedSpeedMps = 0f,
                autoPaused = autoPaused,
                filteredPoint = null,
                shouldAppendRoutePoint = false,
                accuracyMeters = acc
            )
        }

        // Detect urban-canyon multipath snap-back (>155 deg sudden flip with bounce)
        val candidateBearing = StravaGpsMath.bearingDegrees(prevPt.lat, prevPt.lng, sample.latitude, sample.longitude)
        val prevBrg = prevSegmentBearingDeg
        if (prevBrg != null &&
            StravaGpsMath.angleDiffDegrees(prevBrg, candidateBearing) >= 155.0 &&
            rawDist >= 6.0 &&
            prevSegmentDistM >= 4.0 &&
            acc >= 10f &&
            (sample.speedMps ?: 0f) < 1.2f
        ) {
            return GpsProcessOutput(
                accepted = false,
                weakSignal = true,
                addedDistanceMeters = 0.0,
                elevationGainAddedMeters = 0.0,
                currentPaceSecPerKm = currentRollingPace(sample.elapsedRealtimeMs),
                smoothedSpeedMps = 0f,
                autoPaused = autoPaused,
                filteredPoint = null,
                shouldAppendRoutePoint = false,
                accuracyMeters = acc
            )
        }

        val smoothed = kalman.process(
            sample.latitude, sample.longitude, acc, sample.elapsedRealtimeMs,
            sample.speedMps?.toDouble()
        )
        val filteredDist = StravaGpsMath.geodesicDistanceMeters(
            prevPt.lat, prevPt.lng, smoothed.lat, smoothed.lng
        )
        val impliedSpeed = filteredDist / dtSec
        val dopplerSpeed = sample.speedMps?.toDouble()?.takeIf { it >= 0.0 && acc <= 15f }
        val fusedSpeed = if (dopplerSpeed != null) {
            dopplerSpeed * 0.65 + impliedSpeed * 0.35
        } else {
            impliedSpeed
        }

        val minStep = max(minDisplacementBase, acc * if (mode == RunMode.INDOOR) 0.22 else 0.26)
        val dopplerSaysMoving = dopplerSpeed != null && dopplerSpeed >= minMovingSpeedMps && dopplerSpeed <= maxSpeedMps
        val dopplerSaysStopped = dopplerSpeed != null && dopplerSpeed < minMovingSpeedMps * 0.70
        val isMovingSample = !dopplerSaysStopped &&
            fusedSpeed >= minMovingSpeedMps &&
            fusedSpeed <= maxSpeedMps &&
            filteredDist >= minStep

        var addedDist = 0.0
        var appendPoint = false
        var addedElev = 0.0

        if (isMovingSample) {
            consecutiveMotionHits += 1
            consecutiveIdleHits = 0
            if (consecutiveMotionHits >= 2 || (cumulativeDistanceM > 0.0 && !autoPaused)) {
                addedDist = filteredDist
                cumulativeDistanceM += filteredDist
                prevSegmentBearingDeg = StravaGpsMath.bearingDegrees(prevPt.lat, prevPt.lng, smoothed.lat, smoothed.lng)
                prevSegmentDistM = filteredDist
                lastAcceptedPoint = smoothed
                lastAcceptedTimeMs = sample.elapsedRealtimeMs
                lastMovementTimeMs = sample.elapsedRealtimeMs
                autoPaused = false

                paceWindow.addLast(sample.elapsedRealtimeMs to cumulativeDistanceM)
                trimPaceWindow(sample.elapsedRealtimeMs)

                val lastRt = lastAppendedPoint
                if (lastRt == null) {
                    appendPoint = true
                    lastAppendedPoint = smoothed
                } else {
                    val spacing = StravaGpsMath.geodesicDistanceMeters(lastRt.lat, lastRt.lng, smoothed.lat, smoothed.lng)
                    val bearing = StravaGpsMath.bearingDegrees(lastRt.lat, lastRt.lng, smoothed.lat, smoothed.lng)
                    val turned = lastBearingDeg?.let { StravaGpsMath.angleDiffDegrees(it, bearing) >= 12.0 } ?: false
                    if (spacing >= 3.0 || (spacing >= 1.8 && turned)) {
                        appendPoint = true
                        lastAppendedPoint = smoothed
                        lastBearingDeg = bearing
                    }
                }

                // GPS altitude EMA fallback (used only when hardware barometer isn't active)
                if (sample.altitudeMeters != null && acc <= 14f) {
                    val prevAlt = smoothedAltitudeM
                    val ema = if (prevAlt == null) sample.altitudeMeters else (prevAlt * 0.8 + sample.altitudeMeters * 0.2)
                    smoothedAltitudeM = ema
                    val ref = refElevationM
                    if (ref == null) {
                        refElevationM = ema
                    } else if (ema - ref >= 2.5) {
                        addedElev = ema - ref
                        refElevationM = ema
                    } else if (ref - ema >= 2.5) {
                        refElevationM = ema
                    }
                }
            } else {
                lastAcceptedPoint = smoothed
                lastAcceptedTimeMs = sample.elapsedRealtimeMs
            }
        } else if (!dopplerSaysStopped && (dopplerSaysMoving || (dopplerSpeed == null && impliedSpeed >= minMovingSpeedMps && filteredDist < minStep))) {
            // User IS walking slowly (< minStep in 1s): keep lastAcceptedPoint/TimeMs so distance
            // accumulates naturally across the next tick instead of falsely triggering auto-pause!
            consecutiveIdleHits = 0
            consecutiveMotionHits += 1
            lastMovementTimeMs = sample.elapsedRealtimeMs
            if (!autoPaused || consecutiveMotionHits >= 2) {
                autoPaused = false
            }
        } else {
            consecutiveMotionHits = 0
            consecutiveIdleHits += 1
            lastAcceptedTimeMs = sample.elapsedRealtimeMs
            // Smooth pause trigger: 3 consecutive near-zero fixes OR >=4-5s idle window
            if (cumulativeDistanceM >= 5.0 && consecutiveIdleHits >= 3 && (dopplerSpeed ?: impliedSpeed) < minMovingSpeedMps * 0.65) {
                autoPaused = true
            } else {
                checkAutoPause(sample.elapsedRealtimeMs)
            }
        }

        val pace = if (autoPaused) 0 else currentRollingPace(sample.elapsedRealtimeMs).let { winPace ->
            when {
                winPace > 0 -> winPace
                fusedSpeed >= minMovingSpeedMps -> (1000.0 / fusedSpeed).roundToInt()
                else -> 0
            }
        }

        return GpsProcessOutput(
            accepted = true,
            weakSignal = false,
            addedDistanceMeters = addedDist,
            elevationGainAddedMeters = addedElev,
            currentPaceSecPerKm = pace,
            smoothedSpeedMps = if (autoPaused || !isMovingSample) 0f else fusedSpeed.toFloat(),
            autoPaused = autoPaused,
            filteredPoint = if (appendPoint) smoothed else null,
            shouldAppendRoutePoint = appendPoint,
            accuracyMeters = acc
        )
    }

    private fun trimPaceWindow(nowMs: Long) {
        val cutoff = nowMs - 15_000L
        while (paceWindow.size > 2 && paceWindow.first().first < cutoff) {
            paceWindow.removeFirst()
        }
    }

    private fun currentRollingPace(nowMs: Long): Int {
        trimPaceWindow(nowMs)
        if (paceWindow.size < 2) return 0
        val oldest = paceWindow.first()
        val newest = paceWindow.last()
        val dDist = newest.second - oldest.second
        val dTimeSec = (newest.first - oldest.first) / 1000.0
        if (dDist < 12.0 || dTimeSec < 2.5) return 0
        val secPerKm = (dTimeSec / (dDist / 1000.0)).roundToInt()
        return if (secPerKm in 120..2400) secPerKm else 0
    }
}
