package com.pet.desktop.domain.model

enum class PetAnimation(val layer: Int) {
    // Layer 0: Base
    IDLE(0), IDLE_BLINK(0), SLEEP(0), WALK(0), SIT(0),

    // Layer 1: Emotion
    HAPPY(1), SAD(1), ANGRY(1), SURPRISED(1),
    SHY(1), EXCITED(1), LOVE(1), THINK(1), SMUG(1),

    // Layer 2: Interaction
    SHAKE_DIZZY(2), PET_HEAD(2), POKE_REACT(2),
    EAT(2), PLAY_BALL(2), STRETCH(2),
    WAVE(2), HUG(2), REFUSE(2),

    // Layer 3: Environment
    UMBRELLA(3), SUNGLASSES(3), DANCE(3),
    NIGHT_GLOW(3), EXERCISE(3), CHARGE_EAT(3), LOW_BATTERY(3),

    // Layer 4: Rare
    EVOLVE(4), SNEEZE(4), TRIP(4), DREAM(4),

    // Legacy (keep old names working)
    TALK(1);

    fun assetFileName(): String = "${name.lowercase()}.gif"

    companion object {
        fun safeValueOf(name: String): PetAnimation =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: IDLE
    }
}
