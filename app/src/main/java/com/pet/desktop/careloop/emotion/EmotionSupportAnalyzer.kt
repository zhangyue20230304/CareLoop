package com.pet.desktop.careloop.emotion

import javax.inject.Inject

data class EmotionSignal(
    val signalId: String,
    val sourceId: String,
    val emotionTag: String,
    val intensity: Float,
    val summary: String,
    val riskLevel: String,
    val createdAt: Long
)

data class EmotionSupportResult(
    val signal: EmotionSignal,
    val supportText: String,
    val trendSummary: String,
    val handoffToRiskGuardian: Boolean
)

class EmotionSupportAnalyzer @Inject constructor() {
    fun analyze(
        sourceId: String,
        text: String,
        recentSignals: List<EmotionSignal> = emptyList(),
        createdAt: Long = System.currentTimeMillis()
    ): EmotionSupportResult {
        val tag = detectTag(text)
        val intensity = detectIntensity(text, tag)
        val trendRisk = recentSignals.count { it.emotionTag == "低落" || it.emotionTag == "孤独" } >= 2
        val riskLevel = when {
            hasUrgentText(text) -> "high"
            intensity >= 0.72f || trendRisk -> "medium"
            else -> "low"
        }
        val summary = "识别到${tag}情绪，强度约${"%.2f".format(intensity)}，用于陪伴趋势记录。"
        val signal = EmotionSignal(
            signalId = "emotion-$sourceId",
            sourceId = sourceId,
            emotionTag = tag,
            intensity = intensity,
            summary = summary,
            riskLevel = riskLevel,
            createdAt = createdAt
        )

        return EmotionSupportResult(
            signal = signal,
            supportText = buildSupportText(tag, riskLevel),
            trendSummary = buildTrendSummary(recentSignals + signal),
            handoffToRiskGuardian = riskLevel != "low"
        )
    }

    private fun detectTag(text: String): String = when {
        hasUrgentText(text) -> "绝望"
        text.contains("想") || text.contains("念") -> "想念"
        text.contains("没人") || text.contains("孤单") || text.contains("孤独") -> "孤独"
        text.contains("烦") || text.contains("紧张") || text.contains("慌") || text.contains("焦虑") -> "焦虑"
        text.contains("难过") || text.contains("低落") || text.contains("没意思") -> "低落"
        text.contains("开心") || text.contains("高兴") -> "开心"
        else -> "平稳"
    }

    private fun detectIntensity(text: String, tag: String): Float {
        var intensity = when (tag) {
            "绝望" -> 0.95f
            "孤独", "低落", "焦虑" -> 0.68f
            "想念" -> 0.55f
            "开心" -> 0.35f
            else -> 0.25f
        }
        if (text.contains("一直") || text.contains("好几天") || text.contains("受不了")) intensity += 0.18f
        return intensity.coerceIn(0f, 1f)
    }

    private fun hasUrgentText(text: String): Boolean =
        text.contains("不想活") || text.contains("活不下去") || text.contains("伤害自己")

    private fun buildSupportText(tag: String, riskLevel: String): String {
        val base = when (tag) {
            "想念" -> "我听见您有点想念了。这样的感受不用急着压下去，我们可以先把这句话轻轻记下来。"
            "孤独" -> "听起来您这会儿有些孤单。我在这里陪您一会儿，也可以一起想一句轻松的话发给家人。"
            "焦虑" -> "我听见您有些不安。我们先慢一点，做一次深呼吸，再看眼前最小的一件事。"
            "低落" -> "这份低落先被看见就好。今天不用一下子振作起来，先喝口水、坐稳一点也算照顾自己。"
            "绝望" -> "我很认真地听见了这句话。请先让自己待在安全的地方，并尽快联系身边家人或专业支持。"
            "开心" -> "听起来今天有个亮一点的时刻，真好。我们可以把它记进今日小记里。"
            else -> "我在听。您可以慢慢说，不需要一次讲清楚。"
        }
        return if (riskLevel == "medium") {
            "$base 如果这种感觉持续好几天，也可以和信任的人说一声。"
        } else {
            base
        }
    }

    private fun buildTrendSummary(signals: List<EmotionSignal>): String {
        val recentLow = signals.takeLast(4).count { it.emotionTag == "低落" || it.emotionTag == "孤独" }
        return if (recentLow >= 3) {
            "最近低落或孤独表达较连续，适合温和增加陪伴和问候。"
        } else {
            "近期情绪记录暂未形成明显连续风险。"
        }
    }
}
