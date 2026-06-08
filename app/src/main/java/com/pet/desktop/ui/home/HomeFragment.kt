package com.pet.desktop.ui.home

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.pet.desktop.R
import com.pet.desktop.agent.PetAgent
import com.pet.desktop.agent.DriveSystem
import com.pet.desktop.data.ai.ArkApiClient
import com.pet.desktop.data.ai.ArkPhotoPetGenerator
import com.pet.desktop.domain.model.GrowthStage
import com.pet.desktop.domain.model.PetAnimation
import com.pet.desktop.domain.repository.PetRepository
import com.pet.desktop.service.PetForegroundService
import com.pet.desktop.util.GeneratedSpriteSkinStore
import com.pet.desktop.util.GifLoader
import com.pet.desktop.util.Live2dPreviewCapture
import com.pet.desktop.util.OverlayPermissionHelper
import android.widget.LinearLayout
import android.graphics.Color
import android.graphics.Typeface
import java.io.File
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.droidsonroids.gif.GifImageView
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class HomeFragment : Fragment() {

    @Inject lateinit var petRepository: PetRepository
    @Inject lateinit var petAgent: PetAgent
    @Inject lateinit var photoPetGenerator: ArkPhotoPetGenerator
    @Inject lateinit var arkApiClient: ArkApiClient
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var isPetRunning = false

    private val relationOptions = listOf("女儿", "儿子", "孙女", "孙子", "老伴", "家人", "家庭宠物", "朋友")
    private val periodOptions = listOf("童年时期", "小学时期", "青春时期", "大学时期", "工作初期", "近期", "老照片时期")
    private val personalityOptions = listOf("温柔陪伴", "活泼撒娇", "可靠稳重", "安静守候", "轻松逗笑", "认真提醒")
    private val comfortStyleOptions = listOf("温柔陪伴", "轻松逗笑", "理性提醒", "撒娇转移")
    private val archiveEmotionOptions = listOf("温暖", "想念", "开心", "安心", "骄傲", "遗憾", "平静")

    private val sensorPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {}


    private var photoUri: Uri? = null
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && photoUri != null) {
            savePhotoPetDraft(photoUri!!)
        }
    }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) savePhotoPetDraft(uri)
    }

    override fun onCreateView(inflater: LayoutInflater, c: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_home, c, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<Button>(R.id.btn_toggle_pet).setOnClickListener { togglePet() }
        view.findViewById<Button>(R.id.btn_photo_pet)?.setOnClickListener { launchPhotoPet() }
        view.findViewById<Button>(R.id.btn_gallery_pet)?.setOnClickListener { launchGalleryPet() }
        setupSkinSelector(view)
        loadPetStatus()
        updateUI()
    }

    override fun onResume() { super.onResume(); loadPetStatus(); updateUI() }

    private fun togglePet() {
        val ctx = requireContext()
        if (!OverlayPermissionHelper.canDrawOverlays(ctx)) {
            Toast.makeText(ctx, "请先开启悬浮窗权限", Toast.LENGTH_SHORT).show()
            return
        }
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.RECORD_AUDIO)
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.CAMERA)
        if (needed.isNotEmpty()) sensorPermLauncher.launch(needed.toTypedArray())

        if (isPetRunning) { PetForegroundService.stop(ctx); isPetRunning = false }
        else { PetForegroundService.start(ctx); isPetRunning = true }
        updateUI()
    }

    private fun loadPetStatus() {
        scope.launch {
            try {
                val state = petRepository.getState()
                val v = view ?: return@launch
                val stageLabel = when (state.growthStage) {
                    GrowthStage.BABY -> "幼生"
                    GrowthStage.CHILD -> "幼年"
                    GrowthStage.TEEN -> "青春"
                    GrowthStage.ADULT -> "成年"
                }
                v.findViewById<TextView>(R.id.tv_pet_name_stage)?.text = "${state.name} · ${stageLabel}阶段"
                v.findViewById<TextView>(R.id.tv_stat_hunger)?.text = "${state.hunger}"
                v.findViewById<TextView>(R.id.tv_stat_happiness)?.text = "${state.happiness}"
                v.findViewById<TextView>(R.id.tv_stat_energy)?.text = "${state.energy}"
                v.findViewById<TextView>(R.id.tv_stat_affection)?.text = "${state.affection}"
                val next = when (state.growthStage) { GrowthStage.BABY -> 500; GrowthStage.CHILD -> 2000; GrowthStage.TEEN -> 5000; GrowthStage.ADULT -> state.xp.coerceAtLeast(1) }
                v.findViewById<TextView>(R.id.tv_xp_text)?.text = "${state.xp}/$next"
                val base = state.growthStage.xpThreshold
                v.findViewById<ProgressBar>(R.id.pb_main_xp)?.progress = if (next > base) ((state.xp - base) * 100) / (next - base) else 100
                val previewView = v.findViewById<GifImageView>(R.id.gif_preview)
                val currentSkin = requireContext().getSharedPreferences("pet_config", android.content.Context.MODE_PRIVATE)
                    .getString("selected_skin", "skin_gremlin") ?: "skin_gremlin"
                when {
                    GeneratedSpriteSkinStore.isGeneratedSkin(currentSkin) -> {
                        val agentProfile = GeneratedSpriteSkinStore.loadManifest(requireContext(), currentSkin)
                        val preview = GeneratedSpriteSkinStore.loadPreviewDrawable(requireContext(), currentSkin)
                            ?: GeneratedSpriteSkinStore.loadAnimationDrawable(requireContext(), currentSkin, PetAnimation.IDLE)
                        if (preview != null) previewView?.setImageDrawable(preview)
                        else previewView?.setImageResource(R.drawable.pet_placeholder)
                        if (agentProfile != null) {
                            v.findViewById<TextView>(R.id.tv_pet_name_stage)?.text =
                                "${agentProfile.name} · ${agentProfile.periodLabel}"
                            v.findViewById<TextView>(R.id.tv_personality)?.text =
                                "${agentProfile.personalitySummary} · ${agentProfile.comfortStyle}"
                            val archiveSummary = GeneratedSpriteSkinStore.archiveSummary(agentProfile)
                            if (archiveSummary.isNotBlank()) {
                                v.findViewById<TextView>(R.id.tv_inner_voice)?.text =
                                    "\"${archiveSummary.take(28)}\""
                            }
                        }
                    }
                    GifLoader.isLive2dSkin(currentSkin) -> {
                        loadLive2dPreview(previewView)
                    }
                    else -> {
                        val gif = GifLoader.loadGif(requireContext(), state.growthStage, PetAnimation.IDLE)
                        if (gif != null) previewView?.setImageDrawable(gif)
                        else previewView?.setImageResource(R.drawable.pet_placeholder)
                    }
                }

                // Inner voice
                val drive = petAgent.currentDrive
                    ?: DriveSystem.evaluate(state, state.lastInteraction)
                v.findViewById<TextView>(R.id.tv_inner_voice)?.text = "\"${drive.label}\""
                if (GeneratedSpriteSkinStore.isGeneratedSkin(currentSkin)) {
                    val agentProfile = GeneratedSpriteSkinStore.loadManifest(requireContext(), currentSkin)
                    val archiveSummary = agentProfile?.let { GeneratedSpriteSkinStore.archiveSummary(it) }.orEmpty()
                    if (archiveSummary.isNotBlank()) {
                        v.findViewById<TextView>(R.id.tv_inner_voice)?.text =
                            "\"${archiveSummary.take(28)}\""
                    }
                }

                // Relationship stage
                val relPhase = when {
                    state.affection >= 75 -> "羁绊"
                    state.affection >= 50 -> "亲密"
                    state.affection >= 20 -> "熟悉"
                    else -> "陌生"
                }
                v.findViewById<TextView>(R.id.tv_rel_label)?.text = relPhase
                v.findViewById<ProgressBar>(R.id.pb_relation)?.progress = state.affection

                // Personality
                if (!GeneratedSpriteSkinStore.isGeneratedSkin(currentSkin)) {
                    v.findViewById<TextView>(R.id.tv_personality)?.text = state.personality.summary()
                }

                // Today summary
                v.findViewById<TextView>(R.id.tv_today_summary)?.text =
                    "今日: XP+${state.xp} | 好感${state.affection}"
            } catch (_: Exception) {}
        }
    }

    private fun loadLive2dPreview(target: GifImageView?) {
        if (target == null) return
        val cached = Live2dPreviewCapture.getCachedPreview(requireContext())
        if (cached != null) {
            target.setImageBitmap(cached)
            return
        }
        target.setImageResource(R.drawable.pet_placeholder)
        val container = view?.findViewById<ViewGroup>(R.id.gif_container)
            ?: view as? ViewGroup ?: return
        scope.launch {
            val bmp = Live2dPreviewCapture.captureInto(container)
            if (bmp != null) {
                target.setImageBitmap(bmp)
                view?.let { setupSkinSelector(it) }
            }
        }
    }

    private fun launchPhotoPet() {
        // Direct camera capture
        try {
            val ctx = requireContext()
            val photoFile = File(ctx.cacheDir, "pet_photo_${System.currentTimeMillis()}.jpg")
            photoUri = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", photoFile)
            cameraLauncher.launch(photoUri!!)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "相机启动失败，请用相册选图", Toast.LENGTH_SHORT).show()
            galleryLauncher.launch("image/*")
        }
    }

    private fun launchGalleryPet() {
        galleryLauncher.launch("image/*")
    }

    private fun savePhotoPetDraft(uri: Uri) {
        scope.launch {
            try {
                val ctx = requireContext()
                Toast.makeText(ctx, "正在保存时光形象草稿...", Toast.LENGTH_SHORT).show()
                updatePhotoPetStatus("正在保存照片到手机...")

                val draft = withContext(Dispatchers.IO) {
                    val sourceBytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("image stream is empty")
                    val bitmap = BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size)
                        ?: throw IllegalStateException("image decode failed")
                    val generatedSkinId = GeneratedSpriteSkinStore.createPhotoDraftSkin(
                        context = ctx,
                        bitmap = bitmap,
                        sourceBytes = sourceBytes,
                        sourceExtension = sourceExtension(uri),
                        displayName = "时光形象草稿",
                        category = GeneratedSpriteSkinStore.CATEGORY_TIME_COMPANION
                    )
                    PhotoPetDraft(generatedSkinId, sourceBytes, sourceMimeType(uri))
                }

                val prefs = ctx.getSharedPreferences("pet_config", android.content.Context.MODE_PRIVATE)
                val draftProfile = GeneratedSpriteSkinStore.loadManifest(ctx, draft.skinId)
                prefs.edit()
                    .putString("selected_skin", draft.skinId)
                    .putString("selected_time_agent", draftProfile?.agentId)
                    .apply()
                PetForegroundService.reloadSkin(ctx)
                view?.let { setupSkinSelector(it) }
                loadPetStatus()
                Toast.makeText(ctx, "照片已保存，开始生成时光陪伴形象", Toast.LENGTH_SHORT).show()

                if (!photoPetGenerator.isConfigured()) {
                    updatePhotoPetStatus("草稿已保存。请先在 AI 大脑配置 Ark Key、文本模型和生图模型。")
                    openTimeAgentEditor(draft.skinId)
                    return@launch
                }

                try {
                    photoPetGenerator.generateIntoSkin(
                        context = ctx.applicationContext,
                        skinId = draft.skinId,
                        sourceBytes = draft.sourceBytes,
                        mimeType = draft.mimeType
                    ) { status ->
                        withContext(Dispatchers.Main) { updatePhotoPetStatus(status) }
                    }
                    PetForegroundService.reloadSkin(ctx)
                    view?.let { setupSkinSelector(it) }
                    loadPetStatus()
                    Toast.makeText(ctx, "时光陪伴形象生成完成", Toast.LENGTH_SHORT).show()
                    openTimeAgentEditor(draft.skinId)
                } catch (e: Exception) {
                    val reason = e.message?.take(120) ?: e.javaClass.simpleName
                    updatePhotoPetStatus("生成失败，已保留草稿：$reason")
                    Toast.makeText(ctx, "生成失败，已保留草稿", Toast.LENGTH_SHORT).show()
                    openTimeAgentEditor(draft.skinId)
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "保存失败: ${e.message?.take(50)}", Toast.LENGTH_SHORT).show()
                updatePhotoPetStatus("保存失败：${e.message?.take(120)}")
            }
        }
    }

    private fun sourceExtension(uri: Uri): String {
        val mime = requireContext().contentResolver.getType(uri)?.lowercase(Locale.US)
        return when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/jpeg", "image/jpg" -> "jpg"
            else -> "jpg"
        }
    }

    private fun sourceMimeType(uri: Uri): String =
        requireContext().contentResolver.getType(uri)?.lowercase(Locale.US)
            ?.takeIf { it.startsWith("image/") }
            ?: "image/jpeg"

    private fun updatePhotoPetStatus(message: String) {
        view?.findViewById<TextView>(R.id.tv_photo_pet_status)?.text = message
    }

    private data class PhotoPetDraft(
        val skinId: String,
        val sourceBytes: ByteArray,
        val mimeType: String
    )

    private fun processPhotoToPet(uri: Uri) {
        scope.launch {
            try {
                val ctx = requireContext()
                val inputStream = ctx.contentResolver.openInputStream(uri) ?: return@launch
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream.close()
                if (bitmap == null) { Toast.makeText(ctx, "图片加载失败", Toast.LENGTH_SHORT).show(); return@launch }

                Toast.makeText(ctx, "正在生成宠物...", Toast.LENGTH_SHORT).show()

                val generatedSkinId = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    GeneratedSpriteSkinStore.createStaticDraftSkin(
                        context = ctx,
                        bitmap = bitmap,
                        displayName = "Photo Pet Draft"
                    )
                }

                val prefs = ctx.getSharedPreferences("pet_config", android.content.Context.MODE_PRIVATE)
                prefs.edit().putString("selected_skin", generatedSkinId).apply()

                // Reload
                PetForegroundService.reloadSkin(ctx)
                view?.let { setupSkinSelector(it) }
                loadPetStatus()
                Toast.makeText(ctx, "宠物生成成功", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "生成失败: ${e.message?.take(50)}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun buildModelFromPhoto(bitmap: Bitmap, outDir: File) {
        val w = bitmap.width; val h = bitmap.height
        // Simple center-crop approach: assume face is in upper-center
        val headTop = (h * 0.0).toInt()
        val headBot = (h * 0.55).toInt()
        val bodyTop = (h * 0.4).toInt()
        val bodyBot = h
        val eyeTop = (h * 0.15).toInt()
        val eyeBot = (h * 0.35).toInt()
        val mouthTop = (h * 0.35).toInt()
        val mouthBot = (h * 0.48).toInt()

        val head = Bitmap.createBitmap(bitmap, (w * 0.1).toInt(), headTop, (w * 0.8).toInt(), headBot - headTop)
        val body = Bitmap.createBitmap(bitmap, (w * 0.15).toInt(), bodyTop, (w * 0.7).toInt(), bodyBot - bodyTop)
        val eyeL = Bitmap.createBitmap(bitmap, (w * 0.15).toInt(), eyeTop, (w * 0.3).toInt(), eyeBot - eyeTop)
        val eyeR = Bitmap.createBitmap(bitmap, (w * 0.55).toInt(), eyeTop, (w * 0.3).toInt(), eyeBot - eyeTop)
        val mouth = Bitmap.createBitmap(bitmap, (w * 0.3).toInt(), mouthTop, (w * 0.4).toInt(), mouthBot - mouthTop)

        savePng(head, File(outDir, "head.png"))
        savePng(body, File(outDir, "body.png"))
        savePng(eyeL, File(outDir, "eye_left.png"))
        savePng(eyeR, File(outDir, "eye_right.png"))
        savePng(mouth, File(outDir, "mouth.png"))

        val json = """
{
  "name": "custom_pet",
  "canvasSize": [256, 256],
  "parts": [
    {"id":"body","image":"body.png","anchor":[128,190],"zIndex":0,
     "bindings":[{"param":"breath","property":"scale_y","range":[0.97,1.03]}]},
    {"id":"head","image":"head.png","anchor":[128,95],"parent":"body","zIndex":1,
     "bindings":[
       {"param":"head_y","property":"rotate","range":[-10,10]},
       {"param":"head_z","property":"translate_x","range":[-6,6]},
       {"param":"breath","property":"translate_y","range":[-1,1]}
     ]},
    {"id":"eye_left","image":"eye_left.png","anchor":[108,85],"parent":"head","zIndex":2,
     "bindings":[
       {"param":"eye_l","property":"scale_y","range":[0.15,1.0]},
       {"param":"smile","property":"scale_y","range":[0.7,1.0]}
     ]},
    {"id":"eye_right","image":"eye_right.png","anchor":[148,85],"parent":"head","zIndex":2,
     "bindings":[
       {"param":"eye_r","property":"scale_y","range":[0.15,1.0]},
       {"param":"smile","property":"scale_y","range":[0.7,1.0]}
     ]},
    {"id":"mouth","image":"mouth.png","anchor":[128,108],"parent":"head","zIndex":2,
     "bindings":[
       {"param":"smile","property":"scale_x","range":[0.8,1.3]},
       {"param":"smile","property":"scale_y","range":[0.5,1.2]}
     ]}
  ],
  "parameters": {
    "breath":{"default":0,"min":-1,"max":1},
    "smile":{"default":0,"min":0,"max":1},
    "head_y":{"default":0,"min":-1,"max":1},
    "head_z":{"default":0,"min":-1,"max":1},
    "eye_l":{"default":1,"min":0,"max":1},
    "eye_r":{"default":1,"min":0,"max":1},
    "emotion":{"default":0.5,"min":0,"max":1},
    "energy":{"default":1,"min":0,"max":1}
  }
}"""
        File(outDir, "model.json").writeText(json)
    }

    private fun savePng(bmp: Bitmap, file: File) {
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun setupSkinSelector(view: View) {
        val ctx = requireContext()
        val prefs = ctx.getSharedPreferences("pet_config", android.content.Context.MODE_PRIVATE)
        val current = prefs.getString("selected_skin", "skin_gremlin") ?: "skin_gremlin"

        val gifContainer = view.findViewById<LinearLayout>(R.id.gif_container) ?: return
        gifContainer.removeAllViews()

        for (skin in GifLoader.SKINS) {
            val container = gifContainer
            val isSelected = skin.id == current

            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = 12 }
                setPadding(10, 10, 10, 10)
                background = resources.getDrawable(
                    if (isSelected) R.drawable.send_btn_bg else R.drawable.card_bg, null)
            }

            val preview = android.widget.ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(88, 88)
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                if (skin.isLive2d) {
                    val cached = Live2dPreviewCapture.getCachedPreview(ctx)
                    if (cached != null) setImageBitmap(cached)
                    else setImageResource(R.drawable.pet_placeholder)
                } else {
                    try {
                        val path = GifLoader.getAnimationPath(
                            com.pet.desktop.domain.model.GrowthStage.BABY, PetAnimation.IDLE, skin.id)
                        setImageDrawable(pl.droidsonroids.gif.GifDrawable(ctx.assets, path))
                    } catch (_: Exception) { setImageResource(R.drawable.pet_placeholder) }
                }
            }

            val label = TextView(ctx).apply {
                text = skin.name
                textSize = 11f
                setTextColor(if (isSelected) Color.WHITE else Color.DKGRAY)
                typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                gravity = android.view.Gravity.CENTER
            }
            val desc = TextView(ctx).apply {
                text = skin.category
                textSize = 9f
                setTextColor(if (isSelected) Color.WHITE else Color.GRAY)
                gravity = android.view.Gravity.CENTER
            }

            card.addView(preview)
            card.addView(label)
            card.addView(desc)
            card.setOnClickListener {
                android.util.Log.d("Live2DWebView", "Skin clicked: ${skin.id}")
                prefs.edit().putString("selected_skin", skin.id).apply()
                PetForegroundService.reloadSkin(ctx)
                setupSkinSelector(view)
                loadPetStatus()
            }
            container.addView(card)
        }

        for (skin in GeneratedSpriteSkinStore.listSkins(ctx)) {
            val container = gifContainer
            val skinId = GeneratedSpriteSkinStore.selectedSkinId(skin.id)
            val isSelected = skinId == current

            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = 12 }
                setPadding(10, 10, 10, 10)
                background = resources.getDrawable(
                    if (isSelected) R.drawable.send_btn_bg else R.drawable.card_bg, null)
            }

            val preview = android.widget.ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(88, 88)
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                val drawable = GeneratedSpriteSkinStore.loadPreviewDrawable(ctx, skinId)
                    ?: GeneratedSpriteSkinStore.loadAnimationDrawable(ctx, skinId, PetAnimation.IDLE)
                if (drawable != null) setImageDrawable(drawable)
                else setImageResource(R.drawable.pet_placeholder)
            }

            val label = TextView(ctx).apply {
                text = skin.name
                textSize = 11f
                setTextColor(if (isSelected) Color.WHITE else Color.DKGRAY)
                typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                gravity = android.view.Gravity.CENTER
            }
            val desc = TextView(ctx).apply {
                text = "${skin.familyRelation} · ${skin.periodLabel}"
                textSize = 9f
                setTextColor(if (isSelected) Color.WHITE else Color.GRAY)
                gravity = android.view.Gravity.CENTER
            }
            val personality = TextView(ctx).apply {
                text = listOfNotNull(
                    skin.personalitySummary,
                    skin.archiveTitle.takeIf { it.isNotBlank() }
                ).joinToString(" / ")
                textSize = 9f
                setTextColor(if (isSelected) Color.WHITE else Color.GRAY)
                gravity = android.view.Gravity.CENTER
                maxLines = 1
            }
            val edit = Button(ctx).apply {
                text = "编辑"
                textSize = 10f
                minHeight = 0
                minimumHeight = 0
                setPadding(8, 2, 8, 2)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 4 }
            }

            card.addView(preview)
            card.addView(label)
            card.addView(desc)
            card.addView(personality)
            card.addView(edit)
            card.setOnClickListener {
                prefs.edit()
                    .putString("selected_skin", skinId)
                    .putString("selected_time_agent", skin.agentId)
                    .apply()
                PetForegroundService.reloadSkin(ctx)
                setupSkinSelector(view)
                loadPetStatus()
            }
            edit.setOnClickListener {
                openTimeAgentEditor(skinId)
            }
            card.setOnLongClickListener {
                openTimeAgentEditor(skinId)
                true
            }
            container.addView(card)
        }
    }

    private fun openTimeAgentEditor(skinId: String) {
        requireContext()
            .getSharedPreferences("pet_config", android.content.Context.MODE_PRIVATE)
            .edit()
            .putString("editing_time_agent_skin", skinId)
            .apply()
        findNavController().navigate(R.id.nav_time_agent_edit)
    }

    private fun showTimeAgentEditor(skinId: String, isNew: Boolean) {
        val ctx = requireContext()
        val profile = GeneratedSpriteSkinStore.loadManifest(ctx, skinId) ?: return
        val form = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 8, 24, 0)
        }
        val scroll = ScrollView(ctx).apply { addView(form) }

        val displayName = form.addTextField("名字", profile.name)
        val callName = form.addTextField("自称/角色名", profile.callName.ifBlank { profile.name })
        val relation = form.addSpinnerField("关系", relationOptions, profile.familyRelation)
        val addressing = form.addTextField("称呼您", profile.ownerAddressing)
        val period = form.addSpinnerField("时期", periodOptions, profile.periodLabel)
        val personality = form.addSpinnerField("性格摘要", personalityOptions, profile.personalitySummary)
        val comfort = form.addSpinnerField("安慰方式", comfortStyleOptions, profile.comfortStyle)
        val voiceStyleSamples = form.addTextField(
            "语气样本",
            profile.voiceStyleSamples,
            multiLine = true
        )
        val voiceStyleSummary = form.addTextField(
            "语气摘要",
            profile.voiceStyleSummary,
            multiLine = true
        )
        val forbiddenPhrases = form.addTextField(
            "禁用表达",
            profile.forbiddenPhrases,
            multiLine = true
        )
        val careStrictness = form.addSeekField("照护严格度", profile.careStrictness)
        val nostalgiaLevel = form.addSeekField("怀旧倾向", profile.nostalgiaLevel)
        val archiveTitle = form.addTextField("时光档案标题", profile.archiveTitle)
        val archiveDate = form.addTextField("大概时间", profile.archiveDateText)
        val archiveEmotion = form.addSpinnerField("情绪标签", archiveEmotionOptions, profile.archiveEmotionTag)
        val archiveDescription = form.addTextField(
            "照片背后的故事",
            profile.archiveDescription.ifBlank { profile.archiveNote },
            multiLine = true
        )
        val archiveWeight = form.addSeekField("记忆权重", profile.archiveMemoryWeight)

        AlertDialog.Builder(ctx)
            .setTitle(if (isNew) "完善时光 Agent" else "编辑时光 Agent")
            .setView(scroll)
            .setNegativeButton("取消", null)
            .setNeutralButton("删除形象") { _, _ ->
                confirmDeleteTimeAgent(skinId)
            }
            .setPositiveButton("保存") { _, _ ->
                GeneratedSpriteSkinStore.updateTimeAgentProfile(
                    context = ctx,
                    skinId = skinId,
                    displayName = displayName.text.toString(),
                    callName = callName.text.toString(),
                    familyRelation = relation.selectedItem?.toString().orEmpty(),
                    ownerAddressing = addressing.text.toString(),
                    periodLabel = period.selectedItem?.toString().orEmpty(),
                    personalitySummary = personality.selectedItem?.toString().orEmpty(),
                    careStrictness = careStrictness.progress / 100f,
                    nostalgiaLevel = nostalgiaLevel.progress / 100f,
                    comfortStyle = comfort.selectedItem?.toString().orEmpty(),
                    voiceStyleSummary = voiceStyleSummary.text.toString(),
                    voiceStyleSamples = voiceStyleSamples.text.toString(),
                    forbiddenPhrases = forbiddenPhrases.text.toString(),
                    archiveTitle = archiveTitle.text.toString(),
                    archiveDateText = archiveDate.text.toString(),
                    archiveEmotionTag = archiveEmotion.selectedItem?.toString().orEmpty(),
                    archiveDescription = archiveDescription.text.toString(),
                    archiveMemoryWeight = archiveWeight.progress / 100f
                )
                GeneratedSpriteSkinStore.loadManifest(ctx, skinId)?.let { updated ->
                    ctx.getSharedPreferences("pet_config", android.content.Context.MODE_PRIVATE)
                        .edit()
                        .putString("selected_skin", skinId)
                        .putString("selected_time_agent", updated.agentId)
                        .apply()
                }
                PetForegroundService.reloadSkin(ctx)
                view?.let { setupSkinSelector(it) }
                loadPetStatus()
                updatePhotoPetStatus("已保存时光 Agent：${displayName.text}")
            }
            .show()
    }

    private fun confirmDeleteTimeAgent(skinId: String) {
        val ctx = requireContext()
        val profile = GeneratedSpriteSkinStore.loadManifest(ctx, skinId)
        AlertDialog.Builder(ctx)
            .setTitle("删除时光形象")
            .setMessage("要删除“${profile?.name ?: "这个形象"}”吗？本地生成资源和时光档案会一起移除。")
            .setNegativeButton("取消", null)
            .setPositiveButton("删除") { _, _ ->
                val deleted = GeneratedSpriteSkinStore.deleteSkin(ctx, skinId)
                val prefs = ctx.getSharedPreferences("pet_config", android.content.Context.MODE_PRIVATE)
                if (prefs.getString("selected_skin", null) == skinId) {
                    prefs.edit()
                        .putString("selected_skin", "skin_gremlin")
                        .remove("selected_time_agent")
                        .apply()
                    PetForegroundService.reloadSkin(ctx)
                }
                view?.let { setupSkinSelector(it) }
                loadPetStatus()
                updatePhotoPetStatus(if (deleted) "已删除时光形象" else "删除失败")
            }
            .show()
    }

    private fun LinearLayout.addTextField(
        label: String,
        value: String,
        multiLine: Boolean = false
    ): EditText {
        addView(TextView(context).apply {
            text = label
            textSize = 12f
            setTextColor(Color.DKGRAY)
        })
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val field = EditText(context).apply {
            setText(value)
            textSize = 14f
            setSingleLine(!multiLine)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            if (multiLine) {
                minLines = 2
                maxLines = 4
            }
        }
        row.addView(field)
        addView(row)
        return field
    }

    private fun LinearLayout.addSpinnerField(
        label: String,
        options: List<String>,
        selected: String
    ): Spinner {
        addView(TextView(context).apply {
            text = label
            textSize = 12f
            setTextColor(Color.DKGRAY)
        })
        return Spinner(context).apply {
            adapter = ArrayAdapter(
                context,
                android.R.layout.simple_spinner_dropdown_item,
                options
            )
            setSelection(options.indexOf(selected).takeIf { it >= 0 } ?: 0)
            this@addSpinnerField.addView(this)
        }
    }

    private fun LinearLayout.addSeekField(label: String, value: Float): SeekBar {
        val title = TextView(context).apply {
            text = "$label ${(value * 100).toInt()}"
            textSize = 12f
            setTextColor(Color.DKGRAY)
        }
        addView(title)
        return SeekBar(context).apply {
            max = 100
            progress = (value.coerceIn(0f, 1f) * 100).toInt()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    title.text = "$label $progress"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
            this@addSeekField.addView(this)
        }
    }

    private fun updateUI() {
        val v = view ?: return; val ctx = context ?: return
        val hasOverlay = OverlayPermissionHelper.canDrawOverlays(ctx)
        v.findViewById<TextView>(R.id.tv_overlay_status)?.text =
            if (!hasOverlay) "请在设置页开启悬浮窗权限" else ""
        val btn = v.findViewById<Button>(R.id.btn_toggle_pet)
        btn?.isEnabled = hasOverlay
        btn?.text = if (isPetRunning) "收回宠物" else "召唤宠物"
    }
}
