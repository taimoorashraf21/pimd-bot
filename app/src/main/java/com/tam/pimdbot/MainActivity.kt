package com.tam.pimdbot

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast

/**
 * Setup + control screen.
 *
 * 1. Checklist: enable the Accessibility Service, allow drawing over other
 *    apps, disable battery optimisation, check PIMD is installed.
 * 2. Calibration: record one tap per target inside the game.
 * 3. Settings: hit pattern, action cell, timers, side tasks.
 * 4. Start/Stop the bot + live log.
 */
class MainActivity : Activity() {

    private lateinit var settings: BotSettings
    private lateinit var calibration: CalibrationStore
    private var calibrationOverlay: CalibrationOverlay? = null

    private lateinit var tvAccessibilityStatus: TextView
    private lateinit var tvOverlayStatus: TextView
    private lateinit var tvBatteryStatus: TextView
    private lateinit var tvPimdStatus: TextView
    private lateinit var llCalibrationList: LinearLayout
    private lateinit var spinnerPattern: Spinner
    private lateinit var spinnerActionCell: Spinner
    private lateinit var etRegen: EditText
    private lateinit var etMaxParties: EditText
    private lateinit var etMaxRounds: EditText
    private lateinit var etSpinnerInterval: EditText
    private lateinit var etTimerHours: EditText
    private lateinit var cbLite: CheckBox
    private lateinit var cbSpinner: CheckBox
    private lateinit var cbTimer: CheckBox
    private lateinit var cbKeepScreenOn: CheckBox
    private lateinit var btnStartStop: Button
    private lateinit var tvBotStatus: TextView
    private lateinit var tvLog: TextView
    private lateinit var svLog: ScrollView

    private val uiHandler = Handler(Looper.getMainLooper())

    private val logListener = {
        runOnUiThread { refreshLog() }
    }

