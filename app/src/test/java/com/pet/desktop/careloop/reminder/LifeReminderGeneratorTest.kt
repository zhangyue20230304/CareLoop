package com.pet.desktop.careloop.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeReminderGeneratorTest {
    private val generator = LifeReminderGenerator()

    @Test
    fun `meal and go out record generates life advice reminders`() {
        val reminders = generator.generate(
            recordId = "record-1",
            eventType = "meal",
            note = "今天早餐吃了粥和鸡蛋，等会儿出门买菜。"
        )

        assertTrue(reminders.any { it.type == "drink_water" })
        assertTrue(reminders.any { it.type == "go_out" })
        assertEquals(setOf("life_advice"), reminders.map { it.safetyLevel }.toSet())
        assertEquals(setOf("pending"), reminders.map { it.status }.toSet())
    }

    @Test
    fun `reminder content avoids medical diagnosis prescription dosage and treatment`() {
        val reminders = generator.generate(
            recordId = "record-2",
            eventType = "medicine",
            note = "药盒放在桌上，提醒确认一下。"
        )

        val allText = reminders.joinToString(" ") { "${it.title} ${it.content}" }
        listOf("诊断", "处方", "剂量", "治疗", "治愈").forEach {
            assertFalse(allText.contains(it))
        }
    }
}
