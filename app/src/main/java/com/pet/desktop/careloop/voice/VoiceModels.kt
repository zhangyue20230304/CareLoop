package com.pet.desktop.careloop.voice

data class TimeAgentVoiceProfile(
    val agentId: String? = null,
    val personalitySummary: String = "",
    val comfortStyle: String = "",
    val periodLabel: String = "",
    val familyRelation: String = "",
    val voiceStyleSummary: String = "",
    val preferredVoiceStyleId: String? = null
)

data class AgentVoiceStyle(
    val voiceStyleId: String,
    val voiceGenderHint: String,
    val voiceAgeHint: String,
    val voiceEnergy: Float,
    val voiceWarmth: Float,
    val voiceCalmness: Float,
    val speakingRate: Float,
    val pitch: Float,
    val voiceEmotionDefault: String
) {
    fun normalized(): AgentVoiceStyle = copy(
        voiceEnergy = voiceEnergy.coerceIn(0f, 1f),
        voiceWarmth = voiceWarmth.coerceIn(0f, 1f),
        voiceCalmness = voiceCalmness.coerceIn(0f, 1f),
        speakingRate = speakingRate.coerceIn(0.65f, 1.15f),
        pitch = pitch.coerceIn(0.85f, 1.15f)
    )
}

enum class VoiceReplyStage {
    Idle,
    Synthesizing,
    Ready,
    Playing,
    Stopped,
    Error
}

data class VoiceReplySnapshot(
    val stage: VoiceReplyStage = VoiceReplyStage.Idle,
    val autoVoiceEnabled: Boolean = true,
    val currentReplyText: String? = null,
    val lastReplyText: String? = null,
    val lastStyle: AgentVoiceStyle? = null,
    val errorMessage: String? = null
) {
    val canReplay: Boolean
        get() = !lastReplyText.isNullOrBlank()
}

interface VoiceAudioPlayer {
    fun stop()
}

interface TextVoiceFallbackPlayer {
    suspend fun speakText(text: String, style: AgentVoiceStyle? = null)
}
