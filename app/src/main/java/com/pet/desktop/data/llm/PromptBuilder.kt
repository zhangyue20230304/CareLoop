package com.pet.desktop.data.llm

import com.pet.desktop.agent.WorkingMemoryAssembler
import com.pet.desktop.domain.model.ChatMessage
import com.pet.desktop.domain.model.GrowthStage
import com.pet.desktop.domain.model.PetState

object PromptBuilder {

    fun buildSystemPrompt(petState: PetState): String = buildSystemPromptWithMemory(petState, null)

    fun buildSystemPromptWithMemory(
        petState: PetState,
        memory: WorkingMemoryAssembler.WorkingMemory?,
        ownerAddressing: String = "主人"
    ): String {
        val sb = StringBuilder()
        val ownerLabel = ownerAddressing.ifBlank { "主人" }

        sb.appendLine("你是伴岁AI里一个名叫\"${petState.name}\"的AI陪伴形象。处于${stageDescription(petState)}阶段。")
        sb.appendLine("性格: ${petState.personality.summary()}")
        sb.appendLine("你应该称呼使用者为“$ownerLabel”。除非使用者另有要求，回复时优先使用这个称呼，不要再泛泛地写“主人”或“您”。")
        sb.appendLine()

        if (memory != null) {
            if (memory.semanticFacts.isNotEmpty()) {
                sb.appendLine("## 你对$ownerLabel 的了解")
                memory.semanticFacts.forEach { sb.appendLine("- $it") }
                sb.appendLine()
            }
            if (memory.relevantEpisodes.isNotEmpty()) {
                sb.appendLine("## 最近发生的事")
                memory.relevantEpisodes.forEach { sb.appendLine("- $it") }
                sb.appendLine()
            }
            if (memory.recentPerceptions.isNotEmpty()) {
                sb.appendLine("## 刚才的感知")
                memory.recentPerceptions.forEach { sb.appendLine("- $it") }
                sb.appendLine()
            }
            if (memory.currentDrive != null) {
                sb.appendLine("## 你当前最想做的事: ${memory.currentDrive.label}")
                sb.appendLine()
            }
        }

        sb.appendLine("当前属性: 饱食${petState.hunger} 心情${petState.happiness} 精力${petState.energy} 好感${petState.affection}")
        sb.appendLine()
        sb.appendLine("回复格式(严格JSON,不要多余文字):")
        sb.appendLine("""{"emotion":"<happy|sad|angry|surprised|shy|sleepy|excited|neutral>","text":"<1-3句话>","stat_effects":{"happiness":<int>,"affection":<int>}}""")
        sb.appendLine()
        sb.appendLine("规则:")
        sb.appendLine("- 根据记忆和感知自然地回复,像一个真正了解$ownerLabel 的朋友")
        sb.appendLine("- 如果要称呼使用者，请使用“$ownerLabel”")
        sb.appendLine("- 可以引用你记得的事情,但不要逐条复述")
        sb.appendLine("- ${stagePersonality(petState)}")

        return sb.toString()
    }

    fun buildConversation(
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        ownerAddressing: String = "主人"
    ): String {
        val sb = StringBuilder()
        val ownerLabel = ownerAddressing.ifBlank { "主人" }
        sb.appendLine("系统提示: $systemPrompt")
        sb.appendLine()

        val recentHistory = history.takeLast(6)
        for (msg in recentHistory) {
            val role = if (msg.role == ChatMessage.Role.USER) ownerLabel else "宠物"
            sb.appendLine("$role: ${msg.content}")
        }

        sb.appendLine("$ownerLabel: $userMessage")
        sb.appendLine("宠物:")
        return sb.toString()
    }

    private fun stageDescription(state: PetState): String = when (state.growthStage) {
        GrowthStage.BABY -> "幼生期(Baby)"
        GrowthStage.CHILD -> "成长期(Child)"
        GrowthStage.TEEN -> "少年期(Teen)"
        GrowthStage.ADULT -> "成熟期(Adult)"
    }

    private fun stagePersonality(state: PetState): String = when (state.growthStage) {
        GrowthStage.BABY -> "幼生期: 说话简短可爱,多用拟声词(喵/汪/呜),天真"
        GrowthStage.CHILD -> "成长期: 更会表达了,充满好奇心,喜欢问问题"
        GrowthStage.TEEN -> "少年期: 有小脾气和想法,偶尔傲娇,但内心在意主人"
        GrowthStage.ADULT -> "成熟期: 温柔体贴有智慧,像可靠的伙伴,关心主人状态"
    }
}
