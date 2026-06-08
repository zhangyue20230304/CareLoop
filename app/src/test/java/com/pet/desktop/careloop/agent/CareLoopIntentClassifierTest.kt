package com.pet.desktop.careloop.agent

import kotlin.test.Test
import kotlin.test.assertEquals

class CareLoopIntentClassifierTest {
    private val classifier = CareLoopIntentClassifier()

    @Test
    fun classifiesMealPhotoAsDietAnalysis() {
        val event = CareLoopEvent(
            eventId = "1",
            source = "photo",
            imageUri = "content://meal",
            imageNarration = "桌上有米饭、青菜和鸡蛋"
        )

        assertEquals(CareLoopIntent.DIET_ANALYSIS, classifier.classify(event))
    }

    @Test
    fun classifiesMemoryTextAsMemoryRecall() {
        val event = CareLoopEvent(
            eventId = "2",
            source = "voice",
            rawText = "刚才想起女儿小时候上学的照片"
        )

        assertEquals(CareLoopIntent.MEMORY_RECALL, classifier.classify(event))
    }

    @Test
    fun classifiesEmotionalTextAsSupport() {
        val event = CareLoopEvent(
            eventId = "3",
            source = "chat",
            rawText = "今天有点想念她，也有些难过"
        )

        assertEquals(CareLoopIntent.EMOTIONAL_SUPPORT, classifier.classify(event))
    }
}

