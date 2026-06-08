package com.pet.desktop.careloop.reminder

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CareLoopHabitStore {
    private const val PREFS_NAME = "careloop"
    private const val MEDICINE_TYPE = "medicine_check"

    fun isMedicineConfirmedToday(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        val reminders = loadReminders(context, now)
        val item = findHabitReminder(reminders, MEDICINE_TYPE) ?: return false
        val targetCount = item.optInt("targetCount", 1).coerceAtLeast(1)
        return item.optInt("doneCount", 0) >= targetCount
    }

    fun markMedicineConfirmed(
        context: Context,
        now: Long = System.currentTimeMillis(),
        source: String = "medication_reminder"
    ): Int {
        val reminders = loadReminders(context, now)
        val item = findHabitReminder(reminders, MEDICINE_TYPE) ?: JSONObject().apply {
            put("id", "habit_${MEDICINE_TYPE}_${dateText(now)}")
            put("userId", "local_elder")
            put("kind", "habit")
            put("sourceRecordId", JSONObject.NULL)
            put("type", MEDICINE_TYPE)
            put("title", "用药确认")
            put("content", "按平时安排确认用药，不记录剂量，也不替代医嘱。")
            put("status", "tracking")
            put("safetyLevel", "life_advice")
            put("targetCount", 1)
            put("unit", "次")
            put("doneCount", 0)
            put("snoozeCount", 0)
            put("dismissCount", 0)
            put("actionHistory", JSONArray())
            put("createdAt", now)
            put("updatedAt", now)
            reminders.put(this)
        }

        val nextCount = (item.optInt("doneCount", 0) + 1).coerceAtLeast(1)
        item.put("kind", "habit")
        item.put("status", "tracking")
        item.put("targetCount", item.optInt("targetCount", 1).coerceAtLeast(1))
        item.put("unit", item.optString("unit", "次").ifBlank { "次" })
        item.put("doneCount", nextCount)
        item.put("lastDoneAt", now)
        item.put("updatedAt", now)

        val history = item.optJSONArray("actionHistory") ?: JSONArray()
        history.put(JSONObject().apply {
            put("action", "done")
            put("habitType", MEDICINE_TYPE)
            put("source", source)
            put("count", nextCount)
            put("createdAt", now)
        })
        item.put("actionHistory", history)

        prefs(context).edit()
            .putString(remindersKey(now), reminders.toString())
            .apply()
        return nextCount
    }

    private fun loadReminders(context: Context, now: Long): JSONArray {
        val raw = prefs(context).getString(remindersKey(now), null) ?: return JSONArray()
        return runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
    }

    private fun findHabitReminder(reminders: JSONArray, type: String): JSONObject? {
        for (i in 0 until reminders.length()) {
            val item = reminders.getJSONObject(i)
            val isHabit = item.optString("kind") == "habit" || item.optString("id").startsWith("habit_")
            if (isHabit && item.optString("type") == type) return item
        }
        return null
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun remindersKey(now: Long): String = "reminders_${dateText(now)}"

    private fun dateText(now: Long): String =
        SimpleDateFormat("yyyyMMdd", Locale.CHINA).format(Date(now))
}
