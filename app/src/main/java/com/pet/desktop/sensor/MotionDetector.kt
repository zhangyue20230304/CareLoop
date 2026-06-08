package com.pet.desktop.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent as AndroidSensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

class MotionDetector(
    context: Context,
    private val onEvent: (SensorEvent, Long) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var lastMagnitude = 0f
    private var lastShakeTime = 0L
    private var shakeCount = 0

    private var stillStartTime = 0L
    private var isStill = false

    private var flipStartTime = 0L

    private var stepCandidateCount = 0
    private var lastStepTime = 0L

    fun start() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        stillStartTime = System.currentTimeMillis()
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: AndroidSensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val magnitude = sqrt(x * x + y * y + z * z)
        val now = System.currentTimeMillis()

        detectFreefall(magnitude, now)
        detectShake(magnitude, now)
        detectFlip(z, now)
        detectStill(magnitude, now)
        detectWalking(magnitude, now)

        lastMagnitude = magnitude
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun detectFreefall(magnitude: Float, now: Long) {
        if (magnitude < 2f) {
            onEvent(SensorEvent.FreefallDetected, 10_000)
        }
    }

    private fun detectShake(magnitude: Float, now: Long) {
        val delta = kotlin.math.abs(magnitude - lastMagnitude)
        if (delta > 15f) {
            shakeCount++
            if (shakeCount >= 3 && now - lastShakeTime > 500) {
                onEvent(SensorEvent.ShakeDetected, 30_000)
                shakeCount = 0
            }
            lastShakeTime = now
        } else if (now - lastShakeTime > 1000) {
            shakeCount = 0
        }
    }

    private fun detectFlip(z: Float, now: Long) {
        if (z < -7f) {
            if (flipStartTime == 0L) flipStartTime = now
            if (now - flipStartTime > 3000) {
                onEvent(SensorEvent.PhoneFlipped, 60_000)
                flipStartTime = 0L
            }
        } else {
            flipStartTime = 0L
        }
    }

    private fun detectStill(magnitude: Float, now: Long) {
        val gravity = 9.81f
        if (kotlin.math.abs(magnitude - gravity) < 0.5f) {
            if (!isStill) {
                isStill = true
                stillStartTime = now
            } else if (now - stillStartTime > 2 * 60 * 1000) {
                onEvent(SensorEvent.PhoneStill, 5 * 60 * 1000)
                stillStartTime = now
            }
        } else {
            isStill = false
            stillStartTime = now
        }
    }

    private fun detectWalking(magnitude: Float, now: Long) {
        val gravity = 9.81f
        val delta = kotlin.math.abs(magnitude - gravity)
        if (delta in 1.5f..6f) {
            if (now - lastStepTime in 300..800) {
                stepCandidateCount++
                if (stepCandidateCount >= 8) {
                    onEvent(SensorEvent.WalkingDetected, 60_000)
                    stepCandidateCount = 0
                }
            } else if (now - lastStepTime > 1500) {
                stepCandidateCount = 0
            }
            lastStepTime = now
        }
    }
}
