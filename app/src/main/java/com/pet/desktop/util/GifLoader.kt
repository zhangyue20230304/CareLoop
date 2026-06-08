package com.pet.desktop.util

import android.content.Context
import com.pet.desktop.domain.model.GrowthStage
import com.pet.desktop.domain.model.PetAnimation
import pl.droidsonroids.gif.GifDrawable
import java.io.IOException

object GifLoader {
    const val CATEGORY_HAND_DRAWN = "手绘形象"
    const val CATEGORY_LIVE2D = "Live2D"

    private fun getSkin(context: Context): String {
        val stored = context.getSharedPreferences("pet_config", Context.MODE_PRIVATE)
            .getString("selected_skin", "skin_gremlin") ?: "skin_gremlin"
        if (stored.startsWith("live2d:") || stored.startsWith("custom:")) return "skin_gremlin"
        val valid = SKINS.filter { !it.isLive2d }.map { it.id }.toSet()
        return if (stored in valid) stored else "skin_gremlin"
    }

    fun getAnimationPath(stage: GrowthStage, animation: PetAnimation, skin: String? = null): String {
        val s = skin ?: "skin_gremlin"
        return "animations/$s/${stage.name.lowercase()}/${animation.assetFileName()}"
    }

    fun loadGif(context: Context, stage: GrowthStage, animation: PetAnimation): GifDrawable? {
        val skin = getSkin(context)
        val path = getAnimationPath(stage, animation, skin)
        return try {
            GifDrawable(context.assets, path)
        } catch (e: IOException) {
            try {
                GifDrawable(context.assets, getAnimationPath(stage, PetAnimation.IDLE, skin))
            } catch (e2: IOException) {
                // Fallback to legacy path
                try {
                    GifDrawable(context.assets, "animations/${stage.name.lowercase()}/${animation.assetFileName()}")
                } catch (e3: IOException) { null }
            }
        }
    }

    val SKINS = listOf(
        SkinInfo("live2d:pio", "Pio酱", "Live2D测试", true, CATEGORY_LIVE2D),
        SkinInfo("skin_reaper", "小死神", "黑袍爱心眼反差萌", false, CATEGORY_HAND_DRAWN),
        SkinInfo("skin_gremlin", "小恶魔", "锯齿牙Labubu风", false, CATEGORY_HAND_DRAWN),
        SkinInfo("skin_pink", "小粉", "经典可爱圆滚滚", false, CATEGORY_HAND_DRAWN)
    )

    data class SkinInfo(
        val id: String,
        val name: String,
        val desc: String,
        val isLive2d: Boolean = false,
        val category: String = CATEGORY_HAND_DRAWN
    )

    fun isLive2dSkin(skinId: String): Boolean = skinId.startsWith("live2d:")
    fun getLive2dModelDir(skinId: String): String = "models/${skinId.removePrefix("live2d:")}"
}
