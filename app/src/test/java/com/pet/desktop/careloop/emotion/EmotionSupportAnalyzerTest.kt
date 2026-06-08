package com.pet.desktop.careloop.emotion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmotionSupportAnalyzerTest {
    private val analyzer = EmotionSupportAnalyzer()

    @Test
    fun longingResponseComfortsBeforeSuggestingAction() {
        val result = analyzer.analyze(sourceId = "chat-1", text = "今天看到照片，有点想她了", createdAt = 1L)

        assertEquals("想念", result.signal.emotionTag)
        assertTrue(result.supportText.startsWith("我听见"))
        assertTrue(result.supportText.contains("记下来"))
    }

    @Test
    fun repeatedLowMoodCreatesTrendAndRiskHandoff() {
        val history = listOf(
            signal("a", "低落"),
            signal("b", "孤独")
        )
        val result = analyzer.analyze(sourceId = "chat-2", text = "这几天一直很难过", recentSignals = history)

        assertEquals("medium", result.signal.riskLevel)
        assertTrue(result.handoffToRiskGuardian)
        assertTrue(result.trendSummary.contains("连续"))
    }

    @Test
    fun safeWordingAvoidsDiagnosisAndAgeLabels() {
        val result = analyzer.analyze(sourceId = "chat-3", text = "我很低落")
        val text = result.supportText + result.signal.summary + result.trendSummary

        assertFalse(text.contains("抑郁症"))
        assertFalse(text.contains("诊断"))
        assertFalse(text.contains("老人"))
    }

    private fun signal(id: String, tag: String) = EmotionSignal(
        signalId = id,
        sourceId = id,
        emotionTag = tag,
        intensity = 0.7f,
        summary = "历史情绪",
        riskLevel = "low",
        createdAt = 1L
    )
}
