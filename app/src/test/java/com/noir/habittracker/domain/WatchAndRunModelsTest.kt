package com.noir.habittracker.domain

import com.noir.habittracker.domain.model.DigitalWatchStyle
import com.noir.habittracker.domain.model.HomeHeaderMode
import com.noir.habittracker.domain.model.RunMode
import com.noir.habittracker.domain.model.RunSession
import com.noir.habittracker.run.formatDuration
import com.noir.habittracker.run.formatPace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchAndRunModelsTest {

    @Test
    fun digitalWatchStylesHaveTenUniqueEntries() {
        val entries = DigitalWatchStyle.entries
        assertEquals(10, entries.size)
        assertEquals(10, entries.map { it.key }.toSet().size)
        assertEquals(DigitalWatchStyle.MINIMAL, DigitalWatchStyle.fromKey("unknown"))
        assertEquals(DigitalWatchStyle.FLIP, DigitalWatchStyle.fromKey("flip"))
        assertEquals(DigitalWatchStyle.EDITORIAL, DigitalWatchStyle.fromKey("EDITORIAL"))
    }

    @Test
    fun homeHeaderModeDefaultsToText() {
        assertEquals(HomeHeaderMode.TEXT, HomeHeaderMode.fromKey(null))
        assertEquals(HomeHeaderMode.TEXT, HomeHeaderMode.fromKey("invalid"))
        assertEquals(HomeHeaderMode.WATCH, HomeHeaderMode.fromKey("watch"))
    }

    @Test
    fun runModeAndFormattingWorkAccurately() {
        assertEquals(RunMode.OUTDOOR, RunMode.fromKey("unknown"))
        assertEquals(RunMode.INDOOR, RunMode.fromKey("indoor"))

        assertEquals("00:00", formatDuration(0))
        assertEquals("05:09", formatDuration(309))
        assertEquals("1:02:03", formatDuration(3723))

        assertEquals("--'--\"", formatPace(0))
        assertEquals("5'18\"", formatPace(318))

        val session = RunSession(distanceMeters = 5250.0)
        assertTrue(kotlin.math.abs(session.distanceKm - 5.25) < 0.0001)
    }
}
