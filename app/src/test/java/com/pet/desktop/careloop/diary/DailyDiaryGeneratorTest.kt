package com.pet.desktop.careloop.diary

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DailyDiaryGeneratorTest {
    private val generator = DailyDiaryGenerator()

    @Test
    fun `generates natural diary from mixed records`() {
        val diary = generator.generate(
            entries = listOf(
                DailyDiaryEntry(
                    entryId = "entry-1",
                    sessionId = "today",
                    createdAt = 1L,
                    sourceTypes = listOf("photo", "vision_ai"),
                    photoUri = "content://meal",
                    imageNarration = "一份家常饭",
                    finalNote = "AI 小记：今天的一餐被记下来了。",
                    sceneType = "饮食",
                    timeBucket = "中午",
                    photoCaption = "今天的一餐被好好记下来了。"
                ),
                DailyDiaryEntry(
                    entryId = "entry-2",
                    sessionId = "today",
                    createdAt = 2L,
                    sourceTypes = listOf("voice"),
                    voiceText = "想起以前上学的照片",
                    finalNote = "补充：想起以前上学的照片",
                    sceneType = "回忆",
                    timeBucket = "下午"
                )
            ),
            summaryGenerated = true
        )

        assertTrue(diary.contains("今天的小记"))
        assertTrue(diary.contains("中午"))
        assertTrue(diary.contains("下午"))
        assertTrue(diary.contains("照片配文"))
        assertFalse(diary.contains("今日数据"))
        assertFalse(diary.contains("老人"))
    }
}
