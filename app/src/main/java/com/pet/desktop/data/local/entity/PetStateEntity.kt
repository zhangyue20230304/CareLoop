package com.pet.desktop.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pet_state")
data class PetStateEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "小宠",
    val hunger: Int = 80,
    val happiness: Int = 80,
    val energy: Int = 100,
    val affection: Int = 50,
    val xp: Int = 0,
    val growthStage: String = "BABY",
    val currentEmotion: String = "NEUTRAL",
    val boldness: Float = 0.5f,
    val sociability: Float = 0.5f,
    val playfulness: Float = 0.5f,
    val stubbornness: Float = 0.3f,
    val curiosity: Float = 0.5f,
    val createdAt: Long = System.currentTimeMillis(),
    val lastInteraction: Long = System.currentTimeMillis()
)
