package com.pet.desktop.careloop.risk

import com.pet.desktop.careloop.emotion.EmotionSignal
import com.pet.desktop.careloop.glucose.GlucoseRiskAnalyzer
import com.pet.desktop.careloop.glucose.GlucoseRiskAssessment
import javax.inject.Inject

data class RiskEvent(
    val riskId: String,
    val riskType: String,
    val riskLevel: String,
    val reason: String,
    val suggestedAction: String,
    val sourceIds: List<String>,
    val resolved: Boolean,
    val createdAt: Long
)

data class RiskGuardianInput(
    val todayMealCount: Int = 0,
    val hoursSinceLastInteraction: Int = 0,
    val emotionSignals: List<EmotionSignal> = emptyList(),
    val glucoseAssessments: List<GlucoseRiskAssessment> = emptyList(),
    val deviceAlerts: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

class RiskGuardianEngine @Inject constructor() {
    fun evaluate(input: RiskGuardianInput): List<RiskEvent> {
        val events = mutableListOf<RiskEvent>()

        if (input.todayMealCount == 0) {
            events += event(
                type = "diet_missing",
                level = "medium",
                reason = "今天还没有餐食小记。",
                action = "今天好像还没有留下吃饭的小记。要不要随手拍一张，或者说一句今天吃了什么？",
                sourceIds = emptyList(),
                createdAt = input.createdAt
            )
        }

        val highGlucose = input.glucoseAssessments.filter { it.riskLevel == GlucoseRiskAnalyzer.RISK_HIGH }
        if (highGlucose.isNotEmpty()) {
            events += event(
                type = "glucose_attention",
                level = "medium",
                reason = "近期有升糖风险粗评偏高的记录。",
                action = "刚才的餐后记录值得留意一下，按平时习惯观察状态就好。",
                sourceIds = highGlucose.map { it.assessmentId },
                createdAt = input.createdAt
            )
        }

        val emotionRisk = input.emotionSignals.filter { it.riskLevel == "medium" || it.riskLevel == "high" }
        if (emotionRisk.isNotEmpty()) {
            val level = if (emotionRisk.any { it.riskLevel == "high" }) "high" else "medium"
            events += event(
                type = "emotion_support",
                level = level,
                reason = "近期有需要更多陪伴的情绪表达。",
                action = "这段时间可以多给自己一点陪伴，也可以联系信任的人聊几句。",
                sourceIds = emotionRisk.map { it.signalId },
                createdAt = input.createdAt
            )
        }

        if (input.hoursSinceLastInteraction >= 24) {
            events += event(
                type = "interaction_gap",
                level = "low",
                reason = "互动间隔较长。",
                action = "有一阵子没记录了，想说一句今天过得怎么样也可以。",
                sourceIds = emptyList(),
                createdAt = input.createdAt
            )
        }

        input.deviceAlerts.distinct().forEach { alert ->
            events += event(
                type = "device_alert",
                level = "medium",
                reason = "设备状态需要留意：$alert。",
                action = "设备状态有点需要确认，方便的话看一眼设置或电量。",
                sourceIds = listOf(alert),
                createdAt = input.createdAt
            )
        }

        return events
    }

    private fun event(
        type: String,
        level: String,
        reason: String,
        action: String,
        sourceIds: List<String>,
        createdAt: Long
    ): RiskEvent = RiskEvent(
        riskId = "risk-$type-$createdAt",
        riskType = type,
        riskLevel = level,
        reason = reason,
        suggestedAction = action,
        sourceIds = sourceIds,
        resolved = false,
        createdAt = createdAt
    )
}
