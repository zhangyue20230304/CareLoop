package com.pet.desktop.careloop.diet

import javax.inject.Inject

data class DietVisualEstimate(
    val entryId: String,
    val foodItems: List<String> = emptyList(),
    val stapleLevel: String = "不确定",
    val proteinLevel: String = "不确定",
    val vegetableLevel: String = "不确定",
    val oilLevel: String = "不确定",
    val mealAmount: String = "不确定",
    val confidence: Float = 0.5f,
    val createdAt: Long = 0L
)

data class DietAnalysis(
    val entryId: String,
    val foodItems: List<String>,
    val stapleLevel: String,
    val proteinLevel: String,
    val vegetableLevel: String,
    val oilLevel: String,
    val mealAmount: String,
    val confidence: Float,
    val correctedByVoice: Boolean,
    val summary: String,
    val suggestions: List<String> = emptyList(),
    val createdAt: Long = 0L
)

class DietHealthAnalyzer @Inject constructor() {
    fun analyze(visualEstimate: DietVisualEstimate, voiceSupplement: String? = null): DietAnalysis {
        val voice = voiceSupplement.orEmpty()
        var foodItems = visualEstimate.foodItems.ifEmpty { listOf("餐食内容不确定") }
        var stapleLevel = normalizeLevel(visualEstimate.stapleLevel)
        var proteinLevel = normalizeLevel(visualEstimate.proteinLevel)
        var vegetableLevel = normalizeLevel(visualEstimate.vegetableLevel)
        var oilLevel = normalizeOil(visualEstimate.oilLevel)
        var mealAmount = normalizeLevel(visualEstimate.mealAmount)
        var corrected = false

        if (voice.contains("一半") || voice.contains("半碗") || voice.contains("只吃")) {
            stapleLevel = lowerLevel(stapleLevel)
            mealAmount = lowerLevel(mealAmount)
            corrected = true
        }
        if ((voice.contains("青菜") || voice.contains("蔬菜")) && (voice.contains("吃完") || voice.contains("都吃"))) {
            vegetableLevel = maxOfLevel(vegetableLevel, LEVEL_MEDIUM)
            corrected = true
        }
        if (voice.contains("没吃完") || voice.contains("剩")) {
            mealAmount = lowerLevel(mealAmount)
            corrected = true
        }
        if (voice.contains("又添") || voice.contains("加了一碗") || voice.contains("多吃")) {
            mealAmount = raiseLevel(mealAmount)
            corrected = true
        }
        if (voice.contains("不是米饭") && voice.contains("杂粮")) {
            foodItems = foodItems.map { if (it.contains("米饭")) "杂粮饭" else it }
            corrected = true
        }

        val summary = buildSummary(foodItems, stapleLevel, proteinLevel, vegetableLevel, oilLevel, corrected)
        val suggestions = buildSuggestions(stapleLevel, proteinLevel, vegetableLevel, oilLevel, mealAmount)

        return DietAnalysis(
            entryId = visualEstimate.entryId,
            foodItems = foodItems,
            stapleLevel = stapleLevel,
            proteinLevel = proteinLevel,
            vegetableLevel = vegetableLevel,
            oilLevel = oilLevel,
            mealAmount = mealAmount,
            confidence = visualEstimate.confidence.coerceIn(0f, 1f),
            correctedByVoice = corrected,
            summary = summary,
            suggestions = suggestions,
            createdAt = visualEstimate.createdAt
        )
    }

    private fun buildSummary(
        foodItems: List<String>,
        stapleLevel: String,
        proteinLevel: String,
        vegetableLevel: String,
        oilLevel: String,
        corrected: Boolean
    ): String {
        val parts = mutableListOf<String>()
        parts += "这餐大致看到${foodItems.joinToString("、")}"
        if (stapleLevel != LEVEL_UNKNOWN) parts += "主食$stapleLevel"
        if (proteinLevel != LEVEL_UNKNOWN) parts += "蛋白质$proteinLevel"
        if (vegetableLevel != LEVEL_UNKNOWN) parts += "蔬菜$vegetableLevel"
        if (oilLevel != OIL_UNKNOWN) parts += "油脂看起来$oilLevel"
        val correction = if (corrected) "，已参考补充说明调整" else ""
        return parts.joinToString("，") + correction + "。这只是餐食结构粗略记录，不估算精确热量。"
    }

    private fun buildSuggestions(
        stapleLevel: String,
        proteinLevel: String,
        vegetableLevel: String,
        oilLevel: String,
        mealAmount: String
    ): List<String> {
        val suggestions = mutableListOf<String>()
        if (vegetableLevel == LEVEL_NONE || vegetableLevel == LEVEL_LOW) {
            suggestions += "下一餐可以顺手补一点蔬菜。"
        }
        if (proteinLevel == LEVEL_NONE || proteinLevel == LEVEL_LOW) {
            suggestions += "如果方便，可以加一点豆制品、蛋类或瘦肉类食物。"
        }
        if (stapleLevel == LEVEL_HIGH || mealAmount == LEVEL_HIGH) {
            suggestions += "如果平时需要关注血糖，餐后可以按习惯轻轻走一走。"
        }
        if (oilLevel == OIL_HIGH) {
            suggestions += "这餐油脂看起来偏多，后面一餐清淡些就好。"
        }
        return suggestions.ifEmpty { listOf("整体先记下来，后续按平时习惯观察身体状态。") }
    }

    companion object {
        const val LEVEL_NONE = "无"
        const val LEVEL_LOW = "少量"
        const val LEVEL_MEDIUM = "适中"
        const val LEVEL_HIGH = "偏多"
        const val LEVEL_UNKNOWN = "不确定"
        const val OIL_NORMAL = "普通"
        const val OIL_HIGH = "偏油"
        const val OIL_UNKNOWN = "不确定"

        internal fun normalizeLevel(level: String): String = when (level) {
            LEVEL_NONE, LEVEL_LOW, LEVEL_MEDIUM, LEVEL_HIGH -> level
            else -> LEVEL_UNKNOWN
        }

        internal fun normalizeOil(level: String): String = when (level) {
            OIL_NORMAL, OIL_HIGH -> level
            else -> OIL_UNKNOWN
        }

        internal fun lowerLevel(level: String): String = when (level) {
            LEVEL_HIGH -> LEVEL_MEDIUM
            LEVEL_MEDIUM -> LEVEL_LOW
            LEVEL_LOW -> LEVEL_LOW
            LEVEL_NONE -> LEVEL_NONE
            else -> LEVEL_LOW
        }

        internal fun raiseLevel(level: String): String = when (level) {
            LEVEL_NONE -> LEVEL_LOW
            LEVEL_LOW -> LEVEL_MEDIUM
            LEVEL_MEDIUM -> LEVEL_HIGH
            LEVEL_HIGH -> LEVEL_HIGH
            else -> LEVEL_MEDIUM
        }

        internal fun maxOfLevel(first: String, second: String): String {
            val order = listOf(LEVEL_NONE, LEVEL_LOW, LEVEL_MEDIUM, LEVEL_HIGH)
            val firstIndex = order.indexOf(first)
            val secondIndex = order.indexOf(second)
            if (firstIndex < 0) return second
            if (secondIndex < 0) return first
            return order[maxOf(firstIndex, secondIndex)]
        }
    }
}
