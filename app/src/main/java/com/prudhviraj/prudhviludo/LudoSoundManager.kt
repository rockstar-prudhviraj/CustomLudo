package com.prudhviraj.prudhviludo

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ExecutorService
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight synthesized SFX player using AudioTrack (no external audio assets required).
 * Uses a bounded executor and AudioTrack state guards so rapid taps cannot exhaust native tracks.
 */
class LudoSoundManager {

    private val sampleRate = 44100
    private val isReleased = AtomicBoolean(false)
    private val minBufferBytes: Int = runCatching {
        AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
    }.getOrDefault(0).coerceAtLeast(0)
    private val executor: ExecutorService = ThreadPoolExecutor(
        2,
        2,
        0L,
        TimeUnit.MILLISECONDS,
        ArrayBlockingQueue(6),
        { runnable -> Thread(runnable, "LudoSfx").apply { isDaemon = true } },
        ThreadPoolExecutor.DiscardOldestPolicy(),
    )

    @Volatile
    var enabled: Boolean = true

    fun playDiceRoll() {
        val totalMs = 260
        val samples = ShortArray(msToSamples(totalMs))
        val tickStartsMs = listOf(0, 52, 108, 168, 218)
        for (startMs in tickStartsMs) {
            val baseFreq = 260.0 + Random.nextDouble(-35.0, 90.0)
            mixTone(
                buffer = samples,
                startMs = startMs,
                durationMs = 34,
                startFreq = baseFreq,
                endFreq = baseFreq * 0.55,
                volume = 0.24,
                withNoise = 0.35,
            )
        }
        playBuffer(samples)
    }

    fun playTokenMove() {
        val samples = ShortArray(msToSamples(95))
        mixTone(
            buffer = samples,
            startMs = 0,
            durationMs = 85,
            startFreq = 320.0,
            endFreq = 540.0,
            volume = 0.28
        )
        playBuffer(samples)
    }

    fun playTokenUnlock() {
        val samples = ShortArray(msToSamples(240))
        mixTone(samples, startMs = 0, durationMs = 100, startFreq = 523.25, endFreq = 523.25, volume = 0.26)
        mixTone(samples, startMs = 95, durationMs = 135, startFreq = 783.99, endFreq = 783.99, volume = 0.28)
        playBuffer(samples)
    }

    fun playCapture() {
        val samples = ShortArray(msToSamples(280))
        // Punchy downward swoop + thud
        mixTone(samples, startMs = 0, durationMs = 150, startFreq = 520.0, endFreq = 120.0, volume = 0.35, withNoise = 0.18)
        mixTone(samples, startMs = 120, durationMs = 140, startFreq = 160.0, endFreq = 72.0, volume = 0.32)
        playBuffer(samples)
    }

    fun playHomeReached() {
        val samples = ShortArray(msToSamples(420))
        mixTone(samples, startMs = 0, durationMs = 120, startFreq = 523.25, endFreq = 523.25, volume = 0.26) // C5
        mixTone(samples, startMs = 110, durationMs = 120, startFreq = 659.25, endFreq = 659.25, volume = 0.26) // E5
        mixTone(samples, startMs = 220, durationMs = 190, startFreq = 783.99, endFreq = 783.99, volume = 0.30) // G5
        playBuffer(samples)
    }

    fun playBonusRoll() {
        val samples = ShortArray(msToSamples(200))
        mixTone(samples, startMs = 0, durationMs = 90, startFreq = 698.46, endFreq = 698.46, volume = 0.22)
        mixTone(samples, startMs = 75, durationMs = 115, startFreq = 1046.50, endFreq = 1046.50, volume = 0.24)
        playBuffer(samples)
    }

    fun playTurnForfeit() {
        val samples = ShortArray(msToSamples(320))
        mixTone(samples, startMs = 0, durationMs = 140, startFreq = 310.0, endFreq = 260.0, volume = 0.28)
        mixTone(samples, startMs = 140, durationMs = 170, startFreq = 220.0, endFreq = 165.0, volume = 0.30)
        playBuffer(samples)
    }

    fun playVictory() {
        val samples = ShortArray(msToSamples(780))
        mixTone(samples, startMs = 0, durationMs = 130, startFreq = 523.25, endFreq = 523.25, volume = 0.26) // C5
        mixTone(samples, startMs = 120, durationMs = 130, startFreq = 659.25, endFreq = 659.25, volume = 0.26) // E5
        mixTone(samples, startMs = 240, durationMs = 130, startFreq = 783.99, endFreq = 783.99, volume = 0.28) // G5
        mixTone(samples, startMs = 360, durationMs = 390, startFreq = 1046.50, endFreq = 1046.50, volume = 0.32) // C6
        playBuffer(samples)
    }

    fun playReset() {
        val samples = ShortArray(msToSamples(140))
        mixTone(samples, startMs = 0, durationMs = 120, startFreq = 440.0, endFreq = 330.0, volume = 0.20)
        playBuffer(samples)
    }

    fun release() {
        if (isReleased.compareAndSet(false, true)) {
            executor.shutdownNow()
        }
    }

    private fun msToSamples(ms: Int): Int = ((sampleRate.toLong() * ms) / 1000L).toInt().coerceAtLeast(1)

    private fun mixTone(
        buffer: ShortArray,
        startMs: Int,
        durationMs: Int,
        startFreq: Double,
        endFreq: Double,
        volume: Double,
        withNoise: Double = 0.0
    ) {
        val startIdx = msToSamples(startMs)
        val count = msToSamples(durationMs)
        val attackSamples = (sampleRate * 0.006).toInt().coerceAtLeast(1)
        var phase = 0.0

        for (i in 0 until count) {
            val bufIdx = startIdx + i
            if (bufIdx >= buffer.size) break

            val progress = i.toDouble() / count
            val freq = startFreq + ((endFreq - startFreq) * progress)
            phase += 2.0 * PI * freq / sampleRate

            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val decay = exp(-3.5 * progress)
            val env = attack * decay

            val sine = sin(phase)
            val noise = if (withNoise > 0.0) Random.nextDouble(-1.0, 1.0) * withNoise else 0.0
            val sample = ((sine * (1.0 - withNoise) + noise) * env * volume * Short.MAX_VALUE).toInt()
            val mixed = buffer[bufIdx].toInt() + sample
            buffer[bufIdx] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun playBuffer(samples: ShortArray) {
        if (!enabled || isReleased.get() || samples.isEmpty() || minBufferBytes <= 0) return
        val byteSize = maxOf(samples.size * 2, minBufferBytes)
        val durationMs = (samples.size * 1000L) / sampleRate

        try {
            executor.execute {
                if (isReleased.get() || !enabled) return@execute
                var track: AudioTrack? = null
                try {
                    val created = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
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
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(byteSize)
                        .build()
                    track = created

                    if (created.state != AudioTrack.STATE_INITIALIZED) return@execute
                    if (created.write(samples, 0, samples.size) <= 0) return@execute
                    created.play()
                    Thread.sleep(durationMs + 50L)
                } catch (_: InterruptedException) {
                    // Shutdown requested; exit quietly.
                } catch (_: Throwable) {
                    // Ignore audio hardware failures so gameplay is never interrupted.
                } finally {
                    try {
                        track?.stop()
                    } catch (_: Throwable) {
                    }
                    try {
                        track?.release()
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
            // Executor already shut down or saturated.
        }
    }
}
