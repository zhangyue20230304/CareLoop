package com.pet.desktop.careloop.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeStatsAggregatorTest {
    private val aggregator = LifeStatsAggregator()

    @Test
    fun `empty records returns empty state without fake trend`() {
        val stats = aggregator.aggregate(emptyList(), "week")

        assertTrue(stats.emptyState)
        assertEquals(0, stats.recordCount)
        assertTrue(stats.displayText.contains("还没有足够记录"))
    }

    @Test
    fun `records aggregate diet sleep expense mood and health`() {
        val now = System.currentTimeMillis()
        val stats = aggregator.aggregate(
            listOf(
                LifeStatsRecord("meal", "早餐吃了粥和鸡蛋", now),
                LifeStatsRecord("sleep", "午休了一会儿", now),
                LifeStatsRecord("shopping", "买菜花了20元", now),
                LifeStatsRecord("mood", "今天比较开心", now),
                LifeStatsRecord("health", "按平时安排确认用药", now)
            ),
            "week"
        )

        assertFalse(stats.emptyState)
        assertEquals(5, stats.recordCount)
        assertEquals(1, stats.dietCount)
        assertEquals(1, stats.sleepCount)
        assertEquals(1, stats.expenseCount)
        assertEquals(1, stats.moodCount)
        assertEquals(1, stats.healthCount)
    }
}
