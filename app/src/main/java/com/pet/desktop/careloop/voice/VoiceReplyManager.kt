package com.pet.desktop.careloop.voice

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class VoiceReplyManager(
    private val audioPlayer: VoiceAudioPlayer,
    private val styleResolver: AgentVoiceStyleResolver = AgentVoiceStyleResolver(),
    autoVoiceEnabled: Boolean = true,
    private val onStateChanged: (VoiceReplySnapshot) -> Unit = {}
) {
    private val mutex = Mutex()
    private var snapshot = VoiceReplySnapshot(autoVoiceEnabled = autoVoiceEnabled)

    fun currentState(): VoiceReplySnapshot = snapshot

    suspend fun setAutoVoiceEnabled(enabled: Boolean): VoiceReplySnapshot = mutex.withLock {
        if (!enabled) audioPlayer.stop()
        update(snapshot.copy(autoVoiceEnabled = enabled, stage = if (enabled) snapshot.stage else VoiceReplyStage.Stopped))
    }

    suspend fun speakReply(
        replyText: String,
        profile: TimeAgentVoiceProfile? = null,
        autoPlay: Boolean = true
    ): VoiceReplySnapshot {
        val cleanText = replyText.trim()
        if (cleanText.isBlank()) {
            return mutex.withLock {
                update(snapshot.copy(stage = VoiceReplyStage.Idle, errorMessage = null))
            }
        }

        val style = styleResolver.resolve(profile)
        mutex.withLock {
            audioPlayer.stop()
            update(
                snapshot.copy(
                    stage = VoiceReplyStage.Ready,
                    currentReplyText = cleanText,
                    lastReplyText = cleanText,
                    lastStyle = style,
                    errorMessage = null
                )
            )
        }

        return if (autoPlay && currentState().autoVoiceEnabled) {
            playText(cleanText, style)
        } else {
            currentState()
        }
    }

    suspend fun replayLast(): VoiceReplySnapshot {
        val text = currentState().lastReplyText?.trim()
        val style = currentState().lastStyle
        if (text.isNullOrBlank() || style == null) {
            return mutex.withLock {
                update(snapshot.copy(stage = VoiceReplyStage.Idle, errorMessage = null))
            }
        }
        return playText(text, style)
    }

    suspend fun stop(): VoiceReplySnapshot = mutex.withLock {
        audioPlayer.stop()
        update(snapshot.copy(stage = VoiceReplyStage.Stopped, errorMessage = null))
    }

    private suspend fun playText(text: String, style: AgentVoiceStyle?): VoiceReplySnapshot {
        val systemVoice = audioPlayer as? TextVoiceFallbackPlayer
            ?: return mutex.withLock {
                update(snapshot.copy(stage = VoiceReplyStage.Error, errorMessage = "系统语音模块不可用。"))
            }
        mutex.withLock {
            update(
                snapshot.copy(
                    stage = VoiceReplyStage.Playing,
                    currentReplyText = text,
                    lastReplyText = text,
                    lastStyle = style,
                    errorMessage = null
                )
            )
        }
        return try {
            systemVoice.speakText(text, style)
            mutex.withLock {
                update(snapshot.copy(stage = VoiceReplyStage.Ready, errorMessage = null))
            }
        } catch (error: Throwable) {
            mutex.withLock {
                update(snapshot.copy(stage = VoiceReplyStage.Error, errorMessage = error.safeVoiceMessage()))
            }
        }
    }

    private fun update(next: VoiceReplySnapshot): VoiceReplySnapshot {
        snapshot = next
        onStateChanged(next)
        return next
    }

    private fun Throwable.safeVoiceMessage(): String =
        message?.takeIf { it.isNotBlank() } ?: "系统语音没有播放出来，文字回复已保留。"
}
