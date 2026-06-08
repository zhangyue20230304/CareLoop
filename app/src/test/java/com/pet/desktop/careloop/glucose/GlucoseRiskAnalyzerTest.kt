package com.pet.desktop.careloop.glucose

import com.pet.desktop.careloop.diet.DietAnalysis
import com.pet.desktop.careloop.diet.DietHealthAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlucoseRiskAnalyzerTest {
    private val analyzer = GlucoseRiskAnalyzer()

    @Test
    fun highStapleAndPostMealReadingProduceHighRoughAssessment() {
        val assessment = analyzer.assess(
            dietAnalysis = diet(staple = DietHealthAnalyzer.LEVEL_HIGH, mealAmount = DietHealthAnalyzer.LEVEL_HIGH),
            readings = listOf(
                GlucoseReading(
                    readingId = "g-1",
                    value = 10.6f,
                    timing = "餐后",
                    source = "manual",
                    relatedMealEntryId = "meal-1",
                    createdAt = 10L
                )
            ),
            createdAt = 20L
        )

        assertEquals(GlucoseRiskAnalyzer.RISK_HIGH, assessment.riskLevel)
        assertEquals("g-1", assessment.relatedReadingId)
        assertTrue(assessment.reason.contains("粗评"))
    }

    @Test
    fun missingReadingDoesNotPretendToKnowRealGlucose() {
        val assessment = analyzer.assess(
            dietAnalysis = diet(staple = DietHealthAnalyzer.LEVEL_MEDIUM),
            readings = emptyList(),
            createdAt = 20L
        )

        assertTrue(assessment.reason.contains("不会推断真实血糖值"))
        assertFalse(assessment.reason.contains("确诊"))
    }

    @Test
    fun safeWordingAvoidsDiagnosisAndAgeLabels() {
        val assessment = analyzer.assess(dietAnalysis = null, readings = emptyList(), createdAt = 1L)
        val text = assessment.reason + assessment.suggestion

        assertFalse(text.contains("诊断"))
        assertFalse(text.contains("老人"))
        assertFalse(text.contains("必须"))
    }

    private fun diet(staple: String, mealAmount: String = DietHealthAnalyzer.LEVEL_MEDIUM) = DietAnalysis(
        entryId = "meal-1",
        foodItems = listOf("米饭", "青菜"),
        stapleLevel = staple,
        proteinLevel = DietHealthAnalyzer.LEVEL_LOW,
        vegetableLevel = DietHealthAnalyzer.LEVEL_LOW,
        oilLevel = DietHealthAnalyzer.OIL_NORMAL,
        mealAmount = mealAmount,
        confidence = 0.7f,
        correctedByVoice = false,
        summary = "餐食结构粗略记录"
    )
}
