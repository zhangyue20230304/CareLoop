package com.pet.desktop.agent

import com.pet.desktop.domain.model.Drive
import com.pet.desktop.domain.model.Emotion
import com.pet.desktop.domain.model.PetState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkingMemoryAssembler @Inject constructor(
    private val memoryManager: MemoryManager,
    private val sensoryBuffer: SensoryBuffer
) {
    data class WorkingMemory(
        val petSummary: String,
        val personalitySummary: String,
        val recentPerceptions: List<String>,
        val relevantEpisodes: List<String>,
        val semanticFacts: List<String>,
        val currentDrive: Drive?,
        val currentEmotion: Emotion
    )

    suspend fun assemble(
        state: PetState,
        currentDrive: Drive?,
        contextTags: Set<String> = emptySet()
    ): WorkingMemory = withContext(Dispatchers.Default) {
        val perceptions = sensoryBuffer.recentDescriptions(5)

        val allTags = contextTags.toMutableSet()
        perceptions.forEach { p ->
            if ("走路" in p || "运动" in p) allTags.add("运动")
            if ("笑" in p || "开心" in p) allTags.add("开心")
            if ("不开心" in p || "难过" in p) allTags.add("难过")
            if ("暗" in p || "黑" in p) allTags.add("黑暗")
            if ("吵" in p || "声音" in p) allTags.add("噪音")
        }

        val episodes = memoryManager.retrieve(
            contextTags = allTags,
            currentEmotion = state.currentEmotion,
            topK = 3
        ).map { it.description }

        val facts = memoryManager.getSemanticFacts(5).map { it.fact }

        val stageLabel = when (state.growthStage) {
            com.pet.desktop.domain.model.GrowthStage.BABY -> "幼生"
            com.pet.desktop.domain.model.GrowthStage.CHILD -> "幼年"
            com.pet.desktop.domain.model.GrowthStage.TEEN -> "青春"
            com.pet.desktop.domain.model.GrowthStage.ADULT -> "成年"
        }

        WorkingMemory(
            petSummary = "${state.name}·${stageLabel} | 饱食${state.hunger} 心情${state.happiness} 精力${state.energy} 好感${state.affection}",
            personalitySummary = state.personality.summary(),
            recentPerceptions = perceptions,
            relevantEpisodes = episodes,
            semanticFacts = facts,
            currentDrive = currentDrive,
            currentEmotion = state.currentEmotion
        )
    }
}
