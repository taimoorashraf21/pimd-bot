package com.tam.pimdbot

import android.content.Context

/**
 * Stores calibrated tap positions in SharedPreferences.
 * Positions are fractions of the screen (0.0–1.0). If the user has not
 * recorded a target yet, the built-in default from the screenshots is used
 * (when one exists); otherwise the target is uncalibrated.
 */
class CalibrationStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(target: CalTarget, fx: Float, fy: Float) {
        prefs.edit()
            .putFloat(target.key + "_x", fx)
            .putFloat(target.key + "_y", fy)
            .apply()
    }

    /** Saved position, or the built-in default, or null if neither exists. */
    fun get(target: CalTarget): Pair<Float, Float>? {
        if (prefs.contains(target.key + "_x")) {
            return prefs.getFloat(target.key + "_x", 0f) to
                prefs.getFloat(target.key + "_y", 0f)
        }
        return target.defaultFraction
    }

    /** True when the user recorded this target (a built-in default also counts). */
    fun isCalibrated(target: CalTarget): Boolean = get(target) != null

    /** True only when the user personally recorded this target. */
    fun isUserRecorded(target: CalTarget): Boolean = prefs.contains(target.key + "_x")

    fun clear(target: CalTarget) {
        prefs.edit()
            .remove(target.key + "_x")
            .remove(target.key + "_y")
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "pimd_bot_calibration"
    }
}
