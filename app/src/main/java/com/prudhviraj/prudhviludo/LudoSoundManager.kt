package com.prudhviraj.prudhviludo

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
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
 * Lightweight synthesized SFX player using AudioTrack MODE_STREAM (no external audio assets).
 * Uses dynamic buffer sizing with sample-rate fallback, USAGE_MEDIA routing, and a bounded
 * executor so SFX work reliably across Android 7–17 devices without exhausting native tracks.
 */
class LudoSoundManager {

    private companion object {
        const val TAG = "LudoSoundManager"
        const val PRIMARY_SAMPLE_RATE = 44100
        const val FALLBACK_SAMPLE_RATE = 22050
        const val TRACK_VOLUME = 0.95f
    }

    private val sampleRate = PRIMARY_SAMPLE_RATE
    private val isReleased = AtomicBoolean(false)
    private val executor: ExecutorService = ThreadPoolExecutor(
        3,
        3,
        0L,
        TimeUnit.MILLISECONDS,
        ArrayBlockingQueue(8),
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
                volume = 0.55,
                withNoise = 0.35,
            )
        }
        playBuffer(samples)
    }

    fun playTokenMove() {
        val samples = ShortArray(msToSamples(100))
        mixTone(
            buffer = samples,
            startMs = 0,
            durationMs = 90,
            startFreq = 320.0,
            endFreq = 560.0,
            volume = 0.58
        )
        playBuffer(samples)
    }

    fun playTokenUnlock() {
        val samples = ShortArray(msToSamples(240))
        mixTone(samples, startMs = 0, durationMs = 100, startFreq = 523.25, endFreq = 523.25, volume = 0.56)
        mixTone(samples, startMs = 95, durationMs = 135, startFreq = 783.99, endFreq = 783.99, volume = 0.62)
        playBuffer(samples)
    }

    fun playCapture() {
        val samples = ShortArray(msToSamples(280))
        mixTone(samples, startMs = 0, durationMs = 150, startFreq = 520.0, endFreq = 120.0, volume = 0.72, withNoise = 0.18)
        mixTone(samples, startMs = 120, durationMs = 140, startFreq = 160.0, endFreq = 72.0, volume = 0.68)
        playBuffer(samples)
    }

    fun playHomeReached() {
        val samples = ShortArray(msToSamples(420))
        mixTone(samples, startMs = 0, durationMs = 120, startFreq = 523.25, endFreq = 523.25, volume = 0.58) // C5
        mixTone(samples, startMs = 110, durationMs = 120, startFreq = 659.25, endFreq = 659.25, volume = 0.58) // E5
        mixTone(samples, startMs = 220, durationMs = 190, startFreq = 783.99, endFreq = 783.99, volume = 0.66) // G5
        playBuffer(samples)
    }

    fun playBonusRoll() {
        val samples = ShortArray(msToSamples(200))
        mixTone(samples, startMs = 0, durationMs = 90, startFreq = 698.46, endFreq = 698.46, volume = 0.50)
        mixTone(samples, startMs = 75, durationMs = 115, startFreq = 1046.50, endFreq = 1046.50, volume = 0.56)
        playBuffer(samples)
    }

    fun playTurnForfeit() {
        val samples = ShortArray(msToSamples(320))
        mixTone(samples, startMs = 0, durationMs = 140, startFreq = 310.0, endFreq = 260.0, volume = 0.60)
        mixTone(samples, startMs = 140, durationMs = 170, startFreq = 220.0, endFreq = 165.0, volume = 0.64)
        playBuffer(samples)
    }

    fun playVictory() {
        val samples = ShortArray(msToSamples(780))
        mixTone(samples, startMs = 0, durationMs = 130, startFreq = 523.25, endFreq = 523.25, volume = 0.58) // C5
        mixTone(samples, startMs = 120, durationMs = 130, startFreq = 659.25, endFreq = 659.25, volume = 0.58) // E5
        mixTone(samples, startMs = 240, durationMs = 130, startFreq = 783.99, endFreq = 783.99, volume = 0.64) // G5
        mixTone(samples, startMs = 360, durationMs = 390, startFreq = 1046.50, endFreq = 1046.50, volume = 0.72) // C6
        playBuffer(samples)
    }

    fun playReset() {
        val samples = ShortArray(msToSamples(140))
        mixTone(samples, startMs = 0, durationMs = 120, startFreq = 440.0, endFreq = 330.0, volume = 0.48)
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
        if (!enabled || isReleased.get() || samples.isEmpty()) return

        try {
            executor.execute {
                if (isReleased.get() || !enabled) return@execute
                var track: AudioTrack? = null
                try {
                    val createdPair = buildStreamingTrack() ?: return@execute
                    val (created, chosenRate) = createdPair
                    track = created
                    val pcm = if (chosenRate == PRIMARY_SAMPLE_RATE) {
                        samples
                    } else {
                        downsampleHalf(samples)
                    }
                    if (pcm.isEmpty()) return@execute

                    created.setVolume(TRACK_VOLUME)
                    created.play()

                    var offset = 0
                    while (offset < pcm.size && !isReleased.get() && enabled) {
                        val written = created.write(pcm, offset, pcm.size - offset, AudioTrack.WRITE_BLOCKING)
                        if (written < 0) {
                            Log.w(TAG, "SFX AudioTrack write error=$written")
                            return@execute
                        }
                        if (written == 0) {
                            Thread.sleep(5L)
                        } else {
                            offset += written
                        }
                    }

                    // Wait until playback head drains (bounded) so the tail is never clipped.
                    val durationMs = (pcm.size * 1000L) / chosenRate
                    val deadlineMs = System.currentTimeMillis() + durationMs + 220L
                    while (!isReleased.get() && System.currentTimeMillis() < deadlineMs) {
                        val played = created.playbackHeadPosition.toLong() and 0xFFFFFFFFL
                        if (played >= pcm.size.toLong()) break
                        Thread.sleep(20L)
                    }
                    // Tiny safety margin for hardware mixer drain.
                    Thread.sleep(30L)
                } catch (_: InterruptedException) {
                    // Shutdown requested; exit quietly.
                } catch (t: Throwable) {
                    Log.w(TAG, "SFX playback error", t)
                } finally {
                    try {
                        if (track?.state == AudioTrack.STATE_INITIALIZED) {
                            track.pause()
                            track.flush()
                            track.stop()
                        }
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

    private fun buildStreamingTrack(): Pair<AudioTrack, Int>? {
        val rates = intArrayOf(PRIMARY_SAMPLE_RATE, FALLBACK_SAMPLE_RATE)
        for (rate in rates) {
            var created: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    rate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) {
                    Log.w(TAG, "Invalid minBuf=$minBuf for sampleRate=$rate")
                    continue
                }
                val bufferBytes = maxOf(minBuf * 2, 4096)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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
                    .setBufferSizeInBytes(bufferBytes)
                    .build()
                created = track
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    return track to rate
                }
                Log.w(TAG, "SFX AudioTrack not initialized for sampleRate=$rate (state=${track.state})")
                track.release()
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to build SFX AudioTrack for sampleRate=$rate", t)
                try {
                    created?.release()
                } catch (_: Throwable) {
                }
            }
        }
        return null
    }

    private fun downsampleHalf(src: ShortArray): ShortArray {
        val outSize = (src.size / 2).coerceAtLeast(1)
        return ShortArray(outSize) { idx ->
            val i = (idx * 2).coerceAtMost(src.lastIndex)
            src[i]
        }
    }
}
