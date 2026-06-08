package com.pet.desktop.careloop.memory

import com.pet.desktop.careloop.diary.DailyDiaryEntry
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CareLoopMemoryBridgeTest {
    private val bridge = CareLoopMemoryIndexer()

    @Test
    fun buildsMemoryCandidateForOldPhoto() {
        val entry = entry(
            sceneType = "回忆",
            finalNote = "这是女儿小时候上学的照片，今天看到又想起来了。",
            photoUri = "content://photo"
        )

        val result = bridge.buildIndexResult(entry)

        assertNotNull(result.timeArchiveCandidate)
        assertContains(result.episode.tags, "回忆")
        assertEquals("这张照片很适合慢慢讲，我先替您收进今天的时光线索里。", result.acknowledgement)
    }

    @Test
    fun buildsHealthSignalForMeal() {
        val entry = entry(
            sceneType = "饮食",
            finalNote = "桌上有米饭、青菜和鸡蛋，米饭只吃了一半。",
            photoUri = "content://meal"
        )

        val result = bridge.buildIndexResult(entry)

        assertNull(result.timeArchiveCandidate)
        assertEquals(1, result.healthSignals.size)
        assertContains(result.episode.tags, "饮食")
    }

    private fun entry(
        sceneType: String,
        finalNote: String,
        photoUri: String? = null
    ) = DailyDiaryEntry(
        entryId = "entry1",
        sessionId = "today",
        createdAt = 1L,
        sourceTypes = listOf("photo"),
        photoUri = photoUri,
        finalNote = finalNote,
        sceneType = sceneType,
        timeBucket = "下午"
    )
}
