package com.tam.pimdbot

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView

/**
 * The small floating Start/Stop control shown while the bot runs.
 * Drag it by the top handle to a corner, away from the game's buttons.
 */
class OverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: View? = null
    private var statusView: TextView? = null
    private var toggleButton: Button? = null
    private val handler = Handler(Looper.getMainLooper())

    private val statusUpdater = object : Runnable {
        override fun run() {
            val v = view ?: return
            statusView?.text = BotState.status +
                if (BotState.partiesDone > 0) "\nParties: ${BotState.partiesDone}" else ""
            toggleButton?.text = if (BotState.running) "STOP" else "START"
            if (view != null) handler.postDelayed(this, 1000)
        }
    }

    fun show() {
        if (view != null) return
        val inflater = LayoutInflater.from(context)
        val v = inflater.inflate(R.layout.overlay_bot, null)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 120
        }
        val toggle = v.findViewById<Button>(R.id.overlay_toggle)
        toggle.setOnClickListener {
            if (BotState.running) BotForegroundService.stop(context)
            else BotForegroundService.start(context)
        }
        toggleButton = toggle
        statusView = v.findViewById(R.id.overlay_status)

        // Drag the overlay by its handle.
        val handle = v.findViewById<View>(R.id.overlay_handle)
        handle.setOnTouchListener(object : View.OnTouchListener {
            private var lastX = 0f
            private var lastY = 0f

            override fun onTouch(touchedView: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        lastX = event.rawX
                        lastY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x += (event.rawX - lastX).toInt()
                        params.y += (event.rawY - lastY).toInt()
                        lastX = event.rawX
                        lastY = event.rawY
                        view?.let { windowManager.updateViewLayout(it, params) }
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(v, params)
        view = v
        handler.post(statusUpdater)
    }

    fun hide() {
        handler.removeCallbacks(statusUpdater)
        view?.let { windowManager.removeView(it) }
        view = null
        statusView = null
        toggleButton = null
    }
}
