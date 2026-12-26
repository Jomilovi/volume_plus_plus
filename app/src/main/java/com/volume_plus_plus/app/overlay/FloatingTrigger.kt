package com.volume_plus_plus.app.overlay

import android.accessibilityservice.AccessibilityService
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import com.volume_plus_plus.app.data.OverlayPrefs
import kotlin.math.abs

/**
 * A small handle on the screen edge. Tap opens the panel, a vertical swipe steps the volume, and a
 * long press followed by a drag moves it.
 */
class FloatingTrigger(
    private val service: AccessibilityService,
    private val onTap: () -> Unit,
    private val onStep: (Int) -> Unit,
) {
    private val prefs = OverlayPrefs(service)
    private val windows = service.getSystemService(WindowManager::class.java)
    private var view: View? = null
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        // Position is applied live while dragging; only the settings need a rebuild.
        if (key == "trigger_enabled" || key == "trigger_size" || key == "trigger_opacity") rebuild()
    }

    fun start() {
        prefs.observe(listener)
        rebuild()
    }

    fun stop() {
        prefs.stopObserving(listener)
        remove()
    }

    private fun remove() {
        view?.let { runCatching { windows.removeView(it) } }
        view = null
    }

    private fun dp(value: Float) = (value * service.resources.displayMetrics.density).toInt()

    private fun rebuild() {
        remove()
        if (!prefs.isTriggerEnabled()) return
        val size = prefs.getTriggerSize()
        val handle = View(service).apply {
            background = GradientDrawable().apply {
                setColor(0xFF6E8BFF.toInt())
                cornerRadius = dp(12f).toFloat()
                setStroke(dp(1f), 0xFFFFFFFF.toInt())
            }
            alpha = prefs.getTriggerOpacity()
        }
        val params = WindowManager.LayoutParams(
            dp(14f * size),
            dp(72f * size),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or if (prefs.isTriggerOnLeft()) Gravity.START else Gravity.END
            y = (service.resources.displayMetrics.heightPixels * prefs.getTriggerY()).toInt()
        }
        handle.setOnTouchListener(TouchHandler(params))
        runCatching { windows.addView(handle, params) }.onSuccess { view = handle }
    }

    private inner class TouchHandler(private val params: WindowManager.LayoutParams) : View.OnTouchListener {
        private val slop = ViewConfiguration.get(service).scaledTouchSlop
        private var downX = 0f
        private var downY = 0f
        private var lastStepY = 0f
        private var startY = 0
        private var moving = false
        private var swiped = false
        private var longPress: Runnable? = null

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    lastStepY = downY
                    startY = params.y
                    moving = false
                    swiped = false
                    longPress = Runnable {
                        moving = true
                        v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                    }.also { v.postDelayed(it, ViewConfiguration.getLongPressTimeout().toLong()) }
                }
                MotionEvent.ACTION_MOVE -> {
                    if (moving) {
                        params.y = (startY + event.rawY - downY).toInt().coerceAtLeast(0)
                        runCatching { windows.updateViewLayout(v, params) }
                    } else if (abs(event.rawY - downY) > slop) {
                        swiped = true
                        longPress?.let(v::removeCallbacks)
                        val stepPx = dp(24f)
                        while (lastStepY - event.rawY >= stepPx) { onStep(1); lastStepY -= stepPx }
                        while (event.rawY - lastStepY >= stepPx) { onStep(-1); lastStepY += stepPx }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    longPress?.let(v::removeCallbacks)
                    val metrics = service.resources.displayMetrics
                    if (moving) {
                        val left = event.rawX < metrics.widthPixels / 2
                        params.gravity = Gravity.TOP or if (left) Gravity.START else Gravity.END
                        runCatching { windows.updateViewLayout(v, params) }
                        prefs.setTriggerPosition(left, params.y.toFloat() / metrics.heightPixels)
                    } else if (!swiped && event.actionMasked == MotionEvent.ACTION_UP &&
                        abs(event.rawX - downX) <= slop
                    ) {
                        onTap()
                    }
                }
            }
            return true
        }
    }
}
