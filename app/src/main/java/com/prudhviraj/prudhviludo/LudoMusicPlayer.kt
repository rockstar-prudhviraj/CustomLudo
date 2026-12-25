package com.prudhviraj.prudhviludo

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight, seamless looping background music player synthesized with AudioTrack.
 * Uses no external assets and respects pause/resume lifecycle events.
 */
class LudoMusicPlayer {

    private val sampleRate = 22050
    private val lock = Any()
    private val isReleased = AtomicBoolean(false)
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "LudoMusic").apply { isDaemon = true }
    }

    private var track: AudioTrack? = null
    private var enabled: Boolean = true
    private var paused: Boolean = false

    fun setEnabled(enabled: Boolean) {
        synchronized(lock) {
            this.enabled = enabled
        }
        syncPlaybackState()
    }

    fun resume() {
        synchronized(lock) {
            paused = false
        }
        syncPlaybackState()
    }

    fun pause() {
        synchronized(lock) {
            paused = true
        }
        syncPlaybackState()
    }

    fun release() {
        if (!isReleased.compareAndSet(false, true)) return
        executor.shutdownNow()
        synchronized(lock) {
            val existing = track
            track = null
            if (existing != null) {
                try {
                    existing.pause()
                } catch (_: Throwable) {
                }
                try {
                    existing.flush()
                } catch (_: Throwable) {
                }
                try {
                    existing.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun syncPlaybackState() {
        if (isReleased.get()) return
        try {
            executor.execute {
                if (isReleased.get()) return@execute
                val shouldPlay: Boolean
                synchronized(lock) {
                    shouldPlay = enabled && !paused
                }
                if (shouldPlay) {
                    startOrResumeTrack()
                } else {
                    pauseTrack()
                }
            }
        } catch (_: Throwable) {
            // Executor already shut down.
        }
    }

    private fun startOrResumeTrack() {
        val existing: AudioTrack?
        synchronized(lock) {
            existing = track
        }
        val activeTrack = existing ?: buildLoopingTrack()?.also { created ->
            synchronized(lock) {
                if (isReleased.get()) {
                    try {
                        created.release()
                    } catch (_: Throwable) {
                    }
                    return
                }
                track = created
            }
        } ?: return

        synchronized(lock) {
            if (!enabled || paused || isReleased.get()) return
            try {
                if (activeTrack.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    activeTrack.play()
                }
            } catch (_: Throwable) {
                // Ignore audio hardware failures so gameplay continues uninterrupted.
            }
        }
    }

    private fun pauseTrack() {
        synchronized(lock) {
            val activeTrack = track ?: return
            try {
                if (activeTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    activeTrack.pause()
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun buildLoopingTrack(): AudioTrack? {
        var audioTrack: AudioTrack? = null
        return try {
            val samples = synthesizeLoop()
            if (samples.isEmpty()) return null
            val minBufferBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBufferBytes <= 0) return null
            val bufferBytes = maxOf(samples.size * 2, minBufferBytes)
            val created = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufferBytes)
                .build()
            audioTrack = created

            if (created.state != AudioTrack.STATE_INITIALIZED) {
                created.release()
                return null
            }
            val written = created.write(samples, 0, samples.size)
            if (written <= 0) {
                created.release()
                return null
            }
            val loopResult = created.setLoopPoints(0, written, -1)
            if (loopResult != AudioTrack.SUCCESS) {
                created.release()
                return null
            }
            created.setVolume(0.55f)
            created
        } catch (_: Throwable) {
            try {
                audioTrack?.release()
            } catch (_: Throwable) {
            }
            null
        }
    }

    private fun synthesizeLoop(): ShortArray {
        // 8 bars in 4/4 at 112 BPM (64 eighth notes, ~17.1s loop)
        val eighthMs = 268
        val totalEighths = 64
        val totalSamples = ((sampleRate.toLong() * totalEighths * eighthMs) / 1000L).toInt()
        val mix = DoubleArray(totalSamples)

        // Note frequencies (Hz)
        val c3 = 130.81
        val f2 = 87.31
        val g2 = 98.00
        val a2 = 110.00
        val a3 = 220.00
        val b3 = 246.94
        val c4 = 261.63
        val d4 = 293.66
        val e4 = 329.63
        val f4 = 349.23
        val g4 = 392.00
        val a4 = 440.00
        val c5 = 523.25
        val d5 = 587.33
        val e5 = 659.25

        // Gentle marimba-like melody: (eighthStep, frequency, durationInEighths)
        val melody = listOf(
            // Bar 1: C
            0 to e4, 2 to g4, 4 to c5, 6 to g4,
            // Bar 2: G
            8 to b3, 10 to d4, 12 to g4, 14 to d4,
            // Bar 3: Am
            16 to c4, 18 to e4, 20 to a4, 22 to e4,
            // Bar 4: F
            24 to a3, 26 to c4, 28 to f4, 30 to c4,
            // Bar 5: C (brighter variation)
            32 to e4, 34 to g4, 35 to a4, 36 to c5, 38 to d5,
            // Bar 6: G
            40 to d5, 42 to b3, 44 to d4, 46 to g4,
            // Bar 7: F
            48 to c5, 50 to a4, 52 to f4, 54 to a4,
            // Bar 8: G -> C turnaround
            56 to g4, 58 to d4, 60 to e4, 62 to d4
        )
        for ((step, freq) in melody) {
            val durMs = if (step == 34) eighthMs else eighthMs * 2
            addPluck(mix, step * eighthMs, durMs, freq, volume = 0.14)
        }

        // Playful light sparkle counter-notes
        val sparkles = listOf(
            4 to e5, 12 to d5, 20 to c5, 28 to a4,
            36 to e5, 44 to b3, 52 to c5, 60 to g4
        )
        for ((step, freq) in sparkles) {
            addPluck(mix, step * eighthMs, eighthMs * 2, freq, volume = 0.055)
        }

        // Soft bass roots + gentle bar pads: C - G - Am - F - C - G - F - G
        val bars = listOf(
            Triple(c3, listOf(c4, e4, g4), 0),
            Triple(g2, listOf(b3, d4, g4), 8),
            Triple(a2, listOf(c4, e4, a4), 16),
            Triple(f2, listOf(a3, c4, f4), 24),
            Triple(c3, listOf(c4, e4, g4), 32),
            Triple(g2, listOf(b3, d4, g4), 40),
            Triple(f2, listOf(a3, c4, f4), 48),
            Triple(g2, listOf(b3, d4, g4), 56)
        )
        val barMs = eighthMs * 8
        for ((bassFreq, chord, startStep) in bars) {
            val barStartMs = startStep * eighthMs
            addBass(mix, barStartMs, eighthMs * 4, bassFreq, volume = 0.11)
            addBass(mix, barStartMs + (eighthMs * 4), eighthMs * 4, bassFreq, volume = 0.085)
            chord.forEach { noteFreq ->
                addPad(mix, barStartMs, barMs, noteFreq)
            }
        }

        // Subtle loop boundary fade so there's never a click at the wrap point
        val fadeSamples = (sampleRate * 0.025).toInt().coerceIn(1, (totalSamples / 2).coerceAtLeast(1))
        val output = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val fadeIn = if (i < fadeSamples) i.toDouble() / fadeSamples else 1.0
            val fadeOut = if (i > totalSamples - fadeSamples) {
                (totalSamples - i).toDouble() / fadeSamples
            } else {
                1.0
            }
            val clamped = (mix[i] * fadeIn * fadeOut).coerceIn(-0.92, 0.92)
            output[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return output
    }

    private fun addPluck(
        buffer: DoubleArray,
        startMs: Int,
        durationMs: Int,
        freq: Double,
        volume: Double
    ) {
        val startIdx = ((sampleRate.toLong() * startMs) / 1000L).toInt()
        val count = ((sampleRate.toLong() * durationMs) / 1000L).toInt()
        val attackSamples = (sampleRate * 0.008).toInt().coerceAtLeast(1)
        for (i in 0 until count) {
            val idx = startIdx + i
            if (idx >= buffer.size) break
            val progress = i.toDouble() / count
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val env = attack * exp(-3.2 * progress)
            val t = i.toDouble() / sampleRate
            val wave = sin(2.0 * PI * freq * t) + 0.18 * sin(4.0 * PI * freq * t)
            buffer[idx] += wave * env * volume
        }
    }

    private fun addBass(
        buffer: DoubleArray,
        startMs: Int,
        durationMs: Int,
        freq: Double,
        volume: Double
    ) {
        val startIdx = ((sampleRate.toLong() * startMs) / 1000L).toInt()
        val count = ((sampleRate.toLong() * durationMs) / 1000L).toInt()
        val attackSamples = (sampleRate * 0.015).toInt().coerceAtLeast(1)
        for (i in 0 until count) {
            val idx = startIdx + i
            if (idx >= buffer.size) break
            val progress = i.toDouble() / count
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val env = attack * exp(-2.4 * progress)
            val t = i.toDouble() / sampleRate
            buffer[idx] += sin(2.0 * PI * freq * t) * env * volume
        }
    }

    private fun addPad(
        buffer: DoubleArray,
        startMs: Int,
        durationMs: Int,
        freq: Double,
    ) {
        val volume = 0.025
        val startIdx = ((sampleRate.toLong() * startMs) / 1000L).toInt()
        val count = ((sampleRate.toLong() * durationMs) / 1000L).toInt()
        for (i in 0 until count) {
            val idx = startIdx + i
            if (idx >= buffer.size) break
            val progress = i.toDouble() / count
            val env = sin(PI * progress)
            val t = i.toDouble() / sampleRate
            buffer[idx] += sin(2.0 * PI * freq * t) * env * volume
        }
    }
}
