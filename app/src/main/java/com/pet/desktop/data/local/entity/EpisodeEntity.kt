package com.pet.desktop.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "episodic_memory",
    indices = [
        Index("timestamp"),
        Index("importance"),
        Index("category")
    ]
)
data class EpisodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val dayIndex: Int = 0,
    val description: String,
    val category: String,
    val importance: Float,
    val emotionalIntensity: Float = 0f,
    val valence: Float = 0f,
    val dominantEmotion: String? = null,
    val tags: String = "",
    val accessCount: Int = 0,
    val lastAccessTime: Long = 0,
    val decayFactor: Float = 1.0f,
    val isConsolidated: Boolean = false
)
