package com.pet.desktop.sensor

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import com.pet.desktop.live2d.FaceParams
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EnvironmentSensor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _events = MutableSharedFlow<SensorEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<SensorEvent> = _events

    private val _faceParams = MutableStateFlow(FaceParams())
    val faceParams: StateFlow<FaceParams> = _faceParams

    private val cooldowns = ConcurrentHashMap<String, Long>()
    private var scope: CoroutineScope? = null

    private var motionDetector: MotionDetector? = null
    private var lightDetector: AmbientLightDetector? = null
    private var soundDetector: SoundLevelDetector? = null
    private var systemMonitor: SystemStateMonitor? = null
    private var faceDetector: FaceEmotionDetector? = null

    private val prefs: SharedPreferences
        get() = context.getSharedPreferences("sensor_config", Context.MODE_PRIVATE)

    fun start(coroutineScope: CoroutineScope) {
        scope = coroutineScope

        if (prefs.getBoolean("motion_enabled", true))
            motionDetector = MotionDetector(context, ::emitWithCooldown).also { it.start() }
        if (prefs.getBoolean("light_enabled", true))
            lightDetector = AmbientLightDetector(context, ::emitWithCooldown).also { it.start() }
        if (prefs.getBoolean("sound_enabled", true))
            soundDetector = SoundLevelDetector(context, ::emitWithCooldown).also { it.start(coroutineScope) }
        if (prefs.getBoolean("camera_enabled", true))
            faceDetector = FaceEmotionDetector(context, ::emitWithCooldown).also {
                it.onFaceParams = { smile, headY, headZ, eyeL, eyeR ->
                    _faceParams.value = FaceParams(smile, headY, headZ, eyeL, eyeR)
                }
                it.start(coroutineScope)
            }
        systemMonitor = SystemStateMonitor(context, ::emitWithCooldown).also {
            it.onScreenStateChanged = { screenOn -> onScreenStateChanged(screenOn) }
            it.start(coroutineScope)
        }
    }

    fun stop() {
        motionDetector?.stop()
        lightDetector?.stop()
        soundDetector?.stop()
        faceDetector?.stop()
        systemMonitor?.stop()
        scope = null
    }

    fun pauseFaceDetector(paused: Boolean) {
        faceDetector?.paused = paused
    }

    fun checkIdle(lastInteractionTime: Long) {
        systemMonitor?.checkIdle(lastInteractionTime)
    }

    private fun emitWithCooldown(event: SensorEvent, cooldownMs: Long) {
        val key = event::class.simpleName ?: return
        val now = System.currentTimeMillis()
        val lastTime = cooldowns[key] ?: 0L
        if (cooldownMs > 0 && now - lastTime < cooldownMs) return
        cooldowns[key] = now
        scope?.launch { _events.emit(event) }
    }

    private fun onScreenStateChanged(screenOn: Boolean) {
        if (screenOn) {
            motionDetector?.start()
            lightDetector?.start()
        } else {
            motionDetector?.stop()
            lightDetector?.stop()
        }
    }
}
