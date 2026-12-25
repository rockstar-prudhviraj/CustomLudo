package com.prudhviraj.prudhviludo

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Reliable seamless looping background music player synthesized with AudioTrack MODE_STREAM.
 * Uses no external assets, respects pause/resume lifecycle events, avoids MODE_STATIC /
 * setLoopPoints OEM failures, and automatically recovers from audio route resets.
 */
class LudoMusicPlayer {

    private companion object {
        const val TAG = "LudoMusicPlayer"
        const val PRIMARY_SAMPLE_RATE = 22050
        const val FALLBACK_SAMPLE_RATE = 44100
        const val CHUNK_FRAMES = 1024
        const val TRACK_VOLUME = 0.85f
    }

    private val lock = ReentrantLock()
    private val stateChanged = lock.newCondition()
    private val isReleased = AtomicBoolean(false)

    @Volatile
    private var enabled: Boolean = true

    @Volatile
    private var paused: Boolean = false

    @Volatile
    private var currentTrack: AudioTrack? = null

    private var workerThread: Thread? = null

    fun setEnabled(enabled: Boolean) {
        val trackToPause: AudioTrack?
        lock.withLock {
            this.enabled = enabled
            if (enabled && !paused && !isReleased.get()) {
                ensureWorkerLocked()
                trackToPause = null
            } else {
                trackToPause = currentTrack
            }
            stateChanged.signalAll()
        }
        if (trackToPause != null) {
            safePause(trackToPause)
        }
    }

    fun resume() {
        lock.withLock {
            paused = false
            if (enabled && !isReleased.get()) {
                ensureWorkerLocked()
            }
            stateChanged.signalAll()
        }
    }

    fun pause() {
        val trackToPause: AudioTrack?
        lock.withLock {
            paused = true
            trackToPause = currentTrack
            stateChanged.signalAll()
        }
        if (trackToPause != null) {
            safePause(trackToPause)
        }
    }

    fun release() {
        if (!isReleased.compareAndSet(false, true)) return
        val trackToUnblock: AudioTrack?
        val threadToInterrupt: Thread?
        lock.withLock {
            trackToUnblock = currentTrack
            threadToInterrupt = workerThread
            workerThread = null
            stateChanged.signalAll()
        }
        // Unblock any in-progress write() without racing track.release() (worker owns release).
        if (trackToUnblock != null) {
            runCatching { trackToUnblock.pause() }
            runCatching { trackToUnblock.flush() }
        }
        threadToInterrupt?.interrupt()
    }

    private fun ensureWorkerLocked() {
        if (workerThread?.isAlive == true || isReleased.get()) return
        val thread = Thread(::runLoop, "LudoMusic").apply {
            isDaemon = true
        }
        workerThread = thread
        thread.start()
    }

