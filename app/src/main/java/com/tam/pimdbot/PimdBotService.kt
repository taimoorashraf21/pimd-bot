package com.tam.pimdbot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

/**
 * The AccessibilityService that actually taps the game screen.
 *
 * It does NOT decide anything — BotEngine tells it where to tap, and this
 * service just performs the gesture, exactly like a human finger would.
 * No screen content is read, no network calls are made.
 */
class PimdBotService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        BotLog.add("Accessibility service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // The bot does not react to accessibility events; it taps on a timer.
    }

    override fun onInterrupt() {
        BotLog.add("Accessibility service interrupted")
    }

    override fun onDestroy() {
        if (instance == this) instance = null
        super.onDestroy()
    }

    /** Tap a point given as fractions of the screen size (0.0–1.0). */
    fun tapFraction(fx: Float, fy: Float): Boolean {
        val metrics = resources.displayMetrics
        val x = (fx * metrics.widthPixels).toInt().coerceIn(0, metrics.widthPixels - 1)
        val y = (fy * metrics.heightPixels).toInt().coerceIn(0, metrics.heightPixels - 1)
        val path = Path().apply {
            moveTo(x.toFloat(), y.toFloat())
            lineTo((x + 1).toFloat(), y.toFloat())
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, TAP_DURATION_MS))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    /** Press the system Back button (used to leave screens instead of tapping). */
    fun goBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    companion object {
        @Volatile
        var instance: PimdBotService? = null
            private set

        const val TAP_DURATION_MS = 80L

        fun isEnabled(): Boolean = instance != null

        /**
         * Tap from anywhere (called by BotEngine on its own thread).
         * The gesture itself is posted to the main thread, where
         * dispatchGesture must run. Returns false when the service is off.
         */
        fun tap(fx: Float, fy: Float): Boolean {
            val service = instance ?: return false
            Handler(Looper.getMainLooper()).post { service.tapFraction(fx, fy) }
            return true
        }

        /** Press Back from anywhere. Returns false when the service is off. */
        fun back(): Boolean {
            val service = instance ?: return false
            Handler(Looper.getMainLooper()).post { service.goBack() }
            return true
        }
    }
}
