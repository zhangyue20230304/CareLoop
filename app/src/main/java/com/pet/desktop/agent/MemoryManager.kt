package com.pet.desktop.agent

import com.pet.desktop.data.local.dao.EpisodeDao
import com.pet.desktop.data.local.dao.SemanticFactDao
import com.pet.desktop.data.local.entity.EpisodeEntity
import com.pet.desktop.data.local.entity.SemanticFactEntity
import com.pet.desktop.domain.model.Emotion
import com.pet.desktop.sensor.SensorEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min

@Singleton
class MemoryManager @Inject constructor(
    private val episodeDao: EpisodeDao,
    private val semanticDao: SemanticFactDao
) {
    private val installDay: Long by lazy { System.currentTimeMillis() }

    suspend fun recordEpisode(
        description: String,
        category: String,
        importance: Float,
        emotion: Emotion? = null,
        valence: Float = 0f,
        tags: String = ""
    ) = withContext(Dispatchers.IO) {
        if (importance < 0.3f) return@withContext
        val dayIndex = ((System.currentTimeMillis() - installDay) / 86_400_000).toInt()
        episodeDao.insert(
            EpisodeEntity(
                description = description,
                category = category,
                importance = importance.coerceIn(0f, 1f),
                emotionalIntensity = if (emotion != null) importance else 0f,
                valence = valence,
                dominantEmotion = emotion?.name,
                tags = tags,
                dayIndex = dayIndex
            )
        )
    }

    suspend fun retrieve(
        contextTags: Set<String> = emptySet(),
        currentEmotion: Emotion = Emotion.NEUTRAL,
        topK: Int = 3
    ): List<EpisodeEntity> = withContext(Dispatchers.Default) {
        val sevenDaysAgo = System.currentTimeMillis() - 7 * 86_400_000L
        val candidates = episodeDao.getRecent(sevenDaysAgo, limit = 50)
        if (candidates.isEmpty()) return@withContext emptyList()

        val now = System.currentTimeMillis()
        candidates
            .map { ep -> ep to score(ep, now, contextTags, currentEmotion) }
            .sortedByDescending { it.second }
            .take(topK)
            .also { results ->
                results.forEach { (ep, _) -> episodeDao.markAccessed(ep.id) }
            }
            .map { it.first }
    }

    private fun score(
        ep: EpisodeEntity,
        now: Long,
        contextTags: Set<String>,
        currentEmotion: Emotion
    ): Float {
        val hoursSince = (now - maxOf(ep.timestamp, ep.lastAccessTime)) / 3_600_000.0
        val recency = exp(-0.03 * hoursSince).toFloat()

        val importance = (ep.importance + min(ep.accessCount * 0.05f, 0.2f)).coerceAtMost(1f)

        val epTags = ep.tags.split(",").filter { it.isNotBlank() }.toSet()
        val tagOverlap = if (contextTags.isEmpty()) 0f
        else epTags.intersect(contextTags).size.toFloat() / contextTags.size
        val relevance = tagOverlap.coerceAtMost(1f)

        val emotionalMatch = if (ep.dominantEmotion == currentEmotion.name) 0.3f
        else if (ep.valence > 0 && currentEmotion in setOf(Emotion.HAPPY, Emotion.EXCITED)) 0.15f
        else if (ep.valence < 0 && currentEmotion in setOf(Emotion.SAD, Emotion.ANGRY)) 0.15f
        else 0f

        val reinforcement = min(ep.accessCount * 0.1f, 0.5f) * ep.decayFactor

        return 0.25f * recency + 0.25f * importance + 0.30f * relevance +
                0.10f * emotionalMatch + 0.10f * reinforcement
    }

    suspend fun getSemanticFacts(limit: Int = 5): List<SemanticFactEntity> =
        withContext(Dispatchers.IO) { semanticDao.getActiveFacts(limit) }

    suspend fun addSemanticFact(category: String, subject: String, fact: String, confidence: Float) =
        withContext(Dispatchers.IO) {
            semanticDao.upsert(
                SemanticFactEntity(
                    category = category, subject = subject,
                    fact = fact, confidence = confidence
                )
            )
        }

    suspend fun dailyMaintenance() = withContext(Dispatchers.IO) {
        val oneDayAgo = System.currentTimeMillis() - 86_400_000L
        episodeDao.applyDecay(factor = 0.85f, before = oneDayAgo)
        episodeDao.deleteDecayed(threshold = 0.1f)
    }

    fun importanceForSensor(event: SensorEvent): Float = when (event) {
        is SensorEvent.FreefallDetected -> 0.9f
        is SensorEvent.ShakeDetected -> 0.4f
        is SensorEvent.FaceSmiling -> 0.5f
        is SensorEvent.FaceSad -> 0.6f
        is SensorEvent.WalkingDetected -> 0.25f
        is SensorEvent.PhoneStill -> 0.15f
        is SensorEvent.BatteryLow -> 0.5f
        is SensorEvent.BatteryCharging -> 0.3f
        is SensorEvent.LoudNoise -> 0.5f
        is SensorEvent.SuddenDarkness -> 0.4f
        is SensorEvent.TimeGreeting -> 0.4f
        is SensorEvent.LongIdle -> 0.5f
        is SensorEvent.FaceNotDetected -> 0.2f
        else -> 0.3f
    }

    fun describeEvent(event: SensorEvent): String {
        val cal = Calendar.getInstance()
        val time = "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        return when (event) {
            is SensorEvent.ShakeDetected -> "${time} 主人摇晃了手机"
            is SensorEvent.WalkingDetected -> "${time} 主人在走路"
            is SensorEvent.PhoneStill -> "${time} 手机静止不动已经很久了"
            is SensorEvent.PhoneFlipped -> "${time} 手机被倒扣了"
            is SensorEvent.FreefallDetected -> "${time} 手机自由落体了！"
            is SensorEvent.DarkEnvironment -> "${time} 环境变得很暗"
            is SensorEvent.BrightEnvironment -> "${time} 环境光线明亮"
            is SensorEvent.SuddenDarkness -> "${time} 突然变暗了"
            is SensorEvent.LoudNoise -> "${time} 突然听到很大的声音"
            is SensorEvent.SustainedNoise -> "${time} 环境持续很吵"
            is SensorEvent.QuietEnvironment -> "${time} 环境很安静"
            is SensorEvent.BatteryLow -> "${time} 手机电量低(${event.level}%)"
            is SensorEvent.BatteryCharging -> "${time} 手机开始充电了"
            is SensorEvent.TimeGreeting -> "${time} ${event.period.name}时段"
            is SensorEvent.LongIdle -> "${time} 主人已经${event.minutes}分钟没互动了"
            is SensorEvent.FaceSmiling -> "${time} 看到主人在笑"
            is SensorEvent.FaceSad -> "${time} 主人看起来不太开心"
            is SensorEvent.FaceNotDetected -> "${time} 看不到主人"
        }
    }

    fun tagsForEvent(event: SensorEvent): String = when (event) {
        is SensorEvent.ShakeDetected -> "运动,互动"
        is SensorEvent.WalkingDetected -> "运动,户外"
        is SensorEvent.FaceSmiling -> "情绪,开心"
        is SensorEvent.FaceSad -> "情绪,难过"
        is SensorEvent.LoudNoise, is SensorEvent.SustainedNoise -> "环境,噪音"
        is SensorEvent.QuietEnvironment -> "环境,安静"
        is SensorEvent.DarkEnvironment, is SensorEvent.SuddenDarkness -> "环境,黑暗"
        is SensorEvent.BrightEnvironment -> "环境,明亮"
        is SensorEvent.BatteryLow -> "系统,电量"
        is SensorEvent.BatteryCharging -> "系统,充电"
        is SensorEvent.LongIdle -> "互动,寂寞"
        is SensorEvent.TimeGreeting -> "时间,问候"
        else -> ""
    }

    fun valenceForEvent(event: SensorEvent): Float = when (event) {
        is SensorEvent.FaceSmiling, is SensorEvent.BatteryCharging,
        is SensorEvent.BrightEnvironment -> 0.5f
        is SensorEvent.FaceSad, is SensorEvent.BatteryLow,
        is SensorEvent.LongIdle -> -0.5f
        is SensorEvent.FreefallDetected, is SensorEvent.LoudNoise -> -0.3f
        else -> 0f
    }
}
