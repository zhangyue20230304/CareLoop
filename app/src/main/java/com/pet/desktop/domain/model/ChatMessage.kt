package com.pet.desktop.domain.model

data class ChatMessage(
    val id: Long = 0,
    val role: Role,
    val content: String,
    val emotion: Emotion? = null,
    val timestamp: Long = System.currentTimeMillis()
) {
    enum class Role { USER, PET }
}
