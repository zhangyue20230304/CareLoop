package com.pet.desktop.domain.repository

import com.pet.desktop.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeRecent(limit: Int = 50): Flow<List<ChatMessage>>
    suspend fun getRecent(limit: Int = 20): List<ChatMessage>
    suspend fun addMessage(message: ChatMessage)
    suspend fun clearAll()
}