    private val statusRefresher = object : Runnable {
        override fun run() {
            refreshStatus()
            uiHandler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        settings = BotSettings(this)
        calibration = CalibrationStore(this)
        bindViews()
        setupChecklistButtons()
        buildCalibrationList()
        setupSettings()
        findViewById<Button>(R.id.btn_save_settings).setOnClickListener { saveSettings() }
        btnStartStop.setOnClickListener { toggleBot() }
        BotLog.addListener(logListener)
        refreshAll()
    }

    override fun onResume() {
        super.onResume()
        refreshAll()
        uiHandler.post(statusRefresher)
    }

    override fun onPause() {
        super.onPause()
        uiHandler.removeCallbacks(statusRefresher)
    }

    override fun onDestroy() {
        super.onDestroy()
        BotLog.removeListener(logListener)
        calibrationOverlay?.hide()
        calibrationOverlay = null
    }

    // ---------------- view binding ----------------

    private fun bindViews() {
        tvAccessibilityStatus = findViewById(R.id.tv_accessibility_status)
        tvOverlayStatus = findViewById(R.id.tv_overlay_status)
        tvBatteryStatus = findViewById(R.id.tv_battery_status)
        tvPimdStatus = findViewById(R.id.tv_pimd_status)
        llCalibrationList = findViewById(R.id.ll_calibration_list)
        spinnerPattern = findViewById(R.id.spinner_pattern)
        spinnerActionCell = findViewById(R.id.spinner_action_cell)
        etRegen = findViewById(R.id.et_regen_minutes)
        etMaxParties = findViewById(R.id.et_max_parties)
        etMaxRounds = findViewById(R.id.et_max_rounds)
        etSpinnerInterval = findViewById(R.id.et_spinner_interval)
        etTimerHours = findViewById(R.id.et_timer_hours)
        cbLite = findViewById(R.id.cb_lite_boxes)
        cbSpinner = findViewById(R.id.cb_spinner_tokens)
        cbTimer = findViewById(R.id.cb_timer_boxes)
        cbKeepScreenOn = findViewById(R.id.cb_keep_screen_on)
        btnStartStop = findViewById(R.id.btn_start_stop)
        tvBotStatus = findViewById(R.id.tv_bot_status)
        tvLog = findViewById(R.id.tv_log)
        svLog = findViewById(R.id.sv_log)
    }

    private fun setupChecklistButtons() {
        findViewById<Button>(R.id.btn_accessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        findViewById<Button>(R.id.btn_overlay).setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
        findViewById<Button>(R.id.btn_battery).setOnClickListener {
            val intent = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
        findViewById<Button>(R.id.btn_open_pimd).setOnClickListener { openPimd() }
    }

    // ---------------- checklist ----------------

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val component = ComponentName(this, PimdBotService::class.java).flattenToString()
        return enabled.contains(component)
    }

    private fun isPimdInstalled(): Boolean {
        return try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(PIMD_PACKAGE, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun refreshChecklist() {
        tvAccessibilityStatus.text = if (isAccessibilityEnabled()) {
            "Accessibility Service: ✓ ON"
        } else {
            "Accessibility Service: ✗ OFF — tap Enable, find PIMD Bot, turn it on"
        }
        tvOverlayStatus.text = if (Settings.canDrawOverlays(this)) {
            "Draw over other apps: ✓ Allowed"
        } else {
            "Draw over other apps: ✗ Not allowed — tap Allow"
        }
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        tvBatteryStatus.text = if (powerManager.isIgnoringBatteryOptimizations(packageName)) {
            "Battery optimisation: ✓ Disabled"
        } else {
            "Battery optimisation: ✗ On — tap Disable so Android does not kill the bot"
        }
        tvPimdStatus.text = if (isPimdInstalled()) {
            "PIMD installed: ✓ Yes"
        } else {
            "PIMD installed: ✗ Not found — install Party in My Dorm first"
        }
    }

    // ---------------- calibration list ----------------

    private fun buildCalibrationList() {
        llCalibrationList.removeAllViews()
        for (target in CalTarget.values()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 8, 0, 8)
            }
            val point = calibration.get(target)
            val statusText = when {
                point == null -> "✗ not set"
                calibration.isUserRecorded(target) ->
                    "✓ x=%.2f y=%.2f".format(point.first, point.second)
                else -> "default x=%.2f y=%.2f (check it)".format(point.first, point.second)
            }
            val label = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = "${target.label}\n$statusText"
                textSize = 13f
            }
            val recordButton = Button(this).apply {
                text = "Record"
                setOnClickListener { startCalibration(target) }
            }
            row.addView(label)
            row.addView(recordButton)
            llCalibrationList.addView(row)
        }
    }

    private fun startCalibration(target: CalTarget) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "First allow 'Draw over other apps' in step 1.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        if (calibrationOverlay != null) return
        val overlay = CalibrationOverlay(this, target, calibration) { ok ->
            calibrationOverlay = null
            runOnUiThread {
                buildCalibrationList()
                Toast.makeText(
                    this,
                    if (ok) "${target.label} saved" else "Calibration cancelled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        calibrationOverlay = overlay
        overlay.show()
        Toast.makeText(
            this,
            "Now open PIMD and tap: ${target.label}",
            Toast.LENGTH_LONG
        ).show()
    }

    // ---------------- settings ----------------

    private fun setupSettings() {
        val patternAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            HitPattern.values().map { it.displayName }
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerPattern.adapter = patternAdapter
        spinnerPattern.setSelection(settings.pattern.ordinal)

        val cellAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            CalTarget.ACTION_CELLS.map { it.label }
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerActionCell.adapter = cellAdapter
        spinnerActionCell.setSelection(CalTarget.ACTION_CELLS.indexOf(settings.actionCell))

        etRegen.setText(settings.regenMinutes.toString())
        etMaxParties.setText(settings.maxParties.toString())
        etMaxRounds.setText(settings.maxRoundsPerParty.toString())
        etSpinnerInterval.setText(settings.spinnerIntervalMinutes.toString())
        etTimerHours.setText(settings.timerBoxHours.toString())
        cbLite.isChecked = settings.collectLiteBoxes
        cbSpinner.isChecked = settings.collectSpinnerTokens
        cbTimer.isChecked = settings.openTimerBoxes
        cbKeepScreenOn.isChecked = settings.keepScreenOn
    }

    private fun saveSettings() {
        settings.pattern = HitPattern.values()[spinnerPattern.selectedItemPosition]
        settings.actionCell = CalTarget.ACTION_CELLS[spinnerActionCell.selectedItemPosition]
        settings.regenMinutes = etRegen.text.toString().toIntOrNull()?.coerceIn(1, 60) ?: 5
        settings.maxParties = etMaxParties.text.toString().toIntOrNull()?.coerceIn(1, 20) ?: 4
        settings.maxRoundsPerParty =
            etMaxRounds.text.toString().toIntOrNull()?.coerceIn(1, 200) ?: 30
        settings.spinnerIntervalMinutes =
            etSpinnerInterval.text.toString().toIntOrNull()?.coerceIn(15, 1440) ?: 60
        settings.timerBoxHours =
            etTimerHours.text.toString().toIntOrNull()?.coerceIn(1, 24) ?: 5
        settings.collectLiteBoxes = cbLite.isChecked
        settings.collectSpinnerTokens = cbSpinner.isChecked
        settings.openTimerBoxes = cbTimer.isChecked
        settings.keepScreenOn = cbKeepScreenOn.isChecked
        setupSettings()
        Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
        BotLog.add("Settings saved — pattern ${settings.pattern.displayName}")
    }

    // ---------------- run ----------------

    private fun toggleBot() {
        if (BotState.running) {
            BotForegroundService.stop(this)
            Toast.makeText(this, "Stopping bot…", Toast.LENGTH_SHORT).show()
            return
        }
        if (!isAccessibilityEnabled()) {
            Toast.makeText(this, "First enable the Accessibility Service (step 1).", Toast.LENGTH_LONG).show()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "First allow 'Draw over other apps' (step 1).", Toast.LENGTH_LONG).show()
            return
        }
        if (!isPimdInstalled()) {
            Toast.makeText(this, "PIMD is not installed on this phone.", Toast.LENGTH_LONG).show()
            return
        }
        saveSettings()
        BotForegroundService.start(this)
        Toast.makeText(this, "Bot starting — open PIMD and go to your party.", Toast.LENGTH_LONG).show()
    }

    private fun openPimd() {
        val intent = packageManager.getLaunchIntentForPackage(PIMD_PACKAGE)
        if (intent != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "PIMD is not installed on this phone.", Toast.LENGTH_LONG).show()
        }
    }

    // ---------------- refresh ----------------

    private fun refreshStatus() {
        tvBotStatus.text = "Status: ${BotState.status}" +
            if (BotState.partiesDone > 0) "  •  Parties: ${BotState.partiesDone}" else ""
        btnStartStop.text = if (BotState.running) "STOP BOT" else "START BOT"
    }

    private fun refreshLog() {
        tvLog.text = BotLog.getText()
        svLog.post { svLog.fullScroll(View.FOCUS_DOWN) }
    }

    private fun refreshAll() {
        refreshChecklist()
        refreshStatus()
        refreshLog()
    }

    companion object {
        const val PIMD_PACKAGE = "ata.squid.pimd"
    }
}
