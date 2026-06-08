package com.pet.desktop.sensor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.math.sqrt

class SoundLevelDetector(
    private val context: Context,
    private val onEvent: (SensorEvent, Long) -> Unit
) {
    private var scope: CoroutineScope? = null
    private var loudCount = 0

    fun start(coroutineScope: CoroutineScope) {
        scope = coroutineScope
        coroutineScope.launch { sampleLoop() }
    }

    fun stop() {
        scope = null
    }

    private suspend fun sampleLoop() {
        val scope = scope ?: return
        while (scope.isActive) {
            delay(30_000)
            if (!hasPermission()) continue
            val db = measureDb()
            if (db == null) continue

            when {
                db > 80 -> {
                    onEvent(SensorEvent.LoudNoise, 20_000)
                    loudCount++
                }
                db > 60 -> {
                    loudCount++
                    if (loudCount >= 2) {
                        onEvent(SensorEvent.SustainedNoise, 2 * 60 * 1000)
                        loudCount = 0
                    }
                }
                db < 30 -> {
                    loudCount = 0
                    onEvent(SensorEvent.QuietEnvironment, 5 * 60 * 1000)
                }
                else -> {
                    loudCount = 0
                }
            }
        }
    }

    private suspend fun measureDb(): Double? = withContext(Dispatchers.IO) {
        val sampleRate = 16000
        val bufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (bufferSize <= 0) return@withContext null

        var recorder: AudioRecord? = null
        try {
            recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) return@withContext null

            recorder.startRecording()
            val buffer = ShortArray(sampleRate) // 1 second of audio
            val read = recorder.read(buffer, 0, buffer.size)
            recorder.stop()

            if (read <= 0) return@withContext null

            var sum = 0.0
            for (i in 0 until read) {
                sum += buffer[i].toDouble() * buffer[i].toDouble()
            }
            val rms = sqrt(sum / read)
            if (rms < 1) return@withContext 0.0
            20 * log10(rms / Short.MAX_VALUE) + 90
        } catch (e: Exception) {
            null
        } finally {
            try { recorder?.release() } catch (_: Exception) {}
        }
    }

    private fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
}
