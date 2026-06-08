package com.pet.desktop.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.AnimationDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import com.google.gson.Gson
import com.pet.desktop.domain.model.PetAnimation
import pl.droidsonroids.gif.GifDrawable
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlin.math.min

object GeneratedSpriteSkinStore {
    const val PREFIX = "generated:"
    const val CATEGORY_ELECTRONIC_FRIEND = "电子朋友"
    const val CATEGORY_TIME_COMPANION = "时光陪伴"

    private const val ROOT_DIR = "custom_skins"
    private const val MANIFEST_FILE = "skin.json"
    private const val DEFAULT_CANVAS_SIZE = 256
    private val gson = Gson()
    private val unsafeIdChars = Regex("[^A-Za-z0-9_-]")

    data class GeneratedSpriteSkin(
        val id: String = "",
        val type: String = "generated_sprite",
        val name: String = "Photo Pet",
        val createdAt: Long = System.currentTimeMillis(),
        val canvasSize: Int = DEFAULT_CANVAS_SIZE,
        val fps: Int = 8,
        val category: String = CATEGORY_ELECTRONIC_FRIEND,
        val generationStatus: String = "draft",
        val agentId: String? = null,
        val periodLabel: String = "近期",
        val familyRelation: String = "家人",
        val callName: String = name,
        val ownerAddressing: String = "家人",
        val identitySummary: String = "",
        val personalitySummary: String = "温柔陪伴",
        val boldness: Float = 0.5f,
        val sociability: Float = 0.6f,
        val playfulness: Float = 0.5f,
        val stubbornness: Float = 0.3f,
        val curiosity: Float = 0.5f,
        val careStrictness: Float = 0.7f,
        val nostalgiaLevel: Float = 0.7f,
        val comfortStyle: String = "温柔陪伴",
        val voiceStyleSummary: String = "",
        val voiceStyleSamples: String = "",
        val forbiddenPhrases: String = "",
        val archiveNote: String = "",
        val archiveTitle: String = "",
        val archiveDateText: String = "",
        val archiveEmotionTag: String = "温暖",
        val archiveDescription: String = "",
        val archiveMemoryWeight: Float = 0.7f,
        val sourcePhotoFile: String? = null,
        val previewFile: String = "preview.png",
        val masterFile: String = "master.png",
        val animations: Map<String, AnimationEntry> = emptyMap()
    )

    data class AnimationEntry(
        val file: String = "",
        val loop: Boolean = true,
        val frames: List<String> = emptyList(),
        val frameDurationMs: Int = 100
    )

    data class AnimationFrames(
        val frames: List<Bitmap>,
        val loop: Boolean = true,
        val frameDurationMs: Int = 100
    )

    fun isGeneratedSkin(skinId: String): Boolean = skinId.startsWith(PREFIX)

    fun selectedSkinId(rawId: String): String =
        if (rawId.startsWith(PREFIX)) rawId else PREFIX + sanitizeId(rawId)

    fun createStaticDraftSkin(
        context: Context,
        bitmap: Bitmap,
        displayName: String = "Photo Pet"
    ): String {
        return createPhotoDraftSkin(
            context = context,
            bitmap = bitmap,
            sourceBytes = null,
            sourceExtension = "jpg",
            displayName = displayName
        )
    }

    fun createPhotoDraftSkin(
        context: Context,
        bitmap: Bitmap,
        sourceBytes: ByteArray?,
        sourceExtension: String,
        displayName: String = "Photo Pet Draft",
        category: String = CATEGORY_ELECTRONIC_FRIEND
    ): String {
        val id = "photo_pet_${System.currentTimeMillis()}"
        val dir = File(rootDir(context), id)
        val animationsDir = File(dir, "animations")
        animationsDir.mkdirs()

        val safeExtension = sourceExtension.lowercase(Locale.US)
            .takeIf { it in setOf("jpg", "jpeg", "png", "webp") } ?: "jpg"
        val sourceFileName = "source.$safeExtension"
        if (sourceBytes != null) {
            File(dir, sourceFileName).writeBytes(sourceBytes)
        }

        val sprite = bitmap.fitIntoTransparentCanvas(DEFAULT_CANVAS_SIZE, padding = 8)
        savePng(sprite, File(dir, "master.png"))
        savePng(sprite, File(dir, "preview.png"))
        savePng(sprite, File(animationsDir, "idle.png"))

        val manifest = GeneratedSpriteSkin(
            id = id,
            name = displayName,
            category = category,
            generationStatus = "photo_saved",
            agentId = "time_agent_$id",
            callName = displayName,
            identitySummary = "这是根据家庭照片生成的 AI 陪伴形象。",
            sourcePhotoFile = if (sourceBytes != null) sourceFileName else null,
            animations = mapOf(
                PetAnimation.IDLE.key() to AnimationEntry("animations/idle.png", loop = true)
            )
        )
        File(dir, MANIFEST_FILE).writeText(gson.toJson(manifest))
        return PREFIX + id
    }

