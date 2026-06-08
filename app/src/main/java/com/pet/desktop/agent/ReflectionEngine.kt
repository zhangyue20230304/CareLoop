package com.pet.desktop.agent

import com.pet.desktop.data.llm.LlmEngine
import com.pet.desktop.data.local.entity.EpisodeEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReflectionEngine @Inject constructor(
    private val memoryManager: MemoryManager,
    private val llmEngine: LlmEngine
) {
    suspend fun reflect(episodes: List<EpisodeEntity>) = withContext(Dispatchers.IO) {
        if (episodes.size < 3) return@withContext
        if (!llmEngine.isAvailable()) {
            reflectWithRules(episodes)
            return@withContext
        }
        try {
            reflectWithLlm(episodes)
        } catch (_: Exception) {
            reflectWithRules(episodes)
        }
    }

    private suspend fun reflectWithLlm(episodes: List<EpisodeEntity>) {
        val episodeList = episodes.joinToString("\n") { "- ${it.description}" }
        val prompt = """
你是一个记忆分析器。以下是宠物最近观察到的主人的活动记录:
$episodeList

从中提炼出2-3条关于主人的习惯或状态的总结。
每条一行,格式: 类别|事实
类别选: OWNER_HABIT(习惯) / OWNER_STATE(状态) / RELATIONSHIP(关系)
示例: OWNER_HABIT|主人通常在晚上10点后和我聊天
""".trim()

        val response = llmEngine.generate(prompt)
        response.lines()
            .filter { it.contains("|") }
            .take(3)
            .forEach { line ->
                val parts = line.split("|", limit = 2)
                if (parts.size == 2) {
                    memoryManager.addSemanticFact(
                        category = parts[0].trim(),
                        subject = "主人",
                        fact = parts[1].trim(),
                        confidence = 0.6f
                    )
                }
            }
    }

    private suspend fun reflectWithRules(episodes: List<EpisodeEntity>) {
        val walkCount = episodes.count { "走路" in it.description }
        if (walkCount >= 3) {
            memoryManager.addSemanticFact("OWNER_HABIT", "主人", "主人经常走路运动", 0.5f)
        }

        val sadCount = episodes.count { it.dominantEmotion == "SAD" || it.valence < -0.3f }
        if (sadCount >= 2) {
            memoryManager.addSemanticFact("OWNER_STATE", "主人", "主人最近心情似乎不太好", 0.5f)
        }

        val lateCount = episodes.count {
            val hour = java.util.Calendar.getInstance().apply { timeInMillis = it.timestamp }
                .get(java.util.Calendar.HOUR_OF_DAY)
            hour in 0..4
        }
        if (lateCount >= 2) {
            memoryManager.addSemanticFact("OWNER_HABIT", "主人", "主人有时候很晚还在用手机", 0.5f)
        }
    }
}
