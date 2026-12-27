package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.SanctuaryScene
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline STEREO procedural soundscape engine using Paul Kellet pink-noise filtering,
 * natural multi-species birdsong synthesis (morning sparrows, nostalgic koel/cuckoo calls,
 * alpine thrush & mountain eagle glides), distant temple bell / singing bowl harmonics,
 * and rich stereo ocean/river/hearth beds tailored to all 12 3D sanctuaries.
 */
class AmbientAudioEngine {

    @Volatile private var running = false
    @Volatile private var activeScene: SanctuaryScene = SanctuaryScene.RIVERSIDE
    @Volatile private var stressLevel: Int = 7
    private var audioThread: Thread? = null

    fun setScene(scene: SanctuaryScene) {
        activeScene = scene
    }

    fun setStressLevel(level: Int) {
        stressLevel = level.coerceIn(1, 10)
    }

    fun start() {
        if (running) return
        running = true
        audioThread = thread(name = "AmbientSoundEngine", isDaemon = true) {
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
                val rng = Random(2026)

                val pinkL = PinkFilter()
                val pinkR = PinkFilter()
                val birds = BirdChorus(sampleRate, rng)
                val bell = HarmonicBell(sampleRate)

                var lpL1 = 0f; var lpL2 = 0f
                var lpR1 = 0f; var lpR2 = 0f
                var sampleIdx = 0L
                var fadeIn = 0f
                var nextBellSample = (sampleRate * 4L)
                var prevScene = activeScene
                var softFlutePhase = 0f
                var softFluteTarget = 293.66f
                var nextFluteSwitch = sampleRate * 7L

                while (running) {
                    val scene = activeScene
                    if (scene != prevScene) {
                        prevScene = scene
                        birds.resetForScene(scene, sampleIdx)
                        nextBellSample = sampleIdx + sampleRate * 2L
                    }
                    val sNorm = ((stressLevel - 1) / 9f).coerceIn(0f, 1f)
                    val masterGain = 0.25f + sNorm * 0.06f

                    for (i in 0 until frames) {
                        val t = sampleIdx.toFloat() / sampleRate
                        val nL = pinkL.process(rng.nextFloat() * 2f - 1f)
                        val nR = pinkR.process(rng.nextFloat() * 2f - 1f)
                        val wRaw = rng.nextFloat() * 2f - 1f
                        fadeIn = (fadeIn + 0.00014f).coerceAtMost(1f)

                        var outL = 0f
                        var outR = 0f

                        when (scene) {
                            SanctuaryScene.DAWN_VILLAGE -> {
                                // Nostalgic village morning: warm breeze + gentle pond stream + rich dawn birds + distant temple bell
                                val breeze = 0.55f + 0.45f * sin(t * 0.16f + sin(t * 0.07f))
                                lpL1 += (nL - lpL1) * (0.045f + 0.03f * breeze)
                                lpR1 += (nR - lpR1) * (0.040f + 0.03f * breeze)
                                lpL2 += (lpL1 - lpL2) * 0.11f
                                lpR2 += (lpR1 - lpR2) * 0.11f
                                outL = lpL2 * (0.72f * breeze)
                                outR = lpR2 * (0.72f * breeze)

                                // Occasional soft bansuri-like warm drone swell
                                if (sampleIdx >= nextFluteSwitch) {
                                    val raga = floatArrayOf(261.63f, 293.66f, 329.63f, 392.00f, 440.00f)
                                    softFluteTarget = raga[rng.nextInt(raga.size)]
                                    nextFluteSwitch = sampleIdx + (sampleRate * (5L + rng.nextInt(5)))
                                }
                                softFlutePhase += (2f * PI.toFloat() * softFluteTarget) / sampleRate
                                val fluteEnv = (sin(t * 0.28f) * 0.5f + 0.5f).let { it * it }
                                val flute = (sin(softFlutePhase) + 0.22f * sin(softFlutePhase * 2f)) * 0.042f * fluteEnv
                                outL += flute * 0.9f
                                outR += flute * 1.05f

                                // Distant warm temple bell
                                if (sampleIdx >= nextBellSample) {
                                    bell.strike(freq = if (rng.nextBoolean()) 392.0f else 440.0f, amp = 0.15f, decay = 0.999935f)
                                    nextBellSample = sampleIdx + sampleRate * (11L + rng.nextInt(8))
                                }
                                val (bL, bR) = bell.next()
                                outL += bL; outR += bR

                                // Lush morning birdsong (sparrows + nostalgic koel + thrush)
                                val (cL, cR) = birds.next(scene, sampleIdx)
                                outL += cL; outR += cR
                            }

                            SanctuaryScene.HIMALAYAN_PEAK -> {
                                // Crisp high-altitude stereo mountain wind + Tibetan singing bowl + soaring birds
                                val gustL = 0.5f + 0.5f * sin(t * 0.19f + sin(t * 0.08f))
                                val gustR = 0.5f + 0.5f * sin(t * 0.17f + 1.1f + sin(t * 0.06f))
                                lpL1 += (nL - lpL1) * (0.04f + 0.065f * gustL)
                                lpR1 += (nR - lpR1) * (0.04f + 0.065f * gustR)
                                lpL2 += (lpL1 - lpL2) * 0.09f
                                lpR2 += (lpR1 - lpR2) * 0.09f
                                outL = lpL2 * (0.65f + gustL * 0.55f)
                                outR = lpR2 * (0.65f + gustR * 0.55f)

                                // Warm resonant alpine bowl shimmer
                                val swell = 0.58f + 0.42f * sin(t * 0.11f)
                                val pad = (sin(2f * PI.toFloat() * 130.81f * t) * 0.42f +
                                    sin(2f * PI.toFloat() * 196.00f * t) * 0.28f +
                                    sin(2f * PI.toFloat() * 261.63f * t) * 0.15f) * 0.14f * swell
                                outL += pad * 0.95f; outR += pad * 1.05f

                                if (sampleIdx >= nextBellSample) {
                                    bell.strike(freq = 261.63f, amp = 0.16f, decay = 0.99995f)
                                    nextBellSample = sampleIdx + sampleRate * (13L + rng.nextInt(7))
                                }
                                val (bL, bR) = bell.next()
                                outL += bL; outR += bR

                                val (cL, cR) = birds.next(scene, sampleIdx)
                                outL += cL; outR += cR
                            }

                            SanctuaryScene.RIVERSIDE -> {
                                // Wide stereo flowing mountain stream + gentle babble + distant riverbank birds
                                val cutL = 0.09f + 0.05f * sin(t * 0.41f) + sNorm * 0.04f
                                val cutR = 0.09f + 0.05f * sin(t * 0.36f + 1.4f) + sNorm * 0.04f
                                lpL1 += (nL - lpL1) * cutL
                                lpR1 += (nR - lpR1) * cutR
                                lpL2 += (lpL1 - lpL2) * 0.16f
                                lpR2 += (lpR1 - lpR2) * 0.16f
                                outL = lpL2 * 1.45f * (0.85f + 0.15f * sin(t * 0.22f))
                                outR = lpR2 * 1.45f * (0.85f + 0.15f * sin(t * 0.25f + 0.9f))
                                val (cL, cR) = birds.next(scene, sampleIdx)
                                outL += cL * 0.72f; outR += cR * 0.72f
                            }

                            SanctuaryScene.PINE_FOREST -> {
                                // Soft stereo pine canopy wind + wood-thrush song + subtle low drone
                                val gL = 0.55f + 0.45f * sin(t * 0.21f + sin(t * 0.09f))
                                val gR = 0.55f + 0.45f * sin(t * 0.18f + 1.2f)
                                lpL1 += (nL - lpL1) * (0.045f + 0.045f * gL)
                                lpR1 += (nR - lpR1) * (0.045f + 0.045f * gR)
                                lpL2 += (lpL1 - lpL2) * 0.10f
                                lpR2 += (lpR1 - lpR2) * 0.10f
                                val drone = (sin(2f * PI.toFloat() * 146.83f * t) +
                                    sin(2f * PI.toFloat() * 220f * t) * 0.42f) * 0.045f
                                outL = lpL2 * 1.1f * gL + drone
                                outR = lpR2 * 1.1f * gR + drone
                                val (cL, cR) = birds.next(scene, sampleIdx)
                                outL += cL * 0.85f; outR += cR * 0.85f
                            }

                            SanctuaryScene.GOLDEN_MOUNTAIN -> {
                                lpL1 += (nL - lpL1) * 0.04f
                                lpR1 += (nR - lpR1) * 0.036f
                                val swell = 0.65f + 0.35f * sin(t * 0.14f)
                                val bowl = (sin(2f * PI.toFloat() * 130.81f * t) * 0.48f +
                                    sin(2f * PI.toFloat() * 196.00f * t) * 0.32f +
                                    sin(2f * PI.toFloat() * 261.63f * t) * 0.20f) * 0.19f * swell
                                outL = lpL1 * 0.62f + bowl
                                outR = lpR1 * 0.62f + bowl * 0.96f
                                val (cL, cR) = birds.next(scene, sampleIdx)
                                outL += cL * 0.55f; outR += cR * 0.55f
                            }

                            SanctuaryScene.AURORA_FJORD -> {
                                lpL1 += (nL - lpL1) * 0.055f
                                lpR1 += (nR - lpR1) * 0.050f
                                val breath = 0.55f + 0.45f * sin(t * 0.11f)
                                val pL = (sin(2f * PI.toFloat() * 110.0f * t) * 0.45f +
                                    sin(2f * PI.toFloat() * 164.81f * t) * 0.34f +
                                    sin(2f * PI.toFloat() * 246.94f * t) * 0.2f * (0.5f + 0.5f * sin(t * 0.23f))) * 0.22f * breath
                                val pR = (sin(2f * PI.toFloat() * 110.2f * t) * 0.45f +
                                    sin(2f * PI.toFloat() * 165.0f * t) * 0.34f +
                                    sin(2f * PI.toFloat() * 246.6f * t) * 0.2f * (0.5f + 0.5f * cosWave(t * 0.21f))) * 0.22f * breath
                                outL = lpL1 * 0.36f + pL
                                outR = lpR1 * 0.36f + pR
                            }

                            SanctuaryScene.ZEN_GARDEN -> {
                                lpL1 += (nL - lpL1) * (0.18f + sNorm * 0.06f)
                                lpR1 += (nR - lpR1) * (0.18f + sNorm * 0.06f)
                                if (sampleIdx >= nextBellSample) {
                                    val notes = floatArrayOf(392.0f, 440.0f, 523.25f)
                                    bell.strike(notes[rng.nextInt(notes.size)], 0.16f, 0.99991f)
                                    nextBellSample = sampleIdx + sampleRate * (6L + rng.nextInt(4))
                                }
                                val (bL, bR) = bell.next()
                                outL = lpL1 * 0.72f + bL
                                outR = lpR1 * 0.72f + bR
                            }

                            SanctuaryScene.STARLIGHT_OCEAN -> {
                                val waveCycle = (sin(t * 0.54f) * 0.5f + 0.5f)
                                val waveEnv = waveCycle * waveCycle
                                val cut = 0.03f + waveEnv * 0.12f
                                lpL1 += (nL - lpL1) * cut
                                lpR1 += (nR - lpR1) * (cut * 0.96f)
                                lpL2 += (lpL1 - lpL2) * 0.11f
                                lpR2 += (lpR1 - lpR2) * 0.11f
                                val pan = 0.85f + 0.15f * sin(t * 0.27f)
                                outL = lpL2 * (1.15f + waveEnv * 1.15f) * pan
                                outR = lpR2 * (1.15f + waveEnv * 1.15f) * (2f - pan)
                            }

                            SanctuaryScene.SUNSET_DESERT -> {
                                val sweep = 0.5f + 0.5f * sin(t * 0.16f)
                                lpL1 += (nL - lpL1) * (0.035f + 0.045f * sweep)
                                lpR1 += (nR - lpR1) * (0.032f + 0.045f * sweep)
                                val bowl = (sin(2f * PI.toFloat() * 110f * t) * 0.45f +
                                    sin(2f * PI.toFloat() * 165f * t) * 0.28f) * (0.14f + 0.08f * sweep)
                                outL = lpL1 * 0.78f + bowl
                                outR = lpR1 * 0.78f + bowl
                            }

                            SanctuaryScene.LOTUS_LAGOON -> {
                                lpL1 += (nL - lpL1) * (0.06f + 0.03f * sin(t * 0.28f))
                                lpR1 += (nR - lpR1) * (0.06f + 0.03f * sin(t * 0.25f + 1.0f))
                                lpL2 += (lpL1 - lpL2) * 0.10f
                                lpR2 += (lpR1 - lpR2) * 0.10f
                                if (sampleIdx >= nextBellSample) {
                                    val notes = floatArrayOf(293.66f, 329.63f, 392.0f, 440.0f, 523.25f)
                                    bell.strike(notes[rng.nextInt(notes.size)], 0.15f, 0.99990f)
                                    nextBellSample = sampleIdx + sampleRate * (5L + rng.nextInt(4))
                                }
                                val (bL, bR) = bell.next()
                                outL = lpL2 * 0.85f + bL
                                outR = lpR2 * 0.85f + bR
                            }

                            SanctuaryScene.SNOWY_CABIN -> {
                                val gust = 0.6f + 0.4f * sin(t * 0.19f)
                                lpL1 += (nL - lpL1) * 0.04f
                                lpR1 += (nR - lpR1) * 0.04f
                                lpL2 += (lpL1 - lpL2) * 0.08f
                                lpR2 += (lpR1 - lpR2) * 0.08f
                                val popL = if (rng.nextFloat() < 0.0005f) rng.nextFloat() * 0.65f * wRaw else 0f
                                val popR = if (rng.nextFloat() < 0.0005f) rng.nextFloat() * 0.65f * wRaw else 0f
                                outL = lpL2 * 0.88f * gust + popL * 0.55f
                                outR = lpR2 * 0.88f * gust + popR * 0.55f
                            }

                            SanctuaryScene.COSMIC_NEBULA -> {
                                val slow = 0.55f + 0.45f * sin(t * 0.09f)
                                val lowL = sin(2f * PI.toFloat() * 82.41f * t) * 0.36f +
                                    sin(2f * PI.toFloat() * 123.47f * t) * 0.26f +
                                    sin(2f * PI.toFloat() * 164.81f * t) * 0.18f * slow
                                val lowR = sin(2f * PI.toFloat() * 82.61f * t) * 0.36f +
                                    sin(2f * PI.toFloat() * 123.27f * t) * 0.26f +
                                    sin(2f * PI.toFloat() * 246.94f * t) * 0.12f * (1f - slow)
                                lpL1 += (nL - lpL1) * 0.025f
                                lpR1 += (nR - lpR1) * 0.025f
                                outL = lowL * 0.30f + lpL1 * 0.22f
                                outR = lowR * 0.30f + lpR1 * 0.22f
                            }
                        }

                        val clampedL = (outL * masterGain * fadeIn).coerceIn(-0.92f, 0.92f)
                        val clampedR = (outR * masterGain * fadeIn).coerceIn(-0.92f, 0.92f)
                        stereoBuf[i * 2] = (clampedL * 32767f).toInt().toShort()
                        stereoBuf[i * 2 + 1] = (clampedR * 32767f).toInt().toShort()
                        sampleIdx++
                    }
                    track.write(stereoBuf, 0, stereoBuf.size)
                }
            } catch (_: Exception) {
                // Safe exit on pause/interrupt
            } finally {
                try {
                    track.stop()
                } catch (_: Exception) {}
                track.release()
            }
        }
    }

    fun stop() {
        running = false
        audioThread?.join(250)
        audioThread = null
    }
}

