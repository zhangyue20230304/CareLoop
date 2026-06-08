package com.pet.desktop.ui.ai

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.pet.desktop.R
import com.pet.desktop.agent.PetAgent
import com.pet.desktop.data.ai.ArkApiClient
import com.pet.desktop.data.llm.LlmEngine
import com.pet.desktop.data.llm.LlmRouter
import com.pet.desktop.data.local.dao.EpisodeDao
import com.pet.desktop.data.local.dao.SemanticFactDao
import com.google.android.material.switchmaterial.SwitchMaterial
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AiBrainFragment : Fragment() {

    @Inject lateinit var llmEngine: LlmEngine
    @Inject lateinit var petAgent: PetAgent
    @Inject lateinit var episodeDao: EpisodeDao
    @Inject lateinit var semanticDao: SemanticFactDao
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val providers = arrayOf("端侧模型", "火山方舟 Ark")

    override fun onCreateView(inflater: LayoutInflater, c: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_ai_brain, c, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val prefs = requireContext().getSharedPreferences("llm_config", Context.MODE_PRIVATE)
        val routePrefs = requireContext().getSharedPreferences("ai_routing", Context.MODE_PRIVATE)

        setupArkConfig(view, prefs)

        view.findViewById<View>(R.id.btn_test_ark).setOnClickListener { testConnection(view) }
        // Routing spinners
        setupSpinner(view, R.id.sp_casual, routePrefs, "route_casual", 1)
        setupSpinner(view, R.id.sp_deep, routePrefs, "route_deep", 1)
        setupSpinner(view, R.id.sp_emotion, routePrefs, "route_emotion", 1)
        setupSpinner(view, R.id.sp_knowledge, routePrefs, "route_knowledge", 1)

        setupLocalModel(view)
        updateStatus(view)
        loadMemoryData(view)
        loadThoughtLog(view)
    }

    private fun setupArkConfig(view: View, prefs: android.content.SharedPreferences) {
        val etKey = view.findViewById<EditText>(R.id.et_ark_key)
        val etTextModel = view.findViewById<EditText>(R.id.et_ark_text_model)
        val etVisionModel = view.findViewById<EditText>(R.id.et_ark_vision_model)
        val etImageModel = view.findViewById<EditText>(R.id.et_ark_image_model)
        val etBaseUrl = view.findViewById<EditText>(R.id.et_ark_base_url)

        val savedKey = prefs.getString(ArkApiClient.KEY_ARK_API_KEY, "")
            ?.takeIf { it.isNotBlank() }
            ?: prefs.getString("cloud_api_key", "")
                ?.takeIf { it.isNotBlank() }
            ?: ArkApiClient.DEFAULT_API_KEY
        etKey.setText(savedKey)
        etTextModel.setText(prefs.getString(ArkApiClient.KEY_ARK_TEXT_MODEL, ArkApiClient.DEFAULT_TEXT_MODEL))
        etVisionModel.setText(prefs.getString(ArkApiClient.KEY_ARK_VISION_MODEL, ArkApiClient.DEFAULT_VISION_MODEL))
        etImageModel.setText(prefs.getString(ArkApiClient.KEY_ARK_IMAGE_MODEL, ArkApiClient.DEFAULT_IMAGE_MODEL))
        etBaseUrl.setText(prefs.getString(ArkApiClient.KEY_ARK_BASE_URL, ArkApiClient.DEFAULT_BASE_URL))

        etKey.doAfterTextChanged {
            val value = it?.toString()?.trim() ?: ""
            prefs.edit()
                .putString(ArkApiClient.KEY_ARK_API_KEY, value)
                .putString("cloud_api_key", value)
                .apply()
            updateStatus(view)
            updateEngineStatus(view)
        }
        etTextModel.doAfterTextChanged {
            prefs.edit().putString(ArkApiClient.KEY_ARK_TEXT_MODEL, it?.toString()?.trim() ?: "").apply()
            updateStatus(view)
            updateEngineStatus(view)
        }
        etVisionModel.doAfterTextChanged {
            prefs.edit().putString(ArkApiClient.KEY_ARK_VISION_MODEL, it?.toString()?.trim() ?: "").apply()
            updateStatus(view)
        }
        etImageModel.doAfterTextChanged {
            prefs.edit().putString(ArkApiClient.KEY_ARK_IMAGE_MODEL, it?.toString()?.trim() ?: "").apply()
            updateStatus(view)
        }
        etBaseUrl.doAfterTextChanged {
            prefs.edit().putString(ArkApiClient.KEY_ARK_BASE_URL, it?.toString()?.trim() ?: ArkApiClient.DEFAULT_BASE_URL).apply()
        }
    }

    private fun setupLocalModel(view: View) {
        val prefs = requireContext().getSharedPreferences("llm_config", Context.MODE_PRIVATE)
        val swLocal = view.findViewById<SwitchMaterial>(R.id.sw_local_llm)
        val etPort = view.findViewById<EditText>(R.id.et_local_port)
        val btnTest = view.findViewById<View>(R.id.btn_test_local)
        val tvStatus = view.findViewById<TextView>(R.id.tv_local_status)
        swLocal?.isChecked = prefs.getBoolean("local_enabled", false)
        etPort?.setText(prefs.getInt("local_port", 8080).toString())

        swLocal?.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("local_enabled", checked).apply()
            updateEngineStatus(view)
        }
        etPort?.doAfterTextChanged { text ->
            val port = text?.toString()?.toIntOrNull() ?: 8080
            prefs.edit().putInt("local_port", port).apply()
        }
        btnTest?.setOnClickListener {
            tvStatus?.text = "测试中..."
            val port = etPort?.text?.toString()?.toIntOrNull() ?: 8080
            scope.launch {
                try {
                    val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        // First try simple socket connection
                        try {
                            val socket = java.net.Socket()
                            socket.connect(java.net.InetSocketAddress("127.0.0.1", port), 3000)
                            socket.close()
                            "socket_ok"
                        } catch (e: Exception) {
                            "socket_fail:${e.message}"
                        }
                    }
                    if (result.startsWith("socket_fail")) {
                        tvStatus?.text = "端口 $port 未开放：${result.substringAfter(":")}"
                    } else {
                        // Socket OK, try HTTP on multiple paths
                        val httpResult = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val client = okhttp3.OkHttpClient.Builder()
                                .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                                .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS).build()
                            for (path in listOf("/health", "/v1/models", "/slots", "/")) {
                                try {
                                    val req = okhttp3.Request.Builder().url("http://127.0.0.1:$port$path").build()
                                    val resp = client.newCall(req).execute()
                                    val body = resp.body?.string()?.take(80) ?: ""
                                    return@withContext "ok:$path(${resp.code}) $body"
                                } catch (_: Exception) {}
                            }
                            "fail:所有端点都超时"
                        }
                        if (httpResult.startsWith("ok:")) {
                            tvStatus?.text = "连接成功：${httpResult.substringAfter("ok:")}"
                        } else {
                            tvStatus?.text = "连接异常：${httpResult.substringAfter("fail:")}"
                        }
                    }
                    updateEngineStatus(view)
                } catch (e: Exception) {
                    tvStatus?.text = "连接失败：${e.message?.take(80)}"
                }
            }
        }
        updateEngineStatus(view)
    }

    private fun updateEngineStatus(view: View) {
        val router = llmEngine as? LlmRouter
        view.findViewById<TextView>(R.id.tv_active_engine)?.text =
            "当前引擎: ${router?.getActiveEngine() ?: "未知"}"
    }

    override fun onResume() {
        super.onResume()
        view?.let { loadMemoryData(it); loadThoughtLog(it) }
    }

    private fun loadMemoryData(view: View) {
        scope.launch {
            try {
                val oneDayAgo = System.currentTimeMillis() - 86_400_000L
                val episodes = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    episodeDao.getRecent(oneDayAgo, 15)
                }
                val epText = if (episodes.isEmpty()) "暂无记忆"
                else episodes.joinToString("\n") { "· ${it.description}" }
                view.findViewById<TextView>(R.id.tv_episodic_memories)?.text = epText

                val facts = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    semanticDao.getActiveFacts(10)
                }
                val factText = if (facts.isEmpty()) "还在学习中..."
                else facts.joinToString("\n") { "· ${it.fact}  (${"%.0f".format(it.confidence * 100)}%)" }
                view.findViewById<TextView>(R.id.tv_semantic_facts)?.text = factText
            } catch (_: Exception) {}
        }
    }

    private fun loadThoughtLog(view: View) {
        val log = synchronized(petAgent.thoughtLog) { petAgent.thoughtLog.take(8) }
        view.findViewById<TextView>(R.id.tv_thought_log)?.text =
            if (log.isEmpty()) "等待宠物思考..." else log.joinToString("\n")
    }

    private suspend fun <T> withContext(ctx: kotlinx.coroutines.CoroutineDispatcher, block: suspend () -> T): T =
        kotlinx.coroutines.withContext(ctx) { block() }

    private fun setupSpinner(view: View, id: Int, prefs: android.content.SharedPreferences, key: String, default: Int) {
        val spinner = view.findViewById<Spinner>(id)
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, providers)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinner.setSelection(prefs.getInt(key, default).coerceIn(0, providers.lastIndex))
        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: android.widget.AdapterView<*>?, v: View?, pos: Int, id: Long) { prefs.edit().putInt(key, pos).apply() }
            override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
        }
    }

    private fun updateStatus(view: View) {
        val available = llmEngine.isAvailable()
        view.findViewById<TextView>(R.id.tv_ark_status)?.text = if (available) "已配置" else "未配置"
    }

    private fun testConnection(view: View) {
        val log = view.findViewById<TextView>(R.id.tv_inference_log) ?: return
        log.text = "测试中..."
        scope.launch {
            try {
                val start = System.currentTimeMillis()
                val response = llmEngine.generate("你好，请回复“连接成功”")
                val elapsed = System.currentTimeMillis() - start
                log.text = "连接成功 (${elapsed}ms)\n回复: ${response.take(100)}"
            } catch (e: Exception) {
                log.text = "连接失败: ${e.message?.take(100)}"
            }
        }
    }

}
