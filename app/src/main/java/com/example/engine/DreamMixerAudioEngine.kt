package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Indices for the 6 independent real-time stereo layers in DreamMixerAudioEngine. */
enum class MixerLayer(val index: Int) {
    RAIN(0),
    FIRE(1),
    OCEAN(2),
    BIRDS(3),
    CRICKETS(4),
    BOWL(5),
}

/** Pure helper returning the smooth linear fade multiplier during the final 30s of a sleep timer. */
fun computeSleepFadeGain(remainingSeconds: Int?): Float {
    if (remainingSeconds == null) return 1f
    return when {
        remainingSeconds <= 0 -> 0f
        remainingSeconds < 30 -> (remainingSeconds / 30f).coerceIn(0f, 1f)
        else -> 1f
    }
}

/**
 * 6-layer real-time stereo nature & sleep sound studio synthesized completely offline.
 * Includes anti-spin timing guard for non-blocking/mock AudioTrack environments.
 */
class DreamMixerAudioEngine {
    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null

    private val levels = FloatArray(MixerLayer.entries.size)
    @Volatile private var masterGain: Float = 1f

    fun setLevels(newLevels: FloatArray) {
        val count = minOf(levels.size, newLevels.size)
        for (i in 0 until count) {
            levels[i] = newLevels[i].coerceIn(0f, 1f)
        }
    }

    fun setLayerLevel(layer: MixerLayer, value: Float) {
        levels[layer.index] = value.coerceIn(0f, 1f)
    }

    fun setMasterGain(gain: Float) {
        masterGain = gain.coerceIn(0f, 1f)
    }

