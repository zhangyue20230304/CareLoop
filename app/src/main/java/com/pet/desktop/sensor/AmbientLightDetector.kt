package com.pet.desktop.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent as AndroidSensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class AmbientLightDetector(
    context: Context,
    private val onEvent: (SensorEvent, Long) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    private var lastLux = -1f
    private var lastLuxTime = 0L
    private var darkStartTime = 0L
    private var brightStartTime = 0L

    fun start() {
        lightSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: AndroidSensorEvent) {
        val lux = event.values[0]
        val now = System.currentTimeMillis()

        if (lastLux >= 0 && now - lastLuxTime < 2000) {
            val drop = lastLux - lux
            if (drop > 200) {
                onEvent(SensorEvent.SuddenDarkness, 30_000)
            }
        }

        if (lux < 10f) {
            if (darkStartTime == 0L) darkStartTime = now
            if (now - darkStartTime > 10_000) {
                onEvent(SensorEvent.DarkEnvironment, 3 * 60 * 1000)
                darkStartTime = now
            }
            brightStartTime = 0L
        } else if (lux > 500f) {
            if (brightStartTime == 0L) brightStartTime = now
            if (now - brightStartTime > 10_000) {
                onEvent(SensorEvent.BrightEnvironment, 3 * 60 * 1000)
                brightStartTime = now
            }
            darkStartTime = 0L
        } else {
            darkStartTime = 0L
            brightStartTime = 0L
        }

        lastLux = lux
        lastLuxTime = now
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
