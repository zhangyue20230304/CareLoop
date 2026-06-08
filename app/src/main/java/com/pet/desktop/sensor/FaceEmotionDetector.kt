package com.pet.desktop.sensor

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executors
import kotlin.coroutines.resume

class FaceEmotionDetector(
    private val context: Context,
    private val onEvent: (SensorEvent, Long) -> Unit
) : LifecycleOwner {

    var onFaceParams: ((smile: Float, headY: Float, headZ: Float, eyeL: Float, eyeR: Float) -> Unit)? = null

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private var scope: CoroutineScope? = null
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile var paused: Boolean = false

    private val detector: FaceDetector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.3f)
            .build()
        FaceDetection.getClient(options)
    }

    private var cameraProvider: ProcessCameraProvider? = null

    fun start(coroutineScope: CoroutineScope) {
        scope = coroutineScope
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        coroutineScope.launch { captureLoop() }
    }

    fun stop() {
        scope = null
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        cameraProvider?.unbindAll()
        executor.shutdown()
    }

    private suspend fun captureLoop() {
        val scope = scope ?: return
        while (scope.isActive) {
            delay(1000)
            if (paused || !hasPermission()) continue
            try {
                captureAndAnalyze()
            } catch (_: Exception) {}
        }
    }

    @SuppressLint("UnsafeOptInUsageError")
    private suspend fun captureAndAnalyze() {
        val provider = getCameraProvider() ?: return

        suspendCancellableCoroutine { cont ->
            try {
                provider.unbindAll()

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                analysis.setAnalyzer(executor) { imageProxy ->
                    processImage(imageProxy)
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        provider.unbindAll()
                        if (cont.isActive) cont.resume(Unit)
                    }
                }

                provider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    analysis
                )
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }

    @SuppressLint("UnsafeOptInUsageError")
    private fun processImage(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        detector.process(image)
            .addOnSuccessListener { faces ->
                if (faces.isEmpty()) {
                    onEvent(SensorEvent.FaceNotDetected, 5_000)
                    onFaceParams?.invoke(0f, 0f, 0f, 1f, 1f)
                } else {
                    val face = faces[0]
                    val smile = face.smilingProbability ?: 0.5f
                    val headY = face.headEulerAngleY
                    val headZ = face.headEulerAngleZ
                    val eyeL = face.leftEyeOpenProbability ?: 1f
                    val eyeR = face.rightEyeOpenProbability ?: 1f
                    onFaceParams?.invoke(smile, headY, headZ, eyeL, eyeR)
                    when {
                        smile > 0.7f -> onEvent(SensorEvent.FaceSmiling, 2_000)
                        smile < 0.2f -> onEvent(SensorEvent.FaceSad, 3_000)
                    }
                }
            }
            .addOnCompleteListener { imageProxy.close() }
    }

    private suspend fun getCameraProvider(): ProcessCameraProvider? {
        if (cameraProvider != null) return cameraProvider
        return suspendCancellableCoroutine { cont ->
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                try {
                    cameraProvider = future.get()
                    if (cont.isActive) cont.resume(cameraProvider)
                } catch (e: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }, ContextCompat.getMainExecutor(context))
        }
    }

    private fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
}