    fun updateTimeAgentProfile(
        context: Context,
        skinId: String,
        displayName: String,
        callName: String,
        familyRelation: String,
        ownerAddressing: String,
        periodLabel: String,
        personalitySummary: String,
        careStrictness: Float,
        nostalgiaLevel: Float,
        comfortStyle: String,
        voiceStyleSummary: String,
        voiceStyleSamples: String,
        forbiddenPhrases: String,
        archiveTitle: String,
        archiveDateText: String,
        archiveEmotionTag: String,
        archiveDescription: String,
        archiveMemoryWeight: Float
    ) {
        val dir = skinDir(context, skinId)
        val current = loadManifest(dir) ?: return
        val safeDisplayName = displayName.trim().ifBlank { current.name }
        val safeCallName = callName.trim().ifBlank { safeDisplayName }
        val safeRelation = familyRelation.trim().ifBlank { "家人" }
        val safeAddressing = ownerAddressing.trim().ifBlank { "家人" }
        val safePeriod = periodLabel.trim().ifBlank { "近期" }
        val identity = "我是$safeCallName，来自$safePeriod，是$safeAddressing 熟悉的$safeRelation 时光陪伴形象。"
        val updated = current.copy(
            name = safeDisplayName,
            category = CATEGORY_TIME_COMPANION,
            agentId = current.agentId ?: "time_agent_${current.id}",
            callName = safeCallName,
            familyRelation = safeRelation,
            ownerAddressing = safeAddressing,
            periodLabel = safePeriod,
            identitySummary = identity,
            personalitySummary = personalitySummary.trim().ifBlank { "温柔陪伴" },
            careStrictness = careStrictness.coerceIn(0f, 1f),
            nostalgiaLevel = nostalgiaLevel.coerceIn(0f, 1f),
            comfortStyle = comfortStyle.trim().ifBlank { "温柔陪伴" },
            voiceStyleSamples = voiceStyleSamples.trim(),
            voiceStyleSummary = voiceStyleSummary.trim().ifBlank {
                buildVoiceStyleSummary(voiceStyleSamples, personalitySummary, comfortStyle)
            },
            forbiddenPhrases = forbiddenPhrases.trim(),
            archiveTitle = archiveTitle.trim(),
            archiveDateText = archiveDateText.trim(),
            archiveEmotionTag = archiveEmotionTag.trim().ifBlank { "温暖" },
            archiveDescription = archiveDescription.trim(),
            archiveMemoryWeight = archiveMemoryWeight.coerceIn(0f, 1f),
            archiveNote = archiveDescription.trim().ifBlank { current.archiveNote },
            generationStatus = if (current.generationStatus == "draft") "profile_ready" else current.generationStatus
        )
        File(dir, MANIFEST_FILE).writeText(gson.toJson(updated))
    }

    fun archiveSummary(skin: GeneratedSpriteSkin): String {
        val title = skin.archiveTitle.trim()
        val date = skin.archiveDateText.trim()
        val description = skin.archiveDescription.trim().ifBlank { skin.archiveNote.trim() }
        if (title.isBlank() && date.isBlank() && description.isBlank()) return ""
        return buildString {
            if (title.isNotBlank()) append(title)
            if (date.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(date)
            }
            if (skin.archiveEmotionTag.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(skin.archiveEmotionTag)
            }
            if (description.isNotBlank()) {
                if (isNotEmpty()) append("：")
                append(description)
            }
        }
    }

