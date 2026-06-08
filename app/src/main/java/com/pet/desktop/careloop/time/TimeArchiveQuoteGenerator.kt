package com.pet.desktop.careloop.time

import javax.inject.Inject

data class TimeMemoryEntry(
    val memoryId: String,
    val title: String,
    val dateText: String?,
    val people: List<String>,
    val places: List<String>,
    val keywords: List<String>,
    val storyText: String,
    val quoteText: String,
    val photoUris: List<String>,
    val relatedAgentId: String?,
    val emotionTag: String,
    val status: String,
    val createdAt: Long
)

data class TimeArchiveCandidate(
    val candidateId: String,
    val title: String,
    val keywords: List<String>,
    val quoteText: String,
    val storyPreview: String,
    val relatedAgentId: String?,
    val emotionTag: String,
    val createdAt: Long
)

class TimeArchiveQuoteGenerator @Inject constructor() {
    fun generateCandidate(
        sourceId: String,
        storyText: String,
        photoCaption: String? = null,
        people: List<String> = emptyList(),
        places: List<String> = emptyList(),
        relatedAgentId: String? = null,
        createdAt: Long = System.currentTimeMillis()
    ): TimeArchiveCandidate {
        val cleanStory = normalize(storyText.ifBlank { photoCaption.orEmpty() })
        val keywords = buildKeywords(cleanStory, people, places)
        val title = buildTitle(cleanStory, people, places)
        val emotion = emotionTag(cleanStory)
        val quote = buildQuote(cleanStory, emotion)
        return TimeArchiveCandidate(
            candidateId = "time-$sourceId",
            title = title,
            keywords = keywords,
            quoteText = quote,
            storyPreview = cleanStory.take(80).ifBlank { "这段记录还很短，可以稍后再补一点故事。" },
            relatedAgentId = relatedAgentId,
            emotionTag = emotion,
            createdAt = createdAt
        )
    }

    fun toEntry(
        candidate: TimeArchiveCandidate,
        storyText: String,
        dateText: String? = null,
        people: List<String> = emptyList(),
        places: List<String> = emptyList(),
        photoUris: List<String> = emptyList()
    ): TimeMemoryEntry = TimeMemoryEntry(
        memoryId = candidate.candidateId.replace("time-", "memory-"),
        title = candidate.title,
        dateText = dateText,
        people = people,
        places = places,
        keywords = candidate.keywords,
        storyText = normalize(storyText),
        quoteText = candidate.quoteText,
        photoUris = photoUris,
        relatedAgentId = candidate.relatedAgentId,
        emotionTag = candidate.emotionTag,
        status = "confirmed",
        createdAt = candidate.createdAt
    )

    private fun buildTitle(story: String, people: List<String>, places: List<String>): String {
        val subject = people.firstOrNull() ?: places.firstOrNull()
        if (subject != null) return "${subject}的那段时光"
        return when {
            story.contains("照片") -> "照片里的那一天"
            story.contains("工作") -> "忙碌又踏实的日子"
            story.contains("家") -> "家里的温暖片段"
            else -> "值得留下的一段回忆"
        }
    }

    private fun buildQuote(story: String, emotion: String): String = when (emotion) {
        "想念" -> "这段记录里有一份轻轻的想念，适合慢慢收好。"
        "开心" -> "那时候的笑很亮，像把那一天又轻轻带回来了。"
        "踏实" -> "那段日子忙归忙，记录里还有一种踏实的劲儿。"
        else -> if (story.isBlank()) {
            "先把这一刻留住，故事可以以后慢慢补上。"
        } else {
            "这段记录有自己的温度，值得放进时光档案。"
        }
    }

    private fun buildKeywords(story: String, people: List<String>, places: List<String>): List<String> {
        val keywords = mutableListOf<String>()
        keywords += people.take(3)
        keywords += places.take(3)
        listOf("照片", "工作", "家", "旅行", "生日", "团聚", "想念").forEach { word ->
            if (story.contains(word)) keywords += word
        }
        return keywords.distinct().take(6).ifEmpty { listOf("回忆") }
    }

    private fun emotionTag(story: String): String = when {
        story.contains("想") || story.contains("念") -> "想念"
        story.contains("笑") || story.contains("开心") || story.contains("高兴") -> "开心"
        story.contains("工作") || story.contains("忙") -> "踏实"
        else -> "温暖"
    }

    private fun normalize(text: String): String = text.trim().replace(Regex("\\s+"), " ")
}
