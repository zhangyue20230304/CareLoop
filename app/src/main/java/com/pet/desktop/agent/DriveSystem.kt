package com.pet.desktop.agent

import com.pet.desktop.domain.model.Drive
import com.pet.desktop.domain.model.DriveType
import com.pet.desktop.domain.model.PetState

object DriveSystem {

    fun evaluate(state: PetState, lastInteractionMs: Long): Drive {
        val idleMinutes = (System.currentTimeMillis() - lastInteractionMs) / 60_000f
        val drives = listOf(
            Drive(DriveType.HUNGER, hungerUrgency(state.hunger), "想让主人喂食"),
            Drive(DriveType.REST, restUrgency(state.energy), "想休息一下"),
            Drive(DriveType.LONELINESS, lonelinessUrgency(idleMinutes), "想主人陪"),
            Drive(DriveType.PLAYFULNESS, playUrgency(state.energy, state.happiness), "想玩"),
            Drive(DriveType.CARE_FOR_OWNER, careUrgency(state.affection, state.happiness), "关心主人"),
            Drive(DriveType.ATTENTION_SEEKING, attentionUrgency(state.affection, idleMinutes), "想被注意到"),
            Drive(DriveType.CURIOSITY, state.personality.curiosity * 0.3f, "好奇想探索"),
            Drive(DriveType.SELF_EXPRESSION, (Math.random() * 0.3).toFloat(), "想说点什么")
        )
        return drives.maxByOrNull { it.urgency } ?: drives.first()
    }

    private fun hungerUrgency(hunger: Int): Float = when {
        hunger < 20 -> 0.9f
        hunger < 40 -> 0.6f
        hunger < 60 -> 0.3f
        else -> 0.1f
    }

    private fun restUrgency(energy: Int): Float = when {
        energy < 15 -> 0.9f
        energy < 30 -> 0.6f
        energy < 50 -> 0.3f
        else -> 0.05f
    }

    private fun lonelinessUrgency(idleMinutes: Float): Float = when {
        idleMinutes > 120 -> 0.9f
        idleMinutes > 60 -> 0.7f
        idleMinutes > 30 -> 0.4f
        idleMinutes > 10 -> 0.2f
        else -> 0.05f
    }

    private fun playUrgency(energy: Int, happiness: Int): Float =
        if (energy > 50 && happiness < 60) 0.5f
        else if (energy > 70) 0.3f
        else 0.1f

    private fun careUrgency(affection: Int, happiness: Int): Float =
        if (affection > 50 && happiness < 40) 0.7f
        else if (affection > 70) 0.3f
        else 0.1f

    private fun attentionUrgency(affection: Int, idleMinutes: Float): Float =
        if (affection < 40 && idleMinutes > 20) 0.6f
        else if (idleMinutes > 45) 0.4f
        else 0.1f
}
