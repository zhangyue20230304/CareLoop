package com.pet.desktop.careloop.glucose

import com.pet.desktop.careloop.diet.DietAnalysis
import com.pet.desktop.careloop.diet.DietHealthAnalyzer
import javax.inject.Inject

data class GlucoseReading(
    val readingId: String,
    val value: Float,
    val unit: String = "mmol/L",
    val timing: String,
    val source: String,
    val relatedMealEntryId: String? = null,
    val createdAt: Long
)

data class GlucoseRiskAssessment(
    val assessmentId: String,
    val relatedMealEntryId: String?,
    val relatedReadingId: String?,
    val riskLevel: String,
    val reason: String,
    val suggestion: String,
    val confidence: Float,
    val createdAt: Long
)

class GlucoseRiskAnalyzer @Inject constructor() {
    fun assess(
        dietAnalysis: DietAnalysis?,
        readings: List<GlucoseReading> = emptyList(),
        createdAt: Long = System.currentTimeMillis()
    ): GlucoseRiskAssessment {
        val relatedReading = findRelatedReading(dietAnalysis?.entryId, readings)
        var score = 0
        val reasons = mutableListOf<String>()

        if (dietAnalysis == null) {
            reasons += "目前缺少餐食结构，只能根据已有记录做很粗略的提醒"
        } else {
            if (dietAnalysis.stapleLevel == DietHealthAnalyzer.LEVEL_HIGH) {
                score += 2
                reasons += "主食看起来偏多"
            }
            if (dietAnalysis.mealAmount == DietHealthAnalyzer.LEVEL_HIGH) {
                score += 1
                reasons += "饭量看起来偏多"
            }
            if (dietAnalysis.oilLevel == DietHealthAnalyzer.OIL_HIGH) {
                score += 1
                reasons += "油脂偏多可能让餐后状态更不容易判断"
            }
            if (dietAnalysis.vegetableLevel == DietHealthAnalyzer.LEVEL_MEDIUM ||
                dietAnalysis.vegetableLevel == DietHealthAnalyzer.LEVEL_HIGH
            ) {
                score -= 1
                reasons += "蔬菜线索比较足"
            }
            if (dietAnalysis.proteinLevel == DietHealthAnalyzer.LEVEL_MEDIUM ||
                dietAnalysis.proteinLevel == DietHealthAnalyzer.LEVEL_HIGH
            ) {
                score -= 1
                reasons += "蛋白质线索比较足"
            }
        }

        if (relatedReading != null) {
            val readingLevel = classifyReading(relatedReading)
            if (readingLevel == RISK_HIGH) {
                score += 3
                reasons += "本次关联的血糖记录偏高"
            } else {
                reasons += "有关联血糖记录可参考"
            }
        } else {
            reasons += "暂时没有关联血糖记录，因此不会推断真实血糖值"
        }

        val riskLevel = when {
            score >= 3 -> RISK_HIGH
            score >= 1 -> RISK_MEDIUM
            dietAnalysis == null -> RISK_UNKNOWN
            else -> RISK_LOW
        }
        val reason = "升糖风险粗评：" + reasons.distinct().joinToString("，") + "。"
        val suggestion = when (riskLevel) {
            RISK_HIGH -> "建议按既有医嘱留意餐后状态；如果出现明显不适，请及时联系专业人士。"
            RISK_MEDIUM -> "饭后可以按平时习惯轻轻活动，并按个人习惯记录餐后状态。"
            RISK_LOW -> "今天这餐线索整体较平稳，继续按平时习惯观察即可。"
            else -> "目前信息较少，可以先补一条餐食或血糖记录再看趋势。"
        }

        return GlucoseRiskAssessment(
            assessmentId = "glucose-${dietAnalysis?.entryId ?: relatedReading?.readingId ?: createdAt}",
            relatedMealEntryId = dietAnalysis?.entryId ?: relatedReading?.relatedMealEntryId,
            relatedReadingId = relatedReading?.readingId,
            riskLevel = riskLevel,
            reason = reason,
            suggestion = suggestion,
            confidence = confidenceFor(dietAnalysis, relatedReading),
            createdAt = createdAt
        )
    }

    private fun findRelatedReading(mealEntryId: String?, readings: List<GlucoseReading>): GlucoseReading? {
        if (readings.isEmpty()) return null
        return readings.firstOrNull { mealEntryId != null && it.relatedMealEntryId == mealEntryId }
            ?: readings.maxByOrNull { it.createdAt }
    }

    private fun classifyReading(reading: GlucoseReading): String {
        val value = if (reading.unit.equals("mg/dL", ignoreCase = true)) reading.value / 18f else reading.value
        return when {
            reading.timing.contains("餐后") && value >= 10f -> RISK_HIGH
            reading.timing.contains("空腹") && value >= 7f -> RISK_HIGH
            value >= 11.1f -> RISK_HIGH
            else -> RISK_LOW
        }
    }

    private fun confidenceFor(dietAnalysis: DietAnalysis?, reading: GlucoseReading?): Float = when {
        dietAnalysis != null && reading != null -> 0.82f
        dietAnalysis != null -> 0.58f
        reading != null -> 0.62f
        else -> 0.25f
    }

    companion object {
        const val RISK_LOW = "低"
        const val RISK_MEDIUM = "中"
        const val RISK_HIGH = "偏高"
        const val RISK_UNKNOWN = "不确定"
    }
}