private fun cosWave(x: Float): Float = sin(x + (PI * 0.5).toFloat())

/** Paul Kellet 3-pole pink noise filter — warm, silky, non-hissy organic air/water texture. */
private class PinkFilter {
    private var b0 = 0f
    private var b1 = 0f
    private var b2 = 0f

    fun process(white: Float): Float {
        b0 = 0.99765f * b0 + white * 0.0990460f
        b1 = 0.96300f * b1 + white * 0.2965164f
        b2 = 0.57000f * b2 + white * 1.0526913f
        return (b0 + b1 + b2 + white * 0.1848f) * 0.24f
    }
}

/** Inharmonic metallic temple bell / singing bowl with warm stereo shimmer decay. */
private class HarmonicBell(private val sampleRate: Int) {
    private var env = 0f
    private var freq = 392f
    private var phase = 0f
    private var decay = 0.99993f

    fun strike(freq: Float, amp: Float, decay: Float) {
        this.freq = freq
        this.env = amp
        this.decay = decay
        this.phase = 0f
    }

    fun next(): Pair<Float, Float> {
        if (env < 0.0004f) return 0f to 0f
        phase += 1f / sampleRate
        val w = 2f * PI.toFloat() * freq * phase
        val s1 = sin(w) * 0.62f
        val s2 = sin(w * 2.02f) * 0.24f * exp(-phase * 0.45f)
        val s3 = sin(w * 3.01f) * 0.14f * exp(-phase * 0.85f)
        val base = (s1 + s2 + s3) * env
        env *= decay
        val shimmer = 0.85f + 0.15f * sin(phase * 3.2f)
        return (base * shimmer) to (base * (1.7f - shimmer))
    }
}