    private fun runLoop() {
        var activeTrack: AudioTrack? = null
        var activeSampleRate = PRIMARY_SAMPLE_RATE
        var samples: ShortArray? = null
        var sampleOffset = 0

        try {
            while (!isReleased.get()) {
                lock.withLock {
                    while (!isReleased.get() && (!enabled || paused)) {
                        try {
                            stateChanged.await()
                        } catch (_: InterruptedException) {
                            if (isReleased.get()) return
                        }
                    }
                    if (isReleased.get()) return
                }

                // Lazily create AudioTrack on the worker thread so startup never stalls the UI.
                if (activeTrack == null) {
                    val createdPair = createStreamingTrack()
                    if (createdPair == null) {
                        lock.withLock {
                            if (isReleased.get()) return
                            try {
                                stateChanged.await(600L, TimeUnit.MILLISECONDS)
                            } catch (_: InterruptedException) {
                                if (isReleased.get()) return
                            }
                        }
                        continue
                    }
                    val (created, chosenRate) = createdPair
                    activeTrack = created
                    activeSampleRate = chosenRate
                    currentTrack = created
                    if (samples == null || chosenRate != PRIMARY_SAMPLE_RATE) {
                        samples = synthesizeLoop(chosenRate)
                        sampleOffset = 0
                    }
                }

                val track = activeTrack
                val loopSamples = samples ?: synthesizeLoop(activeSampleRate).also { samples = it }
                if (loopSamples.isEmpty()) return

                // Re-check state right before writing/playing.
                if (isReleased.get()) return
                if (!enabled || paused) {
                    safePause(track)
                    continue
                }

                try {
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        track.setVolume(TRACK_VOLUME)
                        track.play()
                    }
                    val remaining = loopSamples.size - sampleOffset
                    val count = minOf(CHUNK_FRAMES, remaining)
                    val written = track.write(loopSamples, sampleOffset, count, AudioTrack.WRITE_BLOCKING)
                    when {
                        written > 0 -> sampleOffset = (sampleOffset + written) % loopSamples.size
                        written == 0 -> Thread.sleep(10L)
                        else -> {
                            Log.w(TAG, "AudioTrack write error=$written; rebuilding music track")
                            currentTrack = null
                            safeRelease(track)
                            activeTrack = null
                            Thread.sleep(250L)
                        }
                    }
                } catch (_: InterruptedException) {
                    if (isReleased.get()) return
                } catch (t: Throwable) {
                    Log.w(TAG, "Music playback error; rebuilding track", t)
                    currentTrack = null
                    safeRelease(track)
                    activeTrack = null
                    try {
                        Thread.sleep(300L)
                    } catch (_: InterruptedException) {
                        if (isReleased.get()) return
                    }
                }
            }
        } finally {
            currentTrack = null
            safeRelease(activeTrack)
            lock.withLock {
                if (workerThread === Thread.currentThread()) {
                    workerThread = null
                }
            }
        }
    }

    private fun createStreamingTrack(): Pair<AudioTrack, Int>? {
        val rates = intArrayOf(PRIMARY_SAMPLE_RATE, FALLBACK_SAMPLE_RATE)
        for (rate in rates) {
            var created: AudioTrack? = null
            try {
                val minBufferBytes = AudioTrack.getMinBufferSize(
                    rate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBufferBytes <= 0) {
                    Log.w(TAG, "Invalid minBufferBytes=$minBufferBytes for sampleRate=$rate")
                    continue
                }
                // Generous stream buffer (at least ~180ms) prevents underruns on busy/low-end phones.
                val targetBytes = maxOf(minBufferBytes * 3, (rate * 2 * 180) / 1000)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(rate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(targetBytes)
                    .build()
                created = track
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.setVolume(TRACK_VOLUME)
                    return track to rate
                }
                Log.w(TAG, "AudioTrack not initialized for sampleRate=$rate (state=${track.state})")
                safeRelease(track)
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to build music AudioTrack for sampleRate=$rate", t)
                safeRelease(created)
            }
        }
        return null
    }

    private fun safePause(track: AudioTrack) {
        try {
            if (track.state == AudioTrack.STATE_INITIALIZED && track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
            }
        } catch (_: Throwable) {
        }
    }

    private fun safeRelease(track: AudioTrack?) {
        if (track == null) return
        try {
            if (track.state == AudioTrack.STATE_INITIALIZED) {
                track.pause()
                track.flush()
            }
        } catch (_: Throwable) {
        }
        try {
            track.release()
        } catch (_: Throwable) {
        }
    }

    private fun synthesizeLoop(sampleRate: Int): ShortArray {
        // 8 bars in 4/4 at 112 BPM (64 eighth notes, ~17.1s loop)
        val eighthMs = 268
        val totalEighths = 64
        val totalSamples = ((sampleRate.toLong() * totalEighths * eighthMs) / 1000L).toInt().coerceAtLeast(1)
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

        // Gentle marimba-like melody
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
            addPluck(mix, sampleRate, step * eighthMs, durMs, freq, volume = 0.24)
        }

        // Playful light sparkle counter-notes
        val sparkles = listOf(
            4 to e5, 12 to d5, 20 to c5, 28 to a4,
            36 to e5, 44 to b3, 52 to c5, 60 to g4
        )
        for ((step, freq) in sparkles) {
            addPluck(mix, sampleRate, step * eighthMs, eighthMs * 2, freq, volume = 0.10)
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
            addBass(mix, sampleRate, barStartMs, eighthMs * 4, bassFreq, volume = 0.20)
            addBass(mix, sampleRate, barStartMs + (eighthMs * 4), eighthMs * 4, bassFreq, volume = 0.16)
            chord.forEach { noteFreq ->
                addPad(mix, sampleRate, barStartMs, barMs, noteFreq)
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
        sampleRate: Int,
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
        sampleRate: Int,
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
        sampleRate: Int,
        startMs: Int,
        durationMs: Int,
        freq: Double,
    ) {
        val volume = 0.045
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
