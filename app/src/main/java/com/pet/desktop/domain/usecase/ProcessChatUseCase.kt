package com.pet.desktop.domain.usecase

import android.content.Context
import com.pet.desktop.agent.WorkingMemoryAssembler
import com.pet.desktop.careloop.diary.CareLoopRepository
import com.pet.desktop.data.llm.LlmEngine
import com.pet.desktop.data.llm.LlmResponseParser
import com.pet.desktop.data.llm.PromptBuilder
import com.pet.desktop.domain.model.ChatMessage
import com.pet.desktop.domain.model.LlmResponse
import com.pet.desktop.domain.model.PetState
import com.pet.desktop.domain.repository.ChatRepository
import com.pet.desktop.domain.repository.PetRepository
import com.pet.desktop.util.GeneratedSpriteSkinStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class ProcessChatUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val petRepository: PetRepository,
    private val chatRepository: ChatRepository,
    private val llmEngine: LlmEngine,
    private val workingMemoryAssembler: WorkingMemoryAssembler,
    private val careLoopRepository: CareLoopRepository
) {
    suspend operator fun invoke(userMessage: String): LlmResponse {
        val petState = petRepository.getState()
        val history = chatRepository.getRecent(10)

        chatRepository.addMessage(
            ChatMessage(role = ChatMessage.Role.USER, content = userMessage)
        )

        val timeAgentContext = GeneratedSpriteSkinStore.currentTimeAgentPromptContext(context)
        val ownerAddressing = GeneratedSpriteSkinStore.currentOwnerAddressing(context)
        val memory = workingMemoryAssembler.assemble(
            state = petState,
            currentDrive = null,
            contextTags = setOf("对话", "CareLoop", "今日")
        )
        val basePrompt = PromptBuilder.buildSystemPromptWithMemory(petState, memory, ownerAddressing)
        val systemPrompt = if (timeAgentContext.isBlank()) basePrompt else "$basePrompt\n\n$timeAgentContext"
        val fullPrompt = PromptBuilder.buildConversation(systemPrompt, history, userMessage, ownerAddressing)

        val rawResponse = llmEngine.generate(fullPrompt)
        val parsedResponse = LlmResponseParser.parse(rawResponse)
        val llmResponse = parsedResponse.copy(
            text = GeneratedSpriteSkinStore.applyOwnerAddressing(parsedResponse.text, ownerAddressing)
        )

        chatRepository.addMessage(
            ChatMessage(
                role = ChatMessage.Role.PET,
                content = llmResponse.text,
                emotion = llmResponse.emotion
            )
        )
        careLoopRepository.recordChatTurn(
            userMessage = userMessage,
            petReply = llmResponse.text,
            currentAgentId = GeneratedSpriteSkinStore.currentAgentId(context)
        )

        val newState = petState.copy(
            happiness = (petState.happiness + llmResponse.statEffects.happiness).coerceIn(0, 100),
            affection = (petState.affection + llmResponse.statEffects.affection).coerceIn(0, 100),
            currentEmotion = llmResponse.emotion,
            lastInteraction = System.currentTimeMillis()
        ).addXp(10)

        petRepository.updateState(newState)

        return llmResponse
    }
}
