package com.example.graphics

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural motorsport engine + drift tire audio synthesizer.
 * Safe against lifecycle transitions and emulator audio limitations.
 */
class EngineSoundManager {
    @Volatile
    private var running = false
    @Volatile
    private var muted = true
    @Volatile
    private var targetRpm = 0.16f
    @Volatile
    private var isDrifting = false
    @Volatile
    private var isNitro = false

    private var audioThread: Thread? = null

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
    }

    fun updateTelemetry(rpmNorm: Float, drifting: Boolean, nitro: Boolean) {
        targetRpm = rpmNorm.coerceIn(0.12f, 1.0f)
        isDrifting = drifting
        isNitro = nitro
    }

    fun start() {
        if (running) return
        running = true
        audioThread = thread(start = true, isDaemon = true, name = "ApexEngineAudio") {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (minBuf <= 0) return@thread

            val track = runCatching {
                AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuf.coerceAtLeast(1024))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@thread

            val buffer = ShortArray(512)
            var phase = 0.0
            var phase2 = 0.0
            var smoothRpm = 0.16f

            runCatching {
                track.play()
                while (running) {
                    if (muted) {
                        buffer.fill(0)
                        track.write(buffer, 0, buffer.size)
                        Thread.sleep(20)
                        continue
                    }

                    smoothRpm += (targetRpm - smoothRpm) * 0.15f
                    val baseFreq = 58.0 + smoothRpm * 165.0 + if (isNitro) 38.0 else 0.0
                    val step1 = (2.0 * PI * baseFreq) / sampleRate
                    val step2 = (2.0 * PI * baseFreq * 1.98) / sampleRate

                    for (i in buffer.indices) {
                        phase += step1
                        phase2 += step2
                        if (phase > 2.0 * PI) phase -= 2.0 * PI
                        if (phase2 > 2.0 * PI) phase2 -= 2.0 * PI

                        val engineWave = sin(phase) * 0.55 + sin(phase2) * 0.30 + sin(phase * 3.0) * 0.15
                        val screech = if (isDrifting) (Random.nextFloat() - 0.5f) * 0.25 else 0.0
                        val sample = ((engineWave * (0.14 + smoothRpm * 0.14) + screech) * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = sample.toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                }
            }
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    fun stop() {
        running = false
        audioThread = null
    }
}
