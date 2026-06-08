package com.pet.desktop.careloop.diary

data class DailyDiaryEntry(
    val entryId: String,
    val sessionId: String,
    val createdAt: Long,
    val sourceTypes: List<String>,
    val photoUri: String? = null,
    val imageNarration: String? = null,
    val voiceText: String? = null,
    val manualText: String? = null,
    val finalNote: String,
    val sceneType: String,
    val timeBucket: String,
    val photoCaption: String? = null,
    val relatedAgentId: String? = null,
    val healthSignalIds: List<String> = emptyList(),
    val memoryEpisodeId: String? = null
)

data class DailyDiarySession(
    val sessionId: String,
    val dateText: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val status: DailySessionStatus = DailySessionStatus.ACTIVE
)

enum class DailySessionStatus {
    NOT_STARTED,
    ACTIVE,
    ENDED,
    SUMMARIZED
}

