package com.pet.desktop.data.llm

import com.pet.desktop.data.ai.ArkApiClient
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CloudLlmEngine @Inject constructor(
    private val arkApiClient: ArkApiClient
) : LlmEngine {

    override suspend fun generate(prompt: String): String = arkApiClient.generateText(prompt)

    override fun isAvailable(): Boolean = arkApiClient.isTextAvailable()

    fun providerLabel(): String = arkApiClient.providerLabel()
}
