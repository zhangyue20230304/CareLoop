package com.pet.desktop.ui.review

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.pet.desktop.R
import com.pet.desktop.careloop.stats.LifeStatsAggregator
import com.pet.desktop.careloop.stats.LifeStatsRecord
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LifeReviewFragment : Fragment() {

    private val statsAggregator = LifeStatsAggregator()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_life_review, container, false)

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        render()
    }

    private fun render() {
        val v = view ?: return
        v.findViewById<TextView>(R.id.tv_review_today).text = buildTodayText()
        v.findViewById<TextView>(R.id.tv_review_week_stats).text = buildStatsText("week")
        v.findViewById<TextView>(R.id.tv_review_month_stats).text = buildStatsText("month")
        v.findViewById<TextView>(R.id.tv_review_memories).text = buildMemoryText()
    }

    private fun buildTodayText(): String {
        val entries = loadTodayEntries()
        if (entries.length() == 0) {
            return "今天还没有记录。\n可以到“一键记录”拍一张，或写一句今天发生的事。"
        }
        val lines = mutableListOf("今天已留下 ${entries.length()} 条生活片段。")
        for (i in 0 until entries.length()) {
            val item = entries.getJSONObject(i)
            lines += "${item.optString("time")} ${item.optString("type")}：${item.optString("note").take(48)}"
        }
        lines += "这些内容默认只自己可见。"
        return lines.joinToString("\n")
    }

    private fun buildStatsText(periodType: String): String {
        val now = System.currentTimeMillis()
        val records = collectRecordsSince(now - 30L * 86_400_000L)
        val periodRecords = if (periodType == "week") {
            records.filter { it.createdAt >= now - 7L * 86_400_000L }
        } else {
            records
        }
        return statsAggregator.aggregate(periodRecords, periodType).displayText
    }

    private fun buildMemoryText(): String {
        val cards = loadMemoryCards()
        if (cards.length() == 0) {
            return "还没有时光片段。\n可以到“时光日记”上传一张老照片。"
        }
        val lines = mutableListOf<String>()
        for (i in cards.length() - 1 downTo 0) {
            val item = cards.getJSONObject(i)
            lines += "${memoryTitle(item)}：${memoryOneLineSummary(item)}"
        }
        return lines.joinToString("\n")
    }

    private fun memoryTitle(item: JSONObject): String =
        item.optString("title").ifBlank { "一段时光" }

    private fun memoryOneLineSummary(item: JSONObject): String {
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
            .let { if (it.length > 34) "${it.take(34)}..." else it }
    }

    private fun collectRecordsSince(startAt: Long): List<LifeStatsRecord> {
        val result = mutableListOf<LifeStatsRecord>()
        prefs().all.keys.filter { it.startsWith("entries_") }.forEach { key ->
            val raw = prefs().all[key] as? String ?: return@forEach
            val entries = runCatching { JSONArray(raw) }.getOrNull() ?: return@forEach
            for (i in 0 until entries.length()) {
                val item = entries.getJSONObject(i)
                val createdAt = item.optLong("createdAt")
                if (createdAt >= startAt) {
                    result += LifeStatsRecord(
                        eventType = item.optString("eventType", item.optString("entryType")),
                        note = item.optString("note"),
                        createdAt = createdAt
                    )
                }
            }
        }
        return result.sortedBy { it.createdAt }
    }

    private fun loadTodayEntries(): JSONArray {
        val raw = prefs().getString("entries_${today()}", null) ?: return JSONArray()
        return runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
    }

    private fun loadMemoryCards(): JSONArray {
        val raw = prefs().getString("memory_cards", null) ?: return JSONArray()
        return runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
    }

    private fun prefs() = requireContext().getSharedPreferences("careloop", Context.MODE_PRIVATE)

    private fun today(): String = SimpleDateFormat("yyyyMMdd", Locale.CHINA).format(Date())
}
