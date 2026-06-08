package com.pet.desktop.careloop.reminder

data class LifeReminderDraft(
    val type: String,
    val title: String,
    val content: String,
    val sourceRecordId: String?,
    val safetyLevel: String = "life_advice",
    val status: String = "pending"
)

class LifeReminderGenerator {
    fun generate(
        recordId: String,
        eventType: String,
        note: String,
        todoItems: List<String> = emptyList()
    ): List<LifeReminderDraft> {
        val text = listOf(eventType, note, todoItems.joinToString(" ")).joinToString(" ")
        val reminders = mutableListOf<LifeReminderDraft>()

        if (hasAny(text, "早餐", "午餐", "晚餐", "饮食", "餐", "饭", "粥", "鸡蛋")) {
            reminders += LifeReminderDraft(
                type = "drink_water",
                title = "喝点水",
                content = "吃完饭后可以慢慢喝几口温水，让今天的节奏轻一点。",
                sourceRecordId = recordId
            )
        }
        if (hasAny(text, "出门", "买菜", "公园", "散步", "采购")) {
            reminders += LifeReminderDraft(
                type = "go_out",
                title = "出门前看一眼",
                content = "准备出门前，可以顺手确认钥匙、手机和随身物品都带好了。",
                sourceRecordId = recordId
            )
        }
        if (hasAny(text, "药", "药盒", "用药")) {
            reminders += LifeReminderDraft(
                type = "medicine_check",
                title = "用药确认",
                content = "如果平时有固定用药习惯，可以按原来的安排确认一下是否已经处理好。",
                sourceRecordId = recordId
            )
        }
        todoItems.forEach { todo ->
            reminders += LifeReminderDraft(
                type = "todo",
                title = "待办小提醒",
                content = "今天提到“${todo.take(20)}”，方便的时候可以回头看一眼。",
                sourceRecordId = recordId
            )
        }

        return reminders
            .map { it.copy(content = sanitizeMedicalRisk(it.content)) }
            .distinctBy { it.type to it.title to it.content }
    }

    private fun hasAny(text: String, vararg words: String): Boolean = words.any { text.contains(it) }

    private fun sanitizeMedicalRisk(content: String): String {
        val blocked = listOf("诊断", "处方", "剂量", "治疗", "治愈")
        return if (blocked.any { content.contains(it) }) {
            "这条提醒只作为生活记录参考。如有身体不适，请按既有医嘱或联系专业人员。"
        } else {
            content
        }
    }
}
