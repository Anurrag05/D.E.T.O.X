package com.detox.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class AppBlockerService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var usageStatsManager: UsageStatsManager
    private var blockedApps = setOf<String>()
    private var sessionEndTime: Long = 0L // THE TIME VAULT

    private val checkAppsRunnable = object : Runnable {
        override fun run() {
            try {
                // 1. Check if the focus session is officially over
                if (System.currentTimeMillis() >= sessionEndTime && sessionEndTime != 0L) {
                    stopSelf() // The Bouncer shuts itself down!
                    return
                }

                // 2. Otherwise, keep guarding
                checkForegroundApp()
            } catch (e: Exception) { }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val prefs = getSharedPreferences("DetoxPrefs", Context.MODE_PRIVATE)
        blockedApps = prefs.getStringSet("blacklist", setOf()) ?: setOf()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()

        // Load the vault time when the service wakes up
        val prefs = getSharedPreferences("DetoxPrefs", Context.MODE_PRIVATE)
        sessionEndTime = prefs.getLong("session_end_time", 0L)

        val notification: Notification = NotificationCompat.Builder(this, "DETOX_CHANNEL")
            .setContentTitle("Detox Domain Active")
            .setContentText("Guarding your focus...")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .build()

        startForeground(1, notification)
        handler.post(checkAppsRunnable)

        return START_STICKY
    }

    private fun checkForegroundApp() {
        val endTime = System.currentTimeMillis()
        val beginTime = endTime - 10000
        val usageEvents = usageStatsManager.queryEvents(beginTime, endTime)
        val event = UsageEvents.Event()
        var topPackage = ""

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                topPackage = event.packageName
            }
        }

        if (topPackage.isNotEmpty() && blockedApps.contains(topPackage)) {
            val blockIntent = Intent(this, BlockActivity::class.java)
            blockIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(blockIntent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(checkAppsRunnable)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("DETOX_CHANNEL", "Detox Service", NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }
}