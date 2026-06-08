package com.pet.desktop.careloop.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeArchiveQuoteGeneratorTest {
    private val generator = TimeArchiveQuoteGenerator()

    @Test
    fun oldPhotoStoryCreatesWarmCandidate() {
        val candidate = generator.generateCandidate(
            sourceId = "photo-1",
            storyText = "这张照片是在老家拍的，大家笑得很开心。",
            people = listOf("妈妈"),
            places = listOf("老家"),
            relatedAgentId = "agent-mom",
            createdAt = 8L
        )

        assertEquals("妈妈的那段时光", candidate.title)
        assertTrue(candidate.keywords.contains("妈妈"))
        assertTrue(candidate.quoteText.contains("笑"))
        assertEquals("agent-mom", candidate.relatedAgentId)
    }

    @Test
    fun blankStoryStillCreatesCollectableCandidate() {
        val candidate = generator.generateCandidate(sourceId = "blank", storyText = "", createdAt = 1L)

        assertEquals("值得留下的一段回忆", candidate.title)
        assertEquals(listOf("回忆"), candidate.keywords)
        assertTrue(candidate.storyPreview.contains("可以稍后再补"))
    }

    @Test
    fun quoteDoesNotImpersonateMemoryWitness() {
        val candidate = generator.generateCandidate(sourceId = "safe", storyText = "那年工作很忙。")

        assertFalse(candidate.quoteText.contains("我记得"))
        assertFalse(candidate.quoteText.contains("老人"))
        assertFalse(candidate.quoteText.contains("本人"))
    }
}
