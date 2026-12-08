package com.fasthometv.launcher

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable

/**
 * Resplandor suave (glow) alrededor de la app seleccionada.
 * Dibuja dos capas difuminadas del color de la app: un halo amplio y tenue, y un núcleo
 * más intenso pegado al borde del mosaico. Requiere que la vista use LAYER_TYPE_SOFTWARE
 * para que BlurMaskFilter funcione en todas las versiones de Android TV.
 */
class GlowDrawable(
    glowColor: Int,
    private val insetPx: Float,
    private val cornerRadiusPx: Float
) : Drawable() {

    private val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = withAlpha(glowColor, 150)
        maskFilter = BlurMaskFilter(insetPx * 0.95f, BlurMaskFilter.Blur.OUTER)
    }

    private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = withAlpha(glowColor, 235)
        maskFilter = BlurMaskFilter(insetPx * 0.38f, BlurMaskFilter.Blur.OUTER)
    }

    private val rect = RectF()

    override fun draw(canvas: Canvas) {
        val b = bounds
        rect.set(
            b.left + insetPx,
            b.top + insetPx,
            b.right - insetPx,
            b.bottom - insetPx
        )
        if (rect.width() <= 0f || rect.height() <= 0f) return
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, outerPaint)
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, innerPaint)
    }

    override fun setAlpha(alpha: Int) {
        outerPaint.alpha = (150 * alpha / 255)
        innerPaint.alpha = (235 * alpha / 255)
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        outerPaint.colorFilter = colorFilter
        innerPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        private fun withAlpha(color: Int, alpha: Int): Int =
            Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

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
            hsv[1] = hsv[1].coerceIn(0.6f, 1f)
            hsv[2] = hsv[2].coerceAtLeast(0.95f)
            return Color.HSVToColor(hsv)
        }
    }
}

