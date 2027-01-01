package com.noir.habittracker.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight, 100% offline synthesized micro-sound engine inspired by Apple Taptic & Nike cues.
 * Zero external audio files required. Respects device ringer mode and user toggle.
 */
class NoirSoundEngine(private val context: Context) {

    private val audioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    private val sampleRate = 44100

    private val tickPcm: ShortArray by lazy { synthesizeCrispClick() }
    private val togglePcm: ShortArray by lazy { synthesizeSwitchThock() }
    private val completePcm: ShortArray by lazy { synthesizeCompleteChime() }
    private val undoPcm: ShortArray by lazy { synthesizeUndoPop() }
    private val startPcm: ShortArray by lazy { synthesizeStartCue() }
    private val pausePcm: ShortArray by lazy { synthesizePauseDetent() }
    private val finishPcm: ShortArray by lazy { synthesizeFinishChord() }
    private val popPcm: ShortArray by lazy { synthesizeBubblePop() }
    private val tabPcm: ShortArray by lazy { synthesizeTabSelect() }
    private val timerTickPcm: ShortArray by lazy { synthesizeTimerTick() }
    private val alarmRingPcm: ShortArray by lazy { synthesizeAlarmBell() }

    private fun canPlay(enabled: Boolean): Boolean {
        if (!enabled) return false
        return audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    /** Crisp mechanical-glass micro-click for taps and buttons. */
    fun playTick(enabled: Boolean) {
        if (!canPlay(enabled)) return
        playPcmAsync(tickPcm, volume = 0.28f)
    }

    /** Soft muted switch thock for mode toggles and tabs. */
    fun playToggle(enabled: Boolean) {
        if (!canPlay(enabled)) return
        playPcmAsync(togglePcm, volume = 0.26f)
    }

    /** Bright harmonic two-note chime for habit completion & selections. */
    fun playComplete(enabled: Boolean) {
        if (!canPlay(enabled)) return
        playPcmAsync(completePcm, volume = 0.34f)
    }

    /** Smooth velvety downward pop for undo/cancel. */
    fun playUndo(enabled: Boolean) {
        if (!canPlay(enabled)) return
        playPcmAsync(undoPcm, volume = 0.22f)
    }

    /** Energetic ascending 3-note cue when starting a run/walk. */
    fun playStart(enabled: Boolean) {
        if (!canPlay(enabled)) return
        playPcmAsync(startPcm, volume = 0.36f)
    }

    /** Crisp double-pulse mechanical stopwatch pause cue. */
    fun playPause(enabled: Boolean) {
        if (!canPlay(enabled)) return
        playPcmAsync(pausePcm, volume = 0.28f)
    }

    /** Warm triumphant 3-note glass chord when finishing and saving a run. */
    fun playFinish(enabled: Boolean) {
        if (!canPlay(enabled)) return
        playPcmAsync(finishPcm, volume = 0.38f)
    }

    /** Crisp bubble pop for chip selection, icon picks & counters. */
    fun playPop(enabled: Boolean) {
        if (!canPlay(enabled)) return
        playPcmAsync(popPcm, volume = 0.25f)
    }

    /** Soft glass detent for bottom navigation & tab switches. */
    fun playTabSelect(enabled: Boolean) {
        if (!canPlay(enabled)) return
        playPcmAsync(tabPcm, volume = 0.24f)
    }

    /** Subtle mechanical tick for the Habit/Focus Timer controls. */
    fun playTimerTick(enabled: Boolean) {
        if (!canPlay(enabled)) return
        playPcmAsync(timerTickPcm, volume = 0.20f)
    }

    /** Rising musical ping as multi-count habits advance (1/3 -> 2/3 -> 3/3). */
    fun playCounterStep(enabled: Boolean, step: Int, target: Int) {
        if (!canPlay(enabled)) return
        if (step >= target) {
            playComplete(true)
            return
        }
        val ratio = (step.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
        val freq = 440.0 + ratio * 380.0
        val pcm = synthesizePitchedPing(freq)
        playPcmAsync(pcm, volume = 0.30f)
    }

    /** Bright harmonic bell alarm ringtone when the Habit Timer completes (bypasses gentle volume). */
    fun playAlarmRing(enabled: Boolean = true) {
        if (!enabled) return
        playPcmAsync(alarmRingPcm, volume = 0.72f)
    }

    private fun playPcmAsync(pcm: ShortArray, volume: Float) {
        Thread {
            runCatching {
                val byteSize = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.setVolume(volume)
                track.setNotificationMarkerPosition(pcm.size)
                track.setPlaybackPositionUpdateListener(
                    object : AudioTrack.OnPlaybackPositionUpdateListener {
                        override fun onMarkerReached(t: AudioTrack?) {
                            runCatching {
                                t?.stop()
                                t?.release()
                            }
                        }

                        override fun onPeriodicNotification(t: AudioTrack?) = Unit
                    }
                )
                track.play()
            }
        }.start()
    }

    /** Ultra-crisp 14ms Taptic glass click with resonant woody body. */
    private fun synthesizeCrispClick(): ShortArray {
        val durationSec = 0.016
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 280.0) * (1.0 - exp(-t * 3200.0))
            val snap = sin(2.0 * PI * 2100.0 * t) * 0.45 * exp(-t * 620.0)
            val body = sin(2.0 * PI * 860.0 * t) * 0.65 + sin(2.0 * PI * 430.0 * t) * 0.25
            ((snap + body) * env * 23500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Smooth low-mid switch thock (Apple toggle feel). */
    private fun synthesizeSwitchThock(): ShortArray {
        val durationSec = 0.028
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val freq = 520.0 - 210.0 * (t / durationSec)
            val env = exp(-t * 145.0) * (1.0 - exp(-t * 2200.0))
            val tone = sin(2.0 * PI * freq * t) * 0.78 + sin(2.0 * PI * freq * 2.0 * t) * 0.22
            (tone * env * 23000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Serene two-note rising harmonic chime (D5 → A5). */
    private fun synthesizeCompleteChime(): ShortArray {
        val durationSec = 0.26
        val count = (sampleRate * durationSec).toInt()
        val split = (sampleRate * 0.065).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val note1 = if (i < split + (sampleRate * 0.16).toInt()) {
                val env1 = exp(-t * 22.0) * (1.0 - exp(-t * 950.0))
                (sin(2.0 * PI * 587.33 * t) * 0.8 + sin(2.0 * PI * 1174.66 * t) * 0.15) * env1 * 0.56
            } else 0.0
            val note2 = if (i >= split) {
                val t2 = (i - split).toDouble() / sampleRate
                val env2 = exp(-t2 * 14.0) * (1.0 - exp(-t2 * 850.0))
                (sin(2.0 * PI * 880.0 * t2) * 0.76 + sin(2.0 * PI * 1760.0 * t2) * 0.16) * env2 * 0.72
            } else 0.0
            ((note1 + note2) * 23000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Gentle soft descending pop for undo. */
    private fun synthesizeUndoPop(): ShortArray {
        val durationSec = 0.070
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val freq = 410.0 - 210.0 * (t / durationSec)
            val env = exp(-t * 52.0) * (1.0 - exp(-t * 1100.0))
            (sin(2.0 * PI * freq * t) * env * 20500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Crisp Nike-style ascending 3-note workout start cue (C5 → E5 → G5). */
    private fun synthesizeStartCue(): ShortArray {
        val durationSec = 0.34
        val count = (sampleRate * durationSec).toInt()
        val notes = listOf(523.25 to 0.0, 659.25 to 0.075, 783.99 to 0.150)
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for ((freq, onset) in notes) {
                if (t >= onset) {
                    val lt = t - onset
                    val env = exp(-lt * 18.0) * (1.0 - exp(-lt * 1200.0))
                    sample += (sin(2.0 * PI * freq * lt) * 0.78 + sin(2.0 * PI * freq * 2.0 * lt) * 0.16) * env * 0.45
                }
            }
            (sample * 22000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Crisp double-tap mechanical stopwatch detent for pause. */
    private fun synthesizePauseDetent(): ShortArray {
        val durationSec = 0.12
        val count = (sampleRate * durationSec).toInt()
        val taps = listOf(0.0 to 560.0, 0.052 to 420.0)
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for ((onset, freq) in taps) {
                if (t >= onset) {
                    val lt = t - onset
                    val env = exp(-lt * 110.0) * (1.0 - exp(-lt * 2000.0))
                    sample += sin(2.0 * PI * freq * lt) * env * 0.85
                }
            }
            (sample * 22000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Triumphant warm glass bell chord when saving a completed run (C5 + G5 + C6). */
    private fun synthesizeFinishChord(): ShortArray {
        val durationSec = 0.52
        val count = (sampleRate * durationSec).toInt()
        val tones = listOf(523.25 to 0.0, 783.99 to 0.045, 1046.50 to 0.090)
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for ((freq, onset) in tones) {
                if (t >= onset) {
                    val lt = t - onset
                    val env = exp(-lt * 8.5) * (1.0 - exp(-lt * 900.0))
                    sample += (sin(2.0 * PI * freq * lt) * 0.72 + sin(2.0 * PI * freq * 2.0 * lt) * 0.12) * env * 0.42
                }
            }
            (sample * 22500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Tactile bubble pop for pickers & chips. */
    private fun synthesizeBubblePop(): ShortArray {
        val durationSec = 0.032
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val freq = 360.0 + 480.0 * (t / durationSec)
            val env = exp(-t * 95.0) * (1.0 - exp(-t * 2400.0))
            (sin(2.0 * PI * freq * t) * env * 22000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Refined wooden-glass tab switch detent. */
    private fun synthesizeTabSelect(): ShortArray {
        val durationSec = 0.022
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 190.0) * (1.0 - exp(-t * 3000.0))
            val tone = sin(2.0 * PI * 680.0 * t) * 0.65 + sin(2.0 * PI * 1360.0 * t) * 0.25
            (tone * env * 22500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Precision quartz tick for timer controls. */
    private fun synthesizeTimerTick(): ShortArray {
        val durationSec = 0.012
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 420.0) * (1.0 - exp(-t * 4500.0))
            val tone = sin(2.0 * PI * 1650.0 * t) * 0.7 + sin(2.0 * PI * 3200.0 * t) * 0.2
            (tone * env * 20000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizePitchedPing(freq: Double): ShortArray {
        val durationSec = 0.14
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 24.0) * (1.0 - exp(-t * 1400.0))
            val tone = sin(2.0 * PI * freq * t) * 0.8 + sin(2.0 * PI * freq * 2.0 * t) * 0.18
            (tone * env * 22500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /** Calm luxury multi-chime bell ring for meditation/focus timer completion (~2.2s). */
    private fun synthesizeAlarmBell(): ShortArray {
        val durationSec = 2.2
        val count = (sampleRate * durationSec).toInt()
        val strikes = listOf(0.0 to 783.99, 0.28 to 1046.50, 0.85 to 783.99, 1.13 to 1046.50, 1.41 to 1318.51)
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for ((onset, freq) in strikes) {
                if (t >= onset) {
                    val lt = t - onset
                    val env = exp(-lt * 4.5) * (1.0 - exp(-lt * 1000.0))
                    sample += (sin(2.0 * PI * freq * lt) * 0.65 + sin(2.0 * PI * freq * 2.0 * lt) * 0.22 + sin(2.0 * PI * freq * 3.0 * lt) * 0.08) * env * 0.42
                }
            }
            (sample * 25000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
