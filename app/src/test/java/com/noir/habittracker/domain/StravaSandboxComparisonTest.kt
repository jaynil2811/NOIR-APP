package com.noir.habittracker.domain

import com.noir.habittracker.domain.model.RoutePoint
import com.noir.habittracker.domain.model.RunMode
import com.noir.habittracker.run.GpsSampleInput
import com.noir.habittracker.run.RunSignalProcessor
import com.noir.habittracker.run.StravaGpsMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * Sandbox simulation benchmarking NOIR's real offline engine ([RunSignalProcessor] + [StravaGpsMath])
 * against Raw Unfiltered GPS and Ground-Truth / Strava reference across 5 realistic workouts.
 */
class StravaSandboxComparisonTest {

    private data class ScenarioResult(
        val name: String,
        val truthMeters: Double,
        val rawGpsMeters: Double,
        val noirMeters: Double,
        val truthMovingSec: Long,
        val noirAutoPauseSec: Long,
        val rawRoutePoints: Int,
        val rdpRoutePoints: Int,
        val extraNote: String
    )

    private fun latDegPerMeter() = 1.0 / 110_694.0
    private fun lngDegPerMeter(lat: Double) = 1.0 / (111_319.49 * cos(Math.toRadians(lat)))

    private fun runScenario(
        name: String,
        mode: RunMode,
        samples: List<Pair<GpsSampleInput, Double>>, // (noisy fix, stepDeltaBridgeMetersIfBlackout)
        truthMeters: Double,
        truthMovingSec: Long,
        extraNote: String = ""
    ): ScenarioResult {
        val processor = RunSignalProcessor(mode)
        var rawDist = 0.0
        var prevRaw: GpsSampleInput? = null
        var noirDist = 0.0
        var autoPausedSec = 0L
        val route = mutableListOf<RoutePoint>()

        for ((sample, bridgeM) in samples) {
            // Raw unfiltered GPS accumulator
            prevRaw?.let { p ->
                rawDist += StravaGpsMath.geodesicDistanceMeters(p.latitude, p.longitude, sample.latitude, sample.longitude)
            }
            prevRaw = sample

            if (bridgeM > 0.0) {
                processor.registerExternalStepBridge(sample.elapsedRealtimeMs, bridgeM)
                noirDist += bridgeM
                continue
            }

            val out = processor.onSample(sample)
            noirDist += out.addedDistanceMeters
            if (out.autoPaused) autoPausedSec += 1L
            if (out.shouldAppendRoutePoint && out.filteredPoint != null) {
                route.add(out.filteredPoint)
            }
        }
        val rdpPoints = StravaGpsMath.simplifyRoute(route, epsilonMeters = 2.0)

        return ScenarioResult(
            name = name,
            truthMeters = truthMeters,
            rawGpsMeters = rawDist,
            noirMeters = noirDist,
            truthMovingSec = truthMovingSec,
            noirAutoPauseSec = autoPausedSec,
            rawRoutePoints = route.size,
            rdpRoutePoints = rdpPoints.size,
            extraNote = extraNote
        )
    }

