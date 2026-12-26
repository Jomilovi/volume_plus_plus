package com.volume_plus_plus.app.data

/** How the panel surfaces behind the sliders are painted. The defaults are the stock look. */
data class PanelLook(
    val sliderBackground: Boolean = true,
    val combine: Boolean = false,
    val useImage: Boolean = false,
    val gradient: Boolean = false,
    val tint: Float = 0.4f,
    val opacity: Float = 1f,
    val borderDp: Float = 0f,
)
