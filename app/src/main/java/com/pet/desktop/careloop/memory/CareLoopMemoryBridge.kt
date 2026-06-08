package com.pet.desktop.careloop.memory

import com.pet.desktop.agent.MemoryManager
import com.pet.desktop.careloop.diary.DailyDiaryEntry
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CareLoopMemoryBridge @Inject constructor(
    private val memoryManager: MemoryManager
) {
    private val indexer = CareLoopMemoryIndexer()

    suspend fun indexEntry(entry: DailyDiaryEntry): CareLoopIndexResult {
        val result = indexer.buildIndexResult(entry)
        memoryManager.recordEpisode(
            description = result.episode.description,
            category = result.episode.category,
            importance = result.episode.importance,
            valence = result.episode.valence,
            tags = result.episode.tags
        )
        result.timeArchiveCandidate?.let { candidate ->
            memoryManager.recordEpisode(
                description = "时光档案候选：${candidate.title}。${candidate.quoteText}",
                category = "CARELOOP_TIME_ARCHIVE",
                importance = 0.85f,
                valence = 0.4f,
                tags = (candidate.keywords + "时光" + "回忆").distinct().joinToString(",")
            )
        }
        result.healthSignals.forEach { signal ->
            memoryManager.recordEpisode(
                description = "健康线索：${signal.summary}",
                category = "CARELOOP_HEALTH",
                importance = if (signal.riskLevel == "high") 0.9f else 0.65f,
                valence = if (signal.riskLevel == "high") -0.2f else 0f,
                tags = "健康,${signal.signalType},CareLoop"
            )
        }
        return result
    }
}

class CareLoopMemoryIndexer {
    fun buildIndexResult(entry: DailyDiaryEntry): CareLoopIndexResult {
        val episode = buildEpisode(entry)
        val archive = buildTimeArchiveCandidate(entry)
        val health = buildHealthSignals(entry)
        return CareLoopIndexResult(
            episode = episode,
            timeArchiveCandidate = archive,
            healthSignals = health,
            acknowledgement = buildPetAcknowledgement(entry)
        )
    }

    fun buildEpisode(entry: DailyDiaryEntry): PetMemoryEpisode {
        val tags = tagsFor(entry)
        return PetMemoryEpisode(
            sourceEntryId = entry.entryId,
            category = "CARELOOP_DAILY",
            description = buildMemoryDescription(entry),
            tags = tags.joinToString(","),
            importance = importanceFor(entry),
            valence = valenceFor(entry),
            relatedAgentId = entry.relatedAgentId
        )
    }

    fun buildTimeArchiveCandidate(entry: DailyDiaryEntry): TimeArchiveCandidate? {
        if (!isMemoryScene(entry)) return null
        val title = when {
            entry.finalNote.contains("工作") -> "工作时的回忆"
            entry.finalNote.contains("上学") -> "上学时候的记忆"
            entry.finalNote.contains("小时候") -> "小时候的照片"
            else -> "今天想起的一段时光"
        }
        val quote = buildArchiveQuote(entry.finalNote)
        return TimeArchiveCandidate(
            candidateId = "archive_${entry.entryId}",
            sourceEntryId = entry.entryId,
            relatedAgentId = entry.relatedAgentId,
            title = title,
            quoteText = quote,
            keywords = tagsFor(entry).filter { it != "CareLoop" },
            peopleAndPlaces = extractPeopleAndPlaces(entry.finalNote),
            photoUri = entry.photoUri
        )
    }

    fun buildHealthSignals(entry: DailyDiaryEntry): List<HealthSignal> {
        val signals = mutableListOf<HealthSignal>()
        if (entry.sceneType == "饮食" || entry.sceneType == "餐食照片") {
            signals += HealthSignal(
                signalId = "health_${entry.entryId}_diet",
                sourceEntryId = entry.entryId,
                signalType = "diet",
                summary = "这条记录包含餐食线索，可用于今天的饮食结构和升糖风险粗评。",
                riskLevel = "unknown",
                source = "image_or_voice"
            )
        }
        if (entry.sceneType == "健康" || entry.finalNote.contains("血糖") || entry.finalNote.contains("检查")) {
            signals += HealthSignal(
                signalId = "health_${entry.entryId}_glucose",
                sourceEntryId = entry.entryId,
                signalType = "glucose",
                summary = "这条记录包含健康或血糖线索，建议按平时习惯温和留意。",
                riskLevel = if (entry.finalNote.contains("高") || entry.finalNote.contains("偏高")) "high" else "unknown",
                source = "user_record"
            )
        }
        return signals
    }

