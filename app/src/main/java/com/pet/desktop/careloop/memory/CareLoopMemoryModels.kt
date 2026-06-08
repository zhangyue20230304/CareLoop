package com.pet.desktop.careloop.memory

data class PetMemoryEpisode(
    val sourceEntryId: String,
    val category: String,
    val description: String,
    val tags: String,
    val importance: Float,
    val valence: Float = 0f,
    val relatedAgentId: String? = null
)

data class TimeArchiveCandidate(
    val candidateId: String,
    val sourceEntryId: String,
    val relatedAgentId: String?,
    val title: String,
    val quoteText: String,
    val keywords: List<String>,
    val peopleAndPlaces: List<String>,
    val photoUri: String?,
    val status: String = "pending"
)

data class HealthSignal(
    val signalId: String,
    val sourceEntryId: String,
    val signalType: String,
    val summary: String,
    val riskLevel: String,
    val source: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class CareLoopIndexResult(
    val episode: PetMemoryEpisode,
    val timeArchiveCandidate: TimeArchiveCandidate?,
    val healthSignals: List<HealthSignal>,
    val acknowledgement: String
)

