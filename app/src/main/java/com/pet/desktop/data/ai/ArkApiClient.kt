package com.pet.desktop.data.ai

import android.content.Context
import android.util.Log
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArkApiClient @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val gson = Gson()
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .readTimeout(150, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val prefs get() = context.getSharedPreferences("llm_config", Context.MODE_PRIVATE)

    suspend fun generateText(prompt: String): String = withContext(Dispatchers.IO) {
        val json = postJsonWithModelFallback(chatUrl(), textModelCandidates()) { model ->
            JsonObject().apply {
                addProperty("model", model)
                add("messages", JsonArray().apply {
                    add(JsonObject().apply {
                        addProperty("role", "user")
                        addProperty("content", prompt)
                    })
                })
                addProperty("max_tokens", prefs.getInt("ark_max_tokens", 600))
                addProperty("temperature", 0.8)
            }
        }
        parseChatContent(json)
    }

    suspend fun generateVisionText(
        prompt: String,
        imageBytes: ByteArray,
        mimeType: String
    ): String = withContext(Dispatchers.IO) {
        val encoded = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
        val content = JsonArray().apply {
            add(JsonObject().apply {
                addProperty("type", "text")
                addProperty("text", prompt)
            })
            add(JsonObject().apply {
                addProperty("type", "image_url")
                add("image_url", JsonObject().apply {
                    addProperty("url", "data:$mimeType;base64,$encoded")
                })
            })
        }
        val json = postJsonWithModelFallback(chatUrl(), visionModelCandidates()) { model ->
            JsonObject().apply {
                addProperty("model", model)
                add("messages", JsonArray().apply {
                    add(JsonObject().apply {
                        addProperty("role", "user")
                        add("content", content)
                    })
                })
                addProperty("max_tokens", 900)
                addProperty("temperature", 0.4)
            }
        }
        parseChatContent(json)
    }

    data class ImageReference(
        val bytes: ByteArray,
        val mimeType: String
    )

    data class ImageResult(
        val bytes: ByteArray,
        val url: String?
    )

    suspend fun generateImage(
        prompt: String,
        size: String = imageSize(),
        referenceImages: List<ImageReference> = emptyList()
    ): ByteArray = generateImageResult(prompt, size, referenceImages).bytes

    suspend fun generateImageResult(
        prompt: String,
        size: String = imageSize(),
        referenceImages: List<ImageReference> = emptyList()
    ): ImageResult = withContext(Dispatchers.IO) {
        val json = try {
            postJsonWithModelFallback(imageUrl(), imageModelCandidates()) { model ->
                imageRequestBody(model, prompt, size, referenceImages, forceBase64 = false)
            }
        } catch (error: ArkApiException) {
            if (!error.canRetryWithBase64()) throw error
            postJsonWithModelFallback(imageUrl(), imageModelCandidates()) { model ->
                imageRequestBody(model, prompt, size, referenceImages, forceBase64 = true)
            }
        }
        parseImageResult(json)
    }

    suspend fun generateRunVideo(
        prompt: String,
        imageUrl: String,
        durationSeconds: Int = 3,
        ratio: String = "1:1",
        resolution: String = "480p"
    ): ByteArray = withContext(Dispatchers.IO) {
        val createJson = postJsonWithModelFallback(videoTasksUrl(), videoModelCandidates()) { model ->
            videoRequestBody(
                model = model,
                prompt = prompt,
                imageUrl = imageUrl,
                durationSeconds = durationSeconds,
                ratio = ratio,
                resolution = resolution
            )
        }
        val taskId = createJson.get("id")?.asString
            ?: throw RuntimeException("Ark video task response contains no id")
        Log.i(TAG, "Ark video task created: $taskId")
        pollVideoTask(taskId)
    }

    fun isTextAvailable(): Boolean = apiKey().isNotBlank() && textModel().isNotBlank()

    fun isVisionAvailable(): Boolean = isTextAvailable()

    fun isImageAvailable(): Boolean = apiKey().isNotBlank() && imageModel().isNotBlank()

    fun providerLabel(): String = when {
        isTextAvailable() -> "云端火山方舟 Ark"
        apiKey().isNotBlank() -> "火山方舟 Ark（缺少模型 ID）"
        else -> "未配置"
    }

    private fun postJsonWithModelFallback(
        url: String,
        models: List<String>,
        buildBody: (String) -> JsonObject
    ): JsonObject {
        var lastError: ArkApiException? = null
        for (model in models.filter { it.isNotBlank() }.distinct()) {
            try {
                return postJson(url, buildBody(model))
            } catch (e: ArkApiException) {
                lastError = e
                if (!e.canTryNextModel()) throw e
            }
        }
        throw lastError ?: IllegalStateException("Ark model is not configured")
    }

    private fun postJson(url: String, body: JsonObject): JsonObject {
        val key = apiKey()
        if (key.isBlank()) throw IllegalStateException("Ark API key is not configured")

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $key")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            val responseBody = response.body?.string() ?: throw RuntimeException("Empty Ark response")
            if (!response.isSuccessful) {
                throw ArkApiException(response.code, responseBody.take(500))
            }
            return gson.fromJson(responseBody, JsonObject::class.java)
                ?: throw RuntimeException("Cannot parse Ark response")
        }
    }

    private fun getJson(url: String): JsonObject {
        val key = apiKey()
        if (key.isBlank()) throw IllegalStateException("Ark API key is not configured")

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $key")
            .addHeader("Content-Type", "application/json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val responseBody = response.body?.string() ?: throw RuntimeException("Empty Ark response")
            if (!response.isSuccessful) {
                throw ArkApiException(response.code, responseBody.take(500))
            }
            return gson.fromJson(responseBody, JsonObject::class.java)
                ?: throw RuntimeException("Cannot parse Ark response")
        }
    }

    private fun imageRequestBody(
        model: String,
        prompt: String,
        size: String,
        referenceImages: List<ImageReference>,
        forceBase64: Boolean
    ): JsonObject = JsonObject().apply {
        addProperty("model", model)
        addProperty("prompt", prompt)
        addProperty("size", size)
        if (referenceImages.isNotEmpty()) {
            add("image", JsonArray().apply {
                referenceImages.forEach { reference ->
                    val encoded = Base64.encodeToString(reference.bytes, Base64.NO_WRAP)
                    add("data:${reference.mimeType};base64,$encoded")
                }
            })
        }
        if (forceBase64) addProperty("response_format", "b64_json")
        addProperty("watermark", false)
    }

    private fun videoRequestBody(
        model: String,
        prompt: String,
        imageUrl: String,
        durationSeconds: Int,
        ratio: String,
        resolution: String
    ): JsonObject = JsonObject().apply {
        addProperty("model", model)
        add("content", JsonArray().apply {
            add(JsonObject().apply {
                addProperty("type", "text")
                addProperty("text", prompt)
            })
            add(JsonObject().apply {
                addProperty("type", "image_url")
                add("image_url", JsonObject().apply {
                    addProperty("url", imageUrl)
                })
            })
        })
        addProperty("duration", durationSeconds.coerceIn(4, 10))
        addProperty("ratio", ratio)
        addProperty("resolution", resolution)
        addProperty("watermark", false)
        addProperty("generate_audio", false)
    }

    private class ArkApiException(
        val httpCode: Int,
        val responseBody: String
    ) : RuntimeException("Ark API error $httpCode: $responseBody") {
        fun canTryNextModel(): Boolean {
            if (httpCode == 401 || httpCode == 403) return false
            return responseBody.contains("ModelNotOpen", ignoreCase = true) ||
                responseBody.contains("not activated", ignoreCase = true) ||
                responseBody.contains("model", ignoreCase = true) ||
                httpCode == 404
        }

        fun canRetryWithBase64(): Boolean =
            httpCode == 400 && responseBody.contains("response_format", ignoreCase = true)
    }

    private fun parseChatContent(json: JsonObject): String {
        return json.getAsJsonArray("choices")
            ?.get(0)?.asJsonObject
            ?.getAsJsonObject("message")
            ?.get("content")?.asString
            ?: throw RuntimeException("Cannot parse Ark chat response")
    }

    private fun parseImageResult(json: JsonObject): ImageResult {
        val first = json.getAsJsonArray("data")
            ?.takeIf { it.size() > 0 }
            ?.get(0)?.asJsonObject
            ?: throw RuntimeException("Cannot parse Ark image response")

        val url = first.get("url")?.asString?.takeIf { it.isNotBlank() }
        val b64 = first.get("b64_json")?.asString
            ?: first.get("image_base64")?.asString
            ?: first.get("binary_data_base64")?.asString
        if (!b64.isNullOrBlank()) {
            return ImageResult(Base64.decode(b64.substringAfter(","), Base64.DEFAULT), url)
        }

        if (!url.isNullOrBlank()) return ImageResult(downloadBytes(url), url)

        throw RuntimeException("Ark image response contains no image payload")
    }

    private fun parseTranscriptionContent(responseBody: String): String {
        val json = runCatching { gson.fromJson(responseBody, JsonObject::class.java) }.getOrNull()
        val text = json?.get("text")?.asString
            ?: json?.get("result")?.asString
            ?: json?.getAsJsonObject("data")?.get("text")?.asString
            ?: json?.getAsJsonArray("segments")
                ?.joinToString("") { segment ->
                    segment.asJsonObject.get("text")?.asString.orEmpty()
                }
        return text?.trim()?.takeIf { it.isNotBlank() }
            ?: throw RuntimeException("Cannot parse speech response")
    }

    private suspend fun pollVideoTask(taskId: String): ByteArray {
        val deadline = System.currentTimeMillis() + VIDEO_TASK_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            val json = getJson("${videoTasksUrl()}/$taskId")
            val status = json.get("status")?.asString.orEmpty()
            Log.i(TAG, "Ark video task $taskId status=$status")
            when {
                status.equals("succeeded", ignoreCase = true) -> {
                    val videoUrl = json.getAsJsonObject("content")
                        ?.get("video_url")
                        ?.asString
                        ?.takeIf { it.isNotBlank() }
                        ?: throw RuntimeException("Ark video task succeeded without video_url")
                    return downloadBytes(videoUrl)
                }
                status.equals("failed", ignoreCase = true) ||
                    status.equals("cancelled", ignoreCase = true) -> {
                    throw RuntimeException("Ark video task $status: ${json.toString().take(500)}")
                }
            }
            delay(VIDEO_TASK_POLL_INTERVAL_MS)
        }
        throw RuntimeException("Ark video task timed out: $taskId")
    }

    private fun downloadBytes(url: String): ByteArray {
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw RuntimeException("Image download error ${response.code}")
            }
            return response.body?.bytes() ?: throw RuntimeException("Empty image download")
        }
    }

    private fun apiKey(): String {
        val arkKey = prefs.getString(KEY_ARK_API_KEY, "") ?: ""
        if (arkKey.isNotBlank()) return arkKey
        val cloudKey = prefs.getString("cloud_api_key", "") ?: ""
        if (cloudKey.isNotBlank()) return cloudKey
        return DEFAULT_API_KEY
    }

    private fun textModel(): String =
        prefs.getString(KEY_ARK_TEXT_MODEL, null)
            ?.takeIf { it.isNotBlank() }
            ?: prefs.getString("cloud_model", null)
                ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_TEXT_MODEL

    private fun visionModel(): String =
        prefs.getString(KEY_ARK_VISION_MODEL, null)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_VISION_MODEL

    private fun imageModel(): String =
        prefs.getString(KEY_ARK_IMAGE_MODEL, null)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_IMAGE_MODEL

    private fun videoModel(): String =
        prefs.getString(KEY_ARK_VIDEO_MODEL, null)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_VIDEO_MODEL

    private fun textModelCandidates(): List<String> = listOf(
        textModel(),
        DEFAULT_TEXT_MODEL,
        "deepseek-v4-pro-260425",
        "deepseek-v4-flash-260425",
        "doubao-seed-2-0-lite-260215",
        "doubao-seed-2-0-mini-260215",
        "doubao-seed-1-8-251228",
        "doubao-seed-1-6-251015",
        "doubao-seed-1-6-flash-250828",
        "doubao-1-5-pro-32k-250115",
        "doubao-1-5-lite-32k-250115",
        "deepseek-v3-2-251201"
    )

    private fun visionModelCandidates(): List<String> = listOf(
        visionModel(),
        DEFAULT_VISION_MODEL,
        "doubao-seed-2-0-lite-260428",
        "doubao-seed-2-0-mini-260428",
        "doubao-seed-2-0-lite-260215",
        "doubao-seed-2-0-mini-260215",
        "doubao-seed-1-8-251228",
        "doubao-seed-1-6-vision-250815",
        "doubao-seed-1-6-251015",
        "doubao-seed-1-6-flash-250828",
        "doubao-1-5-vision-pro-32k-250115",
        "doubao-1-5-vision-lite-250315"
    )

    private fun imageModelCandidates(): List<String> = listOf(
        imageModel(),
        DEFAULT_IMAGE_MODEL,
        "doubao-seedream-4-5-251128",
        "doubao-seedream-4-0-250828",
        "doubao-seedream-3-0-t2i-250415"
    )

    private fun videoModelCandidates(): List<String> = listOf(
        videoModel(),
        DEFAULT_VIDEO_MODEL
    )

    private fun imageSize(): String =
        normalizeImageSize(prefs.getString(KEY_ARK_IMAGE_SIZE, DEFAULT_IMAGE_SIZE))
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_IMAGE_SIZE

    private fun normalizeImageSize(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val parts = value.lowercase().split("x")
        if (parts.size != 2) return value
        val width = parts[0].toIntOrNull() ?: return value
        val height = parts[1].toIntOrNull() ?: return value
        return if (width * height < MIN_IMAGE_PIXELS) DEFAULT_IMAGE_SIZE else value
    }

    private fun baseUrl(): String =
        (prefs.getString(KEY_ARK_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL)
            .trim()
            .trimEnd('/')

    private fun chatUrl(): String =
        prefs.getString(KEY_ARK_CHAT_URL, "")
            ?.takeIf { it.isNotBlank() }
            ?: "${baseUrl()}/chat/completions"

    private fun imageUrl(): String =
        prefs.getString(KEY_ARK_IMAGE_URL, "")
            ?.takeIf { it.isNotBlank() }
            ?: "${baseUrl()}/images/generations"

    private fun videoTasksUrl(): String = "${baseUrl()}/contents/generations/tasks"

    companion object {
        const val KEY_ARK_API_KEY = "ark_api_key"
        const val KEY_ARK_TEXT_MODEL = "ark_text_model"
        const val KEY_ARK_VISION_MODEL = "ark_vision_model"
        const val KEY_ARK_IMAGE_MODEL = "ark_image_model"
        const val KEY_ARK_VIDEO_MODEL = "ark_video_model"
        const val KEY_ARK_IMAGE_SIZE = "ark_image_size"
        const val KEY_ARK_BASE_URL = "ark_base_url"
        const val KEY_ARK_CHAT_URL = "ark_chat_url"
        const val KEY_ARK_IMAGE_URL = "ark_image_url"

        const val DEFAULT_API_KEY = ""
        const val DEFAULT_BASE_URL = "https://ark.cn-beijing.volces.com/api/v3"
        const val DEFAULT_TEXT_MODEL = "deepseek-v4-pro-260425"
        const val DEFAULT_VISION_MODEL = "doubao-seed-2-0-pro-260215"
        const val DEFAULT_IMAGE_MODEL = "doubao-seedream-5-0-260128"
        const val DEFAULT_VIDEO_MODEL = "doubao-seedance-2-0-260128"
        const val DEFAULT_IMAGE_SIZE = "2048x2048"
        private const val MIN_IMAGE_PIXELS = 3_686_400
        private const val VIDEO_TASK_TIMEOUT_MS = 360_000L
        private const val VIDEO_TASK_POLL_INTERVAL_MS = 5_000L
        private const val TAG = "ArkApiClient"
    }
}
