package com.volume_plus_plus.app.data

import kotlin.math.min
import kotlin.math.roundToInt

/** What happens to the screen behind the overlay. */
enum class BackdropEffect { NONE, BLUR, DIM }

/** The text drawn on each volume slider. */
enum class VolumeLabelFormat { OFF, FRACTION, PERCENT }

/** How the panel surfaces are shaped and painted. The defaults are the stock look. */
data class PanelSurface(
    val sliderPanelBg: Boolean = true,
    val mergeContiguousPanels: Boolean = false,
    val mergeShortcutBgs: Boolean = false,
    val bgPaddingDp: Int = 0,
    /** 0..100, or [AUTO] to keep each skin's own corners. */
    val panelCornerPct: Int = AUTO,
    val shortcutCornerPct: Int = 100,
    /** ARGB, or 0 to keep the skin's own colour. */
    val surfaceColor: Int = 0,
    val gradientEnabled: Boolean = false,
    val gradientStart: Int = 0,
    val gradientEnd: Int = 0,
    val gradientAngle: Int = 45,
    val alphaPct: Int = 100,
    val glowPct: Int = 0,
    val imageEnabled: Boolean = false,
    val imageScalePct: Int = 100,
    val imageOffsetXPct: Int = 0,
    val imageOffsetYPct: Int = 0,
    val imageTintPct: Int = 40,
    val backdrop: BackdropEffect = BackdropEffect.NONE,
    val dimPct: Int = 40,
    val blurDp: Int = 24,
    val borderEnabled: Boolean = false,
    val borderWidthDp: Int = 2,
    val borderGlowPct: Int = 0,
) {
    companion object {
        const val AUTO = -1
    }
}

/** A corner radius as a share of the largest one the rectangle can hold. */
fun cornerRadius(pct: Int, width: Float, height: Float): Float =
    pct.coerceIn(0, 100) / 100f * min(width, height) / 2f

/** The slider's label for [level] (0..1) on a stream whose indices run from [min] to [max]. */
fun volumeLabel(format: VolumeLabelFormat, level: Float, min: Int, max: Int): String = when (format) {
    VolumeLabelFormat.OFF -> ""
    VolumeLabelFormat.FRACTION -> "${min + (level * (max - min)).roundToInt()}/$max"
    VolumeLabelFormat.PERCENT -> "${(level * 100).roundToInt()}%"
}