private enum class BirdCallType {
    SPARROW_CHIRP,
    KOEL_CALL,
    THRUSH_FLUTE,
    MOUNTAIN_GLIDE,
}

private class ActiveBirdVoice {
    var active = false
    var type = BirdCallType.SPARROW_CHIRP
    var age = 0f
    var duration = 0.2f
    var phase = 0f
    var fStart = 2600f
    var fEnd = 3600f
    var amp = 0.12f
    var pan = 0.5f // 0 = left, 1 = right
    var repeatLeft = 0
    var gapSamples = 0
}

/** Realistic overlapping stereo birdsong synthesizer with species-appropriate morning calls. */
private class BirdChorus(private val sampleRate: Int, private val rng: Random) {
    private val voices = Array(3) { ActiveBirdVoice() }
    private var nextSpawnSample = sampleRate / 2L

    fun resetForScene(scene: SanctuaryScene, currentSample: Long) {
        voices.forEach { it.active = false; it.repeatLeft = 0 }
        nextSpawnSample = currentSample + (if (scene == SanctuaryScene.DAWN_VILLAGE) sampleRate / 3L else sampleRate * 2L)
    }

    fun next(scene: SanctuaryScene, sampleIdx: Long): Pair<Float, Float> {
        if (sampleIdx >= nextSpawnSample) {
            spawn(scene)
            val delaySec = when (scene) {
                SanctuaryScene.DAWN_VILLAGE -> 1.3f + rng.nextFloat() * 2.4f
                SanctuaryScene.PINE_FOREST -> 2.4f + rng.nextFloat() * 3.8f
                SanctuaryScene.HIMALAYAN_PEAK -> 4.2f + rng.nextFloat() * 5.2f
                else -> 3.5f + rng.nextFloat() * 5.0f
            }
            nextSpawnSample = sampleIdx + (delaySec * sampleRate).toLong()
        }

        var sumL = 0f
        var sumR = 0f
        for (v in voices) {
            if (!v.active) {
                if (v.repeatLeft > 0) {
                    if (v.gapSamples > 0) {
                        v.gapSamples--
                    } else {
                        v.active = true
                        v.age = 0f
                        v.phase = 0f
                        v.repeatLeft--
                        v.fStart *= 0.96f + rng.nextFloat() * 0.08f
                        v.fEnd *= 0.95f + rng.nextFloat() * 0.10f
                    }
                }
                continue
            }

            val p = (v.age / v.duration).coerceIn(0f, 1f)
            val env = sin(p * PI.toFloat()).let { it * it }
            val freq: Float = when (v.type) {
                BirdCallType.SPARROW_CHIRP -> {
                    // Quick expressive arched chirp
                    val arch = sin(p * PI.toFloat())
                    v.fStart + (v.fEnd - v.fStart) * arch
                }
                BirdCallType.KOEL_CALL -> {
                    // Warm nostalgic rising "koo-ooo" with soft breathy vibrato
                    val glide = if (p < 0.35f) (p / 0.35f) * 0.65f else 0.65f + ((p - 0.35f) / 0.65f) * 0.35f
                    val vibrato = sin(v.age * 2f * PI.toFloat() * 5.4f) * 14f * p
                    v.fStart + (v.fEnd - v.fStart) * glide + vibrato
                }
                BirdCallType.THRUSH_FLUTE -> {
                    // Curved liquid melodic flute whistle
                    val bend = sin(p * PI.toFloat() * 1.1f)
                    v.fStart + (v.fEnd - v.fStart) * bend + sin(v.age * 2f * PI.toFloat() * 9.0f) * 18f
                }
                BirdCallType.MOUNTAIN_GLIDE -> {
                    // Clear soaring distant high-mountain bird cry
                    v.fStart + (v.fEnd - v.fStart) * p + sin(v.age * 2f * PI.toFloat() * 4.5f) * 8f
                }
            }

            v.phase += (2f * PI.toFloat() * freq) / sampleRate
            val tone = (sin(v.phase) + 0.16f * sin(v.phase * 2f)) * env * v.amp
            sumL += tone * (1f - v.pan)
            sumR += tone * v.pan

            v.age += 1f / sampleRate
            if (v.age >= v.duration) {
                v.active = false
                if (v.repeatLeft > 0) {
                    val gapSec = if (v.type == BirdCallType.KOEL_CALL) 0.42f + rng.nextFloat() * 0.25f else 0.08f + rng.nextFloat() * 0.08f
                    v.gapSamples = (gapSec * sampleRate).toInt()
                }
            }
        }
        return sumL to sumR
    }

