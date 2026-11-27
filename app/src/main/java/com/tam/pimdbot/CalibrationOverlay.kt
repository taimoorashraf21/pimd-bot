package com.tam.pimdbot

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView

/**
 * Calibration recorder.
 *
 * Flow: the user taps "Record" next to a target in MainActivity. This
 * full-screen transparent overlay appears on top of every app. The user
 * switches to PIMD and taps the target spot once. The overlay catches that
 * tap (the game does NOT receive it), saves the position as a fraction of
 * the screen, and closes itself. Tap Cancel in the top banner to abort.
 */
class CalibrationOverlay(
    private val context: Context,
    private val target: CalTarget,
    private val store: CalibrationStore,
    private val onDone: (Boolean) -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: View? = null

    fun show() {
        if (view != null) return
        val inflater = LayoutInflater.from(context)
        val v = inflater.inflate(R.layout.overlay_calibration, null)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }
        val hint = v.findViewById<TextView>(R.id.cal_hint)
        hint.text = "Recording: ${target.label} — tap that spot in PIMD now"
        val cancel = v.findViewById<Button>(R.id.cal_cancel)
        cancel.setOnClickListener {
            hide()
            onDone(false)
        }
        val touchArea = v.findViewById<View>(R.id.cal_touch_area)
        touchArea.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                val metrics = context.resources.displayMetrics
                val fx = (event.rawX / metrics.widthPixels).coerceIn(0f, 1f)
                val fy = (event.rawY / metrics.heightPixels).coerceIn(0f, 1f)
                store.save(target, fx, fy)
                BotLog.add("Calibrated ${target.label}: x=%.2f y=%.2f".format(fx, fy))
                hide()
                onDone(true)
                true
            } else {
                false
            }
        }
        windowManager.addView(v, params)
        view = v
    }

    fun hide() {
        view?.let { windowManager.removeView(it) }
        view = null
    }
}
