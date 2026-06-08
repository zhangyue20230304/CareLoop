package com.pet.desktop.live2d

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.PointF
import com.google.gson.Gson
import com.google.gson.JsonObject

object PetModelLoader {

    fun loadFromFiles(modelDir: java.io.File): PetModel? {
        return try {
            val jsonStr = java.io.File(modelDir, "model.json").readText()
            val json = Gson().fromJson(jsonStr, JsonObject::class.java)
            val name = json.get("name")?.asString ?: "custom"
            val canvas = json.getAsJsonArray("canvasSize")
            val cw = canvas?.get(0)?.asInt ?: 256
            val ch = canvas?.get(1)?.asInt ?: 256
            val paramDefs = mutableMapOf<String, ParamDef>()
            json.getAsJsonObject("parameters")?.entrySet()?.forEach { (k, v) ->
                val obj = v.asJsonObject
                paramDefs[k] = ParamDef(obj.get("default")?.asFloat ?: 0f, obj.get("min")?.asFloat ?: -1f, obj.get("max")?.asFloat ?: 1f)
            }
            val parts = mutableListOf<Part>()
            json.getAsJsonArray("parts")?.forEach { elem ->
                val p = elem.asJsonObject
                val id = p.get("id").asString
                val imgName = p.get("image").asString
                val anchor = p.getAsJsonArray("anchor")
                val bmp = try { BitmapFactory.decodeFile(java.io.File(modelDir, imgName).absolutePath) } catch (e: Exception) { null }
                val bindings = mutableListOf<Binding>()
                p.getAsJsonArray("bindings")?.forEach { bElem ->
                    val b = bElem.asJsonObject; val range = b.getAsJsonArray("range")
                    bindings.add(Binding(b.get("param").asString, Property.valueOf(b.get("property").asString.uppercase()), range.get(0).asFloat, range.get(1).asFloat))
                }
                parts.add(Part(id = id, bitmap = bmp, anchor = PointF(anchor.get(0).asFloat, anchor.get(1).asFloat), parentId = p.get("parent")?.asString, zIndex = p.get("zIndex")?.asInt ?: 0, bindings = bindings))
            }
            PetModel(name, cw, ch, parts, paramDefs)
        } catch (e: Exception) { e.printStackTrace(); null }
    }

    fun loadFromAssets(context: Context, modelDir: String): PetModel? {
        return try {
            val jsonStr = context.assets.open("$modelDir/model.json").bufferedReader().readText()
            val json = Gson().fromJson(jsonStr, JsonObject::class.java)

            val name = json.get("name")?.asString ?: "unknown"
            val canvas = json.getAsJsonArray("canvasSize")
            val cw = canvas?.get(0)?.asInt ?: 256
            val ch = canvas?.get(1)?.asInt ?: 256

            val paramDefs = mutableMapOf<String, ParamDef>()
            json.getAsJsonObject("parameters")?.entrySet()?.forEach { (k, v) ->
                val obj = v.asJsonObject
                paramDefs[k] = ParamDef(
                    default = obj.get("default")?.asFloat ?: 0f,
                    min = obj.get("min")?.asFloat ?: -1f,
                    max = obj.get("max")?.asFloat ?: 1f
                )
            }

            val parts = mutableListOf<Part>()
            json.getAsJsonArray("parts")?.forEach { elem ->
                val p = elem.asJsonObject
                val id = p.get("id").asString
                val imgName = p.get("image").asString
                val anchor = p.getAsJsonArray("anchor")
                val ax = anchor.get(0).asFloat
                val ay = anchor.get(1).asFloat

                val bmp = try {
                    val stream = context.assets.open("$modelDir/$imgName")
                    BitmapFactory.decodeStream(stream)
                } catch (e: Exception) { null }

                val bindings = mutableListOf<Binding>()
                p.getAsJsonArray("bindings")?.forEach { bElem ->
                    val b = bElem.asJsonObject
                    val range = b.getAsJsonArray("range")
                    bindings.add(Binding(
                        paramId = b.get("param").asString,
                        property = Property.valueOf(b.get("property").asString.uppercase()),
                        rangeMin = range.get(0).asFloat,
                        rangeMax = range.get(1).asFloat
                    ))
                }

                parts.add(Part(
                    id = id,
                    bitmap = bmp,
                    anchor = PointF(ax, ay),
                    parentId = p.get("parent")?.asString,
                    zIndex = p.get("zIndex")?.asInt ?: 0,
                    bindings = bindings
                ))
            }

            PetModel(name, cw, ch, parts, paramDefs)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
