package com.pet.desktop.careloop.stats

data class LifeStatsSummary(
    val periodType: String,
    val recordCount: Int,
    val dietCount: Int,
    val sleepCount: Int,
    val expenseCount: Int,
    val moodCount: Int,
    val healthCount: Int,
    val emptyState: Boolean,
    val displayText: String
)

data class LifeStatsRecord(
    val eventType: String,
    val note: String,
    val createdAt: Long
)

class LifeStatsAggregator {
    fun aggregate(records: List<LifeStatsRecord>, periodType: String): LifeStatsSummary {
        if (records.isEmpty()) {
            return LifeStatsSummary(
                periodType = periodType,
                recordCount = 0,
                dietCount = 0,
                sleepCount = 0,
                expenseCount = 0,
                moodCount = 0,
                healthCount = 0,
                emptyState = true,
                displayText = "${periodName(periodType)}还没有足够记录。可以先从拍一张饭菜、写一句今天发生的事开始。"
            )
        }

        val nonDietEventTypes = setOf("shopping", "health", "sleep", "mood")
        val diet = records.count {
            it.eventType.equals("meal", ignoreCase = true) ||
                it.eventType == "饮食" ||
                (it.eventType !in nonDietEventTypes && it.matches("饭", "餐", "菜", "粥", "鸡蛋"))
        }
        val sleep = records.count { it.matches("sleep", "睡", "午休", "困", "作息") }
        val expense = records.count { it.matches("shopping", "消费", "买菜", "采购", "花了", "元") }
        val mood = records.count { it.matches("mood", "开心", "低落", "孤独", "想念", "怀念", "安心") }
        val health = records.count { it.matches("health", "健康", "药", "血糖", "检查", "胃口", "活动") }

        val text = buildString {
            append("${periodName(periodType)}共记录 ${records.size} 条生活片段。\n")
            append("饮食 $diet 条，睡眠/休息 $sleep 条，消费/采购 $expense 条。\n")
            append("心情线索 $mood 条，健康生活线索 $health 条。\n")
            append("这些只是生活回看，不作为医疗判断。")
        }

        return LifeStatsSummary(
            periodType = periodType,
            recordCount = records.size,
            dietCount = diet,
            sleepCount = sleep,
            expenseCount = expense,
            moodCount = mood,
            healthCount = health,
            emptyState = false,
            displayText = text
        )
    }

    private fun LifeStatsRecord.matches(vararg words: String): Boolean {
        val text = "$eventType $note"
        return words.any { text.contains(it, ignoreCase = true) }
    }

    private fun periodName(periodType: String): String = when (periodType) {
        "month" -> "近一月"
        else -> "近一周"
    }
}
