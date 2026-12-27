package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure offline stereo healing soundscape designed specifically for heartbreak & late-night calm:
 * soft window rain (Paul Kellet pink noise stereo) blended with warm, slow ambient Rhodes chords
 * (Fmaj7 -> Dm7 -> Bbmaj7 -> Csus4) and gentle teardrop harmonic plinks.
 */
class HeartHealAudioEngine {
    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null

    @Volatile private var rainIntensity: Float = 0.65f
    @Volatile private var musicWarmth: Float = 0.72f
    @Volatile private var pendingReleaseBurst: Boolean = false

    fun setMix(rain: Float, music: Float) {
        rainIntensity = rain.coerceIn(0f, 1f)
        musicWarmth = music.coerceIn(0f, 1f)
    }

    /** Plays a gentle rising harp-like release chord when an unsent letter dissolves into rain. */
    fun triggerReleaseChime() {
        pendingReleaseBurst = true
    }

    fun start() {
        if (!running.compareAndSet(false, true)) return
        audioThread = Thread({ renderLoop() }, "HeartHealAudioThread").apply {
            priority = Thread.MIN_PRIORITY + 1
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        audioThread?.interrupt()
        audioThread = null
    }

    private fun renderLoop() {
        val sampleRate = 24_000
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) {
            running.set(false)
            return
        }

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, 4096))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            running.set(false)
            return
        }

        val frames = 512
        val pcm = ShortArray(frames * 2)
        val rng = Random(4042)
        val twoPiOverSr = (2.0 * PI) / sampleRate

        // Fmaj7 -> Dm7 -> Bbmaj7 -> Csus4 healing progression (warm, wistful, then hopeful)
        val chords = arrayOf(
            doubleArrayOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
            doubleArrayOf(146.83, 220.00, 261.63, 349.23), // Dm7
            doubleArrayOf(116.54, 174.61, 220.00, 293.66), // Bbmaj7
            doubleArrayOf(130.81, 174.61, 196.00, 261.63), // Csus4
        )
        val chordDurationSamples = sampleRate * 7L
        val voicePhases = DoubleArray(4)
        var chordIndex = 0
        var chordSamplePos = 0L

        // Gentle raindrop/teardrop Rhodes melody tone
        var dropPhase = 0.0
        var dropFreq = 523.25
        var dropEnv = 0.0
        var dropCooldown = sampleRate * 2

        // Stereo pink noise state for silky window rain
        var b0L = 0.0; var b1L = 0.0; var b2L = 0.0
        var b0R = 0.0; var b1R = 0.0; var b2R = 0.0

        try {
            track.play()
            while (running.get()) {
                if (pendingReleaseBurst) {
                    pendingReleaseBurst = false
                    dropFreq = chords[chordIndex][3] * 2.0
                    dropEnv = 0.42
                }
                val rainAmt = rainIntensity.toDouble()
                val musicAmt = musicWarmth.toDouble()
                val chord = chords[chordIndex]

                for (i in 0 until frames) {
                    // Advance slow 7-second chord cycle with silky fade-in & fade-out envelope
                    val normPos = chordSamplePos.toDouble() / chordDurationSamples
                    val env = when {
                        normPos < 0.22 -> normPos / 0.22
                        normPos > 0.72 -> (1.0 - normPos) / 0.28
                        else -> 1.0
                    }.coerceIn(0.0, 1.0)
                    val smoothEnv = env * env * (3.0 - 2.0 * env)

                    var padL = 0.0
                    var padR = 0.0
                    for (v in 0 until 4) {
                        voicePhases[v] += twoPiOverSr * chord[v]
                        if (voicePhases[v] > 2.0 * PI) voicePhases[v] -= 2.0 * PI
                        val fundamental = sin(voicePhases[v])
                        val overtone = sin(voicePhases[v] * 2.0) * 0.16
                        val w = if (v == 0) 0.34 else 0.21
                        val tone = (fundamental + overtone) * w
                        val pan = 0.35 + (v / 3.0) * 0.30
                        padL += tone * (1.0 - pan * 0.45)
                        padR += tone * (0.55 + pan * 0.45)
                    }
                    padL *= smoothEnv * 0.30 * musicAmt
                    padR *= smoothEnv * 0.30 * musicAmt

                    // Occasional soft piano harmonic note over the rain
                    dropCooldown--
                    if (dropCooldown <= 0) {
                        dropCooldown = sampleRate * 3 + rng.nextInt(sampleRate * 3)
                        val pick = chord[rng.nextInt(chord.size)]
                        dropFreq = if (rng.nextBoolean()) pick * 2.0 else pick
                        dropEnv = 0.16 * musicAmt
                    }
                    var dropTone = 0.0
                    if (dropEnv > 0.0005) {
                        dropPhase += twoPiOverSr * dropFreq
                        if (dropPhase > 2.0 * PI) dropPhase -= 2.0 * PI
                        dropTone = (sin(dropPhase) * 0.8 + sin(dropPhase * 2.0) * 0.2) * dropEnv
                        dropEnv *= exp(-0.000075)
                    }

                    // Silky Paul Kellet stereo pink noise rain on glass
                    val wL = rng.nextDouble() * 2.0 - 1.0
                    b0L = 0.997 * b0L + wL * 0.029
                    b1L = 0.985 * b1L + wL * 0.032
                    b2L = 0.950 * b2L + wL * 0.048
                    val rainL = (b0L + b1L + b2L + wL * 0.015) * 0.34 * rainAmt

                    val wR = rng.nextDouble() * 2.0 - 1.0
                    b0R = 0.997 * b0R + wR * 0.029
                    b1R = 0.985 * b1R + wR * 0.032
                    b2R = 0.950 * b2R + wR * 0.048
                    val rainR = (b0R + b1R + b2R + wR * 0.015) * 0.34 * rainAmt

                    val left = (rainL + padL + dropTone * 0.92).coerceIn(-0.92, 0.92)
                    val right = (rainR + padR + dropTone * 1.02).coerceIn(-0.92, 0.92)
                    pcm[i * 2] = (left * 32767.0).toInt().toShort()
                    pcm[i * 2 + 1] = (right * 32767.0).toInt().toShort()

                    chordSamplePos++
                    if (chordSamplePos >= chordDurationSamples) {
                        chordSamplePos = 0L
                        chordIndex = (chordIndex + 1) % chords.size
                    }
                }
                val startNs = System.nanoTime()
                val written = track.write(pcm, 0, pcm.size)
                val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                if (written <= 0 || elapsedMs < 2L) {
                    Thread.sleep(16L)
                }
            }
        } catch (_: Throwable) {
            // Gracefully exit when stopped
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}
