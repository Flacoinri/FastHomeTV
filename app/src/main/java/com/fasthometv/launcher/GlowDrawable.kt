package com.fasthometv.launcher

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable

/**
 * Resplandor (glow) 100% acelerado por hardware alrededor de la aplicación seleccionada.
 * Dibuja 7 capas concéntricas con atenuación suave de opacidad hacia afuera, garantizando
 * visibilidad total y rendimiento fluido en cualquier GPU de Android TV (Amlogic, MediaTek, etc.)
 * sin depender de BlurMaskFilter ni LAYER_TYPE_SOFTWARE.
 */
class GlowDrawable(
    private val glowColor: Int,
    private val glowSpreadPx: Float,
    private val baseCornerRadiusPx: Float
) : Drawable() {

    private val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val coreStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    private val rect = RectF()
    private var globalAlpha = 255

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return

        val steps = 7
        val r = Color.red(glowColor)
        val g = Color.green(glowColor)
        val bl = Color.blue(glowColor)

        // Capas concéntricas de afuera hacia adentro (efecto neón / brillo real)
        for (i in steps downTo 1) {
            val fraction = i.toFloat() / steps.toFloat() // 1.0 = más externo, 0.14 = más pegado al borde
            val inset = glowSpreadPx * (1f - fraction)
            val layerAlpha = ((1f - fraction * 0.82f) * 95f * (globalAlpha / 255f)).toInt().coerceIn(8, 220)
            layerPaint.color = Color.argb(layerAlpha, r, g, bl)
            val corner = baseCornerRadiusPx + (glowSpreadPx - inset) * 0.65f
            rect.set(
                b.left + inset,
                b.top + inset,
                b.right - inset,
                b.bottom - inset
            )
            if (rect.width() > 0f && rect.height() > 0f) {
                canvas.drawRoundRect(rect, corner, corner, layerPaint)
            }
        }

        // Borde luminoso interior pegado a la tarjeta
        val strokeAlpha = (235 * globalAlpha / 255).coerceIn(0, 255)
        coreStrokePaint.color = Color.argb(
            strokeAlpha,
            (r + (255 - r) * 0.45f).toInt().coerceIn(0, 255),
            (g + (255 - g) * 0.45f).toInt().coerceIn(0, 255),
            (bl + (255 - bl) * 0.45f).toInt().coerceIn(0, 255)
        )
        rect.set(
            b.left + glowSpreadPx,
            b.top + glowSpreadPx,
            b.right - glowSpreadPx,
            b.bottom - glowSpreadPx
        )
        if (rect.width() > 0f && rect.height() > 0f) {
            canvas.drawRoundRect(rect, baseCornerRadiusPx, baseCornerRadiusPx, coreStrokePaint)
        }
    }

    override fun setAlpha(alpha: Int) {
        globalAlpha = alpha.coerceIn(0, 255)
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        layerPaint.colorFilter = colorFilter
        coreStrokePaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        /**
         * Convierte el color de acento del ícono en un tono vivo y luminoso.
         * Colores grises, negros o blancos usan el cian de la marca para que el brillo siempre se note.
         */
        fun vividGlowColor(accent: Int): Int {
            val hsv = FloatArray(3)
            Color.colorToHSV(accent, hsv)
            if (hsv[1] < 0.22f) {
                return Color.parseColor("#38BDF8")
            }
            hsv[1] = hsv[1].coerceIn(0.65f, 1f)
            hsv[2] = hsv[2].coerceAtLeast(0.96f)
            return Color.HSVToColor(hsv)
        }
    }
}
