package com.pet.desktop.careloop.agent

import com.pet.desktop.careloop.diet.DietHealthAnalyzer
import com.pet.desktop.careloop.emotion.EmotionSupportAnalyzer
import com.pet.desktop.careloop.glucose.GlucoseRiskAnalyzer
import com.pet.desktop.careloop.risk.RiskGuardianEngine
import com.pet.desktop.careloop.time.TimeArchiveQuoteGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AgentDispatcherTest {
    private val dispatcher = AgentDispatcher(
        classifier = CareLoopIntentClassifier(),
        dietAnalyzer = DietHealthAnalyzer(),
        glucoseAnalyzer = GlucoseRiskAnalyzer(),
        timeArchiveQuoteGenerator = TimeArchiveQuoteGenerator(),
        emotionSupportAnalyzer = EmotionSupportAnalyzer(),
        riskGuardianEngine = RiskGuardianEngine()
    )

    @Test
    fun `meal photo dispatches diet and glucose rough assessment`() {
        val result = dispatcher.dispatch(
            CareLoopEvent(
                eventId = "meal-1",
                source = "test",
                rawText = "米饭只吃了一半，还有青菜和鸡蛋",
                imageUri = "content://meal",
                imageNarration = "一份米饭、青菜和鸡蛋",
                sceneType = "餐食"
            )
        )

        assertEquals(CareLoopIntent.DIET_ANALYSIS, result.intent)
        assertTrue(result.replyText.contains("餐食结构粗略记录"))
        assertTrue(result.healthSignals.any { it.contains("升糖风险粗评") })
        assertFalse(result.replyText.contains("诊断"))
    }

    @Test
    fun `memory photo dispatches time archive quote`() {
        val result = dispatcher.dispatch(
            CareLoopEvent(
                eventId = "memory-1",
                source = "test",
                rawText = "这是她上学时候的旧照，笑得很开心",
                imageUri = "content://old-photo",
                imageNarration = "一张旧照",
                sceneType = "旧照"
            )
        )

        assertEquals(CareLoopIntent.MEMORY_RECALL, result.intent)
        assertTrue(result.replyText.contains("那时候") || result.replyText.contains("时光") || result.replyText.contains("记录"))
        assertFalse(result.replyText.contains("档案名称"))
    }

    @Test
    fun `emotional text dispatches support without diagnosis`() {
        val result = dispatcher.dispatch(
            CareLoopEvent(
                eventId = "emotion-1",
                source = "test",
                rawText = "今天有点想女儿，心里空落落的"
            )
        )

        assertEquals(CareLoopIntent.EMOTIONAL_SUPPORT, result.intent)
        assertTrue(result.replyText.contains("听见") || result.replyText.contains("我在"))
        assertFalse(result.replyText.contains("抑郁症"))
        assertFalse(result.replyText.contains("诊断"))
    }
}
