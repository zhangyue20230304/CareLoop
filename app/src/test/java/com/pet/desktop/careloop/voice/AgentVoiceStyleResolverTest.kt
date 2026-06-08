package com.pet.desktop.careloop.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentVoiceStyleResolverTest {
    private val resolver = AgentVoiceStyleResolver()

    @Test
    fun cheerfulPersonalityMapsToBrighterFasterStyle() {
        val style = resolver.resolve(
            TimeAgentVoiceProfile(
                agentId = "agent-1",
                personalitySummary = "开朗活泼，喜欢轻快地回应",
                periodLabel = "大学",
                familyRelation = "女儿"
            )
        )

        assertEquals("cheerful_female", style.voiceStyleId)
        assertEquals("cheerful", style.voiceEmotionDefault)
        assertTrue(style.voiceEnergy >= 0.85f)
        assertTrue(style.speakingRate >= 0.95f)
    }

    @Test
    fun gentleFallbackKeepsWarmCompanionTone() {
        val style = resolver.resolve(TimeAgentVoiceProfile(personalitySummary = "温柔陪伴"))

        assertEquals("gentle_female", style.voiceStyleId)
        assertEquals("gentle", style.voiceEmotionDefault)
        assertTrue(style.voiceWarmth > style.voiceEnergy)
    }

    @Test
    fun preferredVoiceStyleKeepsResolvedParameters() {
        val style = resolver.resolve(
            TimeAgentVoiceProfile(
                personalitySummary = "可靠稳重",
                preferredVoiceStyleId = "custom_steady_voice"
            )
        )

        assertEquals("custom_steady_voice", style.voiceStyleId)
        assertEquals("steady", style.voiceEmotionDefault)
        assertTrue(style.voiceCalmness >= 0.85f)
    }
}