    fun currentTimeAgentPromptContext(context: Context): String {
        val prefs = context.getSharedPreferences("pet_config", Context.MODE_PRIVATE)
        val selectedSkin = prefs.getString("selected_skin", null) ?: return ""
        if (!isGeneratedSkin(selectedSkin)) return ""
        val profile = loadManifest(context, selectedSkin) ?: return ""
        return buildTimeAgentPromptContext(profile)
    }

    fun currentAgentId(context: Context): String? {
        val prefs = context.getSharedPreferences("pet_config", Context.MODE_PRIVATE)
        val selectedSkin = prefs.getString("selected_skin", null) ?: return null
        if (!isGeneratedSkin(selectedSkin)) return null
        return loadManifest(context, selectedSkin)?.agentId
    }

    fun currentOwnerAddressing(context: Context): String {
        val prefs = context.getSharedPreferences("pet_config", Context.MODE_PRIVATE)
        val selectedSkin = prefs.getString("selected_skin", null) ?: return "主人"
        if (!isGeneratedSkin(selectedSkin)) return "主人"
        return loadManifest(context, selectedSkin)
            ?.ownerAddressing
            ?.trim()
            ?.ifBlank { null }
            ?: "主人"
    }

    fun applyOwnerAddressing(text: String, ownerAddressing: String): String {
        val label = ownerAddressing.trim().ifBlank { "主人" }
        if (label == "主人") return text
        return text
            .replace("主人", label)
            .replace("您", label)
    }

    fun buildTimeAgentPromptContext(profile: GeneratedSpriteSkin): String {
        val archive = archiveSummary(profile).ifBlank { "暂无可引用的时光档案。" }
        val voiceStyle = profile.voiceStyleSummary.ifBlank {
            buildVoiceStyleSummary(profile.voiceStyleSamples, profile.personalitySummary, profile.comfortStyle)
        }
        val forbidden = profile.forbiddenPhrases
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("；")
            .ifBlank { "不要伪造真人承诺，不要制造真人实时在线的错觉。" }
        return """
            ## 当前时光陪伴 Agent
            你现在使用的是 CareLoop 的时光陪伴 Agent 身份。
            名字：${profile.name}
            自称/角色名：${profile.callName.ifBlank { profile.name }}
            与使用者的关系：${profile.familyRelation}
            称呼您：${profile.ownerAddressing}
            回复称呼规则：如果“称呼您”不为空，回复时优先用“${profile.ownerAddressing.ifBlank { "主人" }}”称呼使用者，不要再泛泛地写“主人”或“您”。
            所属时期：${profile.periodLabel}
            身份摘要：${profile.identitySummary.ifBlank { "这是根据家庭照片和时光档案生成的 AI 陪伴形象。" }}
            性格摘要：${profile.personalitySummary}
            安慰方式：${profile.comfortStyle}
            照护严格度：${(profile.careStrictness * 100).toInt()}%
            怀旧倾向：${(profile.nostalgiaLevel * 100).toInt()}%
            语气摘要：$voiceStyle
            可引用的时光档案：$archive
            禁用表达：$forbidden
            边界：你是根据家庭照片、故事和语气样本生成的 AI 陪伴形象，不是真人本人。不要声称真人正在实时说话、看见使用者或代表真人作出承诺。你可以陪伴、倾听、提醒和记录，但不能替代家属、医生或专业人员做决定。
        """.trimIndent()
    }

    private fun buildVoiceStyleSummary(
        voiceStyleSamples: String,
        personalitySummary: String,
        comfortStyle: String
    ): String {
        val sample = voiceStyleSamples.trim()
        return if (sample.isNotBlank()) {
            "参考家属补充的语气样本，用短句、熟悉称呼和自然关心来回应。样本要点：${sample.take(240)}"
        } else {
            "语气保持${personalitySummary.ifBlank { "温柔陪伴" }}，安慰时采用${comfortStyle.ifBlank { "温柔陪伴" }}，先回应感受，再给出一个轻量建议。"
        }
    }

