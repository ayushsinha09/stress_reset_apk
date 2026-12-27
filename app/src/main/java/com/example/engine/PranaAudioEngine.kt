package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.annotation.StringRes
import com.example.R
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class PranaFrequency(
    @StringRes val labelRes: Int,
    val baseHz: Double,
    val fifthHz: Double,
    val shimmerHz: Double,
) {
    HZ_432(R.string.prana_freq_432, baseHz = 108.0, fifthHz = 162.0, shimmerHz = 432.0),
    HZ_528(R.string.prana_freq_528, baseHz = 132.0, fifthHz = 198.0, shimmerHz = 528.0),
    OM_136(R.string.prana_freq_om, baseHz = 68.05, fifthHz = 136.1, shimmerHz = 272.2);

    fun next(): PranaFrequency = entries[(ordinal + 1) % entries.size]
}

/**
 * Stereo Indian Tanpura & Solfeggio singing-bowl drone that morphs harmonically
 * with the user's real breath energy, hum pitch, or touch pressure.
 */
class PranaAudioEngine {
    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null

    @Volatile private var frequency: PranaFrequency = PranaFrequency.HZ_432
    @Volatile private var targetResonance: Float = 0.08f
    @Volatile private var targetPitchNorm: Float = 0.25f
    @Volatile private var targetHumBoost: Float = 0f

    @Volatile private var pendingPingFreq: Double = 0.0
    @Volatile private var pendingPingGain: Float = 0f

    @Volatile var liveEnergy: Float = 0f
        private set

    fun setFrequency(freq: PranaFrequency) {
        frequency = freq
    }

    fun setResonance(energy: Float, pitchNorm: Float, isHum: Boolean) {
        targetResonance = energy.coerceIn(0f, 1f)
        targetPitchNorm = pitchNorm.coerceIn(0f, 1f)
        targetHumBoost = if (isHum) 1f else 0f
    }

    fun triggerHarmonicPing(normalizedX: Float) {
        val base = frequency.shimmerHz * 0.5
        val pentatonic = doubleArrayOf(1.0, 9.0 / 8.0, 5.0 / 4.0, 3.0 / 2.0, 5.0 / 3.0, 2.0)
        val idx = (normalizedX.coerceIn(0f, 0.999f) * pentatonic.size).toInt()
        pendingPingFreq = base * pentatonic[idx]
        pendingPingGain = 0.24f
    }

    fun start() {
        if (!running.compareAndSet(false, true)) return
        audioThread = Thread({ renderLoop() }, "PranaAudioThread").apply {
            priority = Thread.MIN_PRIORITY + 1
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        audioThread?.interrupt()
        audioThread = null
        liveEnergy = 0f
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
        val twoPiOverSr = (2.0 * PI) / sampleRate

        var pSa1 = 0.0
        var pPa = 0.0
        var pSa2 = 0.0
        var pShimL = 0.0
        var pShimR = 0.0
        var pLfo = 0.0
        var pPluckLfo = 0.0

        var pingPhase = 0.0
        var pingFreq = 432.0
        var pingEnv = 0.0
        var pingGain = 0.0

        var smoothRes = 0.05
        var smoothHum = 0.0
        var curBase = frequency.baseHz
        var curFifth = frequency.fifthHz
        var curShim = frequency.shimmerHz

        try {
            track.play()
            while (running.get()) {
                val targetFreq = frequency
                if (pendingPingGain > 0.001f) {
                    pingFreq = pendingPingFreq
                    pingGain = pendingPingGain.toDouble()
                    pingEnv = 1.0
                    pendingPingGain = 0f
                }

                var framePeak = 0.0
                for (i in 0 until frames) {
                    // Smooth frequency morph when switching 432 / 528 / 136 Hz
                    curBase += (targetFreq.baseHz - curBase) * 0.0008
                    curFifth += (targetFreq.fifthHz - curFifth) * 0.0008
                    curShim += (targetFreq.shimmerHz - curShim) * 0.0008
                    smoothRes += (targetResonance.toDouble() - smoothRes) * 0.0025
                    smoothHum += (targetHumBoost.toDouble() - smoothHum) * 0.0018

                    // Gentle tanpura cycle swell
                    pLfo += twoPiOverSr * 0.095
                    pPluckLfo += twoPiOverSr * 0.24
                    if (pLfo > 2.0 * PI) pLfo -= 2.0 * PI
                    if (pPluckLfo > 2.0 * PI) pPluckLfo -= 2.0 * PI

                    val swell = 0.72 + 0.28 * sin(pLfo)
                    val pluck = 0.55 + 0.45 * sin(pPluckLfo) * sin(pPluckLfo)

                    // Rich warm Sa-Pa-Sa tanpura overtone bed
                    pSa1 += twoPiOverSr * curBase
                    pPa += twoPiOverSr * curFifth
                    pSa2 += twoPiOverSr * (curBase * 2.0)
                    val pitchShimmerDetune = 1.0 + (targetPitchNorm - 0.3) * 0.003
                    pShimL += twoPiOverSr * (curShim * pitchShimmerDetune)
                    pShimR += twoPiOverSr * (curShim * pitchShimmerDetune + 0.75)

                    if (pSa1 > 2.0 * PI) pSa1 -= 2.0 * PI
                    if (pPa > 2.0 * PI) pPa -= 2.0 * PI
                    if (pSa2 > 2.0 * PI) pSa2 -= 2.0 * PI
                    if (pShimL > 2.0 * PI) pShimL -= 2.0 * PI
                    if (pShimR > 2.0 * PI) pShimR -= 2.0 * PI

                    val droneCore = sin(pSa1) * 0.36 +
                        sin(pSa1 * 2.0) * 0.14 * pluck +
                        sin(pPa) * 0.22 * swell +
                        sin(pSa2) * 0.18

                    // Breath/hum opens the celestial singing-bowl halo
                    val haloAmt = 0.04 + smoothRes * 0.24 + smoothHum * 0.16
                    val haloL = (sin(pShimL) * 0.68 + sin(pShimL * 1.5) * 0.32) * haloAmt
                    val haloR = (sin(pShimR) * 0.68 + sin(pShimR * 1.5) * 0.32) * haloAmt

                    // Optional soft bell ping on finger swirl or breath surge
                    var ping = 0.0
                    if (pingEnv > 0.0004) {
                        pingPhase += twoPiOverSr * pingFreq
                        if (pingPhase > 2.0 * PI) pingPhase -= 2.0 * PI
                        ping = (sin(pingPhase) * 0.75 + sin(pingPhase * 2.003) * 0.25) * pingEnv * pingGain
                        pingEnv *= exp(-0.000085)
                    }

                    val gain = 0.22 + smoothRes * 0.16
                    val left = (droneCore * gain + haloL + ping * 0.92).coerceIn(-0.92, 0.92)
                    val right = (droneCore * gain + haloR + ping * 1.05).coerceIn(-0.92, 0.92)

                    val a = kotlin.math.abs(left) + kotlin.math.abs(right)
                    if (a * 0.5 > framePeak) framePeak = a * 0.5

                    pcm[i * 2] = (left * 32767.0).toInt().toShort()
                    pcm[i * 2 + 1] = (right * 32767.0).toInt().toShort()
                }
                liveEnergy = framePeak.toFloat().coerceIn(0f, 1f)
                val startNs = System.nanoTime()
                val written = track.write(pcm, 0, pcm.size)
                val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                if (written <= 0 || elapsedMs < 2L) {
                    Thread.sleep(16L)
                }
            }
        } catch (_: Throwable) {
            // Audio output gracefully ends if stopped or interrupted
        } finally {
            liveEnergy = 0f
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}
