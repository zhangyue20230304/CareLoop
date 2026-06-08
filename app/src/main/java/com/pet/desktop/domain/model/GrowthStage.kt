package com.pet.desktop.domain.model

enum class GrowthStage(val xpThreshold: Int) {
    BABY(0),
    CHILD(500),
    TEEN(2000),
    ADULT(5000);

    companion object {
        fun fromXp(xp: Int): GrowthStage = entries.last { xp >= it.xpThreshold }
    }
}
