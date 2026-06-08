package com.pet.desktop.careloop.diary

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyDiaryGenerator @Inject constructor() {

    fun generate(entries: List<DailyDiaryEntry>, summaryGenerated: Boolean): String {
        if (entries.isEmpty()) {
            return "今天还没有记录。可以先拍一张照片，或说一句今天发生的事。"
        }
        val lines = mutableListOf("今天的小记")
        entries.sortedBy { it.createdAt }.forEach { entry ->
            val source = when {
                entry.photoUri != null && entry.voiceText != null -> "照片和语音"
                entry.photoUri != null -> "照片"
                entry.voiceText != null -> "语音"
                else -> "小片段"
            }
            lines += "${entry.timeBucket}，通过$source 记下：${entry.finalNote.cleanForDiary()}"
            entry.photoCaption?.takeIf { it.isNotBlank() }?.let {
                lines += "照片配文：$it"
            }
        }
        lines += ""
        lines += if (summaryGenerated) {
            "今日小结：这些片段已经整理好了，照片、话语和健康线索都会留在今天的小记里。"
        } else {
            "可以点“整理今日”，把这些片段整理成今日小结。"
        }
        return lines.joinToString("\n")
    }

    private fun String.cleanForDiary(): String =
        replace("AI 小记：", "")
            .replace("补充：", "")
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("；")
            .ifBlank { "今天的一个生活片段。" }
}

