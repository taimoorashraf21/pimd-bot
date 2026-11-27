package com.tam.pimdbot

import android.content.Context

/**
 * All user settings + small bits of bot state that must survive an app
 * restart (timer-box finish time, last spinner collection, lite-box day).
 * Backed by SharedPreferences.
 */
class BotSettings(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var pattern: HitPattern
        get() {
            val name = prefs.getString(KEY_PATTERN, HitPattern.RAVE.name) ?: HitPattern.RAVE.name
            return runCatching { HitPattern.valueOf(name) }.getOrDefault(HitPattern.RAVE)
        }
        set(value) = prefs.edit().putString(KEY_PATTERN, value.name).apply()

    /** Which 2x2 picker cell the bot taps after Attack (default: top-left). */
    var actionCell: CalTarget
        get() {
            val name = prefs.getString(KEY_ACTION_CELL, CalTarget.ACTION_CELL_1.name)
                ?: CalTarget.ACTION_CELL_1.name
            return runCatching { CalTarget.valueOf(name) }.getOrDefault(CalTarget.ACTION_CELL_1)
        }
        set(value) = prefs.edit().putString(KEY_ACTION_CELL, value.name).apply()

    /** Minutes to wait for energy to regenerate between hit rounds. Default 5. */
    var regenMinutes: Int
        get() = prefs.getInt(KEY_REGEN_MINUTES, 5)
        set(value) = prefs.edit().putInt(KEY_REGEN_MINUTES, value).apply()

    /** Bot stops by itself after this many parties in one session. Default 4. */
    var maxParties: Int
        get() = prefs.getInt(KEY_MAX_PARTIES, 4)
        set(value) = prefs.edit().putInt(KEY_MAX_PARTIES, value).apply()

    /** Hit rounds per party before the bot moves on to side tasks. Default 30. */
    var maxRoundsPerParty: Int
        get() = prefs.getInt(KEY_MAX_ROUNDS, 30)
        set(value) = prefs.edit().putInt(KEY_MAX_ROUNDS, value).apply()

    /** Minutes between FREE TOKENS collections. Default 60. */
    var spinnerIntervalMinutes: Int
        get() = prefs.getInt(KEY_SPINNER_INTERVAL, 60)
        set(value) = prefs.edit().putInt(KEY_SPINNER_INTERVAL, value).apply()

    /** Hours a Timer Box takes to unlock (3, 5 or 8). Default 5. */
    var timerBoxHours: Int
        get() = prefs.getInt(KEY_TIMER_HOURS, 5)
        set(value) = prefs.edit().putInt(KEY_TIMER_HOURS, value).apply()

    /** Human-like delay between taps, milliseconds. Default 1500–4000. */
    var delayMinMs: Long
        get() = prefs.getLong(KEY_DELAY_MIN, 1500L)
        set(value) = prefs.edit().putLong(KEY_DELAY_MIN, value).apply()

    var delayMaxMs: Long
        get() = prefs.getLong(KEY_DELAY_MAX, 4000L)
        set(value) = prefs.edit().putLong(KEY_DELAY_MAX, value).apply()

    var collectLiteBoxes: Boolean
        get() = prefs.getBoolean(KEY_COLLECT_LITE, true)
        set(value) = prefs.edit().putBoolean(KEY_COLLECT_LITE, value).apply()

    var collectSpinnerTokens: Boolean
        get() = prefs.getBoolean(KEY_COLLECT_SPINNER, true)
        set(value) = prefs.edit().putBoolean(KEY_COLLECT_SPINNER, value).apply()

    var openTimerBoxes: Boolean
        get() = prefs.getBoolean(KEY_OPEN_TIMER, true)
        set(value) = prefs.edit().putBoolean(KEY_OPEN_TIMER, value).apply()

    var keepScreenOn: Boolean
        get() = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        set(value) = prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, value).apply()

    // ---- persistent bot state (survives restarts) ----

    /** True while a Timer Box is unlocking. */
    var timerRunning: Boolean
        get() = prefs.getBoolean(KEY_TIMER_RUNNING, false)
        set(value) = prefs.edit().putBoolean(KEY_TIMER_RUNNING, value).apply()

    /** Epoch ms when the currently unlocking Timer Box finishes. */
    var timerFinishEpochMs: Long
        get() = prefs.getLong(KEY_TIMER_FINISH, 0L)
        set(value) = prefs.edit().putLong(KEY_TIMER_FINISH, value).apply()

    /** Epoch ms of the last FREE TOKENS collection. */
    var lastSpinnerCollectEpochMs: Long
        get() = prefs.getLong(KEY_LAST_SPINNER, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SPINNER, value).apply()

    /** yyyy-MM-dd of the day the LITE boxes were collected ("" = never). */
    var liteBoxesDate: String
        get() = prefs.getString(KEY_LITE_DATE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LITE_DATE, value).apply()

    var liteBoxesDoneToday: Boolean
        get() = prefs.getBoolean(KEY_LITE_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_LITE_DONE, value).apply()

    companion object {
        private const val PREFS_NAME = "pimd_bot_settings"
        private const val KEY_PATTERN = "pattern"
        private const val KEY_ACTION_CELL = "action_cell"
        private const val KEY_REGEN_MINUTES = "regen_minutes"
        private const val KEY_MAX_PARTIES = "max_parties"
        private const val KEY_MAX_ROUNDS = "max_rounds"
        private const val KEY_SPINNER_INTERVAL = "spinner_interval"
        private const val KEY_TIMER_HOURS = "timer_hours"
        private const val KEY_DELAY_MIN = "delay_min_ms"
        private const val KEY_DELAY_MAX = "delay_max_ms"
        private const val KEY_COLLECT_LITE = "collect_lite"
        private const val KEY_COLLECT_SPINNER = "collect_spinner"
        private const val KEY_OPEN_TIMER = "open_timer"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_TIMER_RUNNING = "timer_running"
        private const val KEY_TIMER_FINISH = "timer_finish_ms"
        private const val KEY_LAST_SPINNER = "last_spinner_ms"
        private const val KEY_LITE_DATE = "lite_date"
        private const val KEY_LITE_DONE = "lite_done"
    }
}
