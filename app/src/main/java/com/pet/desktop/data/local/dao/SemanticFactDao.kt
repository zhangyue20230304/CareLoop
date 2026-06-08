package com.pet.desktop.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pet.desktop.data.local.entity.SemanticFactEntity

@Dao
interface SemanticFactDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(fact: SemanticFactEntity): Long

    @Query("SELECT * FROM semantic_memory WHERE contradicted = 0 ORDER BY confidence DESC LIMIT :limit")
    suspend fun getActiveFacts(limit: Int = 20): List<SemanticFactEntity>

    @Query("SELECT * FROM semantic_memory WHERE category = :category AND contradicted = 0 ORDER BY confidence DESC LIMIT :limit")
    suspend fun getByCategory(category: String, limit: Int = 10): List<SemanticFactEntity>

    @Query("UPDATE semantic_memory SET confidence = MIN(confidence + :boost, 1.0), lastValidated = :now WHERE id = :id")
    suspend fun reinforce(id: Long, boost: Float = 0.1f, now: Long = System.currentTimeMillis())

    @Query("UPDATE semantic_memory SET contradicted = 1 WHERE id = :id")
    suspend fun contradict(id: Long)

    @Query("SELECT COUNT(*) FROM semantic_memory WHERE contradicted = 0")
    suspend fun activeCount(): Int
}
