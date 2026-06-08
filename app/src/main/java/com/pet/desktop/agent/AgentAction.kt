package com.pet.desktop.agent

import com.pet.desktop.domain.model.Emotion
import com.pet.desktop.domain.model.PetAnimation

sealed class AgentAction {
    data class Say(val text: String) : AgentAction()
    data class Emote(val emotion: Emotion, val animation: PetAnimation) : AgentAction()
    data class SayAndEmote(
        val text: String,
        val emotion: Emotion,
        val statChanges: Map<String, Int> = emptyMap()
    ) : AgentAction()
    data object DoNothing : AgentAction()
}
