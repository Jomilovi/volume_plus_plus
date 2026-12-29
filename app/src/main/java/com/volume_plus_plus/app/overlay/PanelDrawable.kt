package com.volume_plus_plus.app.overlay

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import com.volume_plus_plus.app.data.PanelSurface
import com.volume_plus_plus.app.data.cornerRadius
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * A panel surface: colour or gradient, optionally an image tinted by it, border, glow and alpha.
 * The background padding and both glows paint *outside* the bounds, so the views' own layout never
 * changes; the hosting view groups must not clip their children.
 */
class PanelSurfaceDrawable(
    private val look: PanelSurface,
    /** Top-left, top-right, bottom-right, bottom-left radii of the stock skin, in px. */
    private val stockCorners: FloatArray,
    /** Percentage override for the corners, or [PanelSurface.AUTO]. */
    private val cornerPct: Int,
    private val baseColor: Int,
    private val gradientFallbackEnd: Int,
    private val accentColor: Int,
    private val image: Bitmap?,
    private val density: Float,
) : Drawable() {
    private val paint = Paint()
    private val path = Path()
    private val rect = RectF()

    private fun shape() {
        rect.set(bounds)
        val pad = look.bgPaddingDp * density
        rect.inset(-pad, -pad)
        val radii = if (cornerPct == PanelSurface.AUTO) {
            stockCorners
        } else {
            val r = cornerRadius(cornerPct, rect.width(), rect.height())
            // A sheet keeps the edge it is docked to square; a fully square skin takes all four.
            val allSquare = stockCorners.all { it == 0f }
            FloatArray(4) { if (allSquare || stockCorners[it] > 0f) r else 0f }
        }
        path.reset()
        path.addRoundRect(rect, FloatArray(8) { radii[it / 2] }, Path.Direction.CW)
    }

    private fun resetPaint() {
        paint.reset()
        paint.isAntiAlias = true
        paint.isFilterBitmap = true
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        shape()
        val alpha = look.alphaPct.coerceIn(0, 100) / 100f
        val color = if (look.surfaceColor != 0) look.surfaceColor else baseColor

        if (look.glowPct > 0) {
            val radius = look.glowPct / 100f * GLOW_DP * density
            drawOutside(canvas) {
                resetPaint()
                paint.color = accentColor
                paint.alpha = (alpha * 200).toInt()
                paint.maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
                canvas.drawPath(path, paint)
            }
        }

        val spread = look.bgPaddingDp * density + 1f
        val layer = canvas.saveLayerAlpha(
            bounds.left - spread, bounds.top - spread, bounds.right + spread, bounds.bottom + spread,
            (alpha * 255).toInt(),
        )
        canvas.save()
        canvas.clipPath(path)
        resetPaint()
        paint.color = color
        canvas.drawRect(rect, paint)
        val gradient = if (look.gradientEnabled) gradientShader(color) else null
        if (image == null) {
            gradient?.let {
                resetPaint()
                paint.shader = it
                canvas.drawRect(rect, paint)
            }
        } else {
            drawImage(canvas, image, color, tintWithColor = gradient == null)
            if (gradient != null && look.imageTintPct > 0) {
                resetPaint()
                paint.shader = gradient
                paint.alpha = look.imageTintPct * 255 / 100
                canvas.drawRect(rect, paint)
            }
        }
        canvas.restore()
        if (look.borderEnabled) drawBorder(canvas)
        canvas.restoreToCount(layer)

        if (look.borderEnabled && look.borderGlowPct > 0) {
            val radius = look.borderGlowPct / 100f * GLOW_DP * density
            drawOutside(canvas) {
                resetPaint()
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = look.borderWidthDp * density * 2
                paint.color = accentColor
                paint.alpha = (alpha * 255).toInt()
                paint.maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
                canvas.drawPath(path, paint)
            }
        }
    }

    /** Runs [block] with the panel's own area cut out, so a glow never washes over the surface. */
    private inline fun drawOutside(canvas: Canvas, block: () -> Unit) {
        canvas.save()
        @Suppress("DEPRECATION")
        canvas.clipPath(path, android.graphics.Region.Op.DIFFERENCE)
        block()
        canvas.restore()
    }

    private fun drawBorder(canvas: Canvas) {
        canvas.save()
        canvas.clipPath(path)
        resetPaint()
        paint.style = Paint.Style.STROKE
        paint.color = accentColor
        // Half of the stroke falls outside the clip.
        paint.strokeWidth = look.borderWidthDp * density * 2
        canvas.drawPath(path, paint)
        canvas.restore()
    }

    private fun gradientShader(color: Int): Shader {
        val start = if (look.gradientStart != 0) look.gradientStart else color
        val end = if (look.gradientEnd != 0) look.gradientEnd else gradientFallbackEnd
        val angle = Math.toRadians(look.gradientAngle.toDouble())
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        val half = (abs(rect.width() * dx) + abs(rect.height() * dy)) / 2f
        return LinearGradient(
            rect.centerX() - dx * half, rect.centerY() - dy * half,
            rect.centerX() + dx * half, rect.centerY() + dy * half,
            start, end, Shader.TileMode.CLAMP,
        )
    }

    /** Below 100 % the picture repeats; from 100 % it is centre-cropped and scaled. */
    private fun drawImage(canvas: Canvas, bitmap: Bitmap, color: Int, tintWithColor: Boolean) {
        val scalePct = look.imageScalePct.coerceAtLeast(1)
        val scale = maxOf(rect.width() / bitmap.width, rect.height() / bitmap.height) * scalePct / 100f
        val matrix = Matrix()
        matrix.setScale(scale, scale)
        matrix.postTranslate(
            rect.centerX() - bitmap.width * scale / 2f + rect.width() * look.imageOffsetXPct / 100f,
            rect.centerY() - bitmap.height * scale / 2f + rect.height() * look.imageOffsetYPct / 100f,
        )
        resetPaint()
        if (tintWithColor && look.imageTintPct > 0) {
            val tint = Color.argb(
                look.imageTintPct * 255 / 100, Color.red(color), Color.green(color), Color.blue(color),
            )
            paint.colorFilter = PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_ATOP)
        }
        if (scalePct < 100) {
            paint.shader = BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                .apply { setLocalMatrix(matrix) }
            canvas.drawRect(rect, paint)
        } else {
            canvas.drawBitmap(bitmap, matrix, paint)
        }
    }

    override fun getOutline(outline: Outline) {
        outline.setRoundRect(
            bounds,
            if (cornerPct == PanelSurface.AUTO) stockCorners.maxOrNull() ?: 0f
            else cornerRadius(cornerPct, bounds.width().toFloat(), bounds.height().toFloat()),
        )
        outline.alpha = look.alphaPct / 100f
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val GLOW_DP = 20f
    }
}
