package com.pet.desktop.live2d

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin

class PetRenderView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var model: PetModel? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val matrix = Matrix()
    private var breathTime = 0L

    fun updateAndDraw() {
        breathTime = System.currentTimeMillis()
        model?.setParam("breath", sin(breathTime / 800.0).toFloat())
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val m = model ?: return
        val viewW = width.toFloat()
        val viewH = height.toFloat()
        val cw = m.canvasWidth.toFloat()
        val ch = m.canvasHeight.toFloat()

        val sorted = m.parts.sortedBy { it.zIndex }
        for (part in sorted) {
            val bmp = part.bitmap ?: continue

            var tx = 0f; var ty = 0f; var rot = 0f
            var sx = 1f; var sy = 1f; var alpha = 1f

            for (b in part.bindings) {
                val paramVal = m.getParam(b.paramId)
                val def = m.parameterDefs[b.paramId] ?: continue
                val norm = if (def.max != def.min) (paramVal - def.min) / (def.max - def.min) else 0.5f
                val mapped = b.rangeMin + norm * (b.rangeMax - b.rangeMin)
                when (b.property) {
                    Property.TRANSLATE_X -> tx += mapped
                    Property.TRANSLATE_Y -> ty += mapped
                    Property.ROTATE -> rot += mapped
                    Property.SCALE_X -> sx *= mapped
                    Property.SCALE_Y -> sy *= mapped
                    Property.OPACITY -> alpha *= mapped.coerceIn(0f, 1f)
                }
            }

            // Inherit parent transform (simplified)
            if (part.parentId != null) {
                val parent = sorted.find { it.id == part.parentId }
                if (parent != null) {
                    for (pb in parent.bindings) {
                        val pv = m.getParam(pb.paramId)
                        val pd = m.parameterDefs[pb.paramId] ?: continue
                        val pn = if (pd.max != pd.min) (pv - pd.min) / (pd.max - pd.min) else 0.5f
                        val pm = pb.rangeMin + pn * (pb.rangeMax - pb.rangeMin)
                        when (pb.property) {
                            Property.TRANSLATE_X -> tx += pm
                            Property.TRANSLATE_Y -> ty += pm
                            Property.ROTATE -> rot += pm
                            else -> {}
                        }
                    }
                }
            }

            // Map anchor from canvas coords to view coords
            val anchorX = (part.anchor.x + tx) / cw * viewW
            val anchorY = (part.anchor.y + ty) / ch * viewH

            // Scale bitmap to fit proportionally in canvas
            val bmpScaleX = (viewW / cw) * sx
            val bmpScaleY = (viewH / ch) * sy

            matrix.reset()
            matrix.postScale(bmpScaleX, bmpScaleY)
            matrix.postTranslate(
                anchorX - bmp.width * bmpScaleX / 2f,
                anchorY - bmp.height * bmpScaleY / 2f
            )
            if (rot != 0f) matrix.postRotate(rot, anchorX, anchorY)

            paint.alpha = (alpha * 255).toInt().coerceIn(0, 255)
            canvas.drawBitmap(bmp, matrix, paint)
        }
    }
}
