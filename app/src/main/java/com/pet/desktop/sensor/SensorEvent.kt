package com.pet.desktop.sensor

sealed class SensorEvent {
    // Motion
    data object ShakeDetected : SensorEvent()
    data object WalkingDetected : SensorEvent()
    data object PhoneStill : SensorEvent()
    data object PhoneFlipped : SensorEvent()
    data object FreefallDetected : SensorEvent()

    // Light
    data object DarkEnvironment : SensorEvent()
    data object BrightEnvironment : SensorEvent()
    data object SuddenDarkness : SensorEvent()

    // Sound
    data object LoudNoise : SensorEvent()
    data object SustainedNoise : SensorEvent()
    data object QuietEnvironment : SensorEvent()

    // System
    data class BatteryLow(val level: Int) : SensorEvent()
    data object BatteryCharging : SensorEvent()
    data class TimeGreeting(val period: TimePeriod) : SensorEvent()
    data class LongIdle(val minutes: Int) : SensorEvent()

    // Camera
    data object FaceSmiling : SensorEvent()
    data object FaceSad : SensorEvent()
    data object FaceNotDetected : SensorEvent()

    enum class TimePeriod { MORNING, NOON, EVENING, NIGHT, LATE_NIGHT }
}
