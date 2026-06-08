package com.pet.desktop.careloop.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class AndroidVoiceAudioPlayer @Inject constructor(
    @ApplicationContext private val context: Context
) : VoiceAudioPlayer, TextVoiceFallbackPlayer {
    private var tts: TextToSpeech? = null

    override fun stop() {
        tts?.stop()
    }

    override suspend fun speakText(text: String, style: AgentVoiceStyle?) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return
        stop()
        val engine = ensureTts()
        style?.let {
            engine.setSpeechRate(it.speakingRate.coerceIn(0.65f, 1.15f))
            engine.setPitch(it.pitch.coerceIn(0.85f, 1.15f))
        }
        suspendCancellableCoroutine { continuation ->
            val utteranceId = "careloop_system_tts_${System.currentTimeMillis()}"
            engine.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    if (continuation.isActive) continuation.resume(Unit)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(RuntimeException("系统语音模块没有播放出声音。"))
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(RuntimeException("系统语音模块没有播放出声音。"))
                    }
                }
            })
            continuation.invokeOnCancellation { engine.stop() }
            val params = android.os.Bundle()
            val result = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (result == TextToSpeech.ERROR && continuation.isActive) {
                continuation.resumeWithException(RuntimeException("系统语音模块不可用。"))
            }
        }
    }

    private suspend fun ensureTts(): TextToSpeech {
        tts?.let { return it }
        return suspendCancellableCoroutine { continuation ->
            var engine: TextToSpeech? = null
            engine = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val selected = engine ?: return@TextToSpeech
                    selected.language = Locale.CHINA
                    tts = selected
                    if (continuation.isActive) continuation.resume(selected)
                } else if (continuation.isActive) {
                    continuation.resumeWithException(RuntimeException("系统语音模块不可用。"))
                }
            }
            continuation.invokeOnCancellation {
                engine?.shutdown()
                if (tts === engine) tts = null
            }
        }
    }
}
