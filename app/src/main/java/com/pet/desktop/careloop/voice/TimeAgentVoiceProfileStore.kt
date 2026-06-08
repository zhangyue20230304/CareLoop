package com.pet.desktop.careloop.voice

import android.content.Context
import com.pet.desktop.util.GeneratedSpriteSkinStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimeAgentVoiceProfileStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun currentProfile(): TimeAgentVoiceProfile? {
        val prefs = context.getSharedPreferences("pet_config", Context.MODE_PRIVATE)
        val selectedSkin = prefs.getString("selected_skin", null) ?: return null
        val profile = selectedSkin
            .takeIf { GeneratedSpriteSkinStore.isGeneratedSkin(it) }
            ?.let { GeneratedSpriteSkinStore.loadManifest(context, it) }
            ?: return null
        return TimeAgentVoiceProfile(
            agentId = profile.agentId,
            personalitySummary = profile.personalitySummary,
            comfortStyle = profile.comfortStyle,
            periodLabel = profile.periodLabel,
            familyRelation = profile.familyRelation,
            voiceStyleSummary = profile.voiceStyleSummary
        )
    }
}

