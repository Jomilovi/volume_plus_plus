package com.volume_plus_plus.app.data

/** User size settings for the Android 12–16 panel. The defaults reproduce the stock look. */
data class PanelGeometry(
    val barWidth: Float = 1f,
    val barHeight: Float = 1f,
    val rowHeight: Float = 1f,
    val edgeMarginDp: Float = 12f,
    val cornerDp: Float = 26f,
    val roundness: Float = 1f,
)
