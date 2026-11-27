package com.tam.pimdbot

import android.annotation.SuppressLint
import android.content.Context
import android.os.PowerManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/**
 * The bot itself: a state machine running on its own thread inside the
 * foreground service.
 *
 * Party loop (from the user's real UI):
 *   1. Tap the Party button on the home screen.
 *   2. Tap Attack once → the 2x2 action picker appears.
 *   3. Tap the calibrated action cell once (this IS hit #1 of round 1).
 *   4. Tap Repeat Action for every later hit — one tap = one hit with the
 *      last-used action, no picker navigation needed.
 *   5. After each round, wait for energy to regenerate (default 5 minutes),
 *      then run the next round of the selected pattern. Repeat until the
 *      per-party round limit is reached, then move on to the side tasks.
 *
 * Side tasks (own timers, after a party):
 *   - LITE boxes: after 2 completed parties, open the phone/stories screen
 *     and open the 2 daily LITE boxes (in-game cash only, $1,000 each).
 *   - Prize Spinner: once an hour, tap FREE TOKENS. The bot NEVER taps
 *     "SPIN FOR 100" — tokens are collected only.
 *   - Timer Boxes: open the Time Tracker, TIMER BOXES tab. If nothing is
 *     unlocking, start one owned box. When its timer finishes, open it and
 *     start the next one. The bot NEVER taps SPEED UP.
 *
 * Limits of this design (no screen reading — the bot cannot see the game):
 *   - "Party finished" is decided by the round limit, not by reading the
 *     party bars. Set Max Rounds Per Party to match a real party length
 *     (default 30 rounds ≈ 2.5 hours at 5-min regen).
 *   - If the party is still running when the bot starts a "new" party, it
 *     simply keeps hitting the same party — harmless.
 *   - Timer Box durations come from settings (3/5/8h); make sure the value
 *     matches the box the bot starts.
 *
 * Safety: human-like random delays between taps (1.5–4 s), a visible Stop
 * (floating overlay + notification), a max-parties-per-session limit, and a
 * full log of everything the bot did.
 */
