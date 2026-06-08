package com.pet.desktop.ui.time

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object TimeArchiveLibrary {
    private const val MEMORY_CARDS_KEY = "memory_cards"

    data class ArchiveGroup(
        val id: String,
        val title: String,
        val cards: List<JSONObject>
    ) {
        val count: Int = cards.size
    }

    fun loadCards(context: Context): List<JSONObject> {
        val raw = context.getSharedPreferences("careloop", Context.MODE_PRIVATE)
            .getString(MEMORY_CARDS_KEY, null)
            ?: return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until array.length())
            .mapNotNull { array.optJSONObject(it) }
            .sortedByDescending { it.optLong("createdAt", 0L) }
    }

    fun buildGroups(cards: List<JSONObject>): List<ArchiveGroup> {
        if (cards.isEmpty()) return emptyList()
        val groups = mutableListOf(ArchiveGroup("all", "全部时光", cards))
        cards
            .groupBy { periodGroupFor(it) }
            .entries
            .sortedByDescending { entry -> entry.value.maxOfOrNull { it.optLong("createdAt", 0L) } ?: 0L }
            .forEach { entry ->
                groups += ArchiveGroup(entry.key.first, entry.key.second, entry.value)
            }
        return groups
    }

    fun cardsForGroup(cards: List<JSONObject>, groupId: String): List<JSONObject> =
        if (groupId == "all") cards else cards.filter { periodGroupFor(it).first == groupId }

    fun titleOf(item: JSONObject): String =
        item.optString("title").ifBlank { "一段时光" }

    fun metaOf(item: JSONObject): String =
        listOf(item.optString("memoryTime"), item.optString("location"))
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .ifBlank { "时光档案" }

    fun oneLineSummary(item: JSONObject, maxLength: Int = 42): String {
        val source = listOf(
            item.optString("storyText"),
            item.optString("memoryPrompt"),
            item.optString("imageNarration"),
            item.optString("sourceTranscript")
        ).firstOrNull { it.isNotBlank() }.orEmpty()
        val firstSentence = source
            .replace("\n", " ")
            .split("。", "！", "？", ".", "!", "?")
            .firstOrNull { it.trim().isNotBlank() }
            ?.trim()
            .orEmpty()
        return firstSentence
            .ifBlank { "这段回忆已经留在时光档案里，可以慢慢打开看。" }
            .let { if (it.length > maxLength) "${it.take(maxLength)}..." else it }
    }

    fun groupSummary(group: ArchiveGroup): String {
        val latest = group.cards.firstOrNull()
        val preview = latest?.let { oneLineSummary(it, maxLength = 32) }
            ?: "还没有保存的时光档案。"
        return "${group.count} 条档案 · $preview"
    }

    private fun periodGroupFor(item: JSONObject): Pair<String, String> {
        val text = listOf(
            item.optString("memoryTime"),
            item.optString("sourceTranscript"),
            item.optString("storyText"),
            item.optString("title")
        ).joinToString(" ")
        val year = Regex("(19\\d{2}|20\\d{2})").find(text)?.value?.toIntOrNull()
        if (year != null) {
            val decade = year / 10 * 10
            return "decade_$decade" to "${decade}年代"
        }
        return when {
            text.contains("小时候") || text.contains("童年") -> "childhood" to "童年时光"
            text.contains("年轻时候") || text.contains("年轻时") || text.contains("年轻") -> "youth" to "年轻时候"
            text.contains("结婚") || text.contains("全家") || text.contains("重要") -> "important_days" to "重要日子"
            else -> "unknown_period" to "未注明时期"
        }
    }
}