    fun start() {
        if (!running.compareAndSet(false, true)) return
        audioThread = Thread({ renderLoop() }, "DreamMixerAudioThread").apply {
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
        val rng = Random(8802)
        val twoPiOverSr = (2.0 * PI) / sampleRate

        // Stereo pink noise filters (Rain & Ocean)
        var rB0L = 0.0; var rB1L = 0.0; var rB2L = 0.0
        var rB0R = 0.0; var rB1R = 0.0; var rB2R = 0.0
        var fireLp = 0.0
        var crackleEnv = 0.0
        var oceanPhase = 0.0
        var oceanLpL = 0.0
        var oceanLpR = 0.0

        // Dawn bird (sparrow chirp + occasional soft koel koo-ooo)
        var birdPhase = 0.0
        var birdFreq = 2600.0
        var birdSlide = 0.0
        var birdEnv = 0.0
        var birdPan = 0.5
        var birdCooldown = sampleRate * 2

        // Summer night crickets
        var cricketCarrierPhase = 0.0
        var cricketPulsePhase = 0.0

        // 432 Hz singing bowl harmonic pad
        var bowlP1 = 0.0; var bowlP2 = 0.0; var bowlP3 = 0.0

        val smoothLevels = DoubleArray(MixerLayer.entries.size)
        var smoothMaster = masterGain.toDouble()

        try {
            track.play()
            while (running.get()) {
                val targetMaster = masterGain.toDouble()
                for (i in 0 until frames) {
                    smoothMaster += (targetMaster - smoothMaster) * 0.002
                    for (k in smoothLevels.indices) {
                        smoothLevels[k] += (levels[k].toDouble() - smoothLevels[k]) * 0.004
                    }

                    val rainVol = smoothLevels[MixerLayer.RAIN.index]
                    val fireVol = smoothLevels[MixerLayer.FIRE.index]
                    val oceanVol = smoothLevels[MixerLayer.OCEAN.index]
                    val birdsVol = smoothLevels[MixerLayer.BIRDS.index]
                    val cricketVol = smoothLevels[MixerLayer.CRICKETS.index]
                    val bowlVol = smoothLevels[MixerLayer.BOWL.index]

                    val wL = rng.nextDouble() * 2.0 - 1.0
                    val wR = rng.nextDouble() * 2.0 - 1.0

                    // 1. Night Rain (stereo pink noise)
                    var outL = 0.0
                    var outR = 0.0
                    if (rainVol > 0.005) {
                        rB0L = 0.997 * rB0L + wL * 0.029
                        rB1L = 0.985 * rB1L + wL * 0.032
                        rB2L = 0.950 * rB2L + wL * 0.048
                        rB0R = 0.997 * rB0R + wR * 0.029
                        rB1R = 0.985 * rB1R + wR * 0.032
                        rB2R = 0.950 * rB2R + wR * 0.048
                        outL += (rB0L + rB1L + rB2L + wL * 0.02) * 0.32 * rainVol
                        outR += (rB0R + rB1R + rB2R + wR * 0.02) * 0.32 * rainVol
                    }

                    // 2. Cozy Bonfire (low rumble + organic random wood crackles)
                    if (fireVol > 0.005) {
                        fireLp = fireLp * 0.97 + wL * 0.03
                        if (rng.nextInt(4800) == 0) {
                            crackleEnv = 0.35 + rng.nextDouble() * 0.55
                        }
                        val crackle = wR * crackleEnv
                        crackleEnv *= 0.993
                        val fSample = (fireLp * 0.9 + crackle * 0.42) * 0.42 * fireVol
                        outL += fSample * 1.05
                        outR += fSample * 0.92
                    }

                    // 3. Rolling Ocean Waves (slow left-to-right tidal swell)
                    if (oceanVol > 0.005) {
                        oceanPhase += twoPiOverSr * 0.11
                        if (oceanPhase > 2.0 * PI) oceanPhase -= 2.0 * PI
                        val swell = 0.28 + 0.72 * ((sin(oceanPhase) + 1.0) * 0.5)
                        oceanLpL = oceanLpL * 0.955 + wL * 0.045
                        oceanLpR = oceanLpR * 0.955 + wR * 0.045
                        val pan = (sin(oceanPhase - 0.6) + 1.0) * 0.5
                        outL += oceanLpL * swell * (0.65 + (1.0 - pan) * 0.45) * 0.95 * oceanVol
                        outR += oceanLpR * swell * (0.65 + pan * 0.45) * 0.95 * oceanVol
                    }

                    // 4. Dawn Birds (sparrows & distant Indian koel)
                    if (birdsVol > 0.005) {
                        birdCooldown--
                        if (birdCooldown <= 0) {
                            val isKoel = rng.nextInt(4) == 0
                            birdCooldown = sampleRate + rng.nextInt(sampleRate * 3)
                            birdPan = 0.15 + rng.nextDouble() * 0.70
                            if (isKoel) {
                                birdFreq = 780.0 + rng.nextDouble() * 110.0
                                birdSlide = -0.025
                                birdEnv = 0.12
                            } else {
                                birdFreq = 2400.0 + rng.nextDouble() * 1200.0
                                birdSlide = if (rng.nextBoolean()) 0.18 else -0.14
                                birdEnv = 0.09
                            }
                        }
                        if (birdEnv > 0.0005) {
                            birdFreq = (birdFreq + birdSlide).coerceIn(520.0, 4400.0)
                            birdPhase += twoPiOverSr * birdFreq
                            if (birdPhase > 2.0 * PI) birdPhase -= 2.0 * PI
                            val bTone = sin(birdPhase) * birdEnv * birdsVol
                            outL += bTone * (1.0 - birdPan)
                            outR += bTone * birdPan
                            birdEnv *= exp(-0.00038)
                        }
                    }

                    // 5. Shimmering Summer Crickets
                    if (cricketVol > 0.005) {
                        cricketCarrierPhase += twoPiOverSr * 4120.0
                        cricketPulsePhase += twoPiOverSr * 16.5
                        if (cricketCarrierPhase > 2.0 * PI) cricketCarrierPhase -= 2.0 * PI
                        if (cricketPulsePhase > 2.0 * PI) cricketPulsePhase -= 2.0 * PI
                        val chirp = ((sin(cricketPulsePhase) + 1.0) * 0.5).let { it * it * it }
                        val cTone = sin(cricketCarrierPhase) * chirp * 0.042 * cricketVol
                        outL += cTone * 0.75
                        outR += cTone * 1.15
                    }

                    // 6. Warm 432 Hz Singing Bowl Resonance
                    if (bowlVol > 0.005) {
                        bowlP1 += twoPiOverSr * 216.0
                        bowlP2 += twoPiOverSr * 432.0
                        bowlP3 += twoPiOverSr * 433.1
                        if (bowlP1 > 2.0 * PI) bowlP1 -= 2.0 * PI
                        if (bowlP2 > 2.0 * PI) bowlP2 -= 2.0 * PI
                        if (bowlP3 > 2.0 * PI) bowlP3 -= 2.0 * PI
                        val bL = (sin(bowlP1) * 0.55 + sin(bowlP2) * 0.35) * 0.20 * bowlVol
                        val bR = (sin(bowlP1) * 0.55 + sin(bowlP3) * 0.35) * 0.20 * bowlVol
                        outL += bL
                        outR += bR
                    }

                    val finalL = (outL * smoothMaster).coerceIn(-0.92, 0.92)
                    val finalR = (outR * smoothMaster).coerceIn(-0.92, 0.92)
                    pcm[i * 2] = (finalL * 32767.0).toInt().toShort()
                    pcm[i * 2 + 1] = (finalR * 32767.0).toInt().toShort()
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
