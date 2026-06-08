package com.pet.desktop.careloop.diary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CareLoopTimelineEntryFactoryTest {
    private val factory = CareLoopTimelineEntryFactory()

    @Test
    fun `builds chat turn as careloop timeline entry`() {
        val entry = factory.buildChatEntryDraft(
            userMessage = "今天和你聊聊",
            petReply = "我在呢，您慢慢说。",
            currentAgentId = "agent-1",
            createdAt = 1_717_200_000_000L
        )

        assertNotNull(entry)
        assertEquals("聊天片段", entry.type)
        assertEquals("聊天", entry.entryType)
        assertEquals("聊天", entry.aiSceneType)
        assertEquals("agent-1", entry.relatedAgentId)
        assertTrue(entry.note.contains("您说"))
        assertTrue(entry.note.contains("陪伴回应"))
    }

    @Test
    fun `classifies emotional chat as diary emotion scene`() {
        val entry = factory.buildChatEntryDraft(
            userMessage = "今天有点想女儿，心里空落落的",
            petReply = "我听见您有点想念了。",
            createdAt = 1_717_200_000_000L
        )

        assertNotNull(entry)
        assertEquals("情绪", entry.entryType)
        assertEquals("情绪", entry.aiSceneType)
    }

    @Test
    fun `ignores empty chat turn`() {
        assertNull(factory.buildChatEntryDraft(userMessage = " ", petReply = " "))
    }
}
