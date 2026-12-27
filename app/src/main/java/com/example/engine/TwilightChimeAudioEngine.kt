package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class ChimeTone(
    val displayName: String,
    val bpmLabel: String,
    val notesHz: FloatArray,
) {
    BAMBOO(
        displayName = "Deep Bamboo",
        bpmLabel = "56 bpm",
        notesHz = floatArrayOf(261.63f, 293.66f, 329.63f, 392.00f, 440.00f, 523.25f, 587.33f),
    ),
    BRONZE(
        displayName = "Bronze Bell",
        bpmLabel = "52 bpm",
        notesHz = floatArrayOf(293.66f, 329.63f, 369.99f, 440.00f, 493.88f, 587.33f, 659.25f),
    ),
    CRYSTAL(
        displayName = "Crystal Glow",
        bpmLabel = "60 bpm",
        notesHz = floatArrayOf(523.25f, 587.33f, 659.25f, 783.99f, 880.00f, 1046.50f, 1174.66f),
    ),
}

enum class FireflyDensity(val label: String, val count: Int) {
    SOFT("Soft", 12),
    MACRO("Macro", 24),
    SWARM("Swarm", 42),
}

enum class ChimeFlowMode(val label: String) {
    AMBIENT("Rhythmic"),
    TOUCH_ONLY("Touch Only"),
}

private class ChimeVoice {
    @Volatile var active = false
    var age = 0f
    var freq = 440f
    var amp = 0f
    var pan = 0.5f
    var tone = ChimeTone.BAMBOO
}

/**
 * Interactive stereo harmonic wind chime synthesizer for Twilight Grove.
 * Supports 3 distinct acoustic timbres (Deep Bamboo, Bronze Bell, Crystal Glow),
 * soft twilight bamboo breeze underneath, rhythmic 56 bpm auto-chimes,
 * and live energy telemetry for the synchronized golden waveform UI.
 */
class TwilightChimeAudioEngine {

    @Volatile private var running = false
    @Volatile private var muted = false
    @Volatile var chimeTone: ChimeTone = ChimeTone.BAMBOO
    @Volatile var flowMode: ChimeFlowMode = ChimeFlowMode.AMBIENT
    @Volatile var liveEnergy: Float = 0f
        private set

