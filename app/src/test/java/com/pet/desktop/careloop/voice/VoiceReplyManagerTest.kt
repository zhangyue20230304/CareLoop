package com.pet.desktop.careloop.voice

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceReplyManagerTest {
    @Test
    fun speakReplyUsesSystemVoiceWhenAutoVoiceEnabled() = runTest {
        val player = FakeAudioPlayer()
        val manager = VoiceReplyManager(player)

        val state = manager.speakReply(
            "我帮您记下来了。",
            TimeAgentVoiceProfile(agentId = "time-agent", personalitySummary = "温柔陪伴")
        )

        assertEquals(VoiceReplyStage.Ready, state.stage)
        assertEquals("我帮您记下来了。", state.lastReplyText)
        assertEquals(1, player.speakCount)
        assertEquals("我帮您记下来了。", player.lastSpokenText)
        assertTrue(state.canReplay)
    }

    @Test
    fun disabledAutoVoiceKeepsTextReadyWithoutSpeaking() = runTest {
        val player = FakeAudioPlayer()
        val manager = VoiceReplyManager(player, autoVoiceEnabled = false)

        val state = manager.speakReply("先看文字也可以。")

        assertEquals(VoiceReplyStage.Ready, state.stage)
        assertEquals("先看文字也可以。", state.lastReplyText)
        assertEquals(0, player.speakCount)
        assertTrue(state.canReplay)
    }

    @Test
    fun replaySpeaksLastTextAgain() = runTest {
        val player = FakeAudioPlayer()
        val manager = VoiceReplyManager(player)

        manager.speakReply("再说一遍要复用最近回复。")
        val replayState = manager.replayLast()

        assertEquals(VoiceReplyStage.Ready, replayState.stage)
        assertEquals(2, player.speakCount)
    }

    @Test
    fun systemVoiceFailureKeepsReplayState() = runTest {
        val player = FakeAudioPlayer(failSpeak = true)
        val manager = VoiceReplyManager(player)

        val state = manager.speakReply("声音失败时也保留文字。")

        assertEquals(VoiceReplyStage.Error, state.stage)
        assertEquals("声音失败时也保留文字。", state.lastReplyText)
        assertTrue(state.canReplay)
    }

    @Test
    fun stopStopsPlayerAndKeepsLastReplyReplayable() = runTest {
        val player = FakeAudioPlayer()
        val manager = VoiceReplyManager(player)
        manager.speakReply("停下后仍能再说。")

        val state = manager.stop()

        assertEquals(VoiceReplyStage.Stopped, state.stage)
        assertFalse(state.lastReplyText.isNullOrBlank())
        assertTrue(state.canReplay)
        assertTrue(player.stopCount >= 1)
    }

    private class FakeAudioPlayer(
        private val failSpeak: Boolean = false
    ) : VoiceAudioPlayer, TextVoiceFallbackPlayer {
        var stopCount = 0
        var speakCount = 0
        var lastSpokenText: String? = null

        override fun stop() {
            stopCount += 1
        }

        override suspend fun speakText(text: String, style: AgentVoiceStyle?) {
            if (failSpeak) error("system voice failed")
            speakCount += 1
            lastSpokenText = text
        }
    }
}