    fun buildPetAcknowledgement(entry: DailyDiaryEntry): String =
        when {
            entry.sceneType == "饮食" || entry.sceneType == "餐食照片" ->
                "这顿饭我帮您记下来了，晚点整理今日小记时会放进去。"
            isMemoryScene(entry) ->
                "这张照片很适合慢慢讲，我先替您收进今天的时光线索里。"
            entry.sceneType == "健康" ->
                "这条健康线索我记下了，之后会放进今日小结里温和提醒。"
            entry.sceneType == "外出" ->
                "今天出门这件事也被记下来了，回看时会很有生活气。"
            entry.sceneType == "情绪" ->
                "我在呢，这段心情不用急着说完，我先陪您记下。"
            else ->
                "今天这个小片段已经收好了。"
        }

    private fun buildMemoryDescription(entry: DailyDiaryEntry): String {
        val source = when {
            entry.photoUri != null && entry.voiceText != null -> "照片和语音"
            entry.photoUri != null -> "照片"
            entry.voiceText != null -> "语音"
            else -> "文字"
        }
        return "CareLoop 今日记录：${entry.timeBucket}通过$source 记下“${entry.finalNote.take(120)}”。"
    }

    private fun isMemoryScene(entry: DailyDiaryEntry): Boolean {
        val text = "${entry.sceneType} ${entry.finalNote}"
        return entry.sceneType == "回忆" ||
            listOf("旧照", "老照片", "小时候", "以前", "想起", "上学", "工作时").any { text.contains(it) }
    }

    private fun tagsFor(entry: DailyDiaryEntry): List<String> {
        val tags = mutableListOf("CareLoop", "今日")
        when {
            entry.sceneType == "饮食" || entry.sceneType == "餐食照片" -> tags += listOf("饮食", "餐食")
            entry.sceneType == "健康" -> tags += "健康"
            entry.sceneType == "外出" -> tags += "外出"
            entry.sceneType == "情绪" -> tags += "情绪"
            isMemoryScene(entry) -> tags += listOf("回忆", "时光")
            else -> tags += "日常"
        }
        if (entry.photoUri != null) tags += "照片"
        if (entry.voiceText != null) tags += "语音"
        return tags.distinct()
    }

    private fun importanceFor(entry: DailyDiaryEntry): Float =
        when {
            isMemoryScene(entry) -> 0.86f
            entry.sceneType == "健康" -> 0.82f
            entry.sceneType == "饮食" || entry.sceneType == "餐食照片" -> 0.68f
            entry.voiceText != null -> 0.6f
            else -> 0.45f
        }

    private fun valenceFor(entry: DailyDiaryEntry): Float =
        when {
            listOf("开心", "温暖", "舒服").any { entry.finalNote.contains(it) } -> 0.4f
            listOf("难过", "想念", "焦虑", "高").any { entry.finalNote.contains(it) } -> -0.2f
            else -> 0f
        }

    private fun buildArchiveQuote(text: String): String {
        val clean = text.replace("AI 小记：", "").replace("补充：", "")
            .lineSequence().map { it.trim() }.firstOrNull { it.isNotBlank() }.orEmpty()
        return when {
            clean.contains("工作") -> "那段日子忙归忙，可回头看时，也有一种踏实的精神。"
            clean.contains("上学") -> "那时候的笑很亮，像把那一天又轻轻带回来了。"
            clean.contains("小时候") -> "小时候的画面被轻轻收好，今天又变成了一句温暖的话。"
            clean.isNotBlank() -> clean.take(48)
            else -> "这张照片还在等一个故事，可以慢慢说。"
        }
    }

    private fun extractPeopleAndPlaces(text: String): List<String> =
        listOf("女儿", "儿子", "孙女", "孙子", "家人", "同事", "公园", "学校", "工厂")
            .filter { text.contains(it) }
}
