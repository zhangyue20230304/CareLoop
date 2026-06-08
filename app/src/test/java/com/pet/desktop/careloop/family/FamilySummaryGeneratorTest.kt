package com.pet.desktop.careloop.family

import com.pet.desktop.careloop.risk.RiskEvent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilySummaryGeneratorTest {
    private val generator = FamilySummaryGenerator()

    @Test
    fun generatesAuthorizedLocalPreviewWithoutRawPrivateData() {
        val report = generator.generate(
            FamilySummaryInput(
                careUserId = "u-1",
                dateText = "2026-06-02",
                entryCount = 5,
                mealEntryCount = 2,
                dailySummary = "今天有5条记录，不包含照片原图和原始语音。",
                dietSummary = "有2条餐食线索。",
                glucoseRiskSummary = "升糖风险粗评整体平稳。",
                riskEvents = listOf(risk()),
                permissionScope = FamilyPermissionScope(rawPhotos = true, rawAudio = true, fullDiary = true),
                generatedAt = 1L
            )
        )

        assertFalse(report.permissionSnapshot.rawPhotos)
        assertFalse(report.permissionSnapshot.rawAudio)
        assertFalse(report.permissionSnapshot.fullDiary)
        assertFalse(report.dailySummary.contains("照片原图"))
        assertFalse(report.dailySummary.contains("原始语音"))
    }

    @Test
    fun permissionScopeCanHideEmotionTrend() {
        val report = generator.generate(
            FamilySummaryInput(
                careUserId = "u-1",
                dateText = "2026-06-02",
                entryCount = 0,
                mealEntryCount = 0,
                emotionTrendSummary = "今天有低落表达",
                permissionScope = FamilyPermissionScope(emotionTrend = false)
            )
        )

        assertTrue(report.emotionTrendSummary.contains("未授权"))
    }

    @Test
    fun reportWordingAvoidsDiagnosisMonitoringAndAgeLabels() {
        val report = generator.generate(
            FamilySummaryInput(careUserId = "u-1", dateText = "2026-06-02", entryCount = 1, mealEntryCount = 0)
        )
        val text = listOf(
            report.dailySummary,
            report.dietSummary,
            report.glucoseRiskSummary,
            report.emotionTrendSummary,
            report.suggestedMessage
        ).joinToString()

        assertFalse(text.contains("监控"))
        assertFalse(text.contains("诊断"))
        assertFalse(text.contains("老人"))
    }

    private fun risk() = RiskEvent(
        riskId = "r-1",
        riskType = "glucose_attention",
        riskLevel = "medium",
        reason = "近期有升糖风险粗评偏高的记录。",
        suggestedAction = "轻松问候即可。",
        sourceIds = emptyList(),
        resolved = false,
        createdAt = 1L
    )
}
