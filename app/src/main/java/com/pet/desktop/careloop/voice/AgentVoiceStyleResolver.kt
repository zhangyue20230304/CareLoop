package com.pet.desktop.careloop.voice

import java.util.Locale

class AgentVoiceStyleResolver {
    fun resolve(profile: TimeAgentVoiceProfile?): AgentVoiceStyle {
        if (profile == null) return DEFAULT_STYLE

        val source = listOf(
            profile.personalitySummary,
            profile.comfortStyle,
            profile.voiceStyleSummary
        ).joinToString(" ").lowercase(Locale.ROOT)

        val base = when {
            source.hasAny("活泼", "开朗", "明亮", "cheerful", "energetic") -> cheerful()
            source.hasAny("逗笑", "轻松", "幽默", "playful") -> playful()
            source.hasAny("安静", "守候", "平静", "calm", "quiet") -> calm()
            source.hasAny("稳重", "可靠", "steady", "reliable") -> steady()
            source.hasAny("提醒", "认真", "清晰", "caring", "careful") -> caring()
            else -> gentle()
        }

        val withPeriod = applyPeriod(base, profile.periodLabel)
        val withRelation = applyRelation(withPeriod, profile.familyRelation)
        return profile.preferredVoiceStyleId
            ?.takeIf { it.isNotBlank() }
            ?.let { withRelation.copy(voiceStyleId = it.trim()) }
            ?: withRelation
    }

    private fun applyPeriod(style: AgentVoiceStyle, periodLabel: String): AgentVoiceStyle {
        val period = periodLabel.lowercase(Locale.ROOT)
        return when {
            period.hasAny("童年", "小学", "青春", "大学", "年轻") -> style.copy(
                voiceAgeHint = "young",
                voiceEnergy = (style.voiceEnergy + 0.08f).coerceAtMost(1f),
                pitch = (style.pitch + 0.03f).coerceAtMost(1.15f)
            )
            period.hasAny("老照片", "旧照片", "从前", "回忆") -> style.copy(
                voiceAgeHint = "mature",
                voiceWarmth = (style.voiceWarmth + 0.08f).coerceAtMost(1f),
                speakingRate = (style.speakingRate - 0.04f).coerceAtLeast(0.65f)
            )
            period.hasAny("近期", "现在", "成熟") -> style.copy(voiceAgeHint = "mature")
            else -> style
        }.normalized()
    }

    private fun applyRelation(style: AgentVoiceStyle, relation: String): AgentVoiceStyle {
        val value = relation.lowercase(Locale.ROOT)
        return when {
            value.hasAny("宠物", "pet") -> style.copy(
                voiceStyleId = "playful_companion",
                voiceEnergy = (style.voiceEnergy + 0.12f).coerceAtMost(1f),
                speakingRate = (style.speakingRate + 0.04f).coerceAtMost(1.15f)
            )
            value.hasAny("朋友", "同事", "friend") -> style.copy(
                voiceWarmth = (style.voiceWarmth - 0.05f).coerceAtLeast(0f)
            )
            value.hasAny("伴侣", "家人", "妈妈", "爸爸", "女儿", "儿子") -> style.copy(
                voiceWarmth = (style.voiceWarmth + 0.06f).coerceAtMost(1f)
            )
            else -> style
        }.normalized()
    }

    private fun gentle() = AgentVoiceStyle(
        voiceStyleId = "gentle_female",
        voiceGenderHint = "neutral_warm",
        voiceAgeHint = "mature",
        voiceEnergy = 0.45f,
        voiceWarmth = 0.9f,
        voiceCalmness = 0.75f,
        speakingRate = 0.82f,
        pitch = 1.0f,
        voiceEmotionDefault = "gentle"
    )

    private fun cheerful() = AgentVoiceStyle(
        voiceStyleId = "cheerful_female",
        voiceGenderHint = "neutral_bright",
        voiceAgeHint = "young",
        voiceEnergy = 0.85f,
        voiceWarmth = 0.75f,
        voiceCalmness = 0.45f,
        speakingRate = 0.95f,
        pitch = 1.05f,
        voiceEmotionDefault = "cheerful"
    )

    private fun playful() = AgentVoiceStyle(
        voiceStyleId = "playful_companion",
        voiceGenderHint = "neutral_bright",
        voiceAgeHint = "young",
        voiceEnergy = 0.8f,
        voiceWarmth = 0.7f,
        voiceCalmness = 0.45f,
        speakingRate = 0.98f,
        pitch = 1.04f,
        voiceEmotionDefault = "playful"
    )

    private fun calm() = AgentVoiceStyle(
        voiceStyleId = "calm_soft",
        voiceGenderHint = "neutral_soft",
        voiceAgeHint = "mature",
        voiceEnergy = 0.3f,
        voiceWarmth = 0.78f,
        voiceCalmness = 0.9f,
        speakingRate = 0.78f,
        pitch = 0.98f,
        voiceEmotionDefault = "calm"
    )

    private fun steady() = AgentVoiceStyle(
        voiceStyleId = "steady_neutral",
        voiceGenderHint = "neutral_steady",
        voiceAgeHint = "mature",
        voiceEnergy = 0.5f,
        voiceWarmth = 0.72f,
        voiceCalmness = 0.85f,
        speakingRate = 0.85f,
        pitch = 0.97f,
        voiceEmotionDefault = "steady"
    )

    private fun caring() = AgentVoiceStyle(
        voiceStyleId = "caring_clear",
        voiceGenderHint = "neutral_clear",
        voiceAgeHint = "mature",
        voiceEnergy = 0.55f,
        voiceWarmth = 0.82f,
        voiceCalmness = 0.75f,
        speakingRate = 0.86f,
        pitch = 1.0f,
        voiceEmotionDefault = "caring"
    )

    private fun String.hasAny(vararg keywords: String): Boolean =
        keywords.any { contains(it.lowercase(Locale.ROOT)) }

    companion object {
        val DEFAULT_STYLE = AgentVoiceStyle(
            voiceStyleId = "gentle_female",
            voiceGenderHint = "neutral_warm",
            voiceAgeHint = "mature",
            voiceEnergy = 0.45f,
            voiceWarmth = 0.9f,
            voiceCalmness = 0.75f,
            speakingRate = 0.82f,
            pitch = 1.0f,
            voiceEmotionDefault = "gentle"
        )
    }
}