class BotEngine(
    private val context: Context,
    private val settings: BotSettings,
    private val calibration: CalibrationStore
) {
    @Volatile
    private var running = false
    private var worker: Thread? = null
    private val random = Random.Default

    @SuppressLint("WakelockTimeout")
    @Suppress("DEPRECATION")
    private var wakeLock: PowerManager.WakeLock? = null

    fun start() {
        if (running) return
        if (!PimdBotService.isEnabled()) {
            BotLog.add("Cannot start: Accessibility Service is OFF (see step 1)")
            BotState.status = "Accessibility OFF"
            return
        }
        // Required spots: party button, attack, repeat action, chosen action cell.
        val missing = mutableListOf<CalTarget>()
        missing += CalTarget.REQUIRED.filter { !calibration.isCalibrated(it) }
        if (!calibration.isCalibrated(settings.actionCell)) missing += settings.actionCell
        if (missing.isNotEmpty()) {
            BotLog.add("Cannot start: calibrate first: " + missing.joinToString { it.label })
            BotState.status = "Calibrate first"
            return
        }
        // Warn (do not block) about optional spots for enabled side tasks.
        if (settings.collectLiteBoxes) {
            listOf(CalTarget.PHONE_ICON, CalTarget.LITE_BOX_CARD, CalTarget.CLAIM_BUTTON)
                .filter { !calibration.isCalibrated(it) }
                .forEach { BotLog.add("Warning: LITE boxes need calibration: ${it.label}") }
        }
        if (settings.collectSpinnerTokens) {
            listOf(CalTarget.SPIN_ICON, CalTarget.FREE_TOKENS)
                .filter { !calibration.isCalibrated(it) }
                .forEach { BotLog.add("Warning: spinner needs calibration: ${it.label}") }
        }
        if (settings.openTimerBoxes) {
            listOf(CalTarget.TIMER_ICON, CalTarget.TIMER_BOXES_TAB, CalTarget.OWNED_BOX_SLOT, CalTarget.UNLOCKING_BOX)
                .filter { !calibration.isCalibrated(it) }
                .forEach { BotLog.add("Warning: timer boxes need calibration: ${it.label}") }
        }
        running = true
        BotState.running = true
        BotState.partiesDone = 0
        if (settings.keepScreenOn) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "pimdbot:keep_screen_on"
            ).apply { acquire(10 * 60 * 60 * 1000L) } // 10 h safety cap
        }
        worker = Thread(::runLoop, "pimd-bot-engine").apply { start() }
    }

    fun stop() {
        running = false
        worker?.interrupt()
        BotState.running = false
        BotState.status = "Stopped"
        BotLog.add("Bot stopped by user")
    }

    // ---------------- main loop ----------------

    private fun runLoop() {
        val pattern = settings.pattern
        val maxParties = settings.maxParties
        var partiesDone = 0
        BotLog.add("Bot started — pattern ${pattern.displayName}, max $maxParties parties")
        try {
            while (running && partiesDone < maxParties) {
                BotState.status = "Party ${partiesDone + 1}/$maxParties: opening party"
                if (!tapAndWait(CalTarget.PARTY_BUTTON, 2500)) break
                BotState.status = "Party ${partiesDone + 1}: picking action"
                if (!tapAndWait(CalTarget.ATTACK_BUTTON, 2000)) break
                if (!tapAndWait(settings.actionCell, 1500)) break
                // The action-cell tap above was hit #1 of round 1.

                var roundsDone = 0
                var roundIndex = 0
                while (running && roundsDone < settings.maxRoundsPerParty) {
                    val hitsThisRound = pattern.rounds[roundIndex % pattern.rounds.size]
                    val alreadyHit = if (roundsDone == 0) 1 else 0
                    val remaining = (hitsThisRound - alreadyHit).coerceAtLeast(0)
                    var stopped = false
                    repeat(remaining) {
                        if (!running) {
                            stopped = true
                            return@repeat
                        }
                        tap(CalTarget.REPEAT_ACTION)
                        humanDelay()
                    }
                    if (stopped) break
                    roundsDone++
                    roundIndex++
                    BotState.status = "Party ${partiesDone + 1}: round $roundsDone done"
                    BotLog.add("Party ${partiesDone + 1}: round $roundsDone done ($hitsThisRound hits)")
                    if (roundsDone >= settings.maxRoundsPerParty) break
                    if (!waitRegen()) break
                }
                if (!running) break
                partiesDone++
                BotState.partiesDone = partiesDone
                BotLog.add("Party $partiesDone finished (round limit reached)")
                doSideTasks(partiesDone)
                // Back to the home screen for the next party.
                goBackAndWait(1200)
                goBackAndWait(1200)
            }
        } catch (e: InterruptedException) {
            BotLog.add("Bot loop interrupted")
        } finally {
            running = false
            BotState.running = false
            releaseWakeLock()
            BotState.status = if (partiesDone >= maxParties) {
                "Done: $partiesDone parties"
            } else {
                "Stopped"
            }
            BotLog.add("Bot finished — $partiesDone parties played")
        }
    }

    // ---------------- side tasks ----------------

    private fun doSideTasks(partiesDone: Int) {
        if (settings.collectLiteBoxes && partiesDone >= 2) collectLiteBoxesIfDue()
        if (settings.collectSpinnerTokens) collectSpinnerTokensIfDue()
        if (settings.openTimerBoxes) checkTimerBoxes()
    }

    /** Daily 2 LITE boxes, earned by completing 2 parties. Opened with in-game cash. */
    private fun collectLiteBoxesIfDue() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        if (settings.liteBoxesDate == today && settings.liteBoxesDoneToday) {
            BotLog.add("LITE boxes already collected today")
            return
        }
        BotState.status = "Collecting LITE boxes"
        BotLog.add("Collecting daily LITE boxes (2 parties done)")
        if (!tapAndWait(CalTarget.PHONE_ICON, 2000)) return
        repeat(2) { boxIndex ->
            if (!running) return
            if (!tapAndWait(CalTarget.LITE_BOX_CARD, 1500)) return
            if (!tapAndWait(CalTarget.CLAIM_BUTTON, 1500)) return
            BotLog.add("LITE box ${boxIndex + 1} opened")
        }
        settings.liteBoxesDate = today
        settings.liteBoxesDoneToday = true
        goBackAndWait(1000)
    }

    /** Free spinner tokens, once an hour. NEVER taps SPIN FOR 100. */
    private fun collectSpinnerTokensIfDue() {
        val now = System.currentTimeMillis()
        val intervalMs = settings.spinnerIntervalMinutes * 60_000L
        if (now - settings.lastSpinnerCollectEpochMs < intervalMs) return
        BotState.status = "Collecting free spinner tokens"
        BotLog.add("Collecting FREE TOKENS (hourly)")
        if (!tapAndWait(CalTarget.SPIN_ICON, 2000)) return
        // If the free-tokens countdown has not reached zero yet, the game
        // ignores the tap — harmless.
        if (!tapAndWait(CalTarget.FREE_TOKENS, 1500)) return
        settings.lastSpinnerCollectEpochMs = now
        BotLog.add("FREE TOKENS tapped (tokens collected, no spin)")
        goBackAndWait(1000)
    }

    /** Timer Boxes: start one when idle, open it when its timer finishes. NEVER SPEED UP. */
    private fun checkTimerBoxes() {
        BotState.status = "Checking Timer Boxes"
        if (!tapAndWait(CalTarget.TIMER_ICON, 2000)) return
        if (!tapAndWait(CalTarget.TIMER_BOXES_TAB, 1500)) return
        val now = System.currentTimeMillis()
        if (settings.timerRunning) {
            if (now < settings.timerFinishEpochMs) {
                val leftMin = (settings.timerFinishEpochMs - now) / 60_000L
                BotLog.add("Timer Box still unlocking (~$leftMin min left)")
            } else {
                // Timer finished: open the box, then start the next one.
                if (!tapAndWait(CalTarget.UNLOCKING_BOX, 1500)) {
                    goBackAndWait(1000)
                    return
                }
                BotLog.add("Timer Box opened")
                if (!tapAndWait(CalTarget.OWNED_BOX_SLOT, 1500)) {
                    goBackAndWait(1000)
                    return
                }
                settings.timerFinishEpochMs = now + settings.timerBoxHours * 3_600_000L
                settings.timerRunning = true
                BotLog.add("New Timer Box started (${settings.timerBoxHours}h)")
            }
        } else {
            // Nothing unlocking: start one owned box.
            if (!tapAndWait(CalTarget.OWNED_BOX_SLOT, 1500)) {
                goBackAndWait(1000)
                return
            }
            settings.timerFinishEpochMs = now + settings.timerBoxHours * 3_600_000L
            settings.timerRunning = true
            BotLog.add("Timer Box started (${settings.timerBoxHours}h)")
        }
        goBackAndWait(1000)
    }

    // ---------------- helpers ----------------

    private fun waitRegen(): Boolean {
        val minutes = settings.regenMinutes
        BotState.status = "Waiting $minutes min for energy regen"
        BotLog.add("Energy spent — waiting $minutes min to regen")
        return sleepInterruptible(minutes * 60_000L)
    }

    /** Sleep in 1-second chunks so Stop works even during a 5-minute wait. */
    private fun sleepInterruptible(ms: Long): Boolean {
        var left = ms
        while (left > 0 && running) {
            val chunk = minOf(left, 1000L)
            try {
                Thread.sleep(chunk)
            } catch (e: InterruptedException) {
                return false
            }
            left -= chunk
        }
        return running
    }

    /** Random human-like pause between taps. */
    private fun humanDelay() {
        val min = settings.delayMinMs
        val max = settings.delayMaxMs.coerceAtLeast(min + 1)
        val delay = min + random.nextLong(max - min + 1)
        try {
            Thread.sleep(delay)
        } catch (e: InterruptedException) {
            // Stopping — the loop checks `running` next.
        }
    }

    private fun tap(target: CalTarget): Boolean {
        val point = calibration.get(target) ?: run {
            BotLog.add("Not calibrated: ${target.label}")
            return false
        }
        val ok = PimdBotService.tap(point.first, point.second)
        if (!ok) BotLog.add("Tap failed (service off): ${target.label}")
        return ok
    }

    private fun tapAndWait(target: CalTarget, waitMs: Long): Boolean {
        if (!tap(target)) return false
        return sleepInterruptible(waitMs)
    }

    private fun goBackAndWait(waitMs: Long): Boolean {
        if (!PimdBotService.back()) return false
        return sleepInterruptible(waitMs)
    }

    @Suppress("DEPRECATION")
    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (e: RuntimeException) {
            // Already released; ignore.
        }
        wakeLock = null
    }
}
