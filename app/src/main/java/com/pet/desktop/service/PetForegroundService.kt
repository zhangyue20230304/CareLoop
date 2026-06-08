package com.pet.desktop.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.pet.desktop.R
import com.pet.desktop.agent.AgentAction
import com.pet.desktop.agent.PetAgent
import com.pet.desktop.careloop.voice.TimeAgentVoiceProfileStore
import com.pet.desktop.careloop.voice.VoiceReplyManager
import com.pet.desktop.domain.model.Emotion
import com.pet.desktop.domain.repository.PetRepository
import com.pet.desktop.domain.usecase.DecayStatsUseCase
import com.pet.desktop.domain.usecase.SelectAnimationUseCase
import com.pet.desktop.sensor.EnvironmentSensor
import com.pet.desktop.ui.main.MainActivity
import com.pet.desktop.ui.overlay.PetOverlayManager
import com.pet.desktop.util.Constants
import com.pet.desktop.util.GeneratedSpriteSkinStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class PetForegroundService : Service() {

    @Inject lateinit var selectAnimationUseCase: SelectAnimationUseCase
    @Inject lateinit var decayStatsUseCase: DecayStatsUseCase
    @Inject lateinit var petRepository: PetRepository
    @Inject lateinit var environmentSensor: EnvironmentSensor
    @Inject lateinit var petAgent: PetAgent
    @Inject lateinit var voiceReplyManager: VoiceReplyManager
    @Inject lateinit var voiceProfileStore: TimeAgentVoiceProfileStore

    private var overlayManager: PetOverlayManager? = null
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    private var isObservingState = false
    private var emotionResetJob: Job? = null
    private var lastSummonGreetingAt = 0L

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        overlayManager = PetOverlayManager(
            context = this,
            onPetTapped = ::onPetTapped,
            onMessageSent = ::onMessageSent,
            onFeedTapped = ::onFeedTapped,
            onPlayTapped = ::onPlayTapped,
            onRestTapped = ::onRestTapped
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                overlayManager?.hidePet()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RELOAD_SKIN -> {
                overlayManager?.reloadSkin()
                return START_STICKY
            }
        }

        startForeground(Constants.NOTIFICATION_ID, createNotification())
        overlayManager?.showPet()
        if (intent?.action == ACTION_START || intent?.getBooleanExtra(EXTRA_SHOW_SUMMON_GREETING, false) == true) {
            showSummonGreeting()
        }

        if (!isObservingState) {
            isObservingState = true
            startStateObservation()
            startStatDecayLoop()
            startAgentSlowThinkLoop()
            startSensorPerception()
            startLive2dFaceTracking()
        }

        return START_STICKY
    }

    override fun onDestroy() {
        environmentSensor.stop()
        overlayManager?.hidePet()
        overlayManager = null
        serviceJob.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // --- Callbacks ---

    private fun onPetTapped() {
        val mgr = overlayManager ?: return
        if (mgr.isChatDialogOpen()) {
            mgr.hideChatDialog()
        } else {
            mgr.showChatDialog()
        }
    }

    private fun onMessageSent(message: String) {
        val mgr = overlayManager ?: return
        mgr.addChatMessage("你", message)

        serviceScope.launch {
            try {
                android.util.Log.d("PetService", "onChat starting for: ${message.take(20)}")
                val action = petAgent.onChat(message)
                android.util.Log.d("PetService", "onChat result: $action")
                executeAction(action)
                scheduleEmotionReset()
            } catch (e: Exception) {
                android.util.Log.e("PetService", "onChat failed: ${e.javaClass.simpleName}: ${e.message}", e)
                mgr.addChatMessage("小宠", "呜...我脑子有点转不过来了")
            }
        }
    }

    private fun onFeedTapped() {
        serviceScope.launch {
            val state = petRepository.getState()
            petRepository.updateState(
                state.copy(
                    hunger = (state.hunger + 20).coerceAtMost(100),
                    currentEmotion = Emotion.HAPPY
                ).addXp(5)
            )
            overlayManager?.showBubble("好吃好吃~谢谢主人！")
            scheduleEmotionReset()
        }
    }

    private fun onPlayTapped() {
        serviceScope.launch {
            val state = petRepository.getState()
            petRepository.updateState(
                state.copy(
                    happiness = (state.happiness + 15).coerceAtMost(100),
                    energy = (state.energy - 10).coerceAtLeast(0),
                    currentEmotion = Emotion.HAPPY
                ).addXp(5)
            )
            overlayManager?.showBubble("好开心~再来再来！")
            scheduleEmotionReset()
        }
    }

    private fun onRestTapped() {
        serviceScope.launch {
            val state = petRepository.getState()
            petRepository.updateState(
                state.copy(
                    energy = (state.energy + 30).coerceAtMost(100),
                    currentEmotion = Emotion.SLEEPY
                )
            )
            overlayManager?.showBubble("zzZ...让我睡一会...")
            scheduleEmotionReset()
        }
    }

    // --- Background loops ---

    private fun startStateObservation() {
        serviceScope.launch {
            petRepository.observeState().collect { state ->
                val animation = selectAnimationUseCase(state)
                overlayManager?.updateAnimation(animation, state.growthStage)
                overlayManager?.updateStatusPanel(state)
                overlayManager?.updateLive2dState(state)
            }
        }
    }

    private fun startStatDecayLoop() {
        serviceScope.launch {
            while (isActive) {
                delay(Constants.STAT_DECAY_INTERVAL_MS)
                try {
                    decayStatsUseCase()
                } catch (_: Exception) {}
            }
        }
    }

    private fun startAgentSlowThinkLoop() {
        serviceScope.launch {
            while (isActive) {
                delay(30_000)
                try {
                    val action = petAgent.slowThink()
                    if (action !is AgentAction.DoNothing) {
                        executeAction(action)
                        scheduleEmotionReset()
                    }
                } catch (_: Exception) {}
            }
        }
    }

    private fun startSensorPerception() {
        environmentSensor.start(serviceScope)
        serviceScope.launch {
            environmentSensor.events.collect { event ->
                try {
                    val action = petAgent.onSensorEvent(event)
                    val state = petRepository.getState()
                    if (action is AgentAction.SayAndEmote) {
                        petRepository.updateState(
                            state.copy(
                                happiness = (state.happiness + (action.statChanges["happiness"] ?: 0)).coerceIn(0, 100),
                                energy = (state.energy + (action.statChanges["energy"] ?: 0)).coerceIn(0, 100),
                                affection = (state.affection + (action.statChanges["affection"] ?: 0)).coerceIn(0, 100),
                                currentEmotion = action.emotion
                            ).addXp(2)
                        )
                        overlayManager?.showBubble(action.text)
                        scheduleEmotionReset()
                    }
                } catch (_: Exception) {}
            }
        }
    }

    private fun startLive2dFaceTracking() {
        serviceScope.launch {
            environmentSensor.faceParams.collect { face ->
                overlayManager?.updateLive2dFace(face)
            }
        }
    }

    private fun executeAction(action: AgentAction) {
        when (action) {
            is AgentAction.Say -> overlayManager?.showBubble(action.text)
            is AgentAction.Emote -> { /* handled by state observation */ }
            is AgentAction.SayAndEmote -> {
                overlayManager?.addChatMessage("小宠", action.text)
                overlayManager?.showBubble(action.text)
                speakPetReply(action.text)
            }
            is AgentAction.DoNothing -> {}
        }
    }

    private fun speakPetReply(text: String) {
        serviceScope.launch {
            runCatching {
                voiceReplyManager.speakReply(
                    replyText = text,
                    profile = voiceProfileStore.currentProfile()
                )
            }
        }
    }

    private fun showSummonGreeting() {
        val now = System.currentTimeMillis()
        if (now - lastSummonGreetingAt < 2_000L) return
        lastSummonGreetingAt = now
        val ownerAddressing = GeneratedSpriteSkinStore.currentOwnerAddressing(this)
            .trim()
            .takeIf { it.isNotBlank() && it != "主人" && it != "涓讳汉" }
            ?: "您"
        val greeting = "$ownerAddressing，今天也一起好好吃饭，慢慢散步吧。"
        serviceScope.launch {
            delay(500)
            overlayManager?.showBubble(greeting)
            speakPetReply(greeting)
            runCatching {
                val state = petRepository.getState()
                petRepository.updateState(state.copy(currentEmotion = Emotion.HAPPY).addXp(1))
                scheduleEmotionReset()
            }
        }
    }

    private fun scheduleEmotionReset() {
        emotionResetJob?.cancel()
        emotionResetJob = serviceScope.launch {
            delay(Constants.EMOTION_RESET_DELAY_MS)
            try {
                val state = petRepository.getState()
                if (state.currentEmotion != Emotion.NEUTRAL) {
                    petRepository.updateState(state.copy(currentEmotion = Emotion.NEUTRAL))
                }
            } catch (_: Exception) {}
        }
    }

    // --- Notification ---

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            Constants.NOTIFICATION_CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "伴岁AI运行中"
            setShowBadge(false)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun createNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, PetForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val pendingStop = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, Constants.NOTIFICATION_CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setSmallIcon(R.drawable.pet_placeholder)
            .setContentIntent(pendingOpen)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "停止", pendingStop)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_START = "com.pet.desktop.START_PET"
        const val ACTION_STOP = "com.pet.desktop.STOP_PET"
        const val ACTION_RELOAD_SKIN = "com.pet.desktop.RELOAD_SKIN"
        private const val EXTRA_SHOW_SUMMON_GREETING = "show_summon_greeting"

        fun reloadSkin(context: Context) {
            val intent = Intent(context, PetForegroundService::class.java).apply {
                action = ACTION_RELOAD_SKIN
            }
            context.startService(intent)
        }

        fun start(context: Context) {
            val intent = Intent(context, PetForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SHOW_SUMMON_GREETING, true)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, PetForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
