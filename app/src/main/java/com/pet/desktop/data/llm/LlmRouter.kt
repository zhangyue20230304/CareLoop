package com.pet.desktop.data.llm

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LlmRouter @Inject constructor(
    @ApplicationContext private val context: Context,
    val local: LocalLlmEngine,
    val cloud: CloudLlmEngine
) : LlmEngine {

    private val prefs get() = context.getSharedPreferences("llm_config", Context.MODE_PRIVATE)

    override suspend fun generate(prompt: String): String {
        val preferLocal = prefs.getBoolean("local_enabled", false)

        if (preferLocal) {
            try {
                android.util.Log.d("LlmRouter", "Trying local LLM, prompt length: ${prompt.length}")
                val start = System.currentTimeMillis()
                val result = local.generate(prompt)
                android.util.Log.d("LlmRouter", "Local LLM OK in ${System.currentTimeMillis()-start}ms, response: ${result.take(80)}")
                return result
            } catch (e: Exception) {
                android.util.Log.e("LlmRouter", "Local LLM failed: ${e.javaClass.simpleName}: ${e.message?.take(200)}")
            }
        }

        try {
            return cloud.generate(prompt)
        } catch (e: Exception) {
            android.util.Log.e("LlmRouter", "Cloud LLM also failed: ${e.message?.take(100)}")
            throw e
        }
    }

    override fun isAvailable(): Boolean {
        return local.isAvailable() || cloud.isAvailable()
    }

    fun getActiveEngine(): String {
        val preferLocal = prefs.getBoolean("local_enabled", false)
        return when {
            preferLocal && local.isAvailable() -> "本地Qwen (localhost)"
            cloud.isAvailable() -> cloud.providerLabel()
            else -> "未配置"
        }
    }
}
