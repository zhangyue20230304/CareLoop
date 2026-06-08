package com.pet.desktop.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.Log
import com.pet.desktop.util.GeneratedSpriteSkinStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import java.io.ByteArrayOutputStream
import java.util.ArrayDeque
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

@Singleton
class ArkPhotoPetGenerator @Inject constructor(
    private val arkApiClient: ArkApiClient
) {
    private var lastCloudError: String? = null

    fun isConfigured(): Boolean = arkApiClient.isTextAvailable() && arkApiClient.isImageAvailable()

    suspend fun generateIntoSkin(
        context: Context,
        skinId: String,
        sourceBytes: ByteArray,
        mimeType: String,
        onStatus: suspend (String) -> Unit = {}
    ) = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            throw IllegalStateException("请先在 AI 大脑配置 Ark API Key、文本模型和生图模型")
        }

        lastCloudError = null
        if (BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size) == null) {
            throw IllegalStateException("source image decode failed")
        }

        onStatus("正在分析自拍特征...")
        GeneratedSpriteSkinStore.updateGenerationStatus(context, skinId, "ark_analyzing_photo")
        val descriptor = try {
            analyzePhoto(sourceBytes, mimeType)
        } catch (error: Throwable) {
            rememberCloudError("vision analysis", error)
            onStatus("云端视觉模型暂不可用，先使用本地兜底构建形象...")
            "a real-person selfie converted into a cute chibi mobile desktop pet, familiar hairstyle, eyeglasses and outfit if visible"
        }

        onStatus("正在生成电子朋友主形象...")
        GeneratedSpriteSkinStore.updateGenerationStatus(context, skinId, "ark_generating_master")
        val masterResult = try {
            generateMasterSprite(descriptor)
        } catch (error: Throwable) {
            rememberCloudError("image generation", error)
            onStatus("2D形象生成失败，请检查生图模型配置后重试。")
            throw IllegalStateException(
                "2D image generation failed: ${error.message ?: error.javaClass.simpleName}",
                error
            )
        }
        val master = masterResult.bitmap

        onStatus("正在构建动作系统...")
        GeneratedSpriteSkinStore.updateGenerationStatus(context, skinId, "ark_building_actions")
        val animations = buildLocalAnimations(master)
        val status = if (lastCloudError == null) "ark_generated_local_actions" else "ark_fallback_local_actions"

        GeneratedSpriteSkinStore.replaceGeneratedSkinAssets(
            context = context,
            skinId = skinId,
            master = master,
            preview = master,
            animations = animations,
            generationStatus = status
        )
        val finalStatus = if (lastCloudError == null) {
            "电子朋友已生成，形象和动作系统已写入手机"
        } else {
            "已生成可动电子朋友；云端模型暂不可用，原因：${lastCloudError?.take(80)}"
        }
        onStatus(finalStatus)
    }

    private fun rememberCloudError(stage: String, error: Throwable) {
        val reason = error.message ?: error.javaClass.simpleName
        lastCloudError = "$stage: $reason"
        Log.e(TAG, "Ark $stage failed: $reason", error)
    }

    private suspend fun analyzePhoto(sourceBytes: ByteArray, mimeType: String): String {
        val prompt = """
            观察这张自拍，提取适合图像生成模型复现为电子宠物的外观特征。
            只输出一段英文提示词，不要解释，不要输出列表。
            必须包含：发型、发色、是否戴眼镜、脸型、明显配饰、服装颜色、整体气质。
            风格目标：cute chibi mobile desktop pet, full body, friendly, familiar likeness, clean silhouette.
        """.trimIndent()
        return arkApiClient.generateVisionText(prompt, sourceBytes, mimeType)
            .replace('\n', ' ')
            .take(1200)
    }

    private data class GeneratedMaster(
        val bitmap: Bitmap,
        val referenceUrl: String?
    )

    private suspend fun generateMasterSprite(descriptor: String): GeneratedMaster {
        val prompt = """
            Create one cute chibi electronic pet character based on these real-person features:
            $descriptor

            Requirements: full body, front-facing standing pose, oversized head, small body,
            familiar facial features, keep eyeglasses or distinctive hair if present,
            transparent background, crisp outline, readable at 128px, no text, no extra objects,
            mobile game sprite, polished 2D illustration.
        """.trimIndent()
        val result = arkApiClient.generateImageResult(prompt)
        val bitmap = BitmapFactory.decodeByteArray(result.bytes, 0, result.bytes.size)
            ?: throw IllegalStateException("Ark image decode failed")
        return GeneratedMaster(
            bitmap = bitmap.eraseLightBackground().normalizeSpriteFrame(targetHeight = MASTER_TARGET_HEIGHT),
            referenceUrl = result.url
        )
    }

    private suspend fun buildAnimations(
        descriptor: String,
        master: Bitmap
    ): Map<String, GeneratedSpriteSkinStore.AnimationFrames> {
        val runStart = runCatching {
            Log.i(TAG, "Generating right-facing run start pose")
            generateRunStartSprite(descriptor, master)
        }.onFailure { error ->
            Log.w(TAG, "Ark run start pose generation failed, using master as motion reference", error)
        }.onSuccess {
            Log.i(TAG, "Run start pose generated; hasUrl=${!it.referenceUrl.isNullOrBlank()}")
        }.getOrNull()

        val masterReference = ArkApiClient.ImageReference(master.toPngBytes(), "image/png")
        val runStartReference = runStart?.bitmap
            ?.let { ArkApiClient.ImageReference(it.toPngBytes(), "image/png") }
        val poseGuideReference = ArkApiClient.ImageReference(buildRunPoseGuidePng(), "image/png")

        val cloudRunRight = generateRunSheetWithRetry(
            descriptor = descriptor,
            masterReference = masterReference,
            runStartReference = runStartReference,
            poseGuideReference = poseGuideReference
        )

        val runRight = cloudRunRight.takeIf { isRunSequenceUsable(it) }
            ?: proceduralRun(master).also {
                if (lastCloudError == null) lastCloudError = "run sheet generation: generated frames failed quality checks"
            }
        val runLeft = runRight.map { it.mirrored() }
        val runUp = directionalVariant(runRight, -6f)
        val runDown = directionalVariant(runRight, 6f)
        return linkedMapOf(
            "idle" to GeneratedSpriteSkinStore.AnimationFrames(proceduralIdle(master), true, 120),
            "happy" to GeneratedSpriteSkinStore.AnimationFrames(proceduralHappy(master), true, 80),
            "sad" to GeneratedSpriteSkinStore.AnimationFrames(proceduralSad(master), true, 130),
            "wave" to GeneratedSpriteSkinStore.AnimationFrames(proceduralWave(master), true, 80),
            "walk" to GeneratedSpriteSkinStore.AnimationFrames(runRight, true, RUN_FRAME_MS),
            "run_right" to GeneratedSpriteSkinStore.AnimationFrames(runRight, true, RUN_FRAME_MS),
            "run_left" to GeneratedSpriteSkinStore.AnimationFrames(runLeft, true, RUN_FRAME_MS),
            "run_up" to GeneratedSpriteSkinStore.AnimationFrames(runUp, true, RUN_FRAME_MS),
            "run_down" to GeneratedSpriteSkinStore.AnimationFrames(runDown, true, RUN_FRAME_MS),
            "run_up_right" to GeneratedSpriteSkinStore.AnimationFrames(directionalVariant(runRight, -3f), true, RUN_FRAME_MS),
            "run_down_right" to GeneratedSpriteSkinStore.AnimationFrames(directionalVariant(runRight, 3f), true, RUN_FRAME_MS),
            "run_up_left" to GeneratedSpriteSkinStore.AnimationFrames(directionalVariant(runLeft, 3f), true, RUN_FRAME_MS),
            "run_down_left" to GeneratedSpriteSkinStore.AnimationFrames(directionalVariant(runLeft, -3f), true, RUN_FRAME_MS)
        )
    }

    private fun buildLocalAnimations(
        master: Bitmap
    ): Map<String, GeneratedSpriteSkinStore.AnimationFrames> {
        val runRight = proceduralRun(master)
        val runLeft = runRight.map { it.mirrored() }
        val runUp = directionalVariant(runRight, -6f)
        val runDown = directionalVariant(runRight, 6f)
        return linkedMapOf(
            "idle" to GeneratedSpriteSkinStore.AnimationFrames(proceduralIdle(master), true, 120),
            "happy" to GeneratedSpriteSkinStore.AnimationFrames(proceduralHappy(master), true, 80),
            "sad" to GeneratedSpriteSkinStore.AnimationFrames(proceduralSad(master), true, 130),
            "wave" to GeneratedSpriteSkinStore.AnimationFrames(proceduralWave(master), true, 80),
            "walk" to GeneratedSpriteSkinStore.AnimationFrames(runRight, true, RUN_FRAME_MS),
            "run_right" to GeneratedSpriteSkinStore.AnimationFrames(runRight, true, RUN_FRAME_MS),
            "run_left" to GeneratedSpriteSkinStore.AnimationFrames(runLeft, true, RUN_FRAME_MS),
            "run_up" to GeneratedSpriteSkinStore.AnimationFrames(runUp, true, RUN_FRAME_MS),
            "run_down" to GeneratedSpriteSkinStore.AnimationFrames(runDown, true, RUN_FRAME_MS),
            "run_up_right" to GeneratedSpriteSkinStore.AnimationFrames(directionalVariant(runRight, -3f), true, RUN_FRAME_MS),
            "run_down_right" to GeneratedSpriteSkinStore.AnimationFrames(directionalVariant(runRight, 3f), true, RUN_FRAME_MS),
            "run_up_left" to GeneratedSpriteSkinStore.AnimationFrames(directionalVariant(runLeft, 3f), true, RUN_FRAME_MS),
            "run_down_left" to GeneratedSpriteSkinStore.AnimationFrames(directionalVariant(runLeft, -3f), true, RUN_FRAME_MS)
        )
    }

    private suspend fun generateRunSheetWithRetry(
        descriptor: String,
        masterReference: ArkApiClient.ImageReference,
        runStartReference: ArkApiClient.ImageReference?,
        poseGuideReference: ArkApiClient.ImageReference
    ): List<Bitmap> {
        val firstPass = runCatching {
            Log.i(TAG, "Generating image-only run sprite sheet")
            generateRunSpriteSheet(
                descriptor = descriptor,
                masterReference = masterReference,
                runStartReference = runStartReference,
                poseGuideReference = poseGuideReference,
                strongerMotion = false
            )
        }.onFailure { error ->
            rememberCloudError("run sheet generation", error)
        }.getOrElse { emptyList() }

        if (isRunSequenceUsable(firstPass) && hasMeaningfulRunMotion(firstPass)) {
            return firstPass
        }

        if (firstPass.isNotEmpty()) {
            Log.w(TAG, "Ark run sheet did not pass motion gate; retrying with stronger action prompt")
        }

        val secondPass = runCatching {
            generateRunSpriteSheet(
                descriptor = descriptor,
                masterReference = masterReference,
                runStartReference = runStartReference,
                poseGuideReference = poseGuideReference,
                strongerMotion = true
            )
        }.onFailure { error ->
            rememberCloudError("run sheet action retry", error)
        }.getOrElse { emptyList() }

        if (isRunSequenceUsable(secondPass) && hasMeaningfulRunMotion(secondPass)) {
            return secondPass
        }

        if (secondPass.isNotEmpty()) {
            Log.w(TAG, "Ark action retry still did not pass motion gate; generating pose-by-pose run keys")
        }

        val keyPoseRun = runCatching {
            generateRunKeyPoseFrames(
                descriptor = descriptor,
                masterReference = masterReference,
                runStartReference = runStartReference
            )
        }.onFailure { error ->
            rememberCloudError("run key pose generation", error)
        }.getOrElse { emptyList() }

        return when {
            isRunSequenceUsable(keyPoseRun) && hasMeaningfulRunMotion(keyPoseRun) -> keyPoseRun
            isRunSequenceUsable(keyPoseRun) -> keyPoseRun.also {
                Log.w(TAG, "Ark key-pose run is usable but still has low measured motion")
            }
            isRunSequenceUsable(secondPass) -> secondPass.also {
                Log.w(TAG, "Ark action retry is usable but still has low measured upper-body motion")
            }
            isRunSequenceUsable(firstPass) -> firstPass
            else -> emptyList()
        }
    }

    private suspend fun generateRunSpriteSheet(
        descriptor: String,
        masterReference: ArkApiClient.ImageReference,
        runStartReference: ArkApiClient.ImageReference?,
        poseGuideReference: ArkApiClient.ImageReference,
        strongerMotion: Boolean
    ): List<Bitmap> {
        val references = if (runStartReference != null) {
            listOf(masterReference, runStartReference, poseGuideReference)
        } else {
            listOf(masterReference, poseGuideReference)
        }
        val prompt = buildRunSheetPrompt(
            descriptor = descriptor,
            hasRunStartReference = runStartReference != null,
            strongerMotion = strongerMotion
        )
        val bytes = runCatching {
            arkApiClient.generateImage(
                prompt = prompt,
                size = RUN_SHEET_IMAGE_SIZE,
                referenceImages = references
            )
        }.getOrElse { referenceError ->
            Log.w(TAG, "Ark reference run sheet failed, retrying text-only", referenceError)
            arkApiClient.generateImage(prompt, size = RUN_SHEET_IMAGE_SIZE)
        }
        val sheet = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalStateException("Ark run sheet decode failed")
        return splitSpriteSheet(sheet.eraseSheetArtifacts(), columns = 4, rows = 3)
    }

    private data class RunKeyPoseSpec(
        val name: String,
        val pose: String
    )

    private suspend fun generateRunKeyPoseFrames(
        descriptor: String,
        masterReference: ArkApiClient.ImageReference,
        runStartReference: ArkApiClient.ImageReference?
    ): List<Bitmap> {
        val references = listOfNotNull(masterReference, runStartReference)
        val poses = listOf(
            RunKeyPoseSpec(
                name = "contact_a",
                pose = "right-facing sprint contact pose: near leg forward and bent, far leg stretched back, near arm back, far arm forward"
            ),
            RunKeyPoseSpec(
                name = "passing_a",
                pose = "right-facing passing pose: both feet close under the body, rear heel lifting, torso leaning forward, arms crossing through the middle"
            ),
            RunKeyPoseSpec(
                name = "contact_b",
                pose = "right-facing sprint contact pose with the opposite leg phase: far leg forward and bent, near leg stretched back, far arm back, near arm forward"
            ),
            RunKeyPoseSpec(
                name = "airborne",
                pose = "right-facing airborne run pose: both feet off the ground, knees bent, arms pumping opposite the legs, head and torso leaning forward"
            )
        )
        val keyFrames = poses.mapIndexed { index, spec ->
            Log.i(TAG, "Generating run key pose ${index + 1}/${poses.size}: ${spec.name}")
            val prompt = buildRunKeyPosePrompt(
                descriptor = descriptor,
                pose = spec.pose,
                hasRunStartReference = runStartReference != null
            )
            val bytes = arkApiClient.generateImage(
                prompt = prompt,
                size = RUN_KEYPOSE_IMAGE_SIZE,
                referenceImages = references
            )
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Ark run key pose decode failed: ${spec.name}")
            bitmap.eraseChromaGreen()
                .eraseLightBackground()
                .erasePureWhiteArtifacts()
                .removeSheetLineArtifacts()
                .normalizeSpriteFrame(targetHeight = RUN_TARGET_HEIGHT, erasePureWhite = true)
        }
        return densifyFrameSequence(keyFrames, RUN_FRAME_COUNT)
    }

    private fun buildRunKeyPosePrompt(
        descriptor: String,
        pose: String,
        hasRunStartReference: Boolean
    ): String {
        val inputImages = if (hasRunStartReference) {
            """
                Input images:
                Image 1: canonical identity reference. Preserve this exact character.
                Image 2: approved running style reference. Use only for right-facing body orientation and energetic attitude.
            """.trimIndent()
        } else {
            """
                Input image:
                Image 1: canonical identity reference. Preserve this exact character.
            """.trimIndent()
        }
        return """
            Use case: identity-preserve
            Asset type: one PNG frame for a mobile desktop-pet run animation
            Primary request: draw one full-body chibi electronic friend in this exact run-cycle key pose: $pose.
            Character identity to preserve: $descriptor

            $inputImages

            Non-negotiable constraints:
            Same face, glasses if present, hair silhouette, outfit, color palette, head/body ratio, line weight, and polished 2D sprite style as Image 1.
            The character must face and run to the right with a natural head/face turn and forward torso lean.
            This is one single animation frame, not a sprite sheet. Do not draw panels, borders, separators, frame numbers, or duplicate characters.

            Background for app extraction:
            Perfectly flat solid #00ff00 chroma-key background, no shadows, no gradients, no floor, no white panel, no black panel.
            Do not use #00ff00 inside the character.

            Avoid:
            idle stance, standing pose, front-facing pose, fighting pose, copied static run pose, cropped head, cropped feet, text, watermark, props, motion trails.
        """.trimIndent()
    }

    private fun buildRunSheetPrompt(
        descriptor: String,
        hasRunStartReference: Boolean,
        strongerMotion: Boolean
    ): String {
        val inputImages = if (hasRunStartReference) {
            """
                Input images:
                Image 1: canonical identity reference. Lock the exact character design, face, hair, glasses, outfit, chibi proportions, palette, and outline thickness.
                Image 2: approved right-facing running style reference. Use it for body orientation, head turn, and lively running attitude.
                Image 3: pose timing guide only. Use it only to time the limbs; do not draw or copy the guide lines, colors, or stick figure.
            """.trimIndent()
        } else {
            """
                Input images:
                Image 1: canonical identity reference. Lock the exact character design, face, hair, glasses, outfit, chibi proportions, palette, and outline thickness.
                Image 2: pose timing guide only. Use it only to time the limbs; do not draw or copy the guide lines, colors, or stick figure.
            """.trimIndent()
        }
        val motionIntensity = if (strongerMotion) {
            """
                Action director pass: exaggerate the full-body run enough to read clearly at 128 px.
                The head, face, torso, hair, hoodie, arms, and both legs must all change pose across the frames.
                Do not paste a static front-facing head over moving legs. Do not keep eyes, glasses, or mouth locked in the same screen position.
                All 12 cells must be side-facing right-running poses from one continuous run cycle: no idle stance, no standing pose, no fighting pose, no front-facing pause frame.
                Frames 1, 4, 7, and 10 must have clearly different silhouettes. Include opposite leg phases: left leg forward/right leg back in some frames, then right leg forward/left leg back in other frames.
            """.trimIndent()
        } else {
            """
                Action: a lively right-facing run cycle. The whole body participates: head and face turn with the body, torso leans forward,
                shoulders counter-rotate, hair and hoodie follow the motion, arms swing opposite the legs, and both legs alternate through contact, passing, lift, and landing.
                All 12 cells must be running poses, not standing poses or front-facing pause frames.
                The leg positions must visibly alternate across the sheet; do not repeat the same running pose in every cell.
            """.trimIndent()
        }
        return """
            Use case: stylized-concept
            Asset type: mobile desktop-pet PNG sprite sheet for frame animation
            Primary request: create exactly one 12-frame right-facing running cycle sprite sheet for the same chibi electronic friend.
            Character identity to preserve: $descriptor

            $inputImages

            Non-negotiable identity constraints:
            Every cell must show the same character from Image 1, not a redesigned similar character.
            Preserve the same facial landmarks, glasses if present, hairstyle silhouette, outfit colors, head/body ratio, line weight, and cute polished 2D sprite style.

            $motionIntensity

            Layout constraints:
            4 columns by 3 rows, exactly 12 equal cells, reading order left-to-right then top-to-bottom.
            One complete full-body character per cell, centered, same scale, feet visible, generous padding.
            Each frame is a newly drawn full-character pose, not a duplicated body with only legs swapped.
            The 4 by 3 layout must be invisible: do not draw separators, cell borders, rectangles, panels, or picture frames.

            Background for app extraction:
            Use one continuous perfectly flat solid #00ff00 chroma-key background across the whole sheet and every cell.
            The background must be one uniform color with no shadows, no gradients, no texture, no floor plane, no white panel, no black panel, and no lighting variation.
            Do not use #00ff00 anywhere inside the character.

            Avoid:
            text, captions, watermark, grid lines, guide boxes, brackets, visible cell borders, white or black rectangular frames, frame numbers, extra characters, props, floor, shadows, motion trails,
            cropped head, cropped feet, inconsistent outfit, changing hair, changing glasses, front-facing static face, sliding-only motion, bouncing-only motion.
        """.trimIndent()
    }

    private suspend fun generateRunStartSprite(
        descriptor: String,
        master: Bitmap
    ): GeneratedMaster {
        val prompt = """
            Use case: identity-preserve
            Asset type: mobile desktop-pet action reference
            Primary request: convert the supplied chibi electronic friend into one right-facing three-quarter running start pose.
            Input image: exact canonical identity reference.
            Character features to preserve: $descriptor

            Preserve the same face, hair, glasses if present, outfit, head/body ratio, outline, and color palette.
            The character must face and run to the right, not front-facing. Show natural head turn, face angle,
            forward torso lean, one leg forward, one leg back, and arms swinging.
            Full body visible, polished 2D sprite, crisp silhouette.

            Use a perfectly flat solid #00ff00 chroma-key background with no shadows, no gradient, no floor, and no white panel.
            Do not use #00ff00 inside the character. No text, no watermark, no props.
        """.trimIndent()
        val result = arkApiClient.generateImageResult(
            prompt = prompt,
            size = RUN_SHEET_IMAGE_SIZE,
            referenceImages = listOf(ArkApiClient.ImageReference(master.toPngBytes(), "image/png"))
        )
        val bitmap = BitmapFactory.decodeByteArray(result.bytes, 0, result.bytes.size)
            ?: throw IllegalStateException("Ark run start image decode failed")
        return GeneratedMaster(
            bitmap = bitmap.eraseChromaGreen()
                .eraseLightBackground()
                .erasePureWhiteArtifacts()
                .normalizeSpriteFrame(targetHeight = RUN_TARGET_HEIGHT, erasePureWhite = true),
            referenceUrl = result.url
        )
    }

    private fun frameDifference(first: Bitmap, second: Bitmap): Float {
        val sampleSize = 32
        var diff = 0L
        var count = 0
        for (y in 0 until sampleSize) {
            val sourceY = (y + 0.5f) * FRAME_SIZE / sampleSize
            for (x in 0 until sampleSize) {
                val sourceX = (x + 0.5f) * FRAME_SIZE / sampleSize
                val a = first.getPixel(sourceX.toInt().coerceIn(0, first.width - 1), sourceY.toInt().coerceIn(0, first.height - 1))
                val b = second.getPixel(sourceX.toInt().coerceIn(0, second.width - 1), sourceY.toInt().coerceIn(0, second.height - 1))
                diff += pixelDifference(a, b)
                count++
            }
        }
        return if (count == 0) 0f else diff.toFloat() / count.toFloat()
    }

    private fun pixelDifference(first: Int, second: Int): Int {
        val alphaA = first ushr 24
        val alphaB = second ushr 24
        val redA = (first shr 16) and 0xff
        val redB = (second shr 16) and 0xff
        val greenA = (first shr 8) and 0xff
        val greenB = (second shr 8) and 0xff
        val blueA = first and 0xff
        val blueB = second and 0xff
        return kotlin.math.abs(alphaA - alphaB) +
            kotlin.math.abs(redA - redB) +
            kotlin.math.abs(greenA - greenB) +
            kotlin.math.abs(blueA - blueB)
    }

    private fun splitSpriteSheet(sheet: Bitmap, columns: Int, rows: Int): List<Bitmap> {
        val cellWidth = sheet.width / columns
        val cellHeight = sheet.height / rows
        if (cellWidth <= 0 || cellHeight <= 0) return emptyList()
        val keyFrames = (0 until rows).flatMap { row ->
            (0 until columns).map { column ->
                Bitmap.createBitmap(sheet, column * cellWidth, row * cellHeight, cellWidth, cellHeight)
                    .eraseSheetArtifacts()
                    .normalizeSpriteFrame(targetHeight = RUN_TARGET_HEIGHT, erasePureWhite = true)
            }
        }
        return densifyFrameSequence(keyFrames, RUN_FRAME_COUNT)
    }

    private fun proceduralIdle(master: Bitmap): List<Bitmap> =
        (0 until 8).map { index ->
            val phase = phase(index, 8)
            master.transformed(
                scaleY = 1f + (sin(phase) * 0.018f).toFloat(),
                translateY = (sin(phase) * -2.5f).toFloat()
            )
        }

    private fun proceduralHappy(master: Bitmap): List<Bitmap> =
        (0 until 12).map { index ->
            val phase = phase(index, 12)
            val jump = kotlin.math.max(0.0, sin(phase)).toFloat()
            master.transformed(
                scaleX = 1f + jump * 0.04f,
                scaleY = 1f + jump * 0.06f,
                translateY = -jump * 12f,
                rotation = (sin(phase * 2.0) * 5.5f).toFloat()
            )
        }

    private fun proceduralSad(master: Bitmap): List<Bitmap> =
        (0 until 8).map { index ->
            val phase = phase(index, 8)
            master.transformed(
                scaleX = 0.95f,
                scaleY = 0.95f,
                translateY = 7f + (sin(phase) * 2f).toFloat(),
                rotation = (sin(phase) * 2.5f).toFloat()
            )
        }

    private fun proceduralWave(master: Bitmap): List<Bitmap> =
        (0 until 12).map { index ->
            val phase = phase(index, 12)
            master.transformed(
                rotation = (sin(phase * 2.0) * 7f).toFloat(),
                translateX = (sin(phase) * 2.5f).toFloat(),
                translateY = (cos(phase) * -2f).toFloat()
            )
        }

    private fun proceduralRun(master: Bitmap): List<Bitmap> =
        (0 until RUN_FRAME_COUNT).map { index ->
            val phase = phase(index, RUN_FRAME_COUNT)
            val stride = sin(phase)
            val bounce = kotlin.math.abs(sin(phase * 2.0))
            master.transformed(
                scaleX = (1.0 + cos(phase * 2.0) * 0.035).toFloat(),
                scaleY = (1.0 - cos(phase * 2.0) * 0.035).toFloat(),
                translateX = (stride * 4.0).toFloat(),
                translateY = (-bounce * 8.0 + 3.0).toFloat(),
                rotation = (stride * 7.0).toFloat()
            )
        }

    private fun directionalVariant(frames: List<Bitmap>, rotation: Float): List<Bitmap> =
        frames.mapIndexed { index, frame ->
            val phase = phase(index, frames.size.coerceAtLeast(1))
            frame.transformed(
                rotation = rotation,
                translateY = (sin(phase) * 1.5f).toFloat()
            )
        }

    private fun phase(index: Int, total: Int): Double =
        2.0 * PI * index.toDouble() / total.coerceAtLeast(1).toDouble()

    private fun Bitmap.eraseLightBackground(): Bitmap {
        val source = copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)

        val visited = BooleanArray(pixels.size)
        val queue = ArrayDeque<Int>()

        fun enqueueIfBackground(index: Int) {
            if (!visited[index] && isRemovableBackground(pixels[index])) {
                visited[index] = true
                queue.add(index)
            }
        }

        for (x in 0 until source.width) {
            enqueueIfBackground(x)
            enqueueIfBackground((source.height - 1) * source.width + x)
        }
        for (y in 0 until source.height) {
            enqueueIfBackground(y * source.width)
            enqueueIfBackground(y * source.width + source.width - 1)
        }

        while (queue.isNotEmpty()) {
            val index = queue.removeFirst()
            pixels[index] = pixels[index] and 0x00ffffff
            val x = index % source.width
            val y = index / source.width
            if (x > 0) enqueueIfBackground(index - 1)
            if (x < source.width - 1) enqueueIfBackground(index + 1)
            if (y > 0) enqueueIfBackground(index - source.width)
            if (y < source.height - 1) enqueueIfBackground(index + source.width)
        }

        source.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        return source
    }

    private fun Bitmap.eraseSheetArtifacts(): Bitmap =
        eraseChromaGreen().eraseLightBackground().erasePureWhiteArtifacts().removeSheetLineArtifacts()

    private fun Bitmap.normalizeSpriteFrame(
        size: Int = FRAME_SIZE,
        targetHeight: Int,
        padding: Int = 8,
        erasePureWhite: Boolean = false
    ): Bitmap {
        val cleaned = if (erasePureWhite) {
            eraseLightBackground().erasePureWhiteArtifacts()
        } else {
            eraseLightBackground()
        }
        val bounds = cleaned.contentBounds(ignoreNearWhite = true)
            ?: return cleaned.fitIntoCanvas(size, padding).removeDetachedLightArtifacts()
        val crop = Bitmap.createBitmap(cleaned, bounds.left, bounds.top, bounds.width(), bounds.height())
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val maxWidth = (size - padding * 2).toFloat()
        val maxHeight = min(targetHeight, size - padding * 2).toFloat()
        val scale = min(maxWidth / crop.width.toFloat(), maxHeight / crop.height.toFloat())
        val drawWidth = crop.width * scale
        val drawHeight = crop.height * scale
        val left = (size - drawWidth) / 2f
        val top = (size - padding) - drawHeight
        canvas.drawBitmap(crop, null, RectF(left, top, left + drawWidth, top + drawHeight), paint)
        val normalized = if (erasePureWhite) output.erasePureWhiteArtifacts() else output
        return normalized.removeDetachedLightArtifacts()
    }

    private fun Bitmap.contentBounds(ignoreNearWhite: Boolean): Rect? {
        val pixels = IntArray(width * height)
        getPixels(pixels, 0, width, 0, 0, width, height)
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1

        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val pixel = pixels[row + x]
                val alpha = pixel ushr 24
                if (alpha <= 12) continue
                if (ignoreNearWhite && isNearWhite(pixel)) continue
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
        return if (maxX >= minX && maxY >= minY) {
            Rect(minX, minY, maxX + 1, maxY + 1)
        } else {
            null
        }
    }

    private fun isRunSequenceUsable(frames: List<Bitmap>): Boolean {
        if (frames.size < 6) return false
        val bounds = frames.mapNotNull { it.contentBounds(ignoreNearWhite = true) }
        if (bounds.size < 6) return false
        val heights = bounds.map { it.height() }
        val widths = bounds.map { it.width() }
        if (heights.any { it < RUN_TARGET_HEIGHT * 0.55f }) return false
        if (widths.any { it < 40 }) return false
        val minHeight = heights.minOrNull() ?: return false
        val maxHeight = heights.maxOrNull() ?: return false
        return maxHeight <= minHeight * 1.35f
    }

    private fun hasMeaningfulRunMotion(frames: List<Bitmap>): Boolean {
        if (frames.size < RUN_FRAME_COUNT) return false
        val adjacentMotion = frames.zipWithNext()
            .map { (first, second) -> frameDifference(first, second) }
        if (adjacentMotion.isEmpty()) return false
        val averageMotion = adjacentMotion.average().toFloat()
        val midCycleMotion = frameDifference(frames.first(), frames[frames.size / 2])
        val upperBodyMotion = regionDifference(
            first = frames[1.coerceAtMost(frames.lastIndex)],
            second = frames[(frames.size / 2 + 1).coerceAtMost(frames.lastIndex)],
            topFraction = 0.08f,
            bottomFraction = 0.50f
        )
        val lowerBodyMotion = regionDifference(
            first = frames[0],
            second = frames[frames.size / 2],
            topFraction = 0.52f,
            bottomFraction = 0.96f
        )
        Log.i(
            TAG,
            "Run motion metrics avg=$averageMotion mid=$midCycleMotion upper=$upperBodyMotion lower=$lowerBodyMotion"
        )
        return averageMotion >= MIN_AVERAGE_RUN_MOTION &&
            midCycleMotion >= MIN_MID_RUN_MOTION &&
            upperBodyMotion >= MIN_UPPER_BODY_RUN_MOTION &&
            lowerBodyMotion >= MIN_LOWER_BODY_RUN_MOTION &&
            hasRunningSilhouette(frames)
    }

    private fun hasRunningSilhouette(frames: List<Bitmap>): Boolean {
        val ratios = frames.mapNotNull { frame ->
            val full = frame.contentBounds(ignoreNearWhite = true) ?: return@mapNotNull null
            val lower = frame.contentBoundsInVerticalRange(
                top = (full.top + full.height() * 0.52f).toInt(),
                bottom = full.bottom,
                ignoreNearWhite = true
            ) ?: return@mapNotNull null
            lower.width().toFloat() / full.width().coerceAtLeast(1).toFloat()
        }
        if (ratios.size < 6) return false
        val averageLowerReach = ratios.average().toFloat()
        val activeStrideCount = ratios.count { it >= MIN_LOWER_STRIDE_RATIO }
        Log.i(
            TAG,
            "Run silhouette metrics lowerReach=$averageLowerReach activeStride=$activeStrideCount/${ratios.size}"
        )
        return averageLowerReach >= MIN_AVERAGE_LOWER_REACH &&
            activeStrideCount >= (ratios.size * 2) / 3
    }

    private fun Bitmap.contentBoundsInVerticalRange(
        top: Int,
        bottom: Int,
        ignoreNearWhite: Boolean
    ): Rect? {
        val pixels = IntArray(width * height)
        getPixels(pixels, 0, width, 0, 0, width, height)
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1
        val startY = top.coerceIn(0, height - 1)
        val endY = bottom.coerceIn(startY + 1, height)

        for (y in startY until endY) {
            val row = y * width
            for (x in 0 until width) {
                val pixel = pixels[row + x]
                val alpha = pixel ushr 24
                if (alpha <= 12) continue
                if (ignoreNearWhite && isNearWhite(pixel)) continue
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
        return if (maxX >= minX && maxY >= minY) {
            Rect(minX, minY, maxX + 1, maxY + 1)
        } else {
            null
        }
    }

    private fun regionDifference(
        first: Bitmap,
        second: Bitmap,
        topFraction: Float,
        bottomFraction: Float
    ): Float {
        val sampleSize = 32
        val top = (sampleSize * topFraction).toInt().coerceIn(0, sampleSize - 1)
        val bottom = (sampleSize * bottomFraction).toInt().coerceIn(top + 1, sampleSize)
        var diff = 0L
        var count = 0
        for (y in top until bottom) {
            val sourceY = (y + 0.5f) * FRAME_SIZE / sampleSize
            for (x in 0 until sampleSize) {
                val sourceX = (x + 0.5f) * FRAME_SIZE / sampleSize
                val a = first.getPixel(sourceX.toInt().coerceIn(0, first.width - 1), sourceY.toInt().coerceIn(0, first.height - 1))
                val b = second.getPixel(sourceX.toInt().coerceIn(0, second.width - 1), sourceY.toInt().coerceIn(0, second.height - 1))
                diff += pixelDifference(a, b)
                count++
            }
        }
        return if (count == 0) 0f else diff.toFloat() / count.toFloat()
    }

    private fun densifyFrameSequence(frames: List<Bitmap>, targetCount: Int): List<Bitmap> {
        val normalized = frames.map { it.normalizeSpriteFrame(targetHeight = RUN_TARGET_HEIGHT, erasePureWhite = true) }
            .filter { it.contentBounds(ignoreNearWhite = true) != null }
        if (normalized.isEmpty()) return emptyList()
        if (normalized.size == targetCount) return normalized
        if (normalized.size > targetCount) {
            return (0 until targetCount).map { index ->
                val sourceIndex = floor(index * normalized.size.toDouble() / targetCount.toDouble()).toInt()
                    .coerceIn(0, normalized.lastIndex)
                normalized[sourceIndex]
            }
        }
        return (0 until targetCount).map { index ->
            val position = index * normalized.size.toDouble() / targetCount.toDouble()
            val baseIndex = floor(position).toInt().coerceIn(0, normalized.lastIndex)
            val ratio = (position - floor(position)).toFloat()
            val motionPhase = phase(index, targetCount)
            normalized[baseIndex].transformed(
                translateX = (ratio - 0.5f) * 2.5f,
                translateY = (sin(motionPhase * 2.0) * 1.2f).toFloat()
            )
        }
    }

    private fun isRemovableBackground(pixel: Int): Boolean {
        val alpha = pixel ushr 24
        return alpha <= 8 || isNearWhite(pixel)
    }

    private fun isNearWhite(pixel: Int): Boolean {
        val alpha = pixel ushr 24
        if (alpha <= 8) return true
        val red = (pixel shr 16) and 0xff
        val green = (pixel shr 8) and 0xff
        val blue = pixel and 0xff
        val max = kotlin.math.max(red, kotlin.math.max(green, blue))
        val min = kotlin.math.min(red, kotlin.math.min(green, blue))
        return red > 238 && green > 238 && blue > 238 && max - min < 24
    }

    private fun Bitmap.erasePureWhiteArtifacts(): Bitmap {
        val source = copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        for (index in pixels.indices) {
            val pixel = pixels[index]
            val alpha = pixel ushr 24
            if (alpha <= 12) continue
            val red = (pixel shr 16) and 0xff
            val green = (pixel shr 8) and 0xff
            val blue = pixel and 0xff
            val max = kotlin.math.max(red, kotlin.math.max(green, blue))
            val min = kotlin.math.min(red, kotlin.math.min(green, blue))
            if (red > 248 && green > 248 && blue > 248 && max - min < 10) {
                pixels[index] = pixel and 0x00ffffff
            }
        }
        source.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        return source
    }

    private fun Bitmap.eraseChromaGreen(): Bitmap {
        val source = copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)

        fun hasTransparentNeighbor(index: Int): Boolean {
            val x = index % source.width
            val y = index / source.width

            fun isTransparent(neighbor: Int): Boolean =
                (pixels[neighbor] ushr 24) <= 12

            return (x > 0 && isTransparent(index - 1)) ||
                (x < source.width - 1 && isTransparent(index + 1)) ||
                (y > 0 && isTransparent(index - source.width)) ||
                (y < source.height - 1 && isTransparent(index + source.width))
        }

        for (index in pixels.indices) {
            val pixel = pixels[index]
            val alpha = pixel ushr 24
            if (alpha <= 12) continue
            val red = (pixel shr 16) and 0xff
            val green = (pixel shr 8) and 0xff
            val blue = pixel and 0xff
            val strongestOther = kotlin.math.max(red, blue)
            val stronglyGreen = green > 90 && green > red * 1.25f && green > blue * 1.25f
            val brightGreen = green > 170 && red < 120 && blue < 140
            val greenFringe = green > 55 && green - strongestOther > 24
            if (stronglyGreen || brightGreen || greenFringe) {
                pixels[index] = pixel and 0x00ffffff
            } else if (green > strongestOther && green - strongestOther > 14) {
                val cleanedGreen = strongestOther.coerceIn(0, 255)
                pixels[index] = (alpha shl 24) or (red shl 16) or (cleanedGreen shl 8) or blue
            }
        }

        for (index in pixels.indices) {
            val pixel = pixels[index]
            val alpha = pixel ushr 24
            if (alpha <= 12 || !hasTransparentNeighbor(index)) continue
            val red = (pixel shr 16) and 0xff
            val green = (pixel shr 8) and 0xff
            val blue = pixel and 0xff
            val strongestOther = kotlin.math.max(red, blue)
            val edgeGreen = green > 40 && green > red + 5 && green >= blue - 8
            if (edgeGreen) {
                val cleanedAlpha = if (green > 105 && green > red + 18 && green >= blue - 4) {
                    (alpha * 0.45f).toInt().coerceIn(0, 255)
                } else {
                    alpha
                }
                val cleanedGreen = strongestOther.coerceIn(0, 255)
                pixels[index] = (cleanedAlpha shl 24) or (red shl 16) or (cleanedGreen shl 8) or blue
            }
        }
        source.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        return source
    }

    private fun Bitmap.removeSheetLineArtifacts(): Bitmap {
        val source = copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        val visited = BooleanArray(pixels.size)
        val maxLineWidth = kotlin.math.max(4, (source.width * 0.025f).toInt())
        val maxLineHeight = kotlin.math.max(4, (source.height * 0.025f).toInt())
        val minLongWidth = source.width * 0.28f
        val minLongHeight = source.height * 0.28f

        fun isVisible(index: Int): Boolean =
            (pixels[index] ushr 24) > 12

        for (start in pixels.indices) {
            if (visited[start] || !isVisible(start)) continue

            val queue = ArrayDeque<Int>()
            val component = ArrayList<Int>()
            var minX = source.width
            var minY = source.height
            var maxX = -1
            var maxY = -1

            visited[start] = true
            queue.add(start)
            while (queue.isNotEmpty()) {
                val index = queue.removeFirst()
                component.add(index)
                val x = index % source.width
                val y = index / source.width
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y

                fun enqueue(neighbor: Int) {
                    if (!visited[neighbor] && isVisible(neighbor)) {
                        visited[neighbor] = true
                        queue.add(neighbor)
                    }
                }

                if (x > 0) enqueue(index - 1)
                if (x < source.width - 1) enqueue(index + 1)
                if (y > 0) enqueue(index - source.width)
                if (y < source.height - 1) enqueue(index + source.width)
            }

            val componentWidth = maxX - minX + 1
            val componentHeight = maxY - minY + 1
            val boxArea = componentWidth * componentHeight
            val density = if (boxArea == 0) 1f else component.size.toFloat() / boxArea.toFloat()
            val nearEdge = minX < source.width * 0.08f ||
                maxX > source.width * 0.92f ||
                minY < source.height * 0.08f ||
                maxY > source.height * 0.92f
            val longVertical = componentWidth <= maxLineWidth && componentHeight > minLongHeight
            val longHorizontal = componentHeight <= maxLineHeight && componentWidth > minLongWidth
            val edgeVertical = nearEdge && componentWidth <= maxLineWidth && componentHeight > source.height * 0.10f
            val edgeHorizontal = nearEdge && componentHeight <= maxLineHeight && componentWidth > source.width * 0.10f
            val sparseLargeBox = componentWidth > minLongWidth &&
                componentHeight > minLongHeight &&
                density < 0.10f
            if (longVertical || longHorizontal || edgeVertical || edgeHorizontal || sparseLargeBox) {
                for (index in component) {
                    pixels[index] = pixels[index] and 0x00ffffff
                }
            }
        }

        source.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        return source
    }

    private fun Bitmap.removeDetachedLightArtifacts(): Bitmap {
        val source = copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        val visited = BooleanArray(pixels.size)

        fun isCandidate(index: Int): Boolean {
            val pixel = pixels[index]
            val alpha = pixel ushr 24
            if (alpha <= 12) return false
            val red = (pixel shr 16) and 0xff
            val green = (pixel shr 8) and 0xff
            val blue = pixel and 0xff
            val max = kotlin.math.max(red, kotlin.math.max(green, blue))
            val min = kotlin.math.min(red, kotlin.math.min(green, blue))
            return red > 245 && green > 245 && blue > 245 && max - min < 18
        }

        fun touchesCharacter(index: Int): Boolean {
            val pixel = pixels[index]
            val alpha = pixel ushr 24
            return alpha > 12 && !isCandidate(index) && !isNearWhite(pixel)
        }

        for (start in pixels.indices) {
            if (visited[start] || !isCandidate(start)) continue

            val queue = ArrayDeque<Int>()
            val component = ArrayList<Int>()
            var componentTouchesCharacter = false
            var minX = source.width
            var minY = source.height
            var maxX = -1
            var maxY = -1

            visited[start] = true
            queue.add(start)
            while (queue.isNotEmpty()) {
                val index = queue.removeFirst()
                component.add(index)
                val x = index % source.width
                val y = index / source.width
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y

                fun inspect(neighbor: Int) {
                    if (isCandidate(neighbor)) {
                        if (!visited[neighbor]) {
                            visited[neighbor] = true
                            queue.add(neighbor)
                        }
                    } else if (touchesCharacter(neighbor)) {
                        componentTouchesCharacter = true
                    }
                }

                if (x > 0) inspect(index - 1)
                if (x < source.width - 1) inspect(index + 1)
                if (y > 0) inspect(index - source.width)
                if (y < source.height - 1) inspect(index + source.width)
            }

            val componentWidth = maxX - minX + 1
            val componentHeight = maxY - minY + 1
            val nearCanvasEdge = minX < 10 || minY < 10 || maxX > source.width - 11 || maxY > source.height - 11
            val skinny = componentWidth <= 5 || componentHeight <= 5
            val longGuideLine = (componentWidth <= 6 && componentHeight > 36) ||
                (componentHeight <= 6 && componentWidth > 36)
            val tiny = component.size < 120
            if (longGuideLine || (!componentTouchesCharacter && (nearCanvasEdge || skinny || tiny))) {
                for (index in component) {
                    pixels[index] = pixels[index] and 0x00ffffff
                }
            }
        }

        source.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        return source
    }

    private fun Bitmap.fitIntoCanvas(size: Int = 256, padding: Int = 8): Bitmap {
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val maxSide = (size - padding * 2).toFloat()
        val scale = min(maxSide / width.toFloat(), maxSide / height.toFloat())
        val drawWidth = width * scale
        val drawHeight = height * scale
        val left = (size - drawWidth) / 2f
        val top = (size - drawHeight) / 2f
        canvas.drawBitmap(this, null, RectF(left, top, left + drawWidth, top + drawHeight), paint)
        return output
    }

    private fun Bitmap.transformed(
        scaleX: Float = 1f,
        scaleY: Float = 1f,
        translateX: Float = 0f,
        translateY: Float = 0f,
        rotation: Float = 0f
    ): Bitmap {
        val output = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.translate(128f + translateX, 128f + translateY)
        canvas.rotate(rotation)
        canvas.scale(scaleX, scaleY)
        canvas.drawBitmap(this, null, RectF(-128f, -128f, 128f, 128f), paint)
        return output
    }

    private fun Bitmap.mirrored(): Bitmap {
        val matrix = Matrix().apply { preScale(-1f, 1f) }
        val mirrored = Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
        return if (mirrored.width == FRAME_SIZE && mirrored.height == FRAME_SIZE) {
            mirrored
        } else {
            mirrored.normalizeSpriteFrame(targetHeight = RUN_TARGET_HEIGHT)
        }
    }

    private fun Bitmap.toPngBytes(): ByteArray {
        val output = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.PNG, 100, output)
        return output.toByteArray()
    }

    private fun buildRunPoseGuidePng(): ByteArray {
        val size = 1920
        val columns = 4
        val rows = 3
        val cellWidth = size / columns
        val cellHeight = size / rows
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(38, 38, 38)
            strokeWidth = 12f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val leftLimbPaint = Paint(bodyPaint).apply { color = Color.rgb(20, 94, 220) }
        val rightLimbPaint = Paint(bodyPaint).apply { color = Color.rgb(230, 75, 45) }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(38, 38, 38)
            strokeWidth = 10f
            style = Paint.Style.STROKE
        }

        for (index in 0 until RUN_FRAME_COUNT) {
            val column = index % columns
            val row = index / columns
            val left = column * cellWidth.toFloat()
            val top = row * cellHeight.toFloat()
            val centerX = left + cellWidth * 0.5f
            val shoulderY = top + cellHeight * 0.35f
            val hipY = top + cellHeight * 0.56f
            val headRadius = cellHeight * 0.105f
            val phase = phase(index, RUN_FRAME_COUNT)
            val stride = sin(phase).toFloat()
            val opposite = -stride
            val lift = kotlin.math.abs(cos(phase)).toFloat()

            canvas.drawCircle(centerX + 4f, shoulderY - headRadius * 1.25f, headRadius, headPaint)
            canvas.drawLine(centerX, shoulderY, centerX + 16f, hipY, bodyPaint)

            drawTwoSegmentLimb(
                canvas,
                leftLimbPaint,
                centerX - 26f,
                shoulderY + 8f,
                centerX - 60f * opposite,
                shoulderY + 80f + 18f * lift,
                centerX - 95f * opposite,
                shoulderY + 128f
            )
            drawTwoSegmentLimb(
                canvas,
                rightLimbPaint,
                centerX + 30f,
                shoulderY + 8f,
                centerX + 62f * opposite,
                shoulderY + 80f + 18f * (1f - lift),
                centerX + 102f * opposite,
                shoulderY + 128f
            )
            drawTwoSegmentLimb(
                canvas,
                leftLimbPaint,
                centerX - 12f,
                hipY,
                centerX + 82f * stride,
                hipY + 92f - 28f * lift,
                centerX + 150f * stride,
                hipY + 182f
            )
            drawTwoSegmentLimb(
                canvas,
                rightLimbPaint,
                centerX + 16f,
                hipY,
                centerX + 82f * opposite,
                hipY + 92f - 28f * (1f - lift),
                centerX + 150f * opposite,
                hipY + 182f
            )
        }

        return bitmap.toPngBytes()
    }

    private fun drawTwoSegmentLimb(
        canvas: Canvas,
        paint: Paint,
        startX: Float,
        startY: Float,
        jointX: Float,
        jointY: Float,
        endX: Float,
        endY: Float
    ) {
        canvas.drawLine(startX, startY, jointX, jointY, paint)
        canvas.drawLine(jointX, jointY, endX, endY, paint)
    }

    companion object {
        private const val TAG = "ArkPhotoPetGenerator"
        private const val FRAME_SIZE = 256
        private const val MASTER_TARGET_HEIGHT = 212
        private const val RUN_TARGET_HEIGHT = 212
        private const val RUN_FRAME_COUNT = 12
        private const val RUN_FRAME_MS = 65
        private const val RUN_SHEET_IMAGE_SIZE = "1920x1920"
        private const val RUN_KEYPOSE_IMAGE_SIZE = "1024x1024"
        private const val MIN_AVERAGE_RUN_MOTION = 50.0f
        private const val MIN_MID_RUN_MOTION = 30.0f
        private const val MIN_UPPER_BODY_RUN_MOTION = 25.0f
        private const val MIN_LOWER_BODY_RUN_MOTION = 28.0f
        private const val MIN_LOWER_STRIDE_RATIO = 0.54f
        private const val MIN_AVERAGE_LOWER_REACH = 0.50f
    }
}
