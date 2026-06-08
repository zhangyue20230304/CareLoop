package com.pet.desktop.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.pet.desktop.data.local.entity.EpisodeEntity

@Dao
interface EpisodeDao {

    @Insert
    suspend fun insert(episode: EpisodeEntity): Long

    @Query("SELECT * FROM episodic_memory WHERE timestamp > :since ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(since: Long, limit: Int = 50): List<EpisodeEntity>

    @Query("SELECT * FROM episodic_memory WHERE timestamp > :since AND importance >= :minImportance ORDER BY importance DESC LIMIT :limit")
    suspend fun getImportant(since: Long, minImportance: Float = 0.5f, limit: Int = 20): List<EpisodeEntity>

    @Query("SELECT * FROM episodic_memory WHERE tags LIKE '%' || :tag || '%' AND timestamp > :since ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getByTag(tag: String, since: Long, limit: Int = 10): List<EpisodeEntity>

    @Query("UPDATE episodic_memory SET accessCount = accessCount + 1, lastAccessTime = :now WHERE id = :id")
    suspend fun markAccessed(id: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE episodic_memory SET decayFactor = decayFactor * :factor WHERE timestamp < :before AND importance < :protectThreshold")
    suspend fun applyDecay(factor: Float, before: Long, protectThreshold: Float = 0.8f)

    @Query("DELETE FROM episodic_memory WHERE decayFactor < :threshold AND isConsolidated = 1")
    suspend fun deleteDecayed(threshold: Float = 0.1f)

    @Query("SELECT * FROM episodic_memory WHERE isConsolidated = 0 AND timestamp < :before ORDER BY importance DESC LIMIT :limit")
    suspend fun getUnconsolidated(before: Long, limit: Int = 30): List<EpisodeEntity>

    @Query("UPDATE episodic_memory SET isConsolidated = 1 WHERE id IN (:ids)")
    suspend fun markConsolidated(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM episodic_memory")
    suspend fun count(): Int
}