    private val voices = Array(8) { ChimeVoice() }
    private var voiceCursor = 0
    private var audioThread: Thread? = null
    private val rng = Random(4207)

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
    }

    /** Trigger a specific chime tube or harmonic pitch from touch weaving (normalizedX in 0..1). */
    fun triggerNote(normalizedX: Float, velocity: Float = 0.72f, panOverride: Float? = null) {
        val tone = chimeTone
        val idx = (normalizedX * (tone.notesHz.size - 1)).toInt().coerceIn(0, tone.notesHz.lastIndex)
        val freq = tone.notesHz[idx]
        val pan = (panOverride ?: normalizedX).coerceIn(0.12f, 0.88f)
        spawnVoice(freq = freq, amp = (0.16f + velocity * 0.20f).coerceIn(0.12f, 0.36f), pan = pan, tone = tone)
    }

    /** Trigger a specific tube index (0..4) directly when dragging across the hanging chime. */
    fun triggerTube(tubeIndex: Int, velocity: Float = 0.85f) {
        val tone = chimeTone
        val idx = tubeIndex.coerceIn(0, tone.notesHz.lastIndex)
        val pan = 0.32f + (tubeIndex.coerceIn(0, 4) / 4f) * 0.36f
        spawnVoice(freq = tone.notesHz[idx], amp = (0.19f + velocity * 0.16f).coerceIn(0.14f, 0.36f), pan = pan, tone = tone)
    }

    private fun spawnVoice(freq: Float, amp: Float, pan: Float, tone: ChimeTone) {
        val v = voices[voiceCursor]
        voiceCursor = (voiceCursor + 1) % voices.size
        v.freq = freq
        v.amp = amp
        v.pan = pan
        v.tone = tone
        v.age = 0f
        v.active = true
    }

    fun start() {
        if (running) return
        running = true
        audioThread = thread(name = "TwilightChimeEngine", isDaemon = true) {
            val sampleRate = 24000
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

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
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBuf * 2)
                    .build()
            } catch (_: Exception) {
                running = false
                return@thread
            }

            try {
                track.play()
                val frames = 512
                val stereoBuf = ShortArray(frames * 2)
                var sampleIdx = 0L
                var nextAutoSample = (sampleRate * 0.65f).toLong()

                // Soft twilight bamboo breeze pink noise states
                var b0L = 0f; var b1L = 0f; var b2L = 0f; var lpL = 0f
                var b0R = 0f; var b1R = 0f; var b2R = 0f; var lpR = 0f

                while (running) {
                    var peak = 0f
                    val isMuted = muted
                    val toneNow = chimeTone
                    val isAmbient = flowMode == ChimeFlowMode.AMBIENT

                    for (i in 0 until frames) {
                        val t = sampleIdx.toFloat() / sampleRate

                        // Gentle rhythmic auto-breeze chimes (~56 bpm calm spacing)
                        if (isAmbient && !isMuted && sampleIdx >= nextAutoSample) {
                            val idx = rng.nextInt(toneNow.notesHz.size)
                            val pan = 0.24f + rng.nextFloat() * 0.52f
                            spawnVoice(
                                freq = toneNow.notesHz[idx],
                                amp = 0.14f + rng.nextFloat() * 0.10f,
                                pan = pan,
                                tone = toneNow,
                            )
                            val intervalSec = when (toneNow) {
                                ChimeTone.BAMBOO -> 1.07f + rng.nextFloat() * 0.72f
                                ChimeTone.BRONZE -> 1.35f + rng.nextFloat() * 0.90f
                                ChimeTone.CRYSTAL -> 0.95f + rng.nextFloat() * 0.68f
                            }
                            nextAutoSample = sampleIdx + (intervalSec * sampleRate).toLong()
                        }

                        var outL = 0f
                        var outR = 0f

                        // Soft twilight mist breeze behind chimes
                        val wL = rng.nextFloat() * 2f - 1f
                        val wR = rng.nextFloat() * 2f - 1f
                        b0L = 0.99765f * b0L + wL * 0.099f
                        b1L = 0.96300f * b1L + wL * 0.296f
                        b2L = 0.57000f * b2L + wL * 1.052f
                        b0R = 0.99765f * b0R + wR * 0.099f
                        b1R = 0.96300f * b1R + wR * 0.296f
                        b2R = 0.57000f * b2R + wR * 1.052f
                        val breeze = 0.55f + 0.45f * sin(t * 0.18f)
                        val pL = (b0L + b1L + b2L) * 0.025f
                        val pR = (b0R + b1R + b2R) * 0.025f
                        lpL += (pL - lpL) * 0.08f
                        lpR += (pR - lpR) * 0.08f
                        outL += lpL * breeze
                        outR += lpR * breeze

                        // Mix active chime voices
                        for (v in voices) {
                            if (!v.active) continue
                            val a = v.age
                            val attack = (a / 0.008f).coerceAtMost(1f)
                            val sample = when (v.tone) {
                                ChimeTone.BAMBOO -> {
                                    // Hollow woody bamboo tube: warm fundamental + gentle 2.76x overtone
                                    val w = 2f * PI.toFloat() * v.freq * a
                                    val env = attack * exp(-a * 1.45f)
                                    val body = sin(w) * 0.72f +
                                        sin(w * 2.0f) * 0.14f * exp(-a * 3.8f) +
                                        sin(w * 2.76f) * 0.14f * exp(-a * 5.2f)
                                    body * env * v.amp
                                }
                                ChimeTone.BRONZE -> {
                                    // Shimmering resonant bronze bell with long singing tail
                                    val w = 2f * PI.toFloat() * v.freq * a
                                    val env = attack * exp(-a * 0.72f)
                                    val bell = sin(w) * 0.55f +
                                        sin(w * 2.01f) * 0.24f * exp(-a * 0.9f) +
                                        sin(w * 2.98f) * 0.13f * exp(-a * 1.6f) +
                                        sin(w * 4.12f) * 0.08f * exp(-a * 2.9f)
                                    bell * env * v.amp
                                }
                                ChimeTone.CRYSTAL -> {
                                    // Pure glassy glowing harmonic chime with soft slow beat shimmer
                                    val w = 2f * PI.toFloat() * v.freq * a
                                    val env = attack * exp(-a * 0.95f)
                                    val shimmer = 0.85f + 0.15f * sin(a * 6.5f)
                                    val glass = (sin(w) * 0.75f + sin(w * 1.5f) * 0.12f + sin(w * 3.0f) * 0.13f) * shimmer
                                    glass * env * v.amp
                                }
                            }
                            outL += sample * (1f - v.pan * 0.75f)
                            outR += sample * (0.25f + v.pan * 0.75f)

                            v.age += 1f / sampleRate
                            val maxAge = if (v.tone == ChimeTone.BRONZE) 6.2f else 4.2f
                            if (v.age > maxAge) v.active = false
                        }

                        if (isMuted) {
                            outL = 0f
                            outR = 0f
                        }

                        val cL = outL.coerceIn(-0.92f, 0.92f)
                        val cR = outR.coerceIn(-0.92f, 0.92f)
                        val absMax = maxOf(abs(cL), abs(cR))
                        if (absMax > peak) peak = absMax

                        stereoBuf[i * 2] = (cL * 32767f).toInt().toShort()
                        stereoBuf[i * 2 + 1] = (cR * 32767f).toInt().toShort()
                        sampleIdx++
                    }

                    // Smooth real-time waveform envelope readout
                    val targetE = (peak * 2.6f).coerceIn(0f, 1f)
                    liveEnergy = liveEnergy * 0.72f + targetE * 0.28f

                    track.write(stereoBuf, 0, stereoBuf.size)
                }
            } catch (_: Exception) {
                // Safe exit on close/pause
            } finally {
                liveEnergy = 0f
                try {
                    track.stop()
                } catch (_: Exception) {}
                track.release()
            }
        }
    }

    fun stop() {
        running = false
        liveEnergy = 0f
        audioThread?.join(250)
        audioThread = null
    }
}
