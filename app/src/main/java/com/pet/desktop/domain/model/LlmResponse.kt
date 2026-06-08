package com.pet.desktop.domain.model

data class LlmResponse(
    val emotion: Emotion,
    val text: String,
    val statEffects: StatEffects = StatEffects()
)

data class StatEffects(
    val happiness: Int = 0,
    val affection: Int = 0,
    val hunger: Int = 0,
    val energy: Int = 0
)