    fun deleteSkin(context: Context, skinId: String): Boolean {
        val dir = skinDir(context, skinId)
        return dir.exists() && dir.deleteRecursively()
    }

    fun listSkins(context: Context): List<GeneratedSpriteSkin> {
        val root = rootDir(context)
        return root.listFiles()
            ?.filter { it.isDirectory }
            ?.mapNotNull { loadManifest(it) }
            ?.sortedByDescending { it.createdAt }
            ?: emptyList()
    }

    fun loadManifest(context: Context, skinId: String): GeneratedSpriteSkin? =
        loadManifest(skinDir(context, skinId))

    fun loadPreviewDrawable(context: Context, skinId: String): Drawable? {
        val dir = skinDir(context, skinId)
        val manifest = loadManifest(dir) ?: return null
        val preview = resolveRelativeFile(dir, manifest.previewFile)
            ?: resolveRelativeFile(dir, manifest.masterFile)
            ?: animationFile(dir, manifest, PetAnimation.IDLE)
            ?: return null
        return loadDrawableFromFile(context, preview)
    }

    fun loadAnimationDrawable(
        context: Context,
        skinId: String,
        animation: PetAnimation
    ): Drawable? {
        val dir = skinDir(context, skinId)
        val manifest = loadManifest(dir) ?: return null
        return animationDrawable(context, dir, manifest.animations[animation.key()])
            ?: animationDrawable(context, dir, manifest.animations[PetAnimation.IDLE.key()])
            ?: resolveRelativeFile(dir, manifest.masterFile)?.let { loadDrawableFromFile(context, it) }
    }

    fun loadNamedAnimationDrawable(
        context: Context,
        skinId: String,
        animationName: String
    ): Drawable? {
        val dir = skinDir(context, skinId)
        val manifest = loadManifest(dir) ?: return null
        return animationDrawable(context, dir, manifest.animations[animationName.lowercase(Locale.US)])
            ?: animationDrawable(context, dir, manifest.animations[PetAnimation.WALK.key()])
            ?: animationDrawable(context, dir, manifest.animations[PetAnimation.IDLE.key()])
            ?: resolveRelativeFile(dir, manifest.masterFile)?.let { loadDrawableFromFile(context, it) }
    }

    fun updateGenerationStatus(context: Context, skinId: String, status: String) {
        val dir = skinDir(context, skinId)
        val manifest = loadManifest(dir) ?: return
        File(dir, MANIFEST_FILE).writeText(gson.toJson(manifest.copy(generationStatus = status)))
    }

    fun replaceGeneratedSkinAssets(
        context: Context,
        skinId: String,
        master: Bitmap,
        preview: Bitmap,
        animations: Map<String, AnimationFrames>,
        generationStatus: String
    ) {
        val dir = skinDir(context, skinId)
        val current = loadManifest(dir) ?: return
        val animationsDir = File(dir, "animations").apply { mkdirs() }
        animationsDir.listFiles()?.forEach { file ->
            if (file.isFile && file.extension.lowercase(Locale.US) == "png") file.delete()
        }

        savePng(master.normalizedCanvasOrFit(), File(dir, "master.png"))
        savePng(preview.normalizedCanvasOrFit(), File(dir, "preview.png"))

        val entries = linkedMapOf<String, AnimationEntry>()
        for ((name, animation) in animations) {
            val safeName = sanitizeId(name.lowercase(Locale.US))
            val framePaths = animation.frames.mapIndexed { index, frame ->
                val relative = "animations/${safeName}_${index.toString().padStart(2, '0')}.png"
                val outputFrame = if (frame.width == DEFAULT_CANVAS_SIZE && frame.height == DEFAULT_CANVAS_SIZE) {
                    frame
                } else {
                    frame.fitIntoTransparentCanvas(DEFAULT_CANVAS_SIZE, padding = 8)
                }
                savePng(outputFrame, File(dir, relative))
                relative
            }
            if (framePaths.isNotEmpty()) {
                entries[safeName] = AnimationEntry(
                    file = framePaths.first(),
                    loop = animation.loop,
                    frames = framePaths,
                    frameDurationMs = animation.frameDurationMs.coerceIn(40, 1000)
                )
            }
        }

        val manifest = current.copy(
            generationStatus = generationStatus,
            previewFile = "preview.png",
            masterFile = "master.png",
            animations = entries
        )
        File(dir, MANIFEST_FILE).writeText(gson.toJson(manifest))
    }

