package com.pet.desktop.careloop.agent

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CareLoopIntentClassifier @Inject constructor() {

    fun classify(event: CareLoopEvent): CareLoopIntent {
        val scene = event.sceneType.orEmpty()
        val text = listOfNotNull(event.normalizedText, event.imageNarration, scene)
            .joinToString(" ")
            .lowercase()

        return when {
            event.imageUri != null && containsAny(text, DIET_WORDS) -> CareLoopIntent.DIET_ANALYSIS
            event.imageUri != null && containsAny(text, MEMORY_WORDS) -> CareLoopIntent.MEMORY_RECALL
            event.imageUri != null && containsAny(text, HEALTH_WORDS) -> CareLoopIntent.GLUCOSE_RISK
            event.imageUri != null -> CareLoopIntent.PHOTO_UNDERSTANDING
            containsAny(text, GLUCOSE_WORDS) -> CareLoopIntent.GLUCOSE_RISK
            containsAny(text, EMOTION_WORDS) -> CareLoopIntent.EMOTIONAL_SUPPORT
            containsAny(text, MEMORY_WORDS) -> CareLoopIntent.MEMORY_RECALL
            containsAny(text, DIET_WORDS) -> CareLoopIntent.DIET_ANALYSIS
            containsAny(text, RECORD_WORDS) -> CareLoopIntent.DAILY_RECORD
            text.isBlank() -> CareLoopIntent.UNKNOWN
            else -> CareLoopIntent.CHAT
        }
    }

    private fun containsAny(text: String, words: Set<String>): Boolean =
        words.any { text.contains(it.lowercase()) }

    private companion object {
        val DIET_WORDS = setOf("餐", "饭", "菜", "粥", "面", "鸡蛋", "米饭", "吃", "meal")
        val GLUCOSE_WORDS = setOf("血糖", "升糖", "餐后", "空腹", "mmol", "glucose")
        val HEALTH_WORDS = setOf("健康", "读数", "检查", "药", "血糖")
        val MEMORY_WORDS = setOf("以前", "小时候", "旧照", "老照片", "想起", "回忆", "上学", "工作时")
        val EMOTION_WORDS = setOf(
            "想念",
            "想女儿",
            "想儿子",
            "想家人",
            "空落落",
            "难过",
            "低落",
            "焦虑",
            "孤独",
            "睡不着",
            "开心"
        )
        val RECORD_WORDS = setOf("帮我记", "记一下", "记到今天", "日记", "小记")
    }
}