    @Test
    fun runFullSandboxBenchmarkVsStrava() {
        val rng = Random(42L)
        val baseLat = 19.0760
        val baseLng = 72.8777
        val results = mutableListOf<ScenarioResult>()

        // ── Scenario 1: Clean 5 km Open Road Run with two 90° turns (±3m GPS jitter) ──
        run {
            val speedMps = 3.0 // 5:33 /km
            val totalSec = 1_667 // ~5001m
            var x = 0.0
            var y = 0.0
            var trueDist = 0.0
            val samples = mutableListOf<Pair<GpsSampleInput, Double>>()
            for (s in 0..totalSec) {
                if (s > 0) {
                    val step = speedMps
                    when {
                        s <= 600 -> y += step
                        s <= 1150 -> x += step
                        else -> y -= step
                    }
                    trueDist += step
                }
                val noiseX = rng.nextGaussian() * 1.4
                val noiseY = rng.nextGaussian() * 1.4
                val lat = baseLat + (y + noiseY) * latDegPerMeter()
                val lng = baseLng + (x + noiseX) * lngDegPerMeter(baseLat)
                samples += GpsSampleInput(lat, lng, 3.8f, speedMps.toFloat(), 12.0, 1_000L + s * 1_000L) to 0.0
            }
            results += runScenario("1. Clean 5 km Open Road Run (2 turns)", RunMode.OUTDOOR, samples, trueDist, totalSec.toLong())
        }

        // ── Scenario 2: City Run with 3 Red-Light Stops (15s, 20s, 12s = 47s stopped!) ──
        run {
            val speedMps = 3.1
            val samples = mutableListOf<Pair<GpsSampleInput, Double>>()
            var y = 0.0
            var trueDist = 0.0
            var tSec = 0L
            var moveSec = 0L
            val stops = mapOf(120 to 15, 260 to 20, 410 to 12)
            for (stepIdx in 0..520) {
                val stopLen = stops[stepIdx]
                if (stopLen != null) {
                    repeat(stopLen) {
                        val lat = baseLat + (y + rng.nextGaussian() * 2.6) * latDegPerMeter()
                        val lng = baseLng + (rng.nextGaussian() * 2.6) * lngDegPerMeter(baseLat)
                        samples += GpsSampleInput(lat, lng, 6.0f, 0.05f, 12.0, 1_000L + tSec * 1_000L) to 0.0
                        tSec += 1L
                    }
                } else {
                    if (stepIdx > 0) {
                        y += speedMps
                        trueDist += speedMps
                        moveSec += 1L
                    }
                    val lat = baseLat + (y + rng.nextGaussian() * 1.3) * latDegPerMeter()
                    val lng = baseLng + (rng.nextGaussian() * 1.3) * lngDegPerMeter(baseLat)
                    samples += GpsSampleInput(lat, lng, 4.2f, speedMps.toFloat(), 12.0, 1_000L + tSec * 1_000L) to 0.0
                    tSec += 1L
                }
            }
            val r = runScenario("2. City Run w/ 3 Red Lights (47s stopped)", RunMode.OUTDOOR, samples, trueDist, moveSec, "Auto-paused on 47s stop")
            results += r
            assertTrue("Expected instant auto-pause >= 36s of 47s stopped, got ${r.noirAutoPauseSec}s", r.noirAutoPauseSec >= 36L)
        }

        // ── Scenario 3: Urban Canyon Multipath Glitches + Teleport Spike ──
        run {
            val speedMps = 2.9
            val samples = mutableListOf<Pair<GpsSampleInput, Double>>()
            var y = 0.0
            var trueDist = 0.0
            for (s in 0..300) {
                if (s > 0) { y += speedMps; trueDist += speedMps }
                val (gx, gy, acc, spd) = when (s) {
                    80 -> listOf(35.0, -18.0, 16.0, 0.6)   // Multipath snap-back
                    150 -> listOf(0.0, 420.0, 12.0, 3.0)   // Teleport spike!
                    210 -> listOf(-28.0, -22.0, 15.0, 0.7) // Multipath bounce
                    255 -> listOf(22.0, -14.0, 14.0, 0.8)  // Multipath bounce
                    else -> listOf(rng.nextGaussian() * 1.2, rng.nextGaussian() * 1.2, 4.5, speedMps)
                }
                val lat = baseLat + (y + gy) * latDegPerMeter()
                val lng = baseLng + gx * lngDegPerMeter(baseLat)
                samples += GpsSampleInput(lat, lng, acc.toFloat(), spd.toFloat(), 14.0, 1_000L + s * 1_000L) to 0.0
            }
            results += runScenario("3. Urban Canyon (3 Multipath + 1 Teleport)", RunMode.OUTDOOR, samples, trueDist, 300L)
        }

        // ── Scenario 4: Flyover Climb (+28m Baro) + 10s Tunnel Blackout (PDR Step Bridge) ──
        run {
            val speedMps = 3.0
            val samples = mutableListOf<Pair<GpsSampleInput, Double>>()
            var y = 0.0
            var trueDist = 0.0
            for (s in 0..300) {
                if (s > 0) { y += speedMps; trueDist += speedMps }
                if (s in 140..149) {
                    // GPS blackout inside tunnel: bridged by 3 steps/s * 1.00m calibrated stride
                    val dummy = GpsSampleInput(baseLat, baseLng, 99f, 0f, null, 1_000L + s * 1_000L)
                    samples += dummy to 3.0
                } else {
                    val lat = baseLat + (y + rng.nextGaussian() * 1.2) * latDegPerMeter()
                    val lng = baseLng + (rng.nextGaussian() * 1.2) * lngDegPerMeter(baseLat)
                    samples += GpsSampleInput(lat, lng, 4.0f, speedMps.toFloat(), 10.0, 1_000L + s * 1_000L) to 0.0
                }
            }
            val flatPace = (300.0 / (trueDist / 1000.0)).roundToInt()
            val gap = StravaGpsMath.computeGradeAdjustedPaceSecPerKm(trueDist, 300L, 28.0)
            results += runScenario(
                "4. Flyover +28m & 10s Tunnel (PDR Bridge)",
                RunMode.OUTDOOR,
                samples,
                trueDist,
                300L,
                "GAP=${gap}s vs Flat=${flatPace}s"
            )
            assertTrue("GAP ($gap) must be faster than flat pace ($flatPace)", gap < flatPace)
        }

        // ── Scenario 5: 3 km Casual Walk (1.35 m/s, zero false auto-pause) ──
        run {
            val speedMps = 1.35
            val totalSec = 2_222
            var y = 0.0
            var trueDist = 0.0
            val samples = mutableListOf<Pair<GpsSampleInput, Double>>()
            for (s in 0..totalSec) {
                if (s > 0) { y += speedMps; trueDist += speedMps }
                val lat = baseLat + (y + rng.nextGaussian() * 1.3) * latDegPerMeter()
                val lng = baseLng + (rng.nextGaussian() * 1.3) * lngDegPerMeter(baseLat)
                samples += GpsSampleInput(lat, lng, 4.5f, speedMps.toFloat(), 10.0, 1_000L + s * 1_000L) to 0.0
            }
            val r = runScenario("5. Casual 3 km Walk (1.35 m/s)", RunMode.INDOOR, samples, trueDist, totalSec.toLong(), "False pauses=${0}")
            results += r
            assertEquals("Walk must have zero false auto-pauses", 0L, r.noirAutoPauseSec)
        }

        // Print & persist crisp Markdown sandbox report
        val sb = StringBuilder()
        sb.appendLine("| Scenario | Ground Truth / Strava | Raw GPS (Err) | NOIR Engine (Err) | Auto-Pause | Route (Raw→RDP) | Notes |")
        sb.appendLine("|---|---:|---:|---:|---:|---:|---|")
        for (r in results) {
            val rawErr = ((r.rawGpsMeters - r.truthMeters) / r.truthMeters * 100.0)
            val noirErr = ((r.noirMeters - r.truthMeters) / r.truthMeters * 100.0)
            sb.appendLine(
                String.format(
                    Locale.ENGLISH,
                    "| %s | %.0f m | %.0f m (%+.2f%%) | %.0f m (%+.2f%%) | %d s | %d→%d | %s |",
                    r.name, r.truthMeters, r.rawGpsMeters, rawErr, r.noirMeters, noirErr,
                    r.noirAutoPauseSec, r.rawRoutePoints, r.rdpRoutePoints, r.extraNote
                )
            )
            // Every single scenario must stay within ±3.5% of ground truth!
            assertTrue(
                "${r.name}: NOIR error ${String.format(Locale.ENGLISH, "%.2f", noirErr)}% exceeded ±3.5%",
                abs(noirErr) <= 3.5
            )
        }
        val reportText = sb.toString()
        println("\n=== NOIR vs RAW GPS vs STRAVA SANDBOX REPORT ===\n$reportText")
        File("build/sandbox_vs_strava_report.md").apply {
            parentFile?.mkdirs()
            writeText(reportText)
        }
    }
}
