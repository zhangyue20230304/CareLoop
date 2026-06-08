package com.pet.desktop.domain.model

enum class DriveType {
    HUNGER, LONELINESS, CURIOSITY, PLAYFULNESS,
    CARE_FOR_OWNER, SELF_EXPRESSION, REST, ATTENTION_SEEKING
}

data class Drive(
    val type: DriveType,
    val urgency: Float,
    val label: String
)
