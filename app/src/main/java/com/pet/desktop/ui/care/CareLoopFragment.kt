package com.pet.desktop.ui.care

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.pet.desktop.R
import com.pet.desktop.careloop.agent.AgentDispatcher
import com.pet.desktop.careloop.agent.CareLoopEvent
import com.pet.desktop.careloop.diary.DailyDiaryEntry
import com.pet.desktop.careloop.memory.CareLoopMemoryBridge
import com.pet.desktop.careloop.reminder.LifeReminderGenerator
import com.pet.desktop.careloop.stats.LifeStatsAggregator
import com.pet.desktop.careloop.stats.LifeStatsRecord
import com.pet.desktop.careloop.voice.TimeAgentVoiceProfileStore
import com.pet.desktop.careloop.voice.VoiceReplyManager
import com.pet.desktop.data.ai.ArkApiClient
import com.pet.desktop.util.GeneratedSpriteSkinStore
import com.google.android.material.button.MaterialButton
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class CareLoopFragment : Fragment() {

    @Inject lateinit var arkApiClient: ArkApiClient
    @Inject lateinit var careLoopMemoryBridge: CareLoopMemoryBridge
    @Inject lateinit var agentDispatcher: AgentDispatcher
    @Inject lateinit var voiceReplyManager: VoiceReplyManager
    @Inject lateinit var voiceProfileStore: TimeAgentVoiceProfileStore
    private val reminderGenerator = LifeReminderGenerator()
    private val statsAggregator = LifeStatsAggregator()

    private var pendingPhotoUri: Uri? = null
    private var pendingPhotoValue: String? = null

    private data class HabitPreset(
        val type: String,
        val title: String,
        val content: String,
        val targetCount: Int,
        val unit: String
    )

    private data class HabitProgress(
        val preset: HabitPreset,
        val doneCount: Int,
        val targetCount: Int,
        val unit: String
    )

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(requireContext(), "需要相机权限才能拍照记录", Toast.LENGTH_SHORT).show()
    }


    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val message = if (success && pendingPhotoValue != null) {
            "照片已暂存，可以补一句话后记到今天。"
        } else {
            pendingPhotoValue = null
            "这次没有保存照片，可以直接用文字记录。"
        }
        view?.findViewById<TextView>(R.id.tv_photo_state)?.text = message
    }

    private val uploadPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        pendingPhotoUri = uri
        pendingPhotoValue = uri.toString()
        view?.findViewById<TextView>(R.id.tv_photo_state)?.text = "已选择相册照片，可以继续补充描述。"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_care_loop, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<Button>(R.id.btn_start_day).setOnClickListener { startDay() }
        view.findViewById<Button>(R.id.btn_end_day).setOnClickListener { endDay() }
        view.findViewById<Button>(R.id.btn_take_care_photo).setOnClickListener { requestCamera() }
        view.findViewById<Button>(R.id.btn_upload_care_photo).setOnClickListener { uploadPhotoLauncher.launch("image/*") }
        view.findViewById<Button>(R.id.btn_save_care_entry).setOnClickListener { saveNaturalEntry(view) }
        view.findViewById<Button>(R.id.btn_reminder_done).setOnClickListener { updateLatestReminder("done") }
        view.findViewById<Button>(R.id.btn_reminder_snooze).setOnClickListener { updateLatestReminder("snoozed") }
        view.findViewById<Button>(R.id.btn_reminder_dismiss).setOnClickListener { updateLatestReminder("dismissed") }
        view.findViewById<Button>(R.id.btn_habit_water).setOnClickListener { recordHabitProgress("drink_water") }
        view.findViewById<Button>(R.id.btn_habit_medicine).setOnClickListener { recordHabitProgress("medicine_check") }
        view.findViewById<Button>(R.id.btn_habit_rest).setOnClickListener { recordHabitProgress("rest") }
        view.findViewById<Button>(R.id.btn_habit_outing).setOnClickListener { recordHabitProgress("go_out") }
        view.findViewById<Button>(R.id.btn_generate_daily_summary).setOnClickListener {
            prefs().edit().putBoolean(summaryKey(), true).apply()
            render()
        }
        view.findViewById<Button>(R.id.btn_clear_care_today).setOnClickListener {
            prefs().edit()
                .remove(todayKey())
                .remove(sessionStartedKey())
                .remove(sessionEndedKey())
                .remove(summaryKey())
                .remove(remindersKey())
                .apply()
            pendingPhotoValue = null
            render()
        }
        ensureDayStartedIfNeeded()
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
    }


    private fun ensureDayStartedIfNeeded() {
        if (!prefs().contains(sessionStartedKey()) && loadEntries().length() > 0) {
            prefs().edit().putLong(sessionStartedKey(), System.currentTimeMillis()).apply()
        }
    }

    private fun startDay() {
        prefs().edit()
            .putLong(sessionStartedKey(), System.currentTimeMillis())
            .remove(sessionEndedKey())
            .remove(summaryKey())
            .apply()
        Toast.makeText(requireContext(), "今天开始了，我会帮您慢慢记。", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun endDay() {
        if (!prefs().contains(sessionStartedKey())) startDay()
        prefs().edit()
            .putLong(sessionEndedKey(), System.currentTimeMillis())
            .putBoolean(summaryKey(), true)
            .apply()
        Toast.makeText(requireContext(), "今天已整理，可以查看小结。", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun updateLatestReminder(status: String) {
        val reminders = loadReminders()
        var updatedIndex = -1
        for (i in reminders.length() - 1 downTo 0) {
            val item = reminders.getJSONObject(i)
            if (item.optString("status", "pending") in setOf("pending", "snoozed")) {
                when (status) {
                    "done" -> {
                        item.put("status", "done")
                        item.put("doneCount", item.optInt("doneCount") + 1)
                        item.put("completedAt", System.currentTimeMillis())
                    }
                    "snoozed" -> {
                        item.put("status", "pending")
                        item.put("snoozeCount", item.optInt("snoozeCount") + 1)
                        item.put("lastSnoozedAt", System.currentTimeMillis())
                    }
                    "dismissed" -> {
                        item.put("status", "dismissed")
                        item.put("dismissCount", item.optInt("dismissCount") + 1)
                        item.put("dismissedAt", System.currentTimeMillis())
                    }
                    else -> item.put("status", status)
                }
                item.put("updatedAt", System.currentTimeMillis())
                val history = item.optJSONArray("actionHistory") ?: JSONArray()
                history.put(JSONObject().apply {
                    put("action", status)
                    put("createdAt", System.currentTimeMillis())
                })
                item.put("actionHistory", history)
                updatedIndex = i
                break
            }
        }
        if (updatedIndex < 0) {
            Toast.makeText(requireContext(), "现在没有待处理的小提醒。", Toast.LENGTH_SHORT).show()
            return
        }
        prefs().edit().putString(remindersKey(), reminders.toString()).apply()
        val message = when (status) {
            "done" -> "已记为完成。"
            "snoozed" -> "好，我晚点再提醒您。"
            "dismissed" -> "已关闭这条提醒。"
            else -> "已更新。"
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        render()
    }

    private fun recordHabitProgress(type: String) {
        val preset = habitPresets().firstOrNull { it.type == type } ?: return
        val reminders = loadReminders()
        val now = System.currentTimeMillis()
        val item = findHabitReminder(reminders, type) ?: JSONObject().apply {
            put("id", "habit_${type}_${dateFormat().format(Date(now))}")
            put("userId", "local_elder")
            put("kind", "habit")
            put("sourceRecordId", JSONObject.NULL)
            put("type", preset.type)
            put("title", preset.title)
            put("content", preset.content)
            put("status", "tracking")
            put("safetyLevel", "life_advice")
            put("targetCount", preset.targetCount)
            put("unit", preset.unit)
            put("doneCount", 0)
            put("snoozeCount", 0)
            put("dismissCount", 0)
            put("actionHistory", JSONArray())
            put("createdAt", now)
            put("updatedAt", now)
            reminders.put(this)
        }
        val nextCount = item.optInt("doneCount", 0) + 1
        item.put("kind", "habit")
        item.put("status", "tracking")
        item.put("targetCount", item.optInt("targetCount", preset.targetCount))
        item.put("unit", item.optString("unit", preset.unit))
        item.put("doneCount", nextCount)
        item.put("lastDoneAt", now)
        item.put("updatedAt", now)
        val history = item.optJSONArray("actionHistory") ?: JSONArray()
        history.put(JSONObject().apply {
            put("action", "done")
            put("habitType", preset.type)
            put("count", nextCount)
            put("createdAt", now)
        })
        item.put("actionHistory", history)
        prefs().edit().putString(remindersKey(), reminders.toString()).apply()
        Toast.makeText(
            requireContext(),
            "已记下：${preset.title} $nextCount/${item.optInt("targetCount", preset.targetCount)}${preset.unit}",
            Toast.LENGTH_SHORT
        ).show()
        render()
    }

    private fun requestCamera() {
        val ctx = requireContext()
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        val ctx = requireContext()
        val photoFile = File(ctx.cacheDir, "careloop_${System.currentTimeMillis()}.jpg")
        pendingPhotoValue = photoFile.absolutePath
        pendingPhotoUri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", photoFile)
        cameraLauncher.launch(pendingPhotoUri)
    }


    private fun saveNaturalEntry(view: View) {
        if (!prefs().contains(sessionStartedKey())) startDay()
        val noteView = view.findViewById<EditText>(R.id.et_entry_note)
        val note = noteView.text?.toString()?.trim().orEmpty()
        val glucoseValue = view.findViewById<EditText>(R.id.et_glucose_value).text?.toString()?.trim().orEmpty()
        if (note.isBlank() && pendingPhotoValue == null && glucoseValue.isBlank()) {
            Toast.makeText(requireContext(), "先拍照、上传图片，或写一段今天发生的事。", Toast.LENGTH_SHORT).show()
            return
        }

        val photoValue = pendingPhotoValue
        val descriptionSource = if (photoValue != null && note.isNotBlank()) {
            "图片和文字"
        } else if (photoValue != null) {
            "图片"
        } else {
            "文字"
        }
        val saveButton = view.findViewById<Button>(R.id.btn_save_care_entry)
        val aiState = view.findViewById<TextView>(R.id.tv_ai_understanding)
        saveButton.isEnabled = false
        saveButton.text = "理解中"
        aiState.text = if (photoValue != null) "正在理解图片，生成今日小记..." else "正在整理这段补充..."

        lifecycleScope.launch {
            try {
                val understanding = if (photoValue != null) analyzePhoto(photoValue, note) else null
                val sceneType = understanding?.sceneType ?: inferSceneType(note, glucoseValue, photoValue)
                val type = displayTypeForScene(sceneType, glucoseValue)
                val imageNarration = understanding?.narration.orEmpty()
                val description = buildEntryDescription(imageNarration, note, type)

                val acknowledgement = addEntry(
                    type = type,
                    note = description,
                    photoValue = photoValue,
                    descriptionSource = descriptionSource,
                    imageNarration = imageNarration,
                    aiSceneType = sceneType,
                    aiTimeBucket = currentTimeBucket(),
                    voiceSupplementText = null,
                    glucoseValue = glucoseValue
                )
                noteView.setText("")
                noteView.tag = null
                view.findViewById<EditText>(R.id.et_glucose_value).setText("")
                pendingPhotoValue = null
                view.findViewById<TextView>(R.id.tv_photo_state)?.text = ""
                aiState.text = acknowledgement
                voiceReplyManager.speakReply(
                    replyText = acknowledgement,
                    profile = voiceProfileStore.currentProfile(),
                    autoPlay = true
                )
                Toast.makeText(requireContext(), "已记到今天的 CareLoop。", Toast.LENGTH_SHORT).show()
            } catch (error: Throwable) {
                aiState.text = "图片理解失败，可稍后重试：${error.message?.take(50)}"
                Toast.makeText(requireContext(), "保存失败：${error.message?.take(50)}", Toast.LENGTH_LONG).show()
            } finally {
                saveButton.isEnabled = true
                saveButton.text = "记到今天"
            }
        }
    }

    private suspend fun addEntry(
        type: String,
        note: String,
        photoValue: String?,
        descriptionSource: String,
        imageNarration: String = "",
        aiSceneType: String = "日常",
        aiTimeBucket: String = currentTimeBucket(),
        voiceSupplementText: String? = null,
        mealType: String? = null,
        mealAmount: String? = null,
        stapleAmount: String? = null,
        glucoseValue: String? = null,
        glucoseTiming: String? = null
    ): String {
        val entries = loadEntries()
        val timestamp = System.currentTimeMillis()
        val entryId = "entry_$timestamp"
        val entryJson = JSONObject().apply {
            put("id", entryId)
            put("userId", "local_elder")
            put("recordDate", dateFormat().format(Date(timestamp)))
            put("time", timeFormat().format(Date(timestamp)))
            put("timeOfDay", aiTimeBucket)
            put("createdAt", timestamp)
            put("updatedAt", timestamp)
            put("type", type)
            put("entryType", normalizeEntryType(type))
            put("eventType", eventTypeFor(type, note))
            put("note", note)
            put("descriptionSource", descriptionSource)
            put("sourceType", sourceTypeFor(photoValue, voiceSupplementText, note))
            put("imageNarration", imageNarration)
            put("transcript", voiceSupplementText ?: note)
            put("aiSceneType", aiSceneType)
            put("aiTimeBucket", aiTimeBucket)
            put("aiConfidence", if (imageNarration.isNotBlank()) 0.78 else 0.55)
            put("foods", JSONArray(extractFoods(listOf(imageNarration, note).joinToString(" "))))
            put("people", JSONArray(extractPeople(listOf(imageNarration, note).joinToString(" "))))
            put("moodTags", JSONArray(extractMoodTags(note)))
            put("todoItems", JSONArray(extractTodoItems(note)))
            extractExpenseAmount(note)?.let { put("expenseAmount", it) }
            put("bodyStatus", extractBodyStatus(note))
            put("location", extractLocation(note))
            put("aiSummary", buildEntryDescription(imageNarration, note, type))
            put("visibility", "private")
            put("shareEnabled", false)
            voiceSupplementText?.let { put("voiceSupplementText", it) }
            put("photo", photoValue != null)
            if (photoValue != null) {
                put("photoPath", photoValue)
                put("photoUrls", JSONArray(listOf(photoValue)))
                put("photoCaption", buildPhotoCaption(type, note))
            }
            mealType?.let { put("mealType", it) }
            mealAmount?.let { put("mealAmount", it) }
            stapleAmount?.let { put("stapleAmount", it) }
            glucoseValue?.takeIf { it.isNotBlank() }?.let {
                put("glucoseValue", it)
                put("glucoseUnit", "mmol/L")
                put("glucoseTiming", glucoseTiming ?: aiTimeBucket)
                put("glucoseRiskLevel", glucoseRiskLevel(it))
            }
            put("dietStructureSummary", buildDietStructureSummary(type, listOf(imageNarration, note).joinToString(" "), mealAmount, stapleAmount))
        }
        entries.put(entryJson)
        val reminders = loadReminders()
        reminderGenerator.generate(
            recordId = entryId,
            eventType = entryJson.optString("eventType"),
            note = listOf(imageNarration, note).joinToString(" "),
            todoItems = jsonArrayToStrings(entryJson.optJSONArray("todoItems"))
        ).forEach { reminder ->
            reminders.put(JSONObject().apply {
                put("id", "reminder_${entryId}_${reminders.length()}")
                put("userId", "local_elder")
                put("sourceRecordId", reminder.sourceRecordId)
                put("type", reminder.type)
                put("title", reminder.title)
                put("content", reminder.content)
                put("status", reminder.status)
                put("safetyLevel", reminder.safetyLevel)
                put("doneCount", 0)
                put("snoozeCount", 0)
                put("dismissCount", 0)
                put("actionHistory", JSONArray())
                put("createdAt", timestamp)
                put("updatedAt", timestamp)
            })
        }
        prefs().edit()
            .putString(todayKey(), entries.toString())
            .putString(remindersKey(), reminders.toString())
            .apply()
        val diaryEntry = DailyDiaryEntry(
            entryId = entryId,
            sessionId = dateFormat().format(Date()),
            createdAt = timestamp,
            sourceTypes = buildList {
                if (photoValue != null) add("photo")
                if (note.isNotBlank()) add("text")
                if (imageNarration.isNotBlank()) add("vision_ai")
            },
            photoUri = photoValue,
            imageNarration = imageNarration.takeIf { it.isNotBlank() },
            voiceText = voiceSupplementText,
            manualText = note.takeIf { it.isNotBlank() && voiceSupplementText == null },
            finalNote = note,
            sceneType = normalizeEntryType(type),
            timeBucket = aiTimeBucket,
            photoCaption = entryJson.optString("photoCaption").takeIf { it.isNotBlank() },
            relatedAgentId = currentTimeAgentId()
        )
        val result = careLoopMemoryBridge.indexEntry(diaryEntry)
        val dispatch = agentDispatcher.dispatch(
            CareLoopEvent(
                eventId = entryId,
                source = "careloop_record",
                rawText = note,
                imageUri = photoValue,
                imageNarration = imageNarration.takeIf { it.isNotBlank() },
                sceneType = aiSceneType,
                createdAt = timestamp,
                currentAgentId = currentTimeAgentId(),
                metadata = buildMap {
                    put("descriptionSource", descriptionSource)
                    glucoseValue?.takeIf { it.isNotBlank() }?.let { put("glucoseValue", it) }
                    voiceSupplementText?.takeIf { it.isNotBlank() }?.let { put("voiceSupplementText", it) }
                }
            )
        )
        render()
        return listOf(result.acknowledgement, dispatch.replyText)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")
    }

    private data class ImageUnderstanding(
        val narration: String,
        val sceneType: String
    )

    private suspend fun analyzePhoto(photoValue: String, note: String): ImageUnderstanding {
        val bytes = withContext(Dispatchers.IO) { readImageBytes(photoValue) }
        if (!arkApiClient.isVisionAvailable()) {
            return fallbackImageUnderstanding(note, photoValue)
        }
        return try {
            val response = arkApiClient.generateVisionText(
                prompt = """
                    请用中文理解这张图片，用于 CareLoop 一日日记。
                    不要写成报告，先生成一段自然、温和的照片理解文字。
                    请按以下格式输出：
                    场景：饮食/旧照/外出/健康读数/检查单/家庭/普通生活
                    照片理解：一句自然描述，说明图片里发生了什么
                    日记素材：一句可以放进今天小记里的温柔表述
                    健康线索：如果有饮食或健康读数，给出粗略线索；没有就写无

                    用户可选补充：${note.ifBlank { "无" }}
                """.trimIndent(),
                imageBytes = bytes,
                mimeType = mimeTypeForPhoto(photoValue)
            )
            val scene = response.lineValue("场景").ifBlank { inferSceneType(response, "", photoValue) }
            val narration = response.lineValue("照片理解")
                .ifBlank { response.lineValue("日记素材") }
                .ifBlank { response.take(120) }
            ImageUnderstanding(narration = narration, sceneType = scene.normalizeSceneType())
        } catch (_: Throwable) {
            fallbackImageUnderstanding(note, photoValue)
        }
    }

    private fun String.lineValue(label: String): String =
        lineSequence()
            .firstOrNull { it.trim().startsWith("$label：") || it.trim().startsWith("$label:") }
            ?.substringAfter("：")
            ?.substringAfter(":")
            ?.trim()
            .orEmpty()

    private fun String.normalizeSceneType(): String {
        val value = lowercase()
        return when {
            contains("餐") || contains("饮") || value.contains("meal") -> "饮食"
            contains("旧照") || contains("回忆") || (contains("照片") && contains("老")) -> "回忆"
            contains("健康") || contains("血糖") || contains("读数") || contains("检查") -> "健康"
            contains("外出") || contains("公园") || contains("路") -> "外出"
            contains("家庭") || contains("家人") -> "日常"
            else -> "日常"
        }
    }

    private fun fallbackImageUnderstanding(note: String, photoValue: String): ImageUnderstanding {
        val scene = inferSceneType(note, "", photoValue)
        val narration = when (scene) {
            "饮食" -> "这张饮食照片已经记下来了，今天的一餐有了一个清楚的片段。"
            "回忆" -> "这张照片像是一段值得慢慢回看的记忆。"
            "健康" -> "这张图片可能包含健康相关线索，可以作为今日照护记录。"
            else -> "这张照片记录了今天的一个生活片段。"
        }
        return ImageUnderstanding(narration, scene)
    }

    private fun inferSceneType(note: String, glucoseValue: String, photoValue: String?): String {
        val text = note.lowercase()
        return when {
            glucoseValue.isNotBlank() || text.contains("血糖") || text.contains("药") || text.contains("检查") -> "健康"
            listOf("餐", "菜", "粥", "面", "鸡蛋", "米饭", "午餐", "早餐", "晚餐").any { note.contains(it) } -> "饮食"
            listOf("以前", "小时候", "老照片", "想起", "回忆").any { note.contains(it) } -> "回忆"
            listOf("出门", "公园", "散步", "天气").any { note.contains(it) } -> "外出"
            photoValue != null -> "日常"
            else -> "日常"
        }
    }

    private fun displayTypeForScene(sceneType: String, glucoseValue: String): String = when {
        glucoseValue.isNotBlank() -> "健康"
        sceneType == "饮食" -> "饮食照片"
        sceneType == "回忆" -> "回忆"
        sceneType == "健康" -> "健康"
        sceneType == "外出" -> "外出"
        else -> "日常"
    }

    private fun buildEntryDescription(imageNarration: String, note: String, type: String): String {
        val parts = mutableListOf<String>()
        if (imageNarration.isNotBlank()) parts += "AI 小记：$imageNarration"
        if (note.isNotBlank()) parts += "补充：$note"
        if (parts.isEmpty()) parts += when (type) {
            "健康" -> "补充了一条健康线索。"
            "饮食照片" -> "记录了一张饮食照片。"
            else -> "记录了今天的一个生活片段。"
        }
        return parts.joinToString("\n")
    }

    private fun readImageBytes(photoValue: String): ByteArray {
        val raw = if (photoValue.startsWith("content://")) {
            requireContext().contentResolver.openInputStream(Uri.parse(photoValue))?.use { it.readBytes() }
                ?: ByteArray(0)
        } else {
            File(photoValue).takeIf { it.exists() }?.readBytes() ?: ByteArray(0)
        }
        return compressForVision(raw)
    }

    private fun compressForVision(raw: ByteArray): ByteArray {
        if (raw.size <= 1_800_000) return raw
        val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return raw
        val scale = (1280f / maxOf(bitmap.width, bitmap.height)).coerceAtMost(1f)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
        } else {
            bitmap
        }
        return ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 84, out)
            out.toByteArray()
        }
    }

    private fun mimeTypeForPhoto(photoValue: String): String =
        if (photoValue.startsWith("content://")) {
            requireContext().contentResolver.getType(Uri.parse(photoValue)) ?: "image/jpeg"
        } else {
            "image/jpeg"
        }

    private fun currentTimeBucket(): String {
        val hour = java.util.Calendar.getInstance(Locale.CHINA).get(java.util.Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..10 -> "上午"
            in 11..13 -> "中午"
            in 14..17 -> "下午"
            else -> "晚上"
        }
    }

    private fun render() {
        val v = view ?: return
        val entries = loadEntries()
        val items = (0 until entries.length()).map { entries.getJSONObject(it) }
        val photoCount = items.count { it.optBoolean("photo") }
        val textCount = items.count { it.optString("descriptionSource").contains("文字") || it.optString("note").isNotBlank() }
        val mealCount = items.count { it.optString("entryType") == "饮食" || it.optString("type") == "饮食照片" }
        val healthCount = items.count { it.optString("entryType") == "健康" || it.has("glucoseValue") }
        val startedAt = prefs().getLong(sessionStartedKey(), 0L)
        val endedAt = prefs().getLong(sessionEndedKey(), 0L)
        val reminders = loadReminders()

        v.findViewById<TextView>(R.id.tv_companion_intro).text = buildCompanionIntro()
        v.findViewById<TextView>(R.id.tv_day_state).text = buildDayState(startedAt, endedAt, entries.length())
        v.findViewById<TextView>(R.id.tv_care_status).text = buildCareStatus(entries.length(), photoCount, textCount, mealCount, healthCount)
        v.findViewById<TextView>(R.id.tv_diary).text = buildDiary(entries)
        v.findViewById<TextView>(R.id.tv_health_summary).text = buildHealthAnalysis(entries, reminders)
        updateHabitButtons(v, reminders)
        v.findViewById<TextView>(R.id.tv_life_reminders).text = buildReminderSummary(reminders)
        v.findViewById<LinearLayout>(R.id.layout_reminder_actions).visibility =
            if (hasPendingReminder(reminders)) View.VISIBLE else View.GONE
        v.findViewById<TextView>(R.id.tv_life_stats).text = buildLifeStatsText()
        v.findViewById<TextView>(R.id.tv_family_summary).text = buildFamilySummary(entries)
    }

    private fun buildCompanionIntro(): String {
        val petPrefs = requireContext().getSharedPreferences("pet_config", Context.MODE_PRIVATE)
        val selectedSkin = petPrefs.getString("selected_skin", null)
        val profile = selectedSkin
            ?.takeIf { GeneratedSpriteSkinStore.isGeneratedSkin(it) }
            ?.let { GeneratedSpriteSkinStore.loadManifest(requireContext(), it) }

        return if (profile == null) {
            "今天想先记点什么？\n可以上传图片、拍照，或写一句话。我会帮您整理成今天的小片段。"
        } else {
            val relation = profile.familyRelation.ifBlank { "家人" }
            val period = profile.periodLabel.ifBlank { "某个时期" }
            val personality = profile.personalitySummary.ifBlank { "温和陪伴" }
            "当前陪伴形象：${profile.name}\n$relation / $period / $personality\n这条记录会进入今天的时间流，也会和宠物记忆连接起来。"
        }
    }

    private fun buildDayState(startedAt: Long, endedAt: Long, recordCount: Int): String = when {
        startedAt == 0L -> "今天还没开始记录。拍一张或写一句，就可以开始。"
        endedAt > 0L -> "今天的小日记已经整理好了，共 $recordCount 条。之后还可以补记。"
        else -> "今天进行中，已记录 $recordCount 条。可以随时拍照、上传照片，或写一句今天发生的事。"
    }

    private fun buildCareStatus(
        recordCount: Int,
        photoCount: Int,
        textCount: Int,
        mealCount: Int,
        healthCount: Int
    ): String =
        "今天已记录 $recordCount 条，其中图片 $photoCount 张、文字 $textCount 段。\n" +
            "饮食生活线索 $mealCount 条，身体状态和用药确认线索 $healthCount 条。"

    private fun buildMemoryAgentText(): String {
        val petPrefs = requireContext().getSharedPreferences("pet_config", Context.MODE_PRIVATE)
        val selectedSkin = petPrefs.getString("selected_skin", null)
        val profile = selectedSkin
            ?.takeIf { GeneratedSpriteSkinStore.isGeneratedSkin(it) }
            ?.let { GeneratedSpriteSkinStore.loadManifest(requireContext(), it) }

        if (profile == null) {
            return listOf(
                "时光档案小语录",
                "",
                "还没有选择时光 Agent。",
                "可以在首页“宠物形象库”通过拍照或相册选图，创建一个家人不同时期的陪伴形象。",
                "",
                "等照片和故事补充进来后，这里会生成更像回忆卡片的一句话。"
            ).joinToString("\n")
        }

        val entries = loadEntries()
        val archive = GeneratedSpriteSkinStore.archiveSummary(profile)
        val quote = buildTimeArchiveQuote(profile.name, archive)
        val bridge = buildTodayBridgeText(entries)
        val keywords = listOf(
            profile.familyRelation,
            profile.periodLabel,
            profile.personalitySummary
        ).filter { it.isNotBlank() }
            .joinToString("、")
            .ifBlank { "家人、照片、时光" }
        return listOf(
            "${profile.name}",
            "关键词：$keywords",
            "",
            quote,
            "",
            bridge,
            "",
            "这是一段由时光档案整理出的陪伴小语录。"
        ).joinToString("\n")
    }

    private fun buildTimeArchiveQuote(agentName: String, archive: String): String {
        val source = archive
            .replace("\n", " ")
            .split("。", "，", ";")
            .map { it.trim() }
            .firstOrNull { it.length >= 8 }
        return if (source != null) {
            val sentence = source.take(72)
            "$sentence。\n这些故事不用一次说完，CareLoop 会慢慢帮您收好。"
        } else {
            "这张照片还在等一个故事。\n可以先从一句简单的话开始：那时候的$agentName，最让您想起什么？"
        }
    }

    private fun buildTodayBridgeText(entries: JSONArray): String {
        val memory = findFirstEntryNote(entries, "回忆")
        if (!memory.isNullOrBlank()) {
            return "今日关联：今天这段回忆已经被轻轻放进小记里，之后也可以收藏成时光档案。"
        }
        for (i in entries.length() - 1 downTo 0) {
            val item = entries.getJSONObject(i)
            if (item.optBoolean("photo")) {
                return "今日关联：今天这张照片不只是一条记录，也可以成为以后回看的时光线索。"
            }
        }
        return "今日关联：今天的小事也值得留下，等以后回看时，会变成一段温柔的生活线索。"
    }

    private fun buildDiary(entries: JSONArray): String {
        if (entries.length() == 0) {
            return "今天还没有记录。\n可以先拍一张，或写一句今天发生的事。"
        }
        val lines = mutableListOf("今天的小记")
        for (i in 0 until entries.length()) {
            val item = entries.getJSONObject(i)
            val photo = if (item.optBoolean("photo")) "，带照片" else ""
            lines += "${item.optString("time")} ${item.optString("type")}$photo：${item.optString("note")}"
            item.optString("photoCaption").takeIf { it.isNotBlank() }?.let { lines += "照片配文：$it" }
        }
        lines += ""
        lines += if (prefs().getBoolean(summaryKey(), false)) {
            "今日小结：今天有 ${entries.length()} 条生活片段被记下。照片和文字已经整理成一篇可以慢慢回看的小日记。"
        } else {
            "可以点“整理今日”，把这些片段生成今天的小结。"
        }
        return lines.joinToString("\n")
    }

    private fun buildHealthAnalysis(entries: JSONArray, reminders: JSONArray): String {
        val items = (0 until entries.length()).map { entries.getJSONObject(it) }
        if (items.isEmpty() && reminders.length() == 0) {
            return "今天还没有足够的生活线索。\n可以先记录一张餐食、一次出门、一次休息，或一句身体感受。"
        }

        val reminderItems = (0 until reminders.length()).map { reminders.getJSONObject(it) }
        val oneOffReminderItems = reminderItems.filterNot(::isHabitReminder)
        val mealEntries = items.filter(::isMealEntry)
        val healthEntries = items.filter(::isHealthEntry)
        val outingEntries = items.filter(::isOutingEntry)
        val sleepEntries = items.filter(::isSleepEntry)
        val waterHabit = habitProgress(reminderItems, "drink_water")
        val medicineHabit = habitProgress(reminderItems, "medicine_check")
        val restHabit = habitProgress(reminderItems, "rest")
        val outingHabit = habitProgress(reminderItems, "go_out")
        val latestDiet = mealEntries.lastOrNull()
            ?.optString("dietStructureSummary")
            ?.takeIf { it.isNotBlank() }
        val foods = mealEntries
            .flatMap { jsonArrayToStrings(it.optJSONArray("foods")) }
            .distinct()
            .take(8)
        val glucoseValues = items
            .mapNotNull { it.optString("glucoseValue").takeIf { value -> value.isNotBlank() } }
        val bodyStatus = buildBodyStatusSummary(healthEntries)
        val waterReminderCount = oneOffReminderItems.count { it.optString("type") == "drink_water" }
        val waterDoneCount = waterHabit.doneCount + oneOffReminderItems
            .filter { it.optString("type") == "drink_water" }
            .sumOf { reminderDoneCount(it) }
        val doneCount = oneOffReminderItems.sumOf { reminderDoneCount(it) }
        val snoozeCount = oneOffReminderItems.sumOf { reminderSnoozeCount(it) }
        val dismissCount = oneOffReminderItems.sumOf { reminderDismissCount(it) }
        val pendingCount = oneOffReminderItems.count { isReminderActionable(it) }

        val lines = mutableListOf<String>()
        lines += "今日健康分析"
        lines += "生活小习惯：${buildHabitProgressLine(reminderItems)}"
        lines += if (mealEntries.isEmpty()) {
            "饮食：今天还没有餐食照片或饮食描述。"
        } else {
            buildString {
                append("饮食：已记录 ${mealEntries.size} 条餐食线索。")
                latestDiet?.let { append("\n$it") }
                if (foods.isNotEmpty()) append("\n看到的食物线索：${foods.joinToString("、")}。")
            }
        }
        lines += if (waterDoneCount > 0 || waterReminderCount > 0) {
            "饮水：已记录喝水 ${waterHabit.doneCount}/${waterHabit.targetCount}${waterHabit.unit}，自动提醒已完成 $waterDoneCount 次。"
        } else {
            "饮水：今天还没有喝水记录，可以先点一下“喝水”。"
        }
        lines += if (outingEntries.isEmpty() && outingHabit.doneCount == 0) {
            "出行活动：今天还没有出门、散步或采购线索。"
        } else {
            val latest = outingEntries.lastOrNull()?.optString("note")?.take(40)
            val latestText = latest?.let { "最近一条：$it" } ?: "今天已做出门确认。"
            "出行活动：出门确认 ${outingHabit.doneCount}/${outingHabit.targetCount}${outingHabit.unit}，生活线索 ${outingEntries.size} 条。$latestText"
        }
        lines += if (sleepEntries.isEmpty() && restHabit.doneCount == 0) {
            "睡眠休息：今天还没有睡眠或午休线索。"
        } else {
            val latest = sleepEntries.lastOrNull()?.optString("note")?.take(40)
            val latestText = latest?.let { "最近一条：$it" } ?: "今天已记录休息。"
            "睡眠休息：休息记录 ${restHabit.doneCount}/${restHabit.targetCount}${restHabit.unit}，睡眠休息线索 ${sleepEntries.size} 条。$latestText"
        }
        lines += buildString {
            append("身体与用药：$bodyStatus")
            append(" 用药确认 ${medicineHabit.doneCount}/${medicineHabit.targetCount}${medicineHabit.unit}。")
            if (glucoseValues.isNotEmpty()) append(" 血糖记录 ${glucoseValues.joinToString("、")} mmol/L。")
        }
        if (reminderItems.isNotEmpty()) {
            lines += "提醒处理：待处理 $pendingCount 条，已完成 $doneCount 次，稍后 $snoozeCount 次，关闭 $dismissCount 次。"
        }
        lines += buildHealthAnalysisAdvice(
            mealEntries = mealEntries,
            outingEntries = outingEntries,
            sleepEntries = sleepEntries,
            waterDoneCount = waterDoneCount,
            pendingCount = pendingCount
        )
        lines += "这些只是生活观察，不作为医疗判断。"
        return lines.joinToString("\n")
    }

    private fun buildFamilySummary(entries: JSONArray): String {
        val items = (0 until entries.length()).map { entries.getJSONObject(it) }
        val mealCount = items.count { it.optString("entryType") == "饮食" || it.optString("type") == "饮食照片" }
        val healthCount = items.count { it.optString("entryType") == "健康" || it.has("glucoseValue") }
        val memory = findFirstEntryNote(entries, "回忆")
        val mood = findFirstEntryNote(entries, "情绪")
        val shared = mutableListOf<String>()
        shared += "今日记录默认只自己可见，当前未开启分享。"
        shared += "今天已保存 ${entries.length()} 条生活片段，饮食生活线索 $mealCount 条，身体状态线索 $healthCount 条。"
        memory?.let { shared += "有一段回忆片段：${it.take(36)}" }
        mood?.let { shared += "有一段心情记录：${it.take(36)}" }
        shared += "后续如果开启亲友关联，可由您确认后再分享今日小结。"
        return shared.joinToString("\n")
    }

    private fun buildReminderSummary(reminders: JSONArray): String {
        val items = (0 until reminders.length()).map { reminders.getJSONObject(it) }
        val oneOffItems = items.filterNot(::isHabitReminder)
        val pendingCount = oneOffItems.count { isReminderActionable(it) }
        val doneCount = oneOffItems.sumOf { reminderDoneCount(it) }
        val snoozeCount = oneOffItems.sumOf { reminderSnoozeCount(it) }
        val dismissCount = oneOffItems.sumOf { reminderDismissCount(it) }
        if (oneOffItems.isEmpty()) {
            return "自动提醒：今天暂时没有新的提醒。记录一餐、出门计划或用药确认后，会生成温和的小提醒。"
        }
        val lines = mutableListOf<String>()
        lines += "自动提醒：共 ${oneOffItems.size} 条，待处理 $pendingCount 条，已完成 $doneCount 次，稍后 $snoozeCount 次，关闭 $dismissCount 次。"
        oneOffItems.sortedWith(
            compareBy<JSONObject> { reminderSortRank(it.optString("status", "pending")) }
                .thenBy { it.optLong("createdAt", 0L) }
        ).forEach { item ->
            lines += "${item.optString("title")}：${item.optString("content")}（${statusLabel(item.optString("status", "pending"))}${reminderCountText(item)}）"
        }
        return lines.joinToString("\n")
    }

    private fun updateHabitButtons(root: View, reminders: JSONArray) {
        val items = (0 until reminders.length()).map { reminders.getJSONObject(it) }
        updateHabitButton(root.findViewById<Button>(R.id.btn_habit_water), habitProgress(items, "drink_water"))
        updateHabitButton(root.findViewById<Button>(R.id.btn_habit_medicine), habitProgress(items, "medicine_check"))
        updateHabitButton(root.findViewById<Button>(R.id.btn_habit_rest), habitProgress(items, "rest"))
        updateHabitButton(root.findViewById<Button>(R.id.btn_habit_outing), habitProgress(items, "go_out"))
    }

    private fun updateHabitButton(button: Button, progress: HabitProgress) {
        val hint = when {
            progress.doneCount <= 0 -> "今天还没记录"
            progress.doneCount >= progress.targetCount -> "今天已记下"
            else -> "还差 ${progress.targetCount - progress.doneCount}${progress.unit}"
        }
        button.text = "${progress.preset.title}\n${progress.doneCount}/${progress.targetCount}${progress.unit}\n$hint"
        button.setTextColor(ContextCompat.getColor(button.context, R.color.care_text))
        if (button is MaterialButton) {
            val density = button.resources.displayMetrics.density
            val backgroundColor = if (progress.doneCount >= progress.targetCount) {
                R.color.care_success_bg
            } else {
                R.color.care_card
            }
            button.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(button.context, backgroundColor)
            )
            button.strokeColor = ColorStateList.valueOf(
                ContextCompat.getColor(button.context, R.color.care_text)
            )
            button.strokeWidth = (1f * density).toInt().coerceAtLeast(1)
            button.cornerRadius = (18f * density).toInt()
        } else {
            button.setBackgroundResource(
                if (progress.doneCount >= progress.targetCount) R.drawable.habit_card_done_bg else R.drawable.habit_card_bg
            )
        }
    }

    private fun hasPendingReminder(reminders: JSONArray): Boolean {
        for (i in 0 until reminders.length()) {
            if (isReminderActionable(reminders.getJSONObject(i))) return true
        }
        return false
    }

    private fun habitPresets(): List<HabitPreset> = listOf(
        HabitPreset(
            type = "drink_water",
            title = "喝水",
            content = "小口喝一点水，让今天的节奏更舒服。",
            targetCount = 6,
            unit = "杯"
        ),
        HabitPreset(
            type = "medicine_check",
            title = "用药确认",
            content = "按平时安排确认用药，不记录剂量，也不替代医嘱。",
            targetCount = 1,
            unit = "次"
        ),
        HabitPreset(
            type = "rest",
            title = "休息",
            content = "累了就歇一会儿，把休息也好好记下。",
            targetCount = 1,
            unit = "次"
        ),
        HabitPreset(
            type = "go_out",
            title = "出门确认",
            content = "出门前确认钥匙、手机和随身物品。",
            targetCount = 1,
            unit = "次"
        )
    )

    private fun buildHabitProgressLine(items: List<JSONObject>): String =
        habitPresets().joinToString("、") { preset ->
            val progress = habitProgress(items, preset.type)
            "${preset.title} ${progress.doneCount}/${progress.targetCount}${progress.unit}"
        }

    private fun habitProgress(items: List<JSONObject>, type: String): HabitProgress {
        val preset = habitPresets().first { it.type == type }
        val item = findHabitReminder(items, type)
        return HabitProgress(
            preset = preset,
            doneCount = item?.optInt("doneCount", 0) ?: 0,
            targetCount = item?.optInt("targetCount", preset.targetCount) ?: preset.targetCount,
            unit = item?.optString("unit", preset.unit)?.takeIf { it.isNotBlank() } ?: preset.unit
        )
    }

    private fun findHabitReminder(reminders: JSONArray, type: String): JSONObject? {
        for (i in 0 until reminders.length()) {
            val item = reminders.getJSONObject(i)
            if (isHabitReminder(item) && item.optString("type") == type) return item
        }
        return null
    }

    private fun findHabitReminder(items: List<JSONObject>, type: String): JSONObject? =
        items.firstOrNull { isHabitReminder(it) && it.optString("type") == type }

    private fun isHabitReminder(item: JSONObject): Boolean =
        item.optString("kind") == "habit" || item.optString("id").startsWith("habit_")

    private fun isMealEntry(item: JSONObject): Boolean =
        item.optString("entryType") == "饮食" ||
            item.optString("type") in listOf("饮食照片", "饮食") ||
            item.optString("eventType") == "meal"

    private fun isHealthEntry(item: JSONObject): Boolean {
        val text = entryFullText(item)
        return item.optString("entryType") == "健康" ||
            item.optString("type") == "健康" ||
            item.has("glucoseValue") ||
            item.optString("eventType") == "medicine" ||
            hasAny(text, "药", "用药", "血糖", "不舒服", "胃口", "精神")
    }

    private fun isOutingEntry(item: JSONObject): Boolean {
        val text = entryFullText(item)
        return item.optString("eventType") in listOf("activity", "shopping") ||
            hasAny(text, "出门", "买菜", "散步", "公园", "运动", "采购", "医院")
    }

    private fun isSleepEntry(item: JSONObject): Boolean {
        val text = entryFullText(item)
        return item.optString("eventType") == "sleep" ||
            hasAny(text, "睡", "午休", "困", "休息")
    }

    private fun entryFullText(item: JSONObject): String =
        listOf(
            item.optString("note"),
            item.optString("imageNarration"),
            item.optString("aiSummary"),
            item.optString("dietStructureSummary"),
            item.optString("bodyStatus")
        ).filter { it.isNotBlank() }.joinToString(" ")

    private fun buildHealthAnalysisAdvice(
        mealEntries: List<JSONObject>,
        outingEntries: List<JSONObject>,
        sleepEntries: List<JSONObject>,
        waterDoneCount: Int,
        pendingCount: Int
    ): String {
        val advice = mutableListOf<String>()
        if (mealEntries.isNotEmpty()) advice += "餐后可以慢慢走动一会儿。"
        if (waterDoneCount == 0) advice += "可以在手边放一杯水，想起来就小口喝一点。"
        if (outingEntries.isNotEmpty()) advice += "出门前记得确认钥匙、手机和随身物品。"
        if (sleepEntries.isEmpty()) advice += "如果下午觉得累，可以安排一小段安静休息。"
        if (pendingCount > 0) advice += "还有小提醒没处理，可以按自己的节奏慢慢来。"
        return "温和建议：" + advice.ifEmpty { listOf("今天的记录已经收好，保持舒服的节奏就好。") }.joinToString("")
    }

    private fun isReminderActionable(item: JSONObject): Boolean =
        !isHabitReminder(item) && item.optString("status", "pending") in setOf("pending", "snoozed")

    private fun reminderDoneCount(item: JSONObject): Int {
        val count = item.optInt("doneCount", 0)
        return if (count == 0 && item.optString("status") == "done" && item.has("completedAt")) 1 else count
    }

    private fun reminderSnoozeCount(item: JSONObject): Int {
        val count = item.optInt("snoozeCount", 0)
        return if (count == 0 && item.optString("status") == "snoozed") 1 else count
    }

    private fun reminderDismissCount(item: JSONObject): Int {
        val count = item.optInt("dismissCount", 0)
        return if (count == 0 && item.optString("status") == "dismissed" && item.has("dismissedAt")) 1 else count
    }

    private fun reminderCountText(item: JSONObject): String {
        val parts = mutableListOf<String>()
        val done = reminderDoneCount(item)
        val snooze = reminderSnoozeCount(item)
        val dismissed = reminderDismissCount(item)
        if (done > 0) parts += "完成 $done 次"
        if (snooze > 0) parts += "稍后 $snooze 次"
        if (dismissed > 0) parts += "关闭 $dismissed 次"
        return if (parts.isEmpty()) "" else "，${parts.joinToString("，")}"
    }

    private fun reminderSortRank(status: String): Int = when (status) {
        "pending", "snoozed" -> 0
        "done" -> 1
        "dismissed" -> 2
        else -> 3
    }

    private fun buildLifeStatsText(): String {
        val now = System.currentTimeMillis()
        val records = collectRecordsSince(now - 30L * 86_400_000L)
        val week = statsAggregator.aggregate(records.filter { it.createdAt >= now - 7L * 86_400_000L }, "week")
        val month = statsAggregator.aggregate(records, "month")
        return listOf(week.displayText, "", month.displayText).joinToString("\n")
    }

    private fun buildPhotoCaption(type: String, note: String): String =
        when {
            type in listOf("饮食照片", "饮食") -> "今天的一餐被好好记下来了。"
            type == "回忆" -> "这张照片带来了一段值得慢慢看的回忆。"
            note.isNotBlank() -> note.take(28)
            else -> "今天的一个小片段。"
        }

    private fun buildDietStructureSummary(type: String, note: String, mealAmount: String?, stapleAmount: String?): String {
        if (type !in listOf("饮食照片", "饮食")) return ""
        val parts = mutableListOf<String>()
        mealAmount?.let { parts += "饭量$it" }
        stapleAmount?.let { parts += "主食$it" }
        val hasProtein = listOf("蛋", "肉", "鱼", "豆", "奶").any { note.contains(it) }
        val hasVeg = listOf("菜", "青菜", "蔬菜", "番茄", "白菜").any { note.contains(it) }
        val hasStaple = listOf("饭", "粥", "面", "馒头", "包子", "米").any { note.contains(it) } || stapleAmount != null
        parts += "结构粗估：" + listOfNotNull(
            if (hasStaple) "有主食" else null,
            if (hasProtein) "有蛋白" else null,
            if (hasVeg) "有蔬菜" else null
        ).ifEmpty { listOf("等待图片理解补充食物线索") }.joinToString("、")
        return parts.joinToString("；")
    }

    private fun eventTypeFor(type: String, note: String): String = when {
        type in listOf("饮食照片", "饮食") || hasAny(note, "饭", "餐", "粥", "菜", "鸡蛋") -> "meal"
        hasAny(note, "药", "药盒", "用药") -> "medicine"
        hasAny(note, "睡", "午休", "困") -> "sleep"
        hasAny(note, "散步", "公园", "活动", "运动") -> "activity"
        hasAny(note, "买菜", "采购", "花了", "元") -> "shopping"
        type == "回忆" || hasAny(note, "以前", "老照片", "回忆", "年轻") -> "memory"
        else -> "other"
    }

    private fun sourceTypeFor(photoValue: String?, voiceText: String?, manualText: String): String = when {
        photoValue != null && !voiceText.isNullOrBlank() -> "photo_voice"
        photoValue != null && manualText.isNotBlank() -> "photo_voice"
        photoValue != null -> "photo"
        !voiceText.isNullOrBlank() -> "voice"
        else -> "text"
    }

    private fun extractFoods(text: String): List<String> =
        listOf("米饭", "粥", "面", "馒头", "青菜", "蔬菜", "鸡蛋", "鱼", "肉", "豆腐", "水果")
            .filter { text.contains(it) }

    private fun extractPeople(text: String): List<String> =
        listOf("女儿", "儿子", "孙女", "孙子", "老伴", "老李", "同事", "朋友", "家人")
            .filter { text.contains(it) }

    private fun extractMoodTags(text: String): List<String> =
        listOf("开心", "安心", "低落", "孤独", "想念", "怀念", "温暖", "平静")
            .filter { text.contains(it) }

    private fun extractTodoItems(text: String): List<String> {
        val todos = mutableListOf<String>()
        if (hasAny(text, "出门", "买菜")) todos += "出门前确认钥匙和手机"
        if (hasAny(text, "药", "用药")) todos += "按平时安排确认用药"
        if (hasAny(text, "午休", "睡")) todos += "留意休息时间"
        return todos
    }

    private fun extractExpenseAmount(text: String): Double? {
        val match = Regex("""(\d+(?:\.\d+)?)\s*元""").find(text) ?: return null
        return match.groupValues.getOrNull(1)?.toDoubleOrNull()
    }

    private fun extractBodyStatus(text: String): String =
        listOf("胃口还可以", "胃口正常", "累", "困", "不舒服", "精神不错")
            .firstOrNull { text.contains(it) }
            .orEmpty()

    private fun extractLocation(text: String): String =
        listOf("家里", "公园", "菜市场", "医院", "工厂", "小区")
            .firstOrNull { text.contains(it) }
            .orEmpty()

    private fun hasAny(text: String, vararg words: String): Boolean = words.any { text.contains(it) }

    private fun jsonArrayToStrings(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { array.optString(it).takeIf { value -> value.isNotBlank() } }
    }

    private fun statusLabel(status: String): String = when (status) {
        "done" -> "已完成"
        "snoozed" -> "稍后提醒"
        "dismissed" -> "已关闭"
        "tracking" -> "记录中"
        else -> "待处理"
    }

    private fun collectRecordsSince(startAt: Long): List<LifeStatsRecord> {
        val result = mutableListOf<LifeStatsRecord>()
        val all = prefs().all
        all.keys.filter { it.startsWith("entries_") }.forEach { key ->
            val raw = all[key] as? String ?: return@forEach
            val entries = runCatching { JSONArray(raw) }.getOrNull() ?: return@forEach
            for (i in 0 until entries.length()) {
                val item = entries.getJSONObject(i)
                val createdAt = item.optLong("createdAt")
                if (createdAt >= startAt) {
                    result += LifeStatsRecord(
                        eventType = item.optString("eventType", item.optString("entryType")),
                        note = item.optString("note"),
                        createdAt = createdAt
                    )
                }
            }
        }
        return result.sortedBy { it.createdAt }
    }

    private fun buildBodyStatusSummary(glucoseEntries: List<JSONObject>): String {
        if (glucoseEntries.isEmpty()) return "今天暂时没有单独的身体状态记录。"
        val latest = glucoseEntries.last()
        val bodyStatus = latest.optString("bodyStatus").takeIf { it.isNotBlank() }
        val note = latest.optString("note").takeIf { it.isNotBlank() }
        return bodyStatus ?: note?.take(48) ?: "已记录一条身体状态或用药确认线索。"
    }

    private fun glucoseRiskLevel(raw: String): String {
        val value = raw.toFloatOrNull() ?: return "unknown"
        return when {
            value >= 11.1f -> "high"
            value >= 7.8f -> "medium"
            else -> "low"
        }
    }

    private fun normalizeEntryType(type: String): String = when (type) {
        "饮食照片", "饮食" -> "饮食"
        "喝水", "用药", "睡眠", "血糖", "健康" -> "健康"
        "回忆" -> "回忆"
        "情绪" -> "情绪"
        else -> "日常"
    }

    private fun findFirstEntryNote(entries: JSONArray, type: String): String? {
        for (i in 0 until entries.length()) {
            val item = entries.getJSONObject(i)
            if (item.optString("type") == type) return item.optString("note")
        }
        return null
    }

    private fun loadEntries(): JSONArray {
        val raw = prefs().getString(todayKey(), null) ?: return JSONArray()
        return runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
    }

    private fun loadReminders(): JSONArray {
        val raw = prefs().getString(remindersKey(), null) ?: return JSONArray()
        return runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
    }

    private fun prefs() = requireContext().getSharedPreferences("careloop", Context.MODE_PRIVATE)

    private fun currentTimeAgentId(): String? {
        val petPrefs = requireContext().getSharedPreferences("pet_config", Context.MODE_PRIVATE)
        val selectedSkin = petPrefs.getString("selected_skin", null) ?: return null
        val profile = selectedSkin
            .takeIf { GeneratedSpriteSkinStore.isGeneratedSkin(it) }
            ?.let { GeneratedSpriteSkinStore.loadManifest(requireContext(), it) }
        return profile?.agentId
    }

    private fun todayKey(): String = "entries_${dateFormat().format(Date())}"

    private fun sessionStartedKey(): String = "session_started_${dateFormat().format(Date())}"

    private fun sessionEndedKey(): String = "session_ended_${dateFormat().format(Date())}"

    private fun summaryKey(): String = "summary_generated_${dateFormat().format(Date())}"

    private fun remindersKey(): String = "reminders_${dateFormat().format(Date())}"

    private fun dateFormat() = SimpleDateFormat("yyyyMMdd", Locale.CHINA)

    private fun timeFormat() = SimpleDateFormat("HH:mm", Locale.CHINA)

}
