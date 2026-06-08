package com.pet.desktop.careloop.agent

data class CareLoopEvent(
    val eventId: String,
    val source: String,
    val rawText: String? = null,
    val normalizedText: String? = rawText?.trim(),
    val imageUri: String? = null,
    val imageNarration: String? = null,
    val sceneType: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val currentAgentId: String? = null,
    val metadata: Map<String, String> = emptyMap()
)

data class AgentDispatchResult(
    val intent: CareLoopIntent,
    val replyText: String,
    val shouldSpeak: Boolean = true,
    val memoryDrafts: List<String> = emptyList(),
    val diaryEntryId: String? = null,
    val healthSignals: List<String> = emptyList(),
    val riskSignals: List<String> = emptyList()
)

