package com.pet.desktop.careloop.agent

import com.pet.desktop.careloop.diet.DietAnalysis
import com.pet.desktop.careloop.diet.DietHealthAnalyzer
import com.pet.desktop.careloop.diet.DietVisualEstimate
import com.pet.desktop.careloop.emotion.EmotionSupportAnalyzer
import com.pet.desktop.careloop.glucose.GlucoseRiskAnalyzer
import com.pet.desktop.careloop.risk.RiskGuardianEngine
import com.pet.desktop.careloop.risk.RiskGuardianInput
import com.pet.desktop.careloop.time.TimeArchiveQuoteGenerator
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AgentDispatcher @Inject constructor(
    private val classifier: CareLoopIntentClassifier,
    private val dietAnalyzer: DietHealthAnalyzer,
    private val glucoseAnalyzer: GlucoseRiskAnalyzer,
    private val timeArchiveQuoteGenerator: TimeArchiveQuoteGenerator,
    private val emotionSupportAnalyzer: EmotionSupportAnalyzer,
    private val riskGuardianEngine: RiskGuardianEngine
) {
    fun dispatch(event: CareLoopEvent): AgentDispatchResult {
        val intent = classifier.classify(event)
        return when (intent) {
            CareLoopIntent.DIET_ANALYSIS -> dispatchDiet(event)
            CareLoopIntent.GLUCOSE_RISK -> dispatchGlucose(event)
            CareLoopIntent.MEMORY_RECALL -> dispatchMemory(event)
            CareLoopIntent.EMOTIONAL_SUPPORT -> dispatchEmotion(event)
            CareLoopIntent.PHOTO_UNDERSTANDING,
            CareLoopIntent.DAILY_RECORD -> dispatchRecord(event, intent)
            CareLoopIntent.RISK_ALERT -> dispatchRisk(event)
            CareLoopIntent.CHAT,
            CareLoopIntent.REMINDER,
            CareLoopIntent.FAMILY_SUMMARY,
            CareLoopIntent.UNKNOWN -> dispatchChatLike(event, intent)
        }
    }

    private fun dispatchDiet(event: CareLoopEvent): AgentDispatchResult {
        val analysis = dietAnalyzer.analyze(event.toDietVisualEstimate(), event.normalizedText)
        val glucose = glucoseAnalyzer.assess(analysis)
        return AgentDispatchResult(
            intent = CareLoopIntent.DIET_ANALYSIS,
            replyText = listOf(analysis.summary, glucose.suggestion).joinToString("\n"),
            memoryDrafts = listOf(analysis.summary),
            diaryEntryId = event.eventId,
            healthSignals = listOf(analysis.summary, glucose.reason),
            riskSignals = listOfNotNull(glucose.reason.takeIf { glucose.riskLevel != GlucoseRiskAnalyzer.RISK_LOW })
        )
    }

    private fun dispatchGlucose(event: CareLoopEvent): AgentDispatchResult {
        val diet = event.toDietVisualEstimate().takeIf { event.hasMealSignal() }?.let {
            dietAnalyzer.analyze(it, event.normalizedText)
        }
        val assessment = glucoseAnalyzer.assess(diet)
        return AgentDispatchResult(
            intent = CareLoopIntent.GLUCOSE_RISK,
            replyText = "${assessment.reason}\n${assessment.suggestion}",
            memoryDrafts = listOf(assessment.reason),
            diaryEntryId = event.eventId,
            healthSignals = listOf(assessment.reason),
            riskSignals = listOfNotNull(assessment.reason.takeIf { assessment.riskLevel == GlucoseRiskAnalyzer.RISK_HIGH })
        )
    }

    private fun dispatchMemory(event: CareLoopEvent): AgentDispatchResult {
        val story = event.combinedText().ifBlank { "这是一张值得慢慢回看的照片。" }
        val candidate = timeArchiveQuoteGenerator.generateCandidate(
            sourceId = event.eventId,
            storyText = story,
            photoCaption = event.imageNarration,
            relatedAgentId = event.currentAgentId,
            createdAt = event.createdAt
        )
        return AgentDispatchResult(
            intent = CareLoopIntent.MEMORY_RECALL,
            replyText = candidate.quoteText,
            memoryDrafts = listOf(candidate.storyPreview),
            diaryEntryId = event.eventId
        )
    }

    private fun dispatchEmotion(event: CareLoopEvent): AgentDispatchResult {
        val result = emotionSupportAnalyzer.analyze(
            sourceId = event.eventId,
            text = event.combinedText(),
            createdAt = event.createdAt
        )
        val risks = riskGuardianEngine.evaluate(
            RiskGuardianInput(
                emotionSignals = listOf(result.signal),
                createdAt = event.createdAt
            )
        )
        return AgentDispatchResult(
            intent = CareLoopIntent.EMOTIONAL_SUPPORT,
            replyText = result.supportText,
            memoryDrafts = listOf(result.signal.summary),
            diaryEntryId = event.eventId,
            healthSignals = listOf(result.trendSummary),
            riskSignals = risks.map { it.reason }
        )
    }

    private fun dispatchRecord(event: CareLoopEvent, intent: CareLoopIntent): AgentDispatchResult {
        val text = event.combinedText()
        val reply = when {
            event.imageUri != null -> "我帮您把这张照片记到今天了，后面也可以慢慢补一句故事。"
            text.isNotBlank() -> "我帮您记下来了，这会成为今天小记里的一段生活线索。"
            else -> "我在呢，可以拍一张照片，或者说一句今天发生的事。"
        }
        return AgentDispatchResult(
            intent = intent,
            replyText = reply,
            memoryDrafts = listOf(text.ifBlank { reply }),
            diaryEntryId = event.eventId
        )
    }

    private fun dispatchRisk(event: CareLoopEvent): AgentDispatchResult {
        val risks = riskGuardianEngine.evaluate(
            RiskGuardianInput(hoursSinceLastInteraction = 24, createdAt = event.createdAt)
        )
        return AgentDispatchResult(
            intent = CareLoopIntent.RISK_ALERT,
            replyText = risks.firstOrNull()?.suggestedAction ?: "我在呢，今天可以先留下一条小记。",
            riskSignals = risks.map { it.reason }
        )
    }

    private fun dispatchChatLike(event: CareLoopEvent, intent: CareLoopIntent): AgentDispatchResult =
        AgentDispatchResult(
            intent = intent,
            replyText = "我在呢。您可以慢慢说，我会把重要的话轻轻记下来。",
            memoryDrafts = listOfNotNull(event.combinedText().takeIf { it.isNotBlank() })
        )

    private fun CareLoopEvent.toDietVisualEstimate(): DietVisualEstimate {
        val text = combinedText()
        return DietVisualEstimate(
            entryId = eventId,
            foodItems = detectFoodItems(text),
            stapleLevel = detectStapleLevel(text),
            proteinLevel = detectProteinLevel(text),
            vegetableLevel = detectVegetableLevel(text),
            oilLevel = if (text.contains("油炸") || text.contains("偏油")) DietHealthAnalyzer.OIL_HIGH else DietHealthAnalyzer.OIL_UNKNOWN,
            mealAmount = detectMealAmount(text),
            confidence = if (imageNarration.isNullOrBlank()) 0.48f else 0.68f,
            createdAt = createdAt
        )
    }

    private fun CareLoopEvent.combinedText(): String =
        listOfNotNull(imageNarration, normalizedText, sceneType)
            .joinToString(" ")
            .trim()

    private fun CareLoopEvent.hasMealSignal(): Boolean =
        combinedText().let { text ->
            listOf("饭", "菜", "粥", "面", "餐", "鸡蛋", "米饭").any { text.contains(it) }
        }

    private fun detectFoodItems(text: String): List<String> {
        val dictionary = listOf("米饭", "粥", "面", "馒头", "青菜", "蔬菜", "鸡蛋", "鱼", "肉", "豆腐", "水果")
        return dictionary.filter { text.contains(it) }.ifEmpty {
            if (text.contains("餐") || text.contains("饭")) listOf("餐食内容") else emptyList()
        }
    }

    private fun detectStapleLevel(text: String): String = when {
        listOf("米饭", "粥", "面", "馒头", "主食").any { text.contains(it) } &&
            listOf("多", "一大碗", "又添").any { text.contains(it) } -> DietHealthAnalyzer.LEVEL_HIGH
        listOf("米饭", "粥", "面", "馒头", "主食").any { text.contains(it) } -> DietHealthAnalyzer.LEVEL_MEDIUM
        else -> DietHealthAnalyzer.LEVEL_UNKNOWN
    }

    private fun detectProteinLevel(text: String): String = when {
        listOf("鸡蛋", "鱼", "肉", "豆腐", "牛奶").any { text.contains(it) } -> DietHealthAnalyzer.LEVEL_MEDIUM
        else -> DietHealthAnalyzer.LEVEL_UNKNOWN
    }

    private fun detectVegetableLevel(text: String): String = when {
        listOf("青菜", "蔬菜", "白菜", "番茄").any { text.contains(it) } -> DietHealthAnalyzer.LEVEL_MEDIUM
        else -> DietHealthAnalyzer.LEVEL_UNKNOWN
    }

    private fun detectMealAmount(text: String): String = when {
        listOf("一半", "没吃完", "少").any { text.contains(it) } -> DietHealthAnalyzer.LEVEL_LOW
        listOf("偏多", "很多", "一大碗", "又添").any { text.contains(it) } -> DietHealthAnalyzer.LEVEL_HIGH
        text.contains("饭") || text.contains("餐") -> DietHealthAnalyzer.LEVEL_MEDIUM
        else -> DietHealthAnalyzer.LEVEL_UNKNOWN
    }
}
