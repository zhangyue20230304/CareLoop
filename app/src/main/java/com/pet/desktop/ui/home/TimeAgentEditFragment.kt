package com.pet.desktop.ui.home

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.pet.desktop.R
import com.pet.desktop.domain.model.PetAnimation
import com.pet.desktop.service.PetForegroundService
import com.pet.desktop.util.GeneratedSpriteSkinStore

class TimeAgentEditFragment : Fragment() {

    private val relationOptions = listOf("女儿", "儿子", "伴侣", "朋友", "同事", "家人", "其他")
    private val periodOptions = listOf("小时候", "学生时代", "年轻时", "工作时", "现在", "其他")
    private val personalityOptions = listOf("开朗", "温柔", "认真", "爱笑", "稳重", "细心", "调皮")
    private val comfortOptions = listOf("陪您聊聊", "轻声鼓励", "讲旧事", "提醒生活")

    private var skinId: String? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_time_agent_edit, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        skinId = requireContext()
            .getSharedPreferences("pet_config", Context.MODE_PRIVATE)
            .getString("editing_time_agent_skin", null)

        setupSpinner(view.findViewById(R.id.sp_agent_relation), relationOptions)
        setupSpinner(view.findViewById(R.id.sp_agent_period), periodOptions)
        setupSpinner(view.findViewById(R.id.sp_agent_personality), personalityOptions)
        setupSpinner(view.findViewById(R.id.sp_agent_comfort), comfortOptions)

        loadProfile(view)

        view.findViewById<Button>(R.id.btn_save_agent_profile).setOnClickListener {
            saveProfile(view)
        }
        view.findViewById<Button>(R.id.btn_delete_agent_profile).setOnClickListener {
            deleteProfile()
        }
    }

    private fun loadProfile(view: View) {
        val id = skinId
        val profile = id?.let { GeneratedSpriteSkinStore.loadManifest(requireContext(), it) }
        if (profile == null) {
            view.findViewById<TextView>(R.id.tv_agent_edit_state).text = "没有找到要编辑的形象。"
            return
        }
        val preview = GeneratedSpriteSkinStore.loadPreviewDrawable(requireContext(), id)
            ?: GeneratedSpriteSkinStore.loadAnimationDrawable(requireContext(), id, PetAnimation.IDLE)
        view.findViewById<ImageView>(R.id.iv_agent_preview).apply {
            if (preview != null) setImageDrawable(preview) else setImageResource(R.drawable.pet_placeholder)
        }
        view.findViewById<EditText>(R.id.et_agent_name).setText(profile.name)
        view.findViewById<EditText>(R.id.et_agent_addressing).setText(profile.ownerAddressing)
        view.findViewById<EditText>(R.id.et_agent_story).setText(
            profile.archiveDescription.ifBlank { profile.archiveNote }
        )
        selectValue(view.findViewById(R.id.sp_agent_relation), profile.familyRelation)
        selectValue(view.findViewById(R.id.sp_agent_period), profile.periodLabel)
        selectValue(view.findViewById(R.id.sp_agent_personality), profile.personalitySummary)
        selectValue(view.findViewById(R.id.sp_agent_comfort), profile.comfortStyle)
    }

    private fun saveProfile(view: View) {
        val id = skinId ?: return
        val ctx = requireContext()
        GeneratedSpriteSkinStore.updateTimeAgentProfile(
            context = ctx,
            skinId = id,
            displayName = view.findViewById<EditText>(R.id.et_agent_name).text.toString(),
            callName = view.findViewById<EditText>(R.id.et_agent_name).text.toString(),
            familyRelation = view.findViewById<Spinner>(R.id.sp_agent_relation).selectedItem?.toString().orEmpty(),
            ownerAddressing = view.findViewById<EditText>(R.id.et_agent_addressing).text.toString(),
            periodLabel = view.findViewById<Spinner>(R.id.sp_agent_period).selectedItem?.toString().orEmpty(),
            personalitySummary = view.findViewById<Spinner>(R.id.sp_agent_personality).selectedItem?.toString().orEmpty(),
            careStrictness = 0.7f,
            nostalgiaLevel = 0.75f,
            comfortStyle = view.findViewById<Spinner>(R.id.sp_agent_comfort).selectedItem?.toString().orEmpty(),
            voiceStyleSummary = "",
            voiceStyleSamples = "",
            forbiddenPhrases = "不要暗示真人在线",
            archiveTitle = "时光档案",
            archiveDateText = "",
            archiveEmotionTag = "温暖",
            archiveDescription = view.findViewById<EditText>(R.id.et_agent_story).text.toString(),
            archiveMemoryWeight = 0.8f
        )
        GeneratedSpriteSkinStore.loadManifest(ctx, id)?.let { updated ->
            ctx.getSharedPreferences("pet_config", Context.MODE_PRIVATE)
                .edit()
                .putString("selected_skin", id)
                .putString("selected_time_agent", updated.agentId)
                .remove("editing_time_agent_skin")
                .apply()
        }
        PetForegroundService.reloadSkin(ctx)
        Toast.makeText(ctx, "已保存 AI 陪伴形象。", Toast.LENGTH_SHORT).show()
        findNavController().popBackStack()
    }

    private fun deleteProfile() {
        val id = skinId ?: return
        val ctx = requireContext()
        val deleted = GeneratedSpriteSkinStore.deleteSkin(ctx, id)
        val prefs = ctx.getSharedPreferences("pet_config", Context.MODE_PRIVATE)
        if (prefs.getString("selected_skin", null) == id) {
            prefs.edit()
                .putString("selected_skin", "skin_gremlin")
                .remove("selected_time_agent")
                .remove("editing_time_agent_skin")
                .apply()
            PetForegroundService.reloadSkin(ctx)
        }
        Toast.makeText(ctx, if (deleted) "已删除形象。" else "删除失败。", Toast.LENGTH_SHORT).show()
        findNavController().popBackStack()
    }

    private fun setupSpinner(spinner: Spinner, options: List<String>) {
        spinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, options)
    }

    private fun selectValue(spinner: Spinner, value: String) {
        val adapter = spinner.adapter
        for (i in 0 until adapter.count) {
            if (adapter.getItem(i)?.toString() == value) {
                spinner.setSelection(i)
                return
            }
        }
    }
}
