package com.volume_plus_plus.app.overlay

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/** A panel surface: colour or gradient, optionally over an image it tints, with border and opacity. */
class PanelDrawable(
    private val radii: FloatArray,
    private val color: Int,
    private val gradientEnd: Int?,
    private val image: Bitmap?,
    private val tint: Float,
    private val opacity: Float,
    private val borderColor: Int,
    private val borderWidth: Float,
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val path = Path()
    private val rect = RectF()

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        rect.set(bounds)
        path.reset()
        path.addRoundRect(rect, radii, Path.Direction.CW)
        val layer = canvas.saveLayerAlpha(rect, (opacity * 255).toInt())
        canvas.clipPath(path)
        image?.let { bitmap ->
            // Centre-crop the picture over the surface.
            val scale = maxOf(rect.width() / bitmap.width, rect.height() / bitmap.height)
            val w = bitmap.width * scale
            val h = bitmap.height * scale
            val left = rect.centerX() - w / 2
            val top = rect.centerY() - h / 2
            paint.reset()
            paint.isFilterBitmap = true
            canvas.drawBitmap(bitmap, null, RectF(left, top, left + w, top + h), paint)
        }
        paint.reset()
        paint.isAntiAlias = true
        paint.color = color
        gradientEnd?.let {
            paint.color = Color.BLACK
            paint.shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom, color, it, Shader.TileMode.CLAMP,
            )
        }
        if (image != null) paint.alpha = (tint * 255).toInt()
        canvas.drawRect(rect, paint)
        if (borderWidth > 0f) {
            paint.reset()
            paint.isAntiAlias = true
            paint.style = Paint.Style.STROKE
            paint.color = borderColor
            // Half of the stroke falls outside the clip.
            paint.strokeWidth = borderWidth * 2
            canvas.drawPath(path, paint)
        }
        canvas.restoreToCount(layer)
    }

    override fun getOutline(outline: Outline) {
        outline.setRoundRect(bounds, radii.max())
        outline.alpha = opacity
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
