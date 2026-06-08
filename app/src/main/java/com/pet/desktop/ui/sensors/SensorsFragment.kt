package com.pet.desktop.ui.sensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors
import com.pet.desktop.R
import com.pet.desktop.sensor.EnvironmentSensor
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.math.log10
import kotlin.math.sqrt

@AndroidEntryPoint
class SensorsFragment : Fragment(), SensorEventListener {

    @Inject lateinit var environmentSensor: EnvironmentSensor

    private var sensorManager: SensorManager? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val eventLog = mutableListOf<String>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private var micJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var cameraProvider: ProcessCameraProvider? = null

    override fun onCreateView(inflater: LayoutInflater, c: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_sensors, c, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        collectSensorEvents()
    }

    override fun onResume() {
        super.onResume()
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        environmentSensor.pauseFaceDetector(true)
        startMicMonitor()
        startCameraPreview()
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
        stopMicMonitor()
        cameraProvider?.unbindAll()
        environmentSensor.pauseFaceDetector(false)
    }

    private var lastLux = 0f
    private var lastMotion = "静止"
    private var lastDb = 0f

    override fun onSensorChanged(event: SensorEvent) {
        val v = view ?: return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                v.findViewById<TextView>(R.id.tv_accel_x)?.text = "X: %.2f m/s²".format(event.values[0])
                v.findViewById<TextView>(R.id.tv_accel_y)?.text = "Y: %.2f m/s²".format(event.values[1])
                v.findViewById<TextView>(R.id.tv_accel_z)?.text = "Z: %.2f m/s²".format(event.values[2])
                val mag = sqrt((event.values[0] * event.values[0] + event.values[1] * event.values[1] + event.values[2] * event.values[2]).toDouble())
                lastMotion = when {
                    mag < 2 -> "自由落体!"
                    Math.abs(mag - 9.81) < 0.5 -> "静止"
                    mag > 15 -> "剧烈摇晃!"
                    else -> "运动中"
                }
                v.findViewById<TextView>(R.id.tv_motion_state)?.text = "状态: $lastMotion"
                updateSceneInference(v)
            }
            Sensor.TYPE_LIGHT -> {
                lastLux = event.values[0]
                v.findViewById<TextView>(R.id.tv_light_value)?.text = "%.0f lux".format(lastLux)
                v.findViewById<ProgressBar>(R.id.pb_light)?.progress = lastLux.toInt().coerceAtMost(1000)
                updateSceneInference(v)
            }
        }
    }

    private fun updateSceneInference(v: View) {
        val bright = lastLux > 300
        val dark = lastLux < 10
        val quiet = lastDb < 40
        val loud = lastDb > 65
        val still = lastMotion == "静止"
        val moving = lastMotion == "运动中"

        val (scene, detail, emoji) = when {
            bright && quiet && still -> Triple("在安静的室内", "主人好像在专注工作", "🏠")
            bright && loud && moving -> Triple("在户外", "主人在外面走动", "🌳")
            bright && loud && still -> Triple("在热闹的地方", "周围很嘈杂", "🏪")
            dark && quiet && still -> Triple("准备休息了", "环境安静且昏暗", "🌙")
            dark && loud && still -> Triple("在看电影？", "暗但有声音", "🎬")
            moving && quiet -> Triple("在安静地走路", "可能在散步", "🚶")
            bright && still -> Triple("在明亮的室内", "主人在做自己的事", "💡")
            else -> Triple("观察中...", "", "👀")
        }
        v.findViewById<TextView>(R.id.tv_scene)?.text = "宠物觉得: $scene $emoji"
        v.findViewById<TextView>(R.id.tv_scene_detail)?.text = detail
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    @SuppressLint("MissingPermission")
    private fun startMicMonitor() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            view?.findViewById<TextView>(R.id.tv_sound_db)?.text = "需要麦克风权限"
            return
        }

        val sampleRate = 16000
        val bufSize = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (bufSize <= 0) return

        audioRecord = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufSize)
        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) { audioRecord = null; return }
        audioRecord?.startRecording()

        micJob = scope.launch {
            val readBuf = ShortArray(1600)
            while (isActive) {
                val db = withContext(Dispatchers.IO) {
                    val read = audioRecord?.read(readBuf, 0, readBuf.size) ?: 0
                    if (read <= 0) return@withContext null
                    var sum = 0.0
                    for (i in 0 until read) sum += readBuf[i].toDouble() * readBuf[i].toDouble()
                    val rms = sqrt(sum / read)
                    if (rms < 1) 0.0 else 20 * log10(rms / Short.MAX_VALUE) + 90
                }
                if (db != null) {
                    lastDb = db.toFloat()
                    view?.findViewById<TextView>(R.id.tv_sound_db)?.text = "%.0f dB".format(db)
                    view?.findViewById<ProgressBar>(R.id.pb_sound)?.progress = db.toInt().coerceIn(0, 100)
                }
                delay(200)
            }
        }
    }

    private fun stopMicMonitor() {
        micJob?.cancel()
        try { audioRecord?.stop() } catch (_: Exception) {}
        try { audioRecord?.release() } catch (_: Exception) {}
        audioRecord = null
    }

    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private val faceDetector by lazy {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .setMinFaceSize(0.2f)
                .build()
        )
    }

    private fun startCameraPreview() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            view?.findViewById<TextView>(R.id.tv_face_status)?.text = "需要摄像头权限"
            return
        }

        val previewView = view?.findViewById<PreviewView>(R.id.camera_preview) ?: return
        val future = ProcessCameraProvider.getInstance(requireContext())
        future.addListener({
            try {
                cameraProvider = future.get()
                cameraProvider?.unbindAll()

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    processFrame(imageProxy)
                }

                cameraProvider?.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    preview,
                    analysis
                )
            } catch (_: Exception) {
                view?.findViewById<TextView>(R.id.tv_face_status)?.text = "摄像头启动失败"
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private var lastAnalysisTime = 0L

    @SuppressLint("UnsafeOptInUsageError")
    private fun processFrame(imageProxy: ImageProxy) {
        val now = System.currentTimeMillis()
        if (now - lastAnalysisTime < 333) { imageProxy.close(); return }
        lastAnalysisTime = now

        val mediaImage = imageProxy.image
        if (mediaImage == null) { imageProxy.close(); return }

        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        faceDetector.process(image)
            .addOnSuccessListener { faces ->
                val v = view ?: return@addOnSuccessListener
                val statusTv = v.findViewById<TextView>(R.id.tv_face_status)
                if (faces.isEmpty()) {
                    v.findViewById<ProgressBar>(R.id.pb_smile)?.progress = 50
                    statusTv?.text = "👤 未检测到人脸"
                } else {
                    val smile = faces[0].smilingProbability ?: 0.5f
                    v.findViewById<ProgressBar>(R.id.pb_smile)?.progress = (smile * 100).toInt()
                    statusTv?.text = when {
                        smile > 0.7f -> "😊 检测到笑脸"
                        smile > 0.4f -> "🙂 表情平静"
                        smile < 0.15f -> "😔 检测到情绪低落"
                        else -> "😐 表情平淡"
                    }
                }
            }
            .addOnCompleteListener { imageProxy.close() }
    }

    private fun collectSensorEvents() {
        scope.launch {
            environmentSensor.events.collect { event ->
                val time = timeFormat.format(Date())
                val name = event::class.simpleName ?: "Unknown"
                eventLog.add(0, "$time $name")
                if (eventLog.size > 15) eventLog.removeAt(eventLog.size - 1)
                view?.findViewById<TextView>(R.id.tv_event_log)?.text = eventLog.joinToString("\n")

                when (event) {
                    is com.pet.desktop.sensor.SensorEvent.FaceSmiling ->
                        view?.findViewById<TextView>(R.id.tv_face_status)?.text = "😊 笑脸检测到 (smile>0.7)"
                    is com.pet.desktop.sensor.SensorEvent.FaceSad ->
                        view?.findViewById<TextView>(R.id.tv_face_status)?.text = "😞 愁容检测到 (smile<0.2)"
                    is com.pet.desktop.sensor.SensorEvent.FaceNotDetected ->
                        view?.findViewById<TextView>(R.id.tv_face_status)?.text = "👤 未检测到人脸"
                    else -> {}
                }
            }
        }
    }
}