    private fun animationFile(
        dir: File,
        manifest: GeneratedSpriteSkin,
        animation: PetAnimation
    ): File? {
        val entry = manifest.animations[animation.key()] ?: return null
        return resolveRelativeFile(dir, entry.file)
    }

    private fun namedAnimationFile(
        dir: File,
        manifest: GeneratedSpriteSkin,
        animationName: String
    ): File? {
        val entry = manifest.animations[animationName.lowercase(Locale.US)] ?: return null
        return resolveRelativeFile(dir, entry.file)
    }

    private fun animationDrawable(
        context: Context,
        dir: File,
        entry: AnimationEntry?
    ): Drawable? {
        if (entry == null) return null
        if (entry.frames.isNotEmpty()) {
            val animation = AnimationDrawable().apply { isOneShot = !entry.loop }
            for (framePath in entry.frames) {
                val file = resolveRelativeFile(dir, framePath) ?: continue
                val frame = loadDrawableFromFile(context, file) ?: continue
                animation.addFrame(frame, entry.frameDurationMs.coerceIn(40, 1000))
            }
            if (animation.numberOfFrames > 0) {
                animation.start()
                return animation
            }
        }
        val file = resolveRelativeFile(dir, entry.file) ?: return null
        return loadDrawableFromFile(context, file)
    }

    private fun loadManifest(dir: File): GeneratedSpriteSkin? {
        val file = File(dir, MANIFEST_FILE)
        if (!file.exists()) return null
        return try {
            gson.fromJson(file.readText(), GeneratedSpriteSkin::class.java)
                ?.takeIf { it.id.isNotBlank() && it.type == "generated_sprite" }
        } catch (_: Exception) {
            null
        }
    }

    private fun loadDrawableFromFile(context: Context, file: File): Drawable? {
        return try {
            when (file.extension.lowercase(Locale.US)) {
                "gif" -> GifDrawable(file)
                "png", "jpg", "jpeg", "webp" -> {
                    val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
                    BitmapDrawable(context.resources, bitmap)
                }
                else -> null
            }
        } catch (_: IOException) {
            null
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun rootDir(context: Context): File =
        File(context.filesDir, ROOT_DIR).apply { mkdirs() }

    private fun skinDir(context: Context, skinId: String): File =
        File(rootDir(context), sanitizeId(skinId.removePrefix(PREFIX)))

    private fun resolveRelativeFile(dir: File, relativePath: String): File? {
        if (relativePath.isBlank()) return null
        return try {
            val base = dir.canonicalFile
            val target = File(base, relativePath).canonicalFile
            if (target.path.startsWith(base.path) && target.exists()) target else null
        } catch (_: IOException) {
            null
        }
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(unsafeIdChars, "_").ifBlank { "photo_pet" }

    private fun PetAnimation.key(): String = name.lowercase(Locale.US)

    private fun Bitmap.fitIntoTransparentCanvas(size: Int, padding: Int): Bitmap {
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val maxSide = (size - padding * 2).toFloat()
        val scale = min(maxSide / width.toFloat(), maxSide / height.toFloat())
        val drawWidth = width * scale
        val drawHeight = height * scale
        val left = (size - drawWidth) / 2f
        val top = (size - drawHeight) / 2f
        canvas.drawBitmap(this, null, android.graphics.RectF(left, top, left + drawWidth, top + drawHeight), paint)
        return output
    }

    private fun Bitmap.normalizedCanvasOrFit(): Bitmap =
        if (width == DEFAULT_CANVAS_SIZE && height == DEFAULT_CANVAS_SIZE) {
            this
        } else {
            fitIntoTransparentCanvas(DEFAULT_CANVAS_SIZE, padding = 8)
        }

    private fun savePng(bitmap: Bitmap, file: File) {
        file.parentFile?.mkdirs()
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }
}
