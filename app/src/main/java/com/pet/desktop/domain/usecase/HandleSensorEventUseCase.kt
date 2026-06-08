package com.pet.desktop.domain.usecase

import com.pet.desktop.domain.model.Emotion
import com.pet.desktop.domain.model.PetAnimation
import com.pet.desktop.sensor.SensorEvent
import com.pet.desktop.sensor.SensorEvent.TimePeriod
import javax.inject.Inject

class HandleSensorEventUseCase @Inject constructor() {

    data class Reaction(
        val emotion: Emotion,
        val animation: PetAnimation,
        val bubbleTexts: List<String>,
        val happiness: Int = 0,
        val energy: Int = 0,
        val affection: Int = 0,
        val xp: Int = 2
    )

    operator fun invoke(event: SensorEvent): Reaction = when (event) {
        // --- Motion ---
        is SensorEvent.ShakeDetected -> Reaction(
            Emotion.SURPRISED, PetAnimation.SURPRISED,
            listOf("哇~好晕啊！别晃啦！", "天旋地转的...呜", "主人在摇什么呀？头好晕~"),
            happiness = -5
        )
        is SensorEvent.WalkingDetected -> Reaction(
            Emotion.HAPPY, PetAnimation.WALK,
            listOf("和主人一起散步好开心~", "走走走~出去玩咯！", "主人今天走了好多路呢！"),
            happiness = 5, energy = -3, xp = 3
        )
        is SensorEvent.PhoneStill -> Reaction(
            Emotion.SLEEPY, PetAnimation.SLEEP,
            listOf("主人不动了...困了...", "zzZ...好安静...", "打个盹吧~"),
            energy = 10
        )
        is SensorEvent.PhoneFlipped -> Reaction(
            Emotion.SAD, PetAnimation.SAD,
            listOf("好黑呀！主人你在哪？", "呜...看不见了...", "主人把我翻过来嘛~"),
            happiness = -3
        )
        is SensorEvent.FreefallDetected -> Reaction(
            Emotion.SURPRISED, PetAnimation.SURPRISED,
            listOf("啊啊啊啊！", "要摔了要摔了！！", "我的小心脏！！"),
            happiness = -10
        )

        // --- Light ---
        is SensorEvent.DarkEnvironment -> Reaction(
            Emotion.SLEEPY, PetAnimation.SLEEP,
            listOf("好暗呀...困了...", "天黑了，该睡觉了~", "关灯了呢...晚安~"),
            energy = 5
        )
        is SensorEvent.BrightEnvironment -> Reaction(
            Emotion.HAPPY, PetAnimation.HAPPY,
            listOf("今天阳光真好！", "好亮呀~精神好好！", "☀️ 晒太阳好舒服~"),
            happiness = 3, energy = 5
        )
        is SensorEvent.SuddenDarkness -> Reaction(
            Emotion.SURPRISED, PetAnimation.SURPRISED,
            listOf("哎？怎么突然黑了？", "谁关灯了！好怕！", "呜呜...突然好暗..."),
            happiness = -3
        )

        // --- Sound ---
        is SensorEvent.LoudNoise -> Reaction(
            Emotion.SURPRISED, PetAnimation.SURPRISED,
            listOf("吓我一跳！好大声！", "什么声音！好吓人！", "呜！耳朵要聋了！"),
            happiness = -5
        )
        is SensorEvent.SustainedNoise -> Reaction(
            Emotion.ANGRY, PetAnimation.ANGRY,
            listOf("好吵啊...耳朵疼...", "能不能安静一点嘛...", "吵死了！我要捂耳朵！"),
            happiness = -5, energy = -5
        )
        is SensorEvent.QuietEnvironment -> Reaction(
            Emotion.SLEEPY, PetAnimation.IDLE,
            listOf("好安静~适合打个盹", "安安静静的，真好~", "嘘...好安静..."),
            energy = 3
        )

        // --- System ---
        is SensorEvent.BatteryLow -> Reaction(
            Emotion.SAD, PetAnimation.SAD,
            listOf(
                "主人，手机快没电了...",
                "电量只剩${event.level}%了！快充电！",
                "没电了我就要消失了...呜"
            ),
            happiness = -3
        )
        is SensorEvent.BatteryCharging -> Reaction(
            Emotion.HAPPY, PetAnimation.EAT,
            listOf("充电啦~就像吃东西一样！", "在充电了！能量满满~", "电量在恢复，我也有力气了！"),
            happiness = 5, energy = 10
        )
        is SensorEvent.TimeGreeting -> when (event.period) {
            TimePeriod.MORNING -> Reaction(
                Emotion.HAPPY, PetAnimation.HAPPY,
                listOf("早上好主人！新的一天哦~", "早安！今天也要元气满满！", "主人醒啦~早上好！"),
                happiness = 5, xp = 5
            )
            TimePeriod.NOON -> Reaction(
                Emotion.NEUTRAL, PetAnimation.TALK,
                listOf("主人该吃饭啦~别忘了哦", "午餐时间到！我也饿了~", "中午了，要好好吃饭呀！"),
                xp = 3
            )
            TimePeriod.EVENING -> Reaction(
                Emotion.SLEEPY, PetAnimation.SLEEP,
                listOf("主人早点休息呀~", "晚安~明天见！", "该睡觉了哦，做个好梦~"),
                energy = 10, xp = 3
            )
            TimePeriod.NIGHT -> Reaction(
                Emotion.SLEEPY, PetAnimation.SLEEP,
                listOf("主人早点休息呀~", "夜深了...困了...", "晚安晚安~"),
                energy = 5
            )
            TimePeriod.LATE_NIGHT -> Reaction(
                Emotion.ANGRY, PetAnimation.ANGRY,
                listOf("主人！太晚了！快睡觉！", "都几点了还不睡！", "熬夜对身体不好！快去睡！"),
                happiness = -3, energy = -10
            )
        }
        is SensorEvent.LongIdle -> Reaction(
            Emotion.SAD, PetAnimation.SAD,
            listOf("主人...都不理我了...", "好无聊啊...主人来陪我玩嘛~", "是不是把我忘了..."),
            happiness = -5, affection = -3
        )

        // --- Camera ---
        is SensorEvent.FaceSmiling -> Reaction(
            Emotion.EXCITED, PetAnimation.HAPPY,
            listOf("主人在笑呢！我也开心~", "看到主人笑我就好幸福！", "嘿嘿~主人心情好好！"),
            happiness = 10, affection = 5, xp = 5
        )
        is SensorEvent.FaceSad -> Reaction(
            Emotion.HAPPY, PetAnimation.HAPPY,
            listOf("主人看起来不开心...给你跳个舞！", "别难过嘛~我陪你！", "主人加油！我永远支持你！"),
            happiness = 5, affection = 5, xp = 5
        )
        is SensorEvent.FaceNotDetected -> Reaction(
            Emotion.SHY, PetAnimation.IDLE,
            listOf("主人去哪了？好想你...", "看不到主人了...", "主人快回来陪我~"),
            happiness = -2
        )
    }
}
