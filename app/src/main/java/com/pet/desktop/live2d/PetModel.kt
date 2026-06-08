package com.pet.desktop.live2d

import android.graphics.Bitmap
import android.graphics.PointF

data class PetModel(
    val name: String,
    val canvasWidth: Int = 256,
    val canvasHeight: Int = 256,
    val parts: List<Part>,
    val parameterDefs: Map<String, ParamDef>,
    val parameters: MutableMap<String, Float> = mutableMapOf()
) {
    init {
        parameterDefs.forEach { (k, v) -> parameters.putIfAbsent(k, v.default) }
    }

    fun setParam(id: String, value: Float) {
        val def = parameterDefs[id] ?: return
        parameters[id] = value.coerceIn(def.min, def.max)
    }

    fun getParam(id: String): Float = parameters[id] ?: parameterDefs[id]?.default ?: 0f
}

data class Part(
    val id: String,
    val bitmap: Bitmap?,
    val anchor: PointF,
    val parentId: String? = null,
    val zIndex: Int = 0,
    val bindings: List<Binding> = emptyList(),
    val offset: PointF = PointF(0f, 0f)
)

data class Binding(
    val paramId: String,
    val property: Property,
    val rangeMin: Float,
    val rangeMax: Float
)

enum class Property {
    TRANSLATE_X, TRANSLATE_Y, ROTATE, SCALE_X, SCALE_Y, OPACITY
}

data class ParamDef(
    val default: Float,
    val min: Float,
    val max: Float
)
