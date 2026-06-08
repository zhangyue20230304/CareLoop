package com.pet.desktop.careloop.diary

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CareLoopRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val entryFactory = CareLoopTimelineEntryFactory()

    fun recordChatTurn(
        userMessage: String,
        petReply: String,
        currentAgentId: String? = null,
        createdAt: Long = System.currentTimeMillis()
    ): String? {
        val entry = entryFactory.buildChatEntry(
            userMessage = userMessage,
            petReply = petReply,
            currentAgentId = currentAgentId,
            createdAt = createdAt
        ) ?: return null
        val entries = loadEntries()
        entries.put(entry)
        prefs().edit()
            .putLong(sessionStartedKey(createdAt), prefs().getLong(sessionStartedKey(createdAt), createdAt))
            .putString(todayKey(createdAt), entries.toString())
            .apply()
        return entry.optString("id")
    }

    private fun loadEntries(dateMillis: Long = System.currentTimeMillis()): JSONArray {
        val raw = prefs().getString(todayKey(dateMillis), null) ?: return JSONArray()
        return runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
    }

    private fun prefs() = context.getSharedPreferences("careloop", Context.MODE_PRIVATE)

    private fun todayKey(dateMillis: Long): String = "entries_${dateFormat().format(Date(dateMillis))}"

    private fun sessionStartedKey(dateMillis: Long): String = "session_started_${dateFormat().format(Date(dateMillis))}"

    private fun dateFormat() = SimpleDateFormat("yyyyMMdd", Locale.CHINA)
}

class CareLoopTimelineEntryFactory {
    fun buildChatEntry(
        userMessage: String,
        petReply: String,
        currentAgentId: String? = null,
        createdAt: Long = System.currentTimeMillis()
    ): JSONObject? = buildChatEntryDraft(userMessage, petReply, currentAgentId, createdAt)?.toJson()

    fun buildChatEntryDraft(
        userMessage: String,
        petReply: String,
        currentAgentId: String? = null,
        createdAt: Long = System.currentTimeMillis()
    ): CareLoopTimelineEntryDraft? {
        val cleanUser = userMessage.trim()
        val cleanPet = petReply.trim()
        if (cleanUser.isBlank() && cleanPet.isBlank()) return null

        val note = buildChatNote(cleanUser, cleanPet)
        return CareLoopTimelineEntryDraft(
            id = "chat_$createdAt",
            time = timeFormat().format(Date(createdAt)),
            createdAt = createdAt,
            type = "聊天片段",
            entryType = inferEntryType(note),
            note = note,
            descriptionSource = "宠物聊天",
            aiSceneType = inferSceneType(note),
            aiTimeBucket = timeBucket(createdAt),
            aiConfidence = 0.72,
            userMessage = cleanUser,
            petReply = cleanPet,
            relatedAgentId = currentAgentId?.takeIf { it.isNotBlank() }
        )
    }

    private fun buildChatNote(userMessage: String, petReply: String): String =
        listOf(
            userMessage.takeIf { it.isNotBlank() }?.let { "您说：${it.take(120)}" },
            petReply.takeIf { it.isNotBlank() }?.let { "陪伴回应：${it.take(120)}" }
        ).filterNotNull().joinToString("\n")

    private fun inferEntryType(text: String): String = when {
        hasAny(text, "饭", "菜", "餐", "米饭", "血糖", "检查", "药") -> "健康"
        hasAny(text, "想念", "难过", "低落", "焦虑", "孤独", "空落落") -> "情绪"
        hasAny(text, "以前", "小时候", "旧照", "回忆", "上学", "工作时") -> "回忆"
        else -> "聊天"
    }

    private fun inferSceneType(text: String): String = when (inferEntryType(text)) {
        "健康" -> if (hasAny(text, "饭", "菜", "餐", "米饭")) "饮食" else "健康"
        "情绪" -> "情绪"
        "回忆" -> "回忆"
        else -> "聊天"
    }

    private fun timeBucket(createdAt: Long): String {
        val calendar = java.util.Calendar.getInstance(Locale.CHINA).apply { timeInMillis = createdAt }
        return when (calendar.get(java.util.Calendar.HOUR_OF_DAY)) {
            in 5..10 -> "上午"
            in 11..13 -> "中午"
            in 14..17 -> "下午"
            else -> "晚上"
        }
    }

    private fun hasAny(text: String, vararg words: String): Boolean = words.any { text.contains(it) }

    private fun timeFormat() = SimpleDateFormat("HH:mm", Locale.CHINA)
}

data class CareLoopTimelineEntryDraft(
    val id: String,
    val time: String,
    val createdAt: Long,
    val type: String,
    val entryType: String,
    val note: String,
    val descriptionSource: String,
    val aiSceneType: String,
    val aiTimeBucket: String,
    val aiConfidence: Double,
    val userMessage: String,
    val petReply: String,
    val relatedAgentId: String? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("time", time)
        put("createdAt", createdAt)
        put("type", type)
        put("entryType", entryType)
        put("note", note)
        put("descriptionSource", descriptionSource)
        put("aiSceneType", aiSceneType)
        put("aiTimeBucket", aiTimeBucket)
        put("aiConfidence", aiConfidence)
        put("photo", false)
        put("fromChat", true)
        put("userMessage", userMessage)
        put("petReply", petReply)
        relatedAgentId?.let { put("relatedAgentId", it) }
    }
}
