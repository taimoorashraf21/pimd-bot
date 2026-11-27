package com.tam.pimdbot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder

/**
 * Foreground service that owns the BotEngine and the floating overlay.
 * The notification gives the user a visible STOP even if the overlay is
 * hidden behind the game.
 */
class BotForegroundService : Service() {

    private var engine: BotEngine? = null
    private var overlay: OverlayManager? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startBot()
            ACTION_STOP -> stopBot()
        }
        return START_NOT_STICKY
    }

    private fun startBot() {
        if (engine != null) return
        val notification = buildNotification("PIMD Bot running — tap STOP to end it")
        startForeground(NOTIFICATION_ID, notification)
        val settings = BotSettings(this)
        val calibration = CalibrationStore(this)
        engine = BotEngine(this, settings, calibration).also { it.start() }
        overlay = OverlayManager(this).also { it.show() }
        BotLog.add("Foreground service started")
    }

    private fun stopBot() {
        engine?.stop()
        engine = null
        overlay?.hide()
        overlay = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        engine?.stop()
        overlay?.hide()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PIMD Bot",
                NotificationManager.IMPORTANCE_LOW
            )
            channel.description = "Shows while the PIMD Bot is running"
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val stopIntent = Intent(this, BotForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val openIntent = Intent(this, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("PIMD Bot")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentIntent(openPending)
            .addAction(Notification.Action.Builder(null, "STOP", stopPending).build())
            .build()
    }

    companion object {
        const val ACTION_START = "com.tam.pimdbot.ACTION_START"
        const val ACTION_STOP = "com.tam.pimdbot.ACTION_STOP"
        const val CHANNEL_ID = "pimd_bot_channel"
        const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, BotForegroundService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, BotForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
