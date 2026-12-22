package com.voiceos.app.core.speech

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

class ShakeDetector(
    context: Context,
    private val requiredShakes: Int = 3,
    private val onShake: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var lastPeakTimeMs = 0L
    private var windowStartMs = 0L
    private var shakeCount = 0
    private var lastTriggerTimeMs = 0L

    fun start() {
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val gX = event.values[0] / SensorManager.GRAVITY_EARTH
        val gY = event.values[1] / SensorManager.GRAVITY_EARTH
        val gZ = event.values[2] / SensorManager.GRAVITY_EARTH
        val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

        if (gForce < SHAKE_THRESHOLD_G) return

        val now = System.currentTimeMillis()
        if (now - lastTriggerTimeMs < COOLDOWN_AFTER_TRIGGER_MS) return
        if (now - lastPeakTimeMs < MIN_GAP_BETWEEN_PEAKS_MS) return

        lastPeakTimeMs = now
        if (now - windowStartMs > SHAKE_WINDOW_MS) {
            windowStartMs = now
            shakeCount = 1
        } else {
            shakeCount += 1
        }

        if (shakeCount >= requiredShakes) {
            shakeCount = 0
            windowStartMs = 0L
            lastTriggerTimeMs = now
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val SHAKE_THRESHOLD_G = 2.25f
        const val MIN_GAP_BETWEEN_PEAKS_MS = 140L
        const val SHAKE_WINDOW_MS = 1200L
        const val COOLDOWN_AFTER_TRIGGER_MS = 1800L
    }
}
