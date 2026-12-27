package com.example.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlin.math.PI

/**
 * 360-degree handheld motion-look controller using Android Rotation Vector sensor.
 * Properly remaps coordinate axes using DisplayManager for API 24-37+.
 */
class MotionLookController(
    private val context: Context,
    private val onAnglesChanged: (yawRad: Float, pitchRad: Float) -> Unit,
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)

    private val rotationSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    private val rawMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    private var baselineYaw: Float? = null
    private var baselinePitch: Float? = null
    private var smoothedYaw: Float = 0f
    private var smoothedPitch: Float = 0f
    private var isRegistered = false

    val isAvailable: Boolean get() = rotationSensor != null

    fun start() {
        val sensor = rotationSensor ?: return
        if (isRegistered) return
        baselineYaw = null
        baselinePitch = null
        isRegistered = sensorManager.registerListener(
            this,
            sensor,
            SensorManager.SENSOR_DELAY_GAME,
        )
    }

    fun stop() {
        if (!isRegistered) return
        sensorManager.unregisterListener(this)
        isRegistered = false
        baselineYaw = null
        baselinePitch = null
    }

    fun recenter() {
        baselineYaw = null
        baselinePitch = null
        smoothedYaw = 0f
        smoothedPitch = 0f
        onAnglesChanged(0f, 0f)
    }

    override fun onSensorChanged(event: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(rawMatrix, event.values)

        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val (axisX, axisY) = when (rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(rawMatrix, axisX, axisY, remappedMatrix)
        SensorManager.getOrientation(remappedMatrix, orientation)

        val yaw = orientation[0]
        val pitch = orientation[1]

        if (baselineYaw == null || baselinePitch == null) {
            baselineYaw = yaw
            baselinePitch = pitch
        }

        val deltaYaw = normalizeAngle(yaw - (baselineYaw ?: 0f))
        val deltaPitch = -(pitch - (baselinePitch ?: 0f))

        smoothedYaw += (deltaYaw - smoothedYaw) * 0.18f
        smoothedPitch += (deltaPitch - smoothedPitch) * 0.18f
        onAnglesChanged(smoothedYaw, smoothedPitch)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun normalizeAngle(angle: Float): Float {
        var a = angle
        val twoPi = (2.0 * PI).toFloat()
        while (a > PI.toFloat()) a -= twoPi
        while (a < -PI.toFloat()) a += twoPi
        return a
    }
}
