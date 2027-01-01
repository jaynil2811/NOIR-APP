package com.noir.habittracker.domain

import com.noir.habittracker.domain.model.HeroPresetMode
import com.noir.habittracker.domain.model.RoutePoint
import com.noir.habittracker.domain.model.RunMode
import com.noir.habittracker.domain.model.RunnerGender
import com.noir.habittracker.domain.model.RunnerProfile
import com.noir.habittracker.run.GpsSampleInput
import com.noir.habittracker.run.RunSignalProcessor
import com.noir.habittracker.run.StravaGpsMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class StravaGpsFilterTest {

    @Test
    fun heroPresetModeDefaultsToSportyAndRemovesDaily() {
        assertEquals(HeroPresetMode.SPORTY, HeroPresetMode.fromKey("daily"))
        assertEquals(HeroPresetMode.SPORTY, HeroPresetMode.fromKey("sporty"))
        assertEquals(HeroPresetMode.SPECIFIC, HeroPresetMode.fromKey("specific"))
        assertEquals(HeroPresetMode.OFF, HeroPresetMode.fromKey("off"))
        assertEquals(HeroPresetMode.SPORTY, HeroPresetMode.fromKey(null))
        assertFalse(HeroPresetMode.entries.any { it.name.contains("DAILY", ignoreCase = true) })
        assertEquals(listOf(RunnerGender.MALE, RunnerGender.FEMALE), RunnerGender.entries)
    }

    @Test
    fun geodesicDistanceMatchesKnownLatitudeDegree() {
        // At 19°N on WGS-84 ellipsoid, 0.001° latitude is ~110.69 meters
        val d = StravaGpsMath.geodesicDistanceMeters(19.0760, 72.8777, 19.0770, 72.8777)
        assertTrue("Expected ~110.7m (WGS-84 Vincenty), got $d", abs(d - 110.69) < 0.5)
    }

    @Test
    fun stationaryJitterAddsZeroPhantomDistance() {
        val processor = RunSignalProcessor(RunMode.OUTDOOR)
        var total = 0.0
        val baseLat = 19.07600
        val baseLng = 72.87770
        // Simulate 20 seconds of standing still with ±3m GPS wobble
        for (sec in 0..20) {
            val wobble = if (sec % 2 == 0) 0.000025 else -0.000025
            val out = processor.onSample(
                GpsSampleInput(
                    latitude = baseLat + wobble,
                    longitude = baseLng - wobble,
                    accuracyMeters = 6f,
                    speedMps = 0.1f,
                    altitudeMeters = 10.0,
                    elapsedRealtimeMs = 1_000L + sec * 1_000L
                )
            )
            total += out.addedDistanceMeters
        }
        assertTrue("Stationary jitter should stay ~0m, got $total", total < 1.0)
    }

    @Test
    fun teleportSpikeIsRejected() {
        val processor = RunSignalProcessor(RunMode.OUTDOOR)
        processor.onSample(GpsSampleInput(19.0760, 72.8777, 5f, 2.8f, 10.0, 1_000L))
        val spike = processor.onSample(GpsSampleInput(19.0810, 72.8777, 5f, 3.0f, 10.0, 2_000L)) // ~556m in 1s!
        assertFalse(spike.accepted)
        assertEquals(0.0, spike.addedDistanceMeters, 0.001)
    }

    @Test
    fun steadyRunTracksAccurateDistanceAndPaceAndAutoPauses() {
        val processor = RunSignalProcessor(RunMode.OUTDOOR)
        var total = 0.0
        var lastPace = 0
        val startLat = 19.0760
        // ~3.0 m/s northwards = 0.00002698 deg/sec -> 60s = ~180m (pace ~5:33 /km = 333 s/km)
        val degPerSec = 3.0 / 111_194.9
        for (sec in 0..60) {
            val out = processor.onSample(
                GpsSampleInput(
                    latitude = startLat + sec * degPerSec,
                    longitude = 72.8777,
                    accuracyMeters = 4f,
                    speedMps = 3.0f,
                    altitudeMeters = 10.0 + if (sec > 30) 4.0 else 0.0,
                    elapsedRealtimeMs = 1_000L + sec * 1_000L
                )
            )
            total += out.addedDistanceMeters
            if (out.currentPaceSecPerKm > 0) lastPace = out.currentPaceSecPerKm
        }
        assertTrue("Expected ~170-185m, got $total", total in 165.0..186.0)
        assertTrue("Expected pace ~320-350 s/km, got $lastPace", lastPace in 305..365)

        // Nike-smooth auto-pause: does NOT falsely buzz at 2s, engages cleanly after 4s idle
        assertFalse(processor.checkAutoPause(1_000L + 62_000L))
        assertTrue(processor.checkAutoPause(1_000L + 64_500L))
    }

    @Test
    fun caloriesDifferRealisticallyBetweenWalkAndRun() {
        val walkKcal = StravaGpsMath.computeCaloriesKcal(5_000.0, 3_600L, RunMode.INDOOR, 70.0)
        val runKcal = StravaGpsMath.computeCaloriesKcal(5_000.0, 1_650L, RunMode.OUTDOOR, 70.0)
        assertTrue("Walk 5km should be ~200-270 kcal, got $walkKcal", walkKcal in 200..275)
        assertTrue("Run 5km should be ~330-390 kcal, got $runKcal", runKcal in 320..395)
        assertTrue(runKcal > walkKcal)
    }

    @Test
    fun barometerGapRdpAndWeightOnlyCaloriesWork() {
        val seaLevel = StravaGpsMath.pressureHpaToAltitudeMeters(1013.25)
        val higherAlt = StravaGpsMath.pressureHpaToAltitudeMeters(1000.0)
        assertTrue("Sea level should be ~0m, got $seaLevel", abs(seaLevel) < 0.1)
        assertTrue("1000 hPa should be ~111m, got $higherAlt", higherAlt in 105.0..118.0)

        // Same weight MUST produce exact same calories regardless of name, age, or gender (zero guessing!)
        val p1 = RunnerProfile(name = "A", age = 20, gender = RunnerGender.FEMALE, heightCm = 155, weightKg = 70f)
        val p2 = RunnerProfile(name = "B", age = 58, gender = RunnerGender.MALE, heightCm = 190, weightKg = 70f)
        val c1 = StravaGpsMath.computeCaloriesKcal(5_000.0, 1_650L, RunMode.OUTDOOR, p1, elevationGainMeters = 40.0)
        val c2 = StravaGpsMath.computeCaloriesKcal(5_000.0, 1_650L, RunMode.OUTDOOR, p2, elevationGainMeters = 40.0)
        assertEquals("Calories must depend on real weight/speed/climb, not name/age/gender", c1, c2)

        val pHeavy = p1.copy(weightKg = 90f)
        val cHeavy = StravaGpsMath.computeCaloriesKcal(5_000.0, 1_650L, RunMode.OUTDOOR, pHeavy, elevationGainMeters = 40.0)
        assertTrue("Heavier body mass should burn more ($cHeavy vs $c1)", cHeavy > c1)

        // GAP should be faster (smaller s/km) than flat pace when climbing uphill
        val flatPace = (1_650L / 5.0).toInt()
        val gap = StravaGpsMath.computeGradeAdjustedPaceSecPerKm(5_000.0, 1_650L, elevationGainMeters = 100.0)
        assertTrue("GAP ($gap) should be faster than flat pace ($flatPace) on uphill climb", gap in 120 until flatPace)

        // RDP simplification keeps corner point & drops collinear middle noise
        val pts = listOf(
            RoutePoint(19.0760, 72.8777),
            RoutePoint(19.0765, 72.8777), // collinear
            RoutePoint(19.0770, 72.8777), // corner
            RoutePoint(19.0770, 72.8787)
        )
        val simplified = StravaGpsMath.simplifyRoute(pts, epsilonMeters = 2.0)
        assertEquals(3, simplified.size)
    }

    @Test
    fun multipathSnapBackGlitchIsRejected() {
        val processor = RunSignalProcessor(RunMode.OUTDOOR)
        val startLat = 19.0760
        // Move north steadily
        processor.onSample(GpsSampleInput(startLat, 72.8777, 8f, 2.5f, 10.0, 1_000L))
        processor.onSample(GpsSampleInput(startLat + 0.00010, 72.8777, 8f, 2.5f, 10.0, 3_000L))
        processor.onSample(GpsSampleInput(startLat + 0.00020, 72.8777, 8f, 2.5f, 10.0, 5_000L))
        // Sudden urban-canyon multipath snap-back south with weaker accuracy & low speed
        val glitch = processor.onSample(GpsSampleInput(startLat + 0.00005, 72.8777, 14f, 0.5f, 10.0, 6_000L))
        assertFalse("Multipath snap-back glitch should be rejected", glitch.accepted)
        assertEquals(0.0, glitch.addedDistanceMeters, 0.001)
    }
}
