package com.pet.desktop.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.pet.desktop.data.local.dao.ChatMessageDao
import com.pet.desktop.data.local.dao.EpisodeDao
import com.pet.desktop.data.local.dao.PetStateDao
import com.pet.desktop.data.local.dao.SemanticFactDao
import com.pet.desktop.data.local.entity.ChatMessageEntity
import com.pet.desktop.data.local.entity.EpisodeEntity
import com.pet.desktop.data.local.entity.PetStateEntity
import com.pet.desktop.data.local.entity.SemanticFactEntity

@Database(
    entities = [
        PetStateEntity::class,
        ChatMessageEntity::class,
        EpisodeEntity::class,
        SemanticFactEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PetDatabase : RoomDatabase() {
    abstract fun petStateDao(): PetStateDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun episodeDao(): EpisodeDao
    abstract fun semanticFactDao(): SemanticFactDao
}
