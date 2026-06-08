package com.pet.desktop.domain.model

enum class Emotion {
    NEUTRAL,
    HAPPY,
    SAD,
    ANGRY,
    SURPRISED,
    SHY,
    SLEEPY,
    EXCITED;

    companion object {
        fun fromString(s: String): Emotion =
            entries.firstOrNull { it.name.equals(s, ignoreCase = true) } ?: NEUTRAL
    }
}
