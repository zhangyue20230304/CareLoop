package com.pet.desktop.careloop.diet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DietHealthAnalyzerTest {
    private val analyzer = DietHealthAnalyzer()

    @Test
    fun voiceSupplementCorrectsStapleAndMealAmount() {
        val result = analyzer.analyze(
            visualEstimate = DietVisualEstimate(
                entryId = "meal-1",
                foodItems = listOf("米饭", "青菜", "鸡蛋"),
                stapleLevel = DietHealthAnalyzer.LEVEL_HIGH,
                proteinLevel = DietHealthAnalyzer.LEVEL_MEDIUM,
                vegetableLevel = DietHealthAnalyzer.LEVEL_LOW,
                oilLevel = DietHealthAnalyzer.OIL_NORMAL,
                mealAmount = DietHealthAnalyzer.LEVEL_MEDIUM,
                confidence = 0.7f
            ),
            voiceSupplement = "米饭只吃了一半，青菜吃完了"
        )

        assertEquals(DietHealthAnalyzer.LEVEL_MEDIUM, result.stapleLevel)
        assertEquals(DietHealthAnalyzer.LEVEL_LOW, result.mealAmount)
        assertEquals(DietHealthAnalyzer.LEVEL_MEDIUM, result.vegetableLevel)
        assertTrue(result.correctedByVoice)
    }

    @Test
    fun emptyVisualEstimateFallsBackToUncertainButUsefulSummary() {
        val result = analyzer.analyze(DietVisualEstimate(entryId = "meal-empty", confidence = 2f))

        assertEquals(listOf("餐食内容不确定"), result.foodItems)
        assertEquals(1f, result.confidence)
        assertTrue(result.summary.contains("粗略记录"))
    }

    @Test
    fun userFacingTextAvoidsDiagnosisPreciseCaloriesAndAgeLabels() {
        val result = analyzer.analyze(
            DietVisualEstimate(
                entryId = "meal-safe",
                foodItems = listOf("米饭"),
                stapleLevel = DietHealthAnalyzer.LEVEL_HIGH,
                mealAmount = DietHealthAnalyzer.LEVEL_HIGH
            )
        )
        val text = result.summary + result.suggestions.joinToString()

        assertFalse(text.contains("诊断"))
        assertFalse(text.contains("热量过量"))
        assertFalse(text.contains("老人"))
    }
}
