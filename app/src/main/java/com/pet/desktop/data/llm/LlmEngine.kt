package com.pet.desktop.data.llm

interface LlmEngine {
    suspend fun generate(prompt: String): String
    fun isAvailable(): Boolean
}
