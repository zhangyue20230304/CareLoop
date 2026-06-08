package com.pet.desktop.ui.time

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.pet.desktop.R
import com.pet.desktop.data.ai.ArkApiClient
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
class TimeDiaryFragment : Fragment() {

    @Inject lateinit var arkApiClient: ArkApiClient

    private var pendingPhotoValue: String? = null
    private var pendingPhotoUri: Uri? = null
    private var pendingPreviewCard: JSONObject? = null
    private var selectedCardId: String? = null

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(requireContext(), "需要相机权限才能拍摄老照片", Toast.LENGTH_SHORT).show()
    }

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val state = view?.findViewById<TextView>(R.id.tv_old_photo_state)
        if (success && pendingPhotoValue != null) {
            state?.text = "老照片已暂存，可以补充一句故事。"
            showSelectedPhoto(pendingPhotoValue)
        } else {
            pendingPhotoValue = null
            pendingPhotoUri = null
            showSelectedPhoto(null)
            state?.text = "这次没有保存照片，可以先写一段回忆。"
        }
    }

    private val uploadPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        pendingPhotoUri = uri
        pendingPhotoValue = uri.toString()
        showSelectedPhoto(pendingPhotoValue)
        view?.findViewById<TextView>(R.id.tv_old_photo_state)?.text = "已选择老照片，可以继续补充描述。"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_time_diary, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<Button>(R.id.btn_upload_old_photo).setOnClickListener {
            uploadPhotoLauncher.launch("image/*")
        }
        view.findViewById<Button>(R.id.btn_take_old_photo).setOnClickListener {
            requestCamera()
        }
        view.findViewById<Button>(R.id.btn_save_memory_card).setOnClickListener {
            generateMemoryPreview(view)
        }
        view.findViewById<Button>(R.id.btn_confirm_save_memory_card).setOnClickListener {
            savePreviewCard(view)
        }
        view.findViewById<Button>(R.id.btn_regenerate_memory_card).setOnClickListener {
            generateMemoryPreview(view)
        }
        view.findViewById<Button>(R.id.btn_continue_memory_edit).setOnClickListener {
            view.findViewById<LinearLayout>(R.id.layout_memory_preview).visibility = View.GONE
            view.findViewById<EditText>(R.id.et_time_description).requestFocus()
            view.findViewById<TextView>(R.id.tv_old_photo_state).text = "可以继续补充这张照片里的故事。"
        }
        view.findViewById<Button>(R.id.btn_open_time_library).setOnClickListener {
            openTimeLibrary()
        }
        render()
    }

    override fun onResume() {
        super.onResume()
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
        val photoFile = File(ctx.cacheDir, "time_diary_${System.currentTimeMillis()}.jpg")
        pendingPhotoValue = photoFile.absolutePath
        pendingPhotoUri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", photoFile)
        cameraLauncher.launch(pendingPhotoUri)
    }

    private fun generateMemoryPreview(view: View) {
        val input = view.findViewById<EditText>(R.id.et_time_description)
        val description = input.text?.toString()?.trim().orEmpty()
        if (description.isBlank() && pendingPhotoValue == null) {
            Toast.makeText(requireContext(), "先上传一张老照片，或写一句回忆。", Toast.LENGTH_SHORT).show()
            return
        }

        val photoValue = pendingPhotoValue
        val saveButton = view.findViewById<Button>(R.id.btn_save_memory_card)
        val state = view.findViewById<TextView>(R.id.tv_old_photo_state)
        saveButton.isEnabled = false
        saveButton.text = "唤醒回忆中"
        state.text = "正在看看这张老照片，帮您整理成一张记忆卡片。"

        lifecycleScope.launch {
            try {
                val archive = buildAiArchive(description, photoValue)
                val card = JSONObject().apply {
                    val now = System.currentTimeMillis()
                    put("id", "memory_$now")
                    put("createdAt", now)
                    put("updatedAt", now)
                    put("sourcePhotoUrl", photoValue.orEmpty())
                    put("photoPath", photoValue.orEmpty())
                    put("sourceAudioUrl", "")
                    put("sourceTranscript", description)
                    put("title", archive.title)
                    put("memoryTime", archive.memoryTime)
                    put("location", archive.location)
                    put("people", JSONArray(archive.people))
                    put("keywords", JSONArray(archive.keywords))
                    put("emotionTags", JSONArray(archive.emotionTags))
                    put("imageNarration", archive.imageNarration)
                    put("memoryPrompt", archive.memoryPrompt)
                    put("storyText", archive.storyText)
                    put("visibility", "private")
                    put("aiGenerated", archive.aiGenerated)
                }
                pendingPreviewCard = card
                state.text = "已生成预览，确认后可以保存到时光库。"
                showPreview(card)
            } catch (error: Throwable) {
                state.text = "暂时没有整理成功，可以稍后再试：${error.message?.take(40).orEmpty()}"
                Toast.makeText(requireContext(), "生成失败，请稍后再试。", Toast.LENGTH_SHORT).show()
            } finally {
                saveButton.isEnabled = true
                saveButton.text = "生成记忆卡片"
            }
        }
    }

    private fun savePreviewCard(view: View) {
        val card = pendingPreviewCard
        if (card == null) {
            Toast.makeText(requireContext(), "请先生成一张记忆卡片。", Toast.LENGTH_SHORT).show()
            return
        }
        val cards = loadCards()
        cards.put(card)
        prefs().edit().putString(memoryCardsKey(), cards.toString()).apply()
        pendingPreviewCard = null
        pendingPhotoValue = null
        pendingPhotoUri = null
        view.findViewById<EditText>(R.id.et_time_description).setText("")
        view.findViewById<LinearLayout>(R.id.layout_memory_preview).visibility = View.GONE
        view.findViewById<TextView>(R.id.tv_old_photo_state).text = "已保存到时光库，可以在下方点开查看。"
        showSelectedPhoto(null)
        Toast.makeText(requireContext(), "这张记忆卡片已经保存好了。", Toast.LENGTH_SHORT).show()
        render()
        openTimeLibrary()
    }

    private fun render() {
        val summary = view?.findViewById<TextView>(R.id.tv_time_library_summary) ?: return
        val cards = loadCards()
        summary.text = if (cards.length() == 0) {
            "还没有时光档案。保存第一张记忆卡片后，可以在这里进入时光库慢慢查看。"
        } else {
            "已经保存 ${cards.length()} 条时光档案。进入时光库后，可以查看“全部时光”和自动按时期整理的档案集。"
        }
    }

    private fun createCardRow(item: JSONObject): View {
        val ctx = requireContext()
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 14, 18, 14)
            setBackgroundResource(R.drawable.habit_card_bg)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 10 }
            layoutParams = params

            addView(TextView(ctx).apply {
                text = item.optString("title").ifBlank { "一张旧照片" }
                textSize = 16f
                setTextColor(ContextCompat.getColor(ctx, R.color.care_text))
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            })
            addView(TextView(ctx).apply {
                text = listOf(item.optString("memoryTime"), item.optString("location"))
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifBlank { formatTime(item.optLong("createdAt")) }
                textSize = 14f
                setTextColor(ContextCompat.getColor(ctx, R.color.care_text_muted))
                setPadding(0, 5, 0, 0)
            })
            addView(TextView(ctx).apply {
                val people = jsonArrayToStrings(item.optJSONArray("people")).joinToString("、")
                val story = item.optString("storyText").take(76)
                text = listOf(people, story).filter { it.isNotBlank() }.joinToString("\n")
                textSize = 14f
                setTextColor(ContextCompat.getColor(ctx, R.color.care_text))
                setPadding(0, 6, 0, 0)
            })
            addView(TextView(ctx).apply {
                text = "打开时光档案"
                textSize = 14f
                setTextColor(ContextCompat.getColor(ctx, R.color.care_primary))
                setPadding(0, 8, 0, 0)
            })
            setOnClickListener { openMemoryCard(item.optString("id")) }
        }
    }

    private fun openMemoryCard(memoryId: String) {
        if (memoryId.isBlank()) return
        findNavController().navigate(
            R.id.action_time_diary_to_memory_detail,
            bundleOf("memory_id" to memoryId)
        )
    }

    private fun openTimeLibrary() {
        findNavController().navigate(R.id.action_time_diary_to_time_library)
    }

    private fun showDetail(item: JSONObject) {
        val detail = view?.findViewById<LinearLayout>(R.id.layout_memory_detail) ?: return
        val title = view?.findViewById<TextView>(R.id.tv_memory_detail_title) ?: return
        val photo = view?.findViewById<ImageView>(R.id.iv_memory_detail_photo) ?: return
        val body = view?.findViewById<TextView>(R.id.tv_memory_detail_body) ?: return
        val supplement = view?.findViewById<EditText>(R.id.et_memory_detail_supplement) ?: return
        val updateButton = view?.findViewById<Button>(R.id.btn_update_memory_story) ?: return
        val removePhotoButton = view?.findViewById<Button>(R.id.btn_remove_memory_photo) ?: return
        val deleteButton = view?.findViewById<Button>(R.id.btn_delete_memory_card) ?: return

        selectedCardId = item.optString("id")
        detail.visibility = View.VISIBLE
        title.text = item.optString("title")
        supplement.setText("")

        val photoPath = item.optString("sourcePhotoUrl").ifBlank { item.optString("photoPath") }
        if (photoPath.isNotBlank()) {
            photo.visibility = View.VISIBLE
            photo.setImageURI(uriForDisplay(photoPath))
        } else {
            photo.visibility = View.GONE
        }

        body.text = buildCardBody(item, includeSections = true)
        updateButton.setOnClickListener { supplementAndRegenerate(item, supplement) }
        removePhotoButton.setOnClickListener { removeMemoryPhoto(item) }
        deleteButton.setOnClickListener { deleteMemoryCard(item) }
    }

    private fun showEmptyDetail() {
        view?.findViewById<LinearLayout>(R.id.layout_memory_detail)?.visibility = View.GONE
    }

    private fun showSelectedPhoto(photoValue: String?) {
        val photo = view?.findViewById<ImageView>(R.id.iv_selected_old_photo) ?: return
        if (photoValue.isNullOrBlank()) {
            photo.visibility = View.GONE
            photo.setImageDrawable(null)
        } else {
            photo.visibility = View.VISIBLE
            photo.setImageURI(uriForDisplay(photoValue))
        }
    }

    private fun showPreview(card: JSONObject) {
        val preview = view?.findViewById<LinearLayout>(R.id.layout_memory_preview) ?: return
        val photo = view?.findViewById<ImageView>(R.id.iv_memory_preview_photo) ?: return
        val title = view?.findViewById<TextView>(R.id.tv_memory_preview_title) ?: return
        val body = view?.findViewById<TextView>(R.id.tv_memory_preview_body) ?: return
        val photoPath = card.optString("sourcePhotoUrl").ifBlank { card.optString("photoPath") }
        preview.visibility = View.VISIBLE
        title.text = card.optString("title").ifBlank { "一张旧照片" }
        if (photoPath.isNotBlank()) {
            photo.visibility = View.VISIBLE
            photo.setImageURI(uriForDisplay(photoPath))
        } else {
            photo.visibility = View.GONE
        }
        body.text = buildCardBody(card, includeSections = true)
    }

    private fun buildCardBody(item: JSONObject, includeSections: Boolean): String {
        val keywords = jsonArrayToStrings(item.optJSONArray("keywords")).joinToString("、")
        val emotions = jsonArrayToStrings(item.optJSONArray("emotionTags")).joinToString("、")
        val people = jsonArrayToStrings(item.optJSONArray("people")).joinToString("、")
        val supplements = jsonObjectsToStrings(item.optJSONArray("supplements"), "text").joinToString("\n")
        val basics = listOf(
            "时间：${item.optString("memoryTime").ifBlank { "待补充" }}",
            "地点：${item.optString("location").ifBlank { "待补充" }}",
            "人物：${people.ifBlank { "待补充" }}",
            "关键词：${keywords.ifBlank { "时光、照片、回忆" }}",
            "情绪：${emotions.ifBlank { "温暖" }}"
        )
        if (!includeSections) return basics.joinToString("\n")
        return listOf(
            basics.joinToString("\n"),
            "",
            "照片里的故事",
            item.optString("imageNarration").ifBlank { "这张照片已经作为时光档案保存，等待之后补充更多细节。" },
            "",
            "回忆唤醒",
            item.optString("memoryPrompt").ifBlank { "看到这张照片时，您最先想起谁？" },
            "",
            "您的描述",
            item.optString("sourceTranscript").ifBlank { "暂时还没有补充描述。" },
            "",
            "补充记录",
            supplements.ifBlank { "还没有新的补充。" },
            "",
            "时光故事",
            item.optString("storyText"),
            "",
            "默认只自己可见"
        ).joinToString("\n")
    }

    private fun supplementAndRegenerate(item: JSONObject, supplementInput: EditText) {
        val extra = supplementInput.text?.toString()?.trim().orEmpty()
        if (extra.isBlank()) {
            Toast.makeText(requireContext(), "可以先补充一句后来想起的内容。", Toast.LENGTH_SHORT).show()
            return
        }
        val updateButton = view?.findViewById<Button>(R.id.btn_update_memory_story) ?: return
        val state = view?.findViewById<TextView>(R.id.tv_old_photo_state)
        val previous = item.optString("sourceTranscript")
        val mergedDescription = listOf(previous, "补充：$extra")
            .filter { it.isNotBlank() }
            .joinToString("\n")
        val photoValue = item.optString("sourcePhotoUrl").ifBlank { item.optString("photoPath") }
        updateButton.isEnabled = false
        updateButton.text = "重新整理中"
        state?.text = "正在把新补充的内容整理进这段时光。"

        lifecycleScope.launch {
            try {
                val archive = buildAiArchive(mergedDescription, photoValue.ifBlank { null })
                val updated = JSONObject(item.toString()).apply {
                    put("updatedAt", System.currentTimeMillis())
                    put("sourceTranscript", mergedDescription)
                    put("title", archive.title)
                    put("memoryTime", archive.memoryTime)
                    put("location", archive.location)
                    put("people", JSONArray(archive.people))
                    put("keywords", JSONArray(archive.keywords))
                    put("emotionTags", JSONArray(archive.emotionTags))
                    put("imageNarration", archive.imageNarration)
                    put("memoryPrompt", archive.memoryPrompt)
                    put("storyText", archive.storyText)
                    put("aiGenerated", archive.aiGenerated)
                    val supplements = optJSONArray("supplements") ?: JSONArray()
                    supplements.put(JSONObject().apply {
                        put("createdAt", System.currentTimeMillis())
                        put("text", extra)
                    })
                    put("supplements", supplements)
                }
                replaceCard(updated)
                supplementInput.setText("")
                state?.text = "已把补充内容整理进这张记忆卡片。"
                Toast.makeText(requireContext(), "这段时光已经重新整理好了。", Toast.LENGTH_SHORT).show()
                render()
            } catch (error: Throwable) {
                state?.text = "这次没有整理成功，可以稍后再试：${error.message?.take(40).orEmpty()}"
                Toast.makeText(requireContext(), "重新整理失败，请稍后再试。", Toast.LENGTH_SHORT).show()
            } finally {
                updateButton.isEnabled = true
                updateButton.text = "补充并重新整理"
            }
        }
    }

    private fun removeMemoryPhoto(item: JSONObject) {
        val photoPath = item.optString("sourcePhotoUrl").ifBlank { item.optString("photoPath") }
        if (photoPath.isBlank()) {
            Toast.makeText(requireContext(), "这张档案里暂时没有照片。", Toast.LENGTH_SHORT).show()
            return
        }
        val updated = JSONObject(item.toString()).apply {
            put("updatedAt", System.currentTimeMillis())
            put("sourcePhotoUrl", "")
            put("photoPath", "")
        }
        replaceCard(updated)
        Toast.makeText(requireContext(), "已删除这张照片，故事还保留着。", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun deleteMemoryCard(item: JSONObject) {
        val cards = loadCards()
        val next = JSONArray()
        val deletingId = item.optString("id")
        for (i in 0 until cards.length()) {
            val card = cards.optJSONObject(i) ?: continue
            if (card.optString("id") != deletingId) next.put(card)
        }
        saveCards(next)
        selectedCardId = null
        Toast.makeText(requireContext(), "已删除这张时光档案。", Toast.LENGTH_SHORT).show()
        render()
    }

    private data class TimeArchiveAiResult(
        val title: String,
        val memoryTime: String,
        val location: String,
        val people: List<String>,
        val imageNarration: String,
        val memoryPrompt: String,
        val storyText: String,
        val keywords: List<String>,
        val emotionTags: List<String>,
        val aiGenerated: Boolean
    )

    private suspend fun buildAiArchive(description: String, photoValue: String?): TimeArchiveAiResult {
        if (photoValue.isNullOrBlank() || !arkApiClient.isVisionAvailable()) {
            return fallbackArchive(description, photoValue, aiGenerated = false)
        }
        return try {
            val bytes = withContext(Dispatchers.IO) { readImageBytes(photoValue) }
            val response = arkApiClient.generateVisionText(
                prompt = """
                    你是 CareLoop 的时光档案整理助手。请理解这张老照片，目标不是写普通相册说明，而是帮助用户唤醒回忆。
                    请用温和、亲切、适合手机页面展示的中文输出。
                    不要编造确定事实；看不清或不确定时使用“像是”“可能”“大概”“约”。
                    不要使用“报告”“风险”“诊断”等词。

                    请严格按以下字段输出：
                    标题：12字以内
                    时间：从照片和描述中提取；不确定时写“约”“大概”，没有就留空
                    地点：从照片和描述中提取；没有就留空
                    人物：用顿号分隔，例如“我、老李、同事们”；不确定时可以写“照片里的人”
                    关键词：3到6个词，用顿号分隔
                    情绪标签：2到4个词，用顿号分隔
                    照片理解：1到2句话，描述照片里可能的场景、人物关系、氛围
                    回忆唤醒：提出1个能让用户继续讲述的温柔问题
                    时光档案：一段80到140字的档案正文，结合照片和用户描述

                    用户描述：${description.ifBlank { "用户暂时没有补充描述" }}
                """.trimIndent(),
                imageBytes = bytes,
                mimeType = mimeTypeForPhoto(photoValue)
            )
            TimeArchiveAiResult(
                title = response.lineValue("标题").ifBlank { buildTitle(description, response) },
                memoryTime = response.lineValue("时间").ifBlank { extractMemoryTime(description) },
                location = response.lineValue("地点").ifBlank { extractLocation(description) },
                people = response.lineValue("人物")
                    .toListBySeparator()
                    .ifEmpty { extractPeople(description) },
                imageNarration = response.lineValue("照片理解").ifBlank { response.take(90) },
                memoryPrompt = response.lineValue("回忆唤醒").ifBlank { "看到这张照片时，您最先想起谁？" },
                storyText = response.lineValue("时光档案").ifBlank { buildStoryText(description, response.take(90)) },
                keywords = response.lineValue("关键词")
                    .toListBySeparator()
                    .ifEmpty { extractKeywords("$description $response") },
                emotionTags = response.lineValue("情绪标签")
                    .toListBySeparator()
                    .ifEmpty { extractEmotionTags("$description $response") },
                aiGenerated = true
            )
        } catch (_: Throwable) {
            fallbackArchive(description, photoValue, aiGenerated = false)
        }
    }

    private fun fallbackArchive(description: String, photoValue: String?, aiGenerated: Boolean): TimeArchiveAiResult {
        val imageNarration = buildImageNarrationFallback(description, photoValue)
        return TimeArchiveAiResult(
            title = buildTitle(description, imageNarration),
            memoryTime = extractMemoryTime(description),
            location = extractLocation(description),
            people = extractPeople(description),
            imageNarration = imageNarration,
            memoryPrompt = "看到这张照片时，您最先想起谁，或想起哪一天？",
            storyText = buildStoryText(description, imageNarration),
            keywords = extractKeywords("$description $imageNarration"),
            emotionTags = extractEmotionTags("$description $imageNarration"),
            aiGenerated = aiGenerated
        )
    }

    private fun String.lineValue(label: String): String =
        lineSequence()
            .map { it.trim().trimStart('-', '*', ' ', '　') }
            .firstOrNull { it.startsWith("$label：") || it.startsWith("$label:") }
            ?.substringAfter("：")
            ?.substringAfter(":")
            ?.trim()
            .orEmpty()

    private fun String.toListBySeparator(): List<String> =
        split("、", ",", "，", "；", ";")
            .map { it.trim() }
            .filter { it.isNotBlank() }

    private fun uriForDisplay(value: String): Uri =
        if (value.startsWith("content://") || value.startsWith("file://")) {
            Uri.parse(value)
        } else {
            Uri.fromFile(File(value))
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

    private fun buildImageNarrationFallback(text: String, photoValue: String?): String = when {
        text.contains("工厂") -> "这张照片像是记录了工作时的一段时光，里面有忙碌、同伴和年轻时的认真。"
        text.contains("全家") || text.contains("家") -> "这张照片像是一个家里的片段，留下了人与人靠近的时刻。"
        text.contains("小时候") -> "这张照片像是关于小时候的记忆，带着当时的神情和故事。"
        photoValue != null -> "这张老照片被保存成一段时光线索，适合以后慢慢补充人物、地点和故事。"
        else -> "这段描述已经先保存成时光档案，之后可以再补一张照片。"
    }

    private fun buildTitle(text: String, imageNarration: String): String = when {
        text.contains("工厂") || imageNarration.contains("工作") -> "工作时的我"
        text.contains("小时候") -> "小时候的时光"
        text.contains("家") || text.contains("全家") -> "家里的旧时光"
        text.isNotBlank() -> text.take(12)
        else -> "一张旧照片"
    }

    private fun buildStoryText(text: String, imageNarration: String): String =
        if (text.isBlank()) {
            "$imageNarration\n这张照片还在等一个故事。可以以后再补一句，那时候发生了什么。"
        } else {
            "$imageNarration\n您提到：$text\n我先把这段故事轻轻收好，想看的时候可以再翻出来。"
        }

    private fun extractKeywords(text: String): List<String> =
        listOf("家人", "工厂", "同事", "年轻", "小时候", "工作", "全家", "朋友", "学校")
            .filter { text.contains(it) }
            .ifEmpty { listOf("时光", "照片", "回忆") }

    private fun extractMemoryTime(text: String): String {
        val year = Regex("(约|大概|大约)?\\s*(19\\d{2}|20\\d{2})\\s*年").find(text)?.value
        if (!year.isNullOrBlank()) return year.replace("\\s+".toRegex(), " ")
        return when {
            text.contains("年轻时候") || text.contains("年轻时") -> "年轻时候"
            text.contains("小时候") -> "小时候"
            text.contains("结婚") -> "结婚时"
            else -> ""
        }
    }

    private fun extractLocation(text: String): String =
        listOf("工厂", "学校", "家里", "家中", "公园", "医院", "小区", "车站", "单位", "农村", "老家")
            .firstOrNull { text.contains(it) }
            .orEmpty()

    private fun extractPeople(text: String): List<String> {
        val names = Regex("老[\\u4e00-\\u9fa5]").findAll(text).map { it.value }.toList()
        val roles = listOf("我", "家人", "同事", "朋友", "同学", "孩子", "父母", "兄弟姐妹")
            .filter { text.contains(it) || it == "我" && text.isNotBlank() }
        return (roles + names).distinct().take(6).ifEmpty { listOf("照片里的人") }
    }

    private fun extractEmotionTags(text: String): List<String> =
        buildList {
            if (text.contains("想") || text.contains("怀念") || text.contains("年轻")) add("怀念")
            if (text.contains("关系很好") || text.contains("家") || text.contains("朋友")) add("温暖")
            if (text.contains("忙") || text.contains("辛苦") || text.contains("工作")) add("踏实")
            if (text.contains("结婚") || text.contains("全家")) add("珍贵")
        }.distinct().take(4).ifEmpty { listOf("怀念", "温暖") }

    private fun loadCards(): JSONArray {
        val raw = prefs().getString(memoryCardsKey(), null) ?: return JSONArray()
        return runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
    }

    private fun saveCards(cards: JSONArray) {
        prefs().edit().putString(memoryCardsKey(), cards.toString()).apply()
    }

    private fun replaceCard(updated: JSONObject) {
        val cards = loadCards()
        val next = JSONArray()
        val updatedId = updated.optString("id")
        var replaced = false
        for (i in 0 until cards.length()) {
            val card = cards.optJSONObject(i) ?: continue
            if (card.optString("id") == updatedId) {
                next.put(updated)
                replaced = true
            } else {
                next.put(card)
            }
        }
        if (!replaced) next.put(updated)
        saveCards(next)
    }

    private fun jsonArrayToStrings(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { array.optString(it).takeIf { value -> value.isNotBlank() } }
    }

    private fun jsonObjectsToStrings(array: JSONArray?, field: String): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.optString(field)?.takeIf { it.isNotBlank() }
        }
    }

    private fun prefs() = requireContext().getSharedPreferences("careloop", Context.MODE_PRIVATE)

    private fun memoryCardsKey(): String = "memory_cards"

    private fun formatTime(value: Long): String =
        SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(value))
}
