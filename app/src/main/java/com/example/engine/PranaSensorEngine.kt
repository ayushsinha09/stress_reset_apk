package com.example.engine

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Real-time microphone breath & hum detector using AudioRecord PCM frames.
 * Zero cloud uploads — every sample is processed purely in RAM and discarded immediately.
 */
class PranaBreathSensor {
    @Volatile var energy: Float = 0f
        private set

    @Volatile var pitchNorm: Float = 0f
        private set

    @Volatile var estimatedHz: Float = 0f
        private set

    @Volatile var isHumDetected: Boolean = false
        private set

    @Volatile var isRunning: Boolean = false
        private set

    private var scope: CoroutineScope? = null
    private var captureJob: Job? = null

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (isRunning) return true
        val sampleRate = 16_000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) return false
        val bufferSize = maxOf(minBuf, 2048)

        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
            )
        } catch (_: Throwable) {
            return false
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { record.release() }
            return false
        }

        val started = runCatching {
            record.startRecording()
            record.recordingState == AudioRecord.RECORDSTATE_RECORDING
        }.getOrDefault(false)

        if (!started) {
            runCatching { record.release() }
            return false
        }

        isRunning = true
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope = newScope
        captureJob = newScope.launch {
            val frame = ShortArray(1024)
            var ambientFloor = 0.014f
            var smoothEnergy = 0f
            var smoothPitch = 0f
            var humHoldFrames = 0

            try {
                while (isActive) {
                    val read = record.read(frame, 0, frame.size)
                    if (read <= 0) continue

                    var sumSq = 0.0
                    var zeroCrossings = 0
                    var prevSign = frame[0] >= 0
                    for (i in 0 until read) {
                        val s = frame[i] / 32768.0
                        sumSq += s * s
                        val sign = frame[i] >= 0
                        if (sign != prevSign) {
                            zeroCrossings++
                            prevSign = sign
                        }
                    }

                    val rms = sqrt(sumSq / read).toFloat()
                    // Track room noise floor gently so quiet rooms and breezy rooms both feel responsive
                    ambientFloor = if (rms < ambientFloor) {
                        ambientFloor * 0.90f + rms * 0.10f
                    } else {
                        ambientFloor * 0.996f + rms * 0.004f
                    }.coerceIn(0.006f, 0.055f)

                    val aboveFloor = (rms - ambientFloor * 1.45f).coerceAtLeast(0f)
                    val targetEnergy = (aboveFloor * 9.5f).coerceIn(0f, 1f)
                    // Fast attack, velvety slow exhale decay
                    smoothEnergy = if (targetEnergy > smoothEnergy) {
                        smoothEnergy * 0.55f + targetEnergy * 0.45f
                    } else {
                        smoothEnergy * 0.88f + targetEnergy * 0.12f
                    }

                    val freqHz = (zeroCrossings * sampleRate / (2f * read)).coerceIn(0f, 1800f)
                    val isLikelyHum = smoothEnergy > 0.16f && freqHz in 85f..360f
                    if (isLikelyHum) {
                        humHoldFrames = minOf(humHoldFrames + 1, 14)
                    } else {
                        humHoldFrames = maxOf(humHoldFrames - 1, 0)
                    }

                    val targetPitch = ((freqHz - 80f) / 620f).coerceIn(0f, 1f)
                    smoothPitch = smoothPitch * 0.78f + targetPitch * 0.22f

                    energy = smoothEnergy
                    pitchNorm = smoothPitch
                    estimatedHz = if (smoothEnergy > 0.08f) freqHz else 0f
                    isHumDetected = humHoldFrames >= 5
                }
            } finally {
                isRunning = false
                energy = 0f
                pitchNorm = 0f
                estimatedHz = 0f
                isHumDetected = false
                runCatching { record.stop() }
                runCatching { record.release() }
            }
        }
        return true
    }

    fun stop() {
        isRunning = false
        captureJob?.cancel()
        captureJob = null
        scope?.cancel()
        scope = null
        energy = 0f
        pitchNorm = 0f
        estimatedHz = 0f
        isHumDetected = false
    }
}

/**
 * Zero-permission gravity/tilt controller that lets light particles, lotus petals,
 * and cymatic rings respond physically as the user tilts their phone.
 */
class PranaTiltSensor(private val context: Context) : SensorEventListener {
    private val sensorManager: SensorManager? = context.getSystemService(SensorManager::class.java)
    private val gravitySensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val isAvailable: Boolean = gravitySensor != null

    @Volatile var tiltX: Float = 0f
        private set

    @Volatile var tiltY: Float = 0f
        private set

    private var registered = false

    fun start() {
        if (registered || gravitySensor == null || sensorManager == null) return
        sensorManager.registerListener(this, gravitySensor, SensorManager.SENSOR_DELAY_GAME)
        registered = true
    }

    fun stop() {
        if (!registered || sensorManager == null) return
        sensorManager.unregisterListener(this)
        registered = false
        tiltX = 0f
        tiltY = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.values.size < 2) return
        val rawX = event.values[0]
        val rawY = event.values[1]
        val rotation = context.getSystemService(DisplayManager::class.java)
            ?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

        // Map hardware axes to logical screen orientation cleanly across API 24-37+
        val (sx, sy) = when (rotation) {
            Surface.ROTATION_90 -> -rawY to rawX
            Surface.ROTATION_180 -> -rawX to -rawY
            Surface.ROTATION_270 -> rawY to -rawX
            else -> rawX to rawY
        }

        val nx = (-sx / 7.5f).coerceIn(-1f, 1f)
        val ny = ((sy - 5.2f) / 7.5f).coerceIn(-1f, 1f)
        tiltX = tiltX * 0.84f + nx * 0.16f
        tiltY = tiltY * 0.84f + ny * 0.16f
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

/**
 * Pure helper mapping breath energy and vocal hum state into a calm resonance label index.
 * Exposed for fast unit testing.
 */
enum class PranaResonancePhase {
    READY,
    GENTLE_FLOW,
    DEEP_EXHALE,
    OM_RESONANCE,
}

fun classifyPranaResonance(energy: Float, isHum: Boolean): PranaResonancePhase = when {
    isHum && energy >= 0.18f -> PranaResonancePhase.OM_RESONANCE
    energy >= 0.50f -> PranaResonancePhase.DEEP_EXHALE
    energy >= 0.14f -> PranaResonancePhase.GENTLE_FLOW
    else -> PranaResonancePhase.READY
}

/**
 * Computes polar radius for sacred mathematical cymatic standing waves.
 * Deterministic and allocation-free for smooth 60fps canvas rendering.
 */
fun cymaticWaveRadius(
    baseRadius: Float,
    angleRad: Float,
    timeSec: Float,
    lobes: Int,
    energy: Float,
    tiltOffset: Float,
): Float {
    val safeLobes = lobes.coerceAtLeast(3)
    val primary = kotlin.math.cos(safeLobes * angleRad + timeSec * 0.55f)
    val harmonic = kotlin.math.sin((safeLobes * 2 - 2) * angleRad - timeSec * 0.85f)
    val breatheAmp = baseRadius * (0.045f + energy * 0.22f)
    val ripple = primary * 0.72f + harmonic * (0.28f + abs(tiltOffset) * 0.22f)
    return baseRadius + breatheAmp * ripple
}
