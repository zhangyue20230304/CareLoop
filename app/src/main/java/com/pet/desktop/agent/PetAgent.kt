package com.pet.desktop.agent

import android.content.Context
import com.pet.desktop.careloop.diary.CareLoopRepository
import com.pet.desktop.data.llm.LlmEngine
import com.pet.desktop.data.llm.LlmResponseParser
import com.pet.desktop.data.llm.PromptBuilder
import com.pet.desktop.domain.model.ChatMessage
import com.pet.desktop.domain.model.Drive
import com.pet.desktop.domain.model.Emotion
import com.pet.desktop.domain.model.PetAnimation
import com.pet.desktop.domain.model.PetState
import com.pet.desktop.domain.repository.ChatRepository
import com.pet.desktop.domain.repository.PetRepository
import com.pet.desktop.domain.usecase.HandleSensorEventUseCase
import com.pet.desktop.domain.usecase.SelectAnimationUseCase
import com.pet.desktop.sensor.SensorEvent
import com.pet.desktop.util.GeneratedSpriteSkinStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PetAgent @Inject constructor(
    @ApplicationContext private val context: Context,
    private val petRepository: PetRepository,
    private val chatRepository: ChatRepository,
    private val llmEngine: LlmEngine,
    private val memoryManager: MemoryManager,
    private val assembler: WorkingMemoryAssembler,
    private val reflectionEngine: ReflectionEngine,
    private val sensorReaction: HandleSensorEventUseCase,
    private val selectAnimation: SelectAnimationUseCase,
    private val careLoopRepository: CareLoopRepository
) {
    val sensoryBuffer = SensoryBuffer(maxSize = 20, maxAgeMs = 30_000)
    private var lastReflectionTime = 0L
    private val bgScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // UI可读状态
    @Volatile var currentDrive: Drive? = null; private set
    @Volatile var lastThought: String = ""; private set
    val thoughtLog = mutableListOf<String>()

    private fun log(tag: String, msg: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())
        val entry = "$time [$tag] $msg"
        lastThought = entry
        synchronized(thoughtLog) {
            thoughtLog.add(0, entry)
            if (thoughtLog.size > 30) thoughtLog.removeAt(thoughtLog.size - 1)
        }
    }

    fun onSensorEvent(event: SensorEvent): AgentAction {
        val desc = memoryManager.describeEvent(event)
        sensoryBuffer.push(event, desc)
        log("感知", desc)

        val reaction = sensorReaction(event)
        log("行动", "反应: ${reaction.bubbleTexts.first().take(20)}")

        // Fire-and-forget: record to memory in background, don't block reaction
        bgScope.launch {
            val importance = memoryManager.importanceForSensor(event)
            memoryManager.recordEpisode(
                description = desc, category = "SENSOR",
                importance = importance, emotion = reaction.emotion,
                valence = memoryManager.valenceForEvent(event),
                tags = memoryManager.tagsForEvent(event)
            )
        }

        return AgentAction.SayAndEmote(
            text = reaction.bubbleTexts.random(),
            emotion = reaction.emotion,
            statChanges = mapOf(
                "happiness" to reaction.happiness,
                "energy" to reaction.energy,
                "affection" to reaction.affection
            )
        )
    }

    suspend fun onChat(message: String): AgentAction = withContext(Dispatchers.IO) {
        val state = petRepository.getState()
        val history = chatRepository.getRecent(10)
        val ownerAddressing = GeneratedSpriteSkinStore.currentOwnerAddressing(context)
        chatRepository.addMessage(ChatMessage(role = ChatMessage.Role.USER, content = message))

        memoryManager.recordEpisode(
            description = "$ownerAddressing 说: \"$message\"",
            category = "CHAT",
            importance = 0.7f,
            valence = 0f,
            tags = "对话"
        )

        if (!llmEngine.isAvailable()) {
            val fallback = fallbackResponse(ownerAddressing)
            chatRepository.addMessage(ChatMessage(role = ChatMessage.Role.PET, content = fallback))
            recordChatToCareLoop(message, fallback)
            return@withContext AgentAction.SayAndEmote(fallback, Emotion.HAPPY)
        }

        try {
            val drive = DriveSystem.evaluate(state, state.lastInteraction)
            val memory = assembler.assemble(state, drive, setOf("对话"))
            val timeAgentContext = GeneratedSpriteSkinStore.currentTimeAgentPromptContext(context)
            val basePrompt = PromptBuilder.buildSystemPromptWithMemory(state, memory, ownerAddressing)
            val systemPrompt = if (timeAgentContext.isBlank()) basePrompt else "$basePrompt\n\n$timeAgentContext"
            val fullPrompt = PromptBuilder.buildConversation(systemPrompt, history, message, ownerAddressing)
            val rawResponse = llmEngine.generate(fullPrompt)
            val parsedRaw = LlmResponseParser.parse(rawResponse)
            val parsed = parsedRaw.copy(
                text = GeneratedSpriteSkinStore.applyOwnerAddressing(parsedRaw.text, ownerAddressing)
            )

            chatRepository.addMessage(
                ChatMessage(role = ChatMessage.Role.PET, content = parsed.text, emotion = parsed.emotion)
            )

            val newState = state.copy(
                happiness = (state.happiness + parsed.statEffects.happiness).coerceIn(0, 100),
                affection = (state.affection + parsed.statEffects.affection).coerceIn(0, 100),
                currentEmotion = parsed.emotion,
                lastInteraction = System.currentTimeMillis()
            ).addXp(10)
            petRepository.updateState(newState)

            memoryManager.recordEpisode(
                description = "我回复了: \"${parsed.text.take(50)}\"",
                category = "CHAT",
                importance = 0.5f,
                emotion = parsed.emotion,
                tags = "对话"
            )
            recordChatToCareLoop(message, parsed.text)

            AgentAction.SayAndEmote(parsed.text, parsed.emotion)
        } catch (_: Exception) {
            val fallback = "呜...我脑子有点转不过来了，$ownerAddressing。"
            chatRepository.addMessage(ChatMessage(role = ChatMessage.Role.PET, content = fallback))
            recordChatToCareLoop(message, fallback)
            AgentAction.SayAndEmote(fallback, Emotion.SAD)
        }
    }

    private fun recordChatToCareLoop(userMessage: String, petReply: String) {
        careLoopRepository.recordChatTurn(
            userMessage = userMessage,
            petReply = petReply,
            currentAgentId = GeneratedSpriteSkinStore.currentAgentId(context)
        )
    }

    suspend fun slowThink(): AgentAction = withContext(Dispatchers.Default) {
        val state = petRepository.getState()
        val drive = DriveSystem.evaluate(state, state.lastInteraction)
        val ownerAddressing = GeneratedSpriteSkinStore.currentOwnerAddressing(context)
        currentDrive = drive

        if (drive.urgency < 0.4f) return@withContext AgentAction.DoNothing
        log("思考", "${drive.label} (紧迫度${("%.0f".format(drive.urgency * 100))}%)")

        val memory = assembler.assemble(state, drive)
        val perceptions = memory.recentPerceptions
        val episodes = memory.relevantEpisodes

        val text = generateDrivenSpeech(drive, state, perceptions, episodes, ownerAddressing)
            ?: return@withContext AgentAction.DoNothing

        val emotion = driveToEmotion(drive)
        return@withContext AgentAction.SayAndEmote(text, emotion)
    }

    suspend fun periodicReflection() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (now - lastReflectionTime < 3_600_000) return@withContext
        lastReflectionTime = now

        val oneDayAgo = now - 86_400_000L
        val episodes = memoryManager.run {
            val dao = this
            // Use getUnconsolidated through episodeDao
            dailyMaintenance()
        }

        val sevenDaysAgo = now - 7 * 86_400_000L
        try {
            val recent = withContext(Dispatchers.IO) {
                val dao = (memoryManager as? Any) // reflection engine handles directly
            }
            // Delegate to reflection engine which has its own dao access
        } catch (_: Exception) {}
    }

    private fun generateDrivenSpeech(
        drive: com.pet.desktop.domain.model.Drive,
        state: PetState,
        perceptions: List<String>,
        episodes: List<String>,
        ownerAddressing: String
    ): String? {
        val templates = when (drive.type) {
            com.pet.desktop.domain.model.DriveType.HUNGER -> listOf(
                "肚子好饿...", "$ownerAddressing~喂我嘛~", "好想吃东西呀！",
                if (episodes.any { "喂" in it }) "上次吃东西是好久以前了..." else "饿..."
            )
            com.pet.desktop.domain.model.DriveType.LONELINESS -> listOf(
                "$ownerAddressing...在哪里呀...", "好无聊啊...来陪我玩嘛~",
                "一个人待着好寂寞...",
                if (perceptions.isEmpty()) "$ownerAddressing 都不理我了..." else "$ownerAddressing？"
            )
            com.pet.desktop.domain.model.DriveType.REST -> listOf(
                "好困...想睡觉...", "精力快用光了...", "让我休息一下嘛~"
            )
            com.pet.desktop.domain.model.DriveType.PLAYFULNESS -> listOf(
                "好无聊！来玩嘛！", "精力充沛！想玩！", "$ownerAddressing~来逗我玩呀~"
            )
            com.pet.desktop.domain.model.DriveType.CARE_FOR_OWNER -> {
                val recent = episodes.firstOrNull() ?: ""
                listOf(
                    "$ownerAddressing 还好吗？",
                    if ("不开心" in recent || "难过" in recent) "$ownerAddressing 看起来不太开心...怎么了？" else "$ownerAddressing 今天辛苦了~",
                    "我一直在这里陪你哦~"
                )
            }
            com.pet.desktop.domain.model.DriveType.ATTENTION_SEEKING -> listOf(
                "$ownerAddressing！看我！", "在这里在这里！", "哼！都不看我！"
            )
            com.pet.desktop.domain.model.DriveType.CURIOSITY -> listOf(
                "$ownerAddressing 在做什么呢？", "好好奇~", "外面是什么样的？"
            )
            com.pet.desktop.domain.model.DriveType.SELF_EXPRESSION -> listOf(
                "~", "嘿嘿~", "今天天气怎么样呀？", "啦啦啦~"
            )
        }

        return if (drive.urgency > 0.3f) templates.random() else null
    }

    private fun driveToEmotion(drive: com.pet.desktop.domain.model.Drive): Emotion = when (drive.type) {
        com.pet.desktop.domain.model.DriveType.HUNGER -> Emotion.SAD
        com.pet.desktop.domain.model.DriveType.LONELINESS -> Emotion.SAD
        com.pet.desktop.domain.model.DriveType.REST -> Emotion.SLEEPY
        com.pet.desktop.domain.model.DriveType.PLAYFULNESS -> Emotion.EXCITED
        com.pet.desktop.domain.model.DriveType.CARE_FOR_OWNER -> Emotion.NEUTRAL
        com.pet.desktop.domain.model.DriveType.ATTENTION_SEEKING -> Emotion.ANGRY
        com.pet.desktop.domain.model.DriveType.CURIOSITY -> Emotion.SURPRISED
        com.pet.desktop.domain.model.DriveType.SELF_EXPRESSION -> Emotion.HAPPY
    }

    private fun fallbackResponse(ownerAddressing: String): String = listOf(
        "喵~ 我听到你说的啦，$ownerAddressing！", "嗯嗯！$ownerAddressing 说得对~",
        "呜...我还在学习怎么回答呢", "喵喵？", "$ownerAddressing~陪我玩嘛！"
    ).random()
}
