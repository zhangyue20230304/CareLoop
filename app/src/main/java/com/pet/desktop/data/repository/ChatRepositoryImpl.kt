package com.pet.desktop.data.repository

import com.pet.desktop.data.local.dao.ChatMessageDao
import com.pet.desktop.data.local.mapper.toDomain
import com.pet.desktop.data.local.mapper.toEntity
import com.pet.desktop.domain.model.ChatMessage
import com.pet.desktop.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val dao: ChatMessageDao
) : ChatRepository {

    override fun observeRecent(limit: Int): Flow<List<ChatMessage>> =
        dao.observeRecent(limit).map { list -> list.map { it.toDomain() }.reversed() }

    override suspend fun getRecent(limit: Int): List<ChatMessage> =
        dao.getRecent(limit).map { it.toDomain() }.reversed()

    override suspend fun addMessage(message: ChatMessage) {
        dao.insert(message.toEntity())
    }

    override suspend fun clearAll() {
        dao.clearAll()
    }
}
