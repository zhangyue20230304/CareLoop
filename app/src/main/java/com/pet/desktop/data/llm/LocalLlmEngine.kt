package com.pet.desktop.data.llm

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.JsonObject
import dagger.hilt.android.qualifiers.ApplicationContext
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
class LocalLlmEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : LlmEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val prefs: SharedPreferences
        get() = context.getSharedPreferences("llm_config", Context.MODE_PRIVATE)

    override suspend fun generate(prompt: String): String = withContext(Dispatchers.IO) {
        val port = prefs.getInt("local_port", 8080)
        val url = "http://127.0.0.1:$port/v1/chat/completions"

        val body = JsonObject().apply {
            addProperty("model", "qwen")
            add("messages", gson.toJsonTree(listOf(
                mapOf("role" to "user", "content" to prompt)
            )))
            addProperty("max_tokens", 300)
            addProperty("temperature", 0.8)
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string() ?: throw RuntimeException("Empty response")

        if (!response.isSuccessful) {
            throw RuntimeException("Local LLM error ${response.code}: ${responseBody.take(100)}")
        }

        val json = gson.fromJson(responseBody, JsonObject::class.java)
        json.getAsJsonArray("choices")
            ?.get(0)?.asJsonObject
            ?.getAsJsonObject("message")
            ?.get("content")?.asString
            ?: throw RuntimeException("Cannot parse local LLM response")
    }

    override fun isAvailable(): Boolean {
        val enabled = prefs.getBoolean("local_enabled", false)
        if (!enabled) return false
        return try {
            val port = prefs.getInt("local_port", 8080)
            val checkClient = OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build()
            // Try multiple endpoints - llama.cpp versions differ
            for (path in listOf("/health", "/v1/models", "/")) {
                try {
                    val request = Request.Builder()
                        .url("http://127.0.0.1:$port$path")
                        .build()
                    val response = checkClient.newCall(request).execute()
                    android.util.Log.d("LocalLLM", "Check $path: ${response.code}")
                    if (response.code in 200..499) return true
                } catch (_: Exception) {}
            }
            false
        } catch (e: Exception) {
            android.util.Log.e("LocalLLM", "Health check failed: ${e.message}")
            false
        }
    }
}
