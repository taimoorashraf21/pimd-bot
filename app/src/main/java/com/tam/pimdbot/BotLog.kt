package com.tam.pimdbot

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Simple in-memory log with listeners, so MainActivity and the floating
 * overlay can show what the bot did. Thread-safe; listeners are called on
 * the thread that added the line (UI listeners must post to the main thread).
 */
object BotLog {
    private val lines = mutableListOf<String>()
    private val listeners = mutableListOf<() -> Unit>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    @Synchronized
    fun add(message: String) {
        val line = "${timeFormat.format(Date())}  $message"
        lines.add(line)
        if (lines.size > 300) lines.removeAt(0)
        listeners.toList().forEach { it.invoke() }
    }

    @Synchronized
    fun getText(): String = lines.joinToString("\n")

    @Synchronized
    fun lastLine(): String = lines.lastOrNull() ?: ""

    @Synchronized
    fun addListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    @Synchronized
    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }
}

/** Tiny shared state so the UI, overlay and engine agree on what is happening. */
object BotState {
    @Volatile
    var running: Boolean = false

    @Volatile
    var status: String = "Idle"

    @Volatile
    var partiesDone: Int = 0
}
