package com.pet.desktop.domain.model

data class Personality(
    val boldness: Float = 0.5f,
    val sociability: Float = 0.5f,
    val playfulness: Float = 0.5f,
    val stubbornness: Float = 0.3f,
    val curiosity: Float = 0.5f
) {
    fun nudge(trait: String, delta: Float): Personality {
        val d = delta.coerceIn(-0.05f, 0.05f)
        return when (trait) {
            "boldness" -> copy(boldness = (boldness + d).coerceIn(0f, 1f))
            "sociability" -> copy(sociability = (sociability + d).coerceIn(0f, 1f))
            "playfulness" -> copy(playfulness = (playfulness + d).coerceIn(0f, 1f))
            "stubbornness" -> copy(stubbornness = (stubbornness + d).coerceIn(0f, 1f))
            "curiosity" -> copy(curiosity = (curiosity + d).coerceIn(0f, 1f))
            else -> this
        }
    }

    fun summary(): String {
        val traits = mutableListOf<String>()
        if (boldness > 0.6f) traits.add("胆大") else if (boldness < 0.4f) traits.add("胆小")
        if (sociability > 0.6f) traits.add("粘人") else if (sociability < 0.4f) traits.add("独立")
        if (playfulness > 0.6f) traits.add("活泼") else if (playfulness < 0.4f) traits.add("安静")
        if (stubbornness > 0.6f) traits.add("倔强") else if (stubbornness < 0.4f) traits.add("温顺")
        if (curiosity > 0.6f) traits.add("好奇") else if (curiosity < 0.4f) traits.add("淡定")
        return if (traits.isEmpty()) "性格均衡" else traits.joinToString("、")
    }
}
