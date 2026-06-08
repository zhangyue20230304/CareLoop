package com.pet.desktop.domain.model

data class PetState(
    val name: String = "小宠",
    val hunger: Int = 80,
    val happiness: Int = 80,
    val energy: Int = 100,
    val affection: Int = 50,
    val xp: Int = 0,
    val growthStage: GrowthStage = GrowthStage.BABY,
    val currentEmotion: Emotion = Emotion.NEUTRAL,
    val currentAnimation: PetAnimation = PetAnimation.IDLE,
    val personality: Personality = Personality(),
    val createdAt: Long = System.currentTimeMillis(),
    val lastInteraction: Long = System.currentTimeMillis()
) {
    fun withClampedStats() = copy(
        hunger = hunger.coerceIn(0, 100),
        happiness = happiness.coerceIn(0, 100),
        energy = energy.coerceIn(0, 100),
        affection = affection.coerceIn(0, 100)
    )

    fun addXp(amount: Int): PetState {
        val newXp = xp + amount
        return copy(xp = newXp, growthStage = GrowthStage.fromXp(newXp))
    }
}