    private fun spawn(scene: SanctuaryScene) {
        val voice = voices.firstOrNull { !it.active && it.repeatLeft == 0 } ?: return
        val roll = rng.nextFloat()
        voice.type = when (scene) {
            SanctuaryScene.DAWN_VILLAGE -> when {
                roll < 0.44f -> BirdCallType.SPARROW_CHIRP
                roll < 0.76f -> BirdCallType.KOEL_CALL
                else -> BirdCallType.THRUSH_FLUTE
            }
            SanctuaryScene.HIMALAYAN_PEAK -> if (roll < 0.65f) BirdCallType.MOUNTAIN_GLIDE else BirdCallType.THRUSH_FLUTE
            SanctuaryScene.PINE_FOREST -> if (roll < 0.55f) BirdCallType.THRUSH_FLUTE else BirdCallType.SPARROW_CHIRP
            else -> BirdCallType.SPARROW_CHIRP
        }
        voice.active = true
        voice.age = 0f
        voice.phase = 0f
        voice.pan = 0.15f + rng.nextFloat() * 0.70f

        when (voice.type) {
            BirdCallType.SPARROW_CHIRP -> {
                voice.fStart = 2500f + rng.nextFloat() * 900f
                voice.fEnd = voice.fStart + 800f + rng.nextFloat() * 950f
                voice.duration = 0.11f + rng.nextFloat() * 0.09f
                voice.amp = 0.11f + rng.nextFloat() * 0.06f
                voice.repeatLeft = 1 + rng.nextInt(4)
            }
            BirdCallType.KOEL_CALL -> {
                voice.fStart = 940f + rng.nextFloat() * 90f
                voice.fEnd = voice.fStart + 290f + rng.nextFloat() * 60f
                voice.duration = 0.46f + rng.nextFloat() * 0.16f
                voice.amp = 0.15f + rng.nextFloat() * 0.05f
                voice.repeatLeft = 1 + rng.nextInt(2)
            }
            BirdCallType.THRUSH_FLUTE -> {
                voice.fStart = 1550f + rng.nextFloat() * 450f
                voice.fEnd = 2150f + rng.nextFloat() * 600f
                voice.duration = 0.28f + rng.nextFloat() * 0.18f
                voice.amp = 0.11f + rng.nextFloat() * 0.05f
                voice.repeatLeft = rng.nextInt(3)
            }
            BirdCallType.MOUNTAIN_GLIDE -> {
                voice.fStart = 1950f + rng.nextFloat() * 350f
                voice.fEnd = 1480f + rng.nextFloat() * 180f
                voice.duration = 0.65f + rng.nextFloat() * 0.25f
                voice.amp = 0.09f + rng.nextFloat() * 0.04f
                voice.repeatLeft = 0
            }
        }
    }
}
