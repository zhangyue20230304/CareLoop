package com.pet.desktop.domain.usecase

import com.pet.desktop.domain.model.PetState
import javax.inject.Inject

class ProactiveSpeechUseCase @Inject constructor() {

    operator fun invoke(state: PetState): String? {
        return when {
            state.hunger < 20 -> hungerMessages.random()
            state.energy < 15 -> sleepyMessages.random()
            state.happiness < 20 -> sadMessages.random()
            state.affection > 80 && Math.random() < 0.3 -> loveMessages.random()
            Math.random() < 0.1 -> idleMessages.random()
            else -> null
        }
    }

    private val hungerMessages = listOf(
        "肚子咕咕叫了...",
        "主人～我饿了",
        "好想吃东西呀！",
        "饿...饿..."
    )

    private val sleepyMessages = listOf(
        "好困啊...眼睛睁不开了",
        "呜...想睡觉...",
        "zzZ...",
        "让我休息一下嘛～"
    )

    private val sadMessages = listOf(
        "主人...不开心...",
        "好无聊啊",
        "来陪我玩嘛～",
        "呜..."
    )

    private val loveMessages = listOf(
        "最喜欢主人了！",
        "和主人在一起好开心~",
        "嘿嘿~",
        "主人今天辛苦啦！"
    )

    private val idleMessages = listOf(
        "~",
        "...",
        "今天天气真好呀",
        "主人在做什么呢？"
    )
}
