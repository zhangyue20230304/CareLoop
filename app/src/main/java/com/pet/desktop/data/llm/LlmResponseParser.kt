package com.pet.desktop.data.llm

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.pet.desktop.domain.model.Emotion
import com.pet.desktop.domain.model.LlmResponse
import com.pet.desktop.domain.model.StatEffects

object LlmResponseParser {

    private val gson = Gson()

    fun parse(raw: String): LlmResponse {
        val jsonStr = extractJson(raw)
        return try {
            val json = gson.fromJson(jsonStr, JsonObject::class.java)
            val emotion = Emotion.fromString(json.get("emotion")?.asString ?: "neutral")
            val text = json.get("text")?.asString ?: "..."

            val effects = json.getAsJsonObject("stat_effects")
            val statEffects = if (effects != null) {
                StatEffects(
                    happiness = effects.get("happiness")?.asInt ?: 0,
                    affection = effects.get("affection")?.asInt ?: 0
                )
            } else StatEffects()

            LlmResponse(emotion, text, statEffects)
        } catch (e: Exception) {
            LlmResponse(
                emotion = Emotion.NEUTRAL,
                text = raw.take(200),
                statEffects = StatEffects()
            )
        }
    }

    private fun extractJson(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else raw
    }
}
