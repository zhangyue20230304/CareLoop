package com.pet.desktop.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "semantic_memory",
    indices = [Index("category"), Index("confidence")]
)
data class SemanticFactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val subject: String,
    val fact: String,
    val confidence: Float,
    val sourceEpisodeIds: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastValidated: Long = System.currentTimeMillis(),
    val contradicted: Boolean = false
)
