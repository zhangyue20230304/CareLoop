package com.pet.desktop.data.local.mapper

import com.pet.desktop.data.local.entity.ChatMessageEntity
import com.pet.desktop.data.local.entity.PetStateEntity
import com.pet.desktop.domain.model.ChatMessage
import com.pet.desktop.domain.model.Emotion
import com.pet.desktop.domain.model.GrowthStage
import com.pet.desktop.domain.model.Personality
import com.pet.desktop.domain.model.PetState

fun PetStateEntity.toDomain() = PetState(
    name = name,
    hunger = hunger,
    happiness = happiness,
    energy = energy,
    affection = affection,
    xp = xp,
    growthStage = GrowthStage.valueOf(growthStage),
    currentEmotion = Emotion.fromString(currentEmotion),
    personality = Personality(boldness, sociability, playfulness, stubbornness, curiosity),
    createdAt = createdAt,
    lastInteraction = lastInteraction
)

fun PetState.toEntity() = PetStateEntity(
    name = name,
    hunger = hunger,
    happiness = happiness,
    energy = energy,
    affection = affection,
    xp = xp,
    growthStage = growthStage.name,
    currentEmotion = currentEmotion.name,
    boldness = personality.boldness,
    sociability = personality.sociability,
    playfulness = personality.playfulness,
    stubbornness = personality.stubbornness,
    curiosity = personality.curiosity,
    createdAt = createdAt,
    lastInteraction = lastInteraction
)

fun ChatMessageEntity.toDomain() = ChatMessage(
    id = id,
    role = ChatMessage.Role.valueOf(role),
    content = content,
    emotion = emotion?.let { Emotion.fromString(it) },
    timestamp = timestamp
)

fun ChatMessage.toEntity() = ChatMessageEntity(
    id = if (id == 0L) 0 else id,
    role = role.name,
    content = content,
    emotion = emotion?.name,
    timestamp = timestamp
)
