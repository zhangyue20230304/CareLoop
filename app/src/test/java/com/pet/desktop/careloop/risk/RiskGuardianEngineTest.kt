package com.pet.desktop.careloop.risk

import com.pet.desktop.careloop.emotion.EmotionSignal
import com.pet.desktop.careloop.glucose.GlucoseRiskAssessment
import com.pet.desktop.careloop.glucose.GlucoseRiskAnalyzer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskGuardianEngineTest {
    private val engine = RiskGuardianEngine()

    @Test
    fun missingDietHighGlucoseAndEmotionSignalsCreateRiskEvents() {
        val events = engine.evaluate(
            RiskGuardianInput(
                todayMealCount = 0,
                emotionSignals = listOf(emotion("e-1", "high")),
                glucoseAssessments = listOf(glucose("g-1")),
                createdAt = 9L
            )
        )

        assertTrue(events.any { it.riskType == "diet_missing" })
        assertTrue(events.any { it.riskType == "glucose_attention" })
        assertTrue(events.any { it.riskType == "emotion_support" && it.riskLevel == "high" })
    }

    @Test
    fun quietInputCreatesNoMediumOrHighEvents() {
        val events = engine.evaluate(RiskGuardianInput(todayMealCount = 2, hoursSinceLastInteraction = 1))

        assertFalse(events.any { it.riskLevel == "medium" || it.riskLevel == "high" })
    }

    @Test
    fun remindersAvoidMonitoringToneDiagnosisAndAgeLabels() {
        val events = engine.evaluate(RiskGuardianInput(todayMealCount = 0, createdAt = 1L))
        val text = events.joinToString { it.reason + it.suggestedAction }

        assertFalse(text.contains("系统检测"))
        assertFalse(text.contains("诊断"))
        assertFalse(text.contains("老人"))
    }

    private fun emotion(id: String, risk: String) = EmotionSignal(
        signalId = id,
        sourceId = id,
        emotionTag = "低落",
        intensity = 0.9f,
        summary = "需要陪伴",
        riskLevel = risk,
        createdAt = 1L
    )

    private fun glucose(id: String) = GlucoseRiskAssessment(
        assessmentId = id,
        relatedMealEntryId = "meal-1",
        relatedReadingId = null,
        riskLevel = GlucoseRiskAnalyzer.RISK_HIGH,
        reason = "升糖风险粗评偏高",
        suggestion = "温和提醒",
        confidence = 0.6f,
        createdAt = 1L
    )
}
