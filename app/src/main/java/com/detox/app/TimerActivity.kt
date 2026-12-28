package com.detox.app

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.detox.app.databinding.ActivityTimerBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.concurrent.TimeUnit

class TimerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTimerBinding
    private var countDownTimer: CountDownTimer? = null
    private var totalDurationMillis: Long = 0
    private var pointsToEarn: Long = 0
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTimerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("DetoxPrefs", Context.MODE_PRIVATE)
        var endTime = prefs.getLong("session_end_time", 0L)

        // 1. ARE WE STARTING FRESH, OR DID THE USER RE-OPEN THE APP?
        if (endTime == 0L || endTime < System.currentTimeMillis()) {
            // Fresh Start! Lock in the End Time.
            totalDurationMillis = intent.getLongExtra("TIME_DURATION", 0)
            if (totalDurationMillis == 0L) {
                finish()
                return
            }
            endTime = System.currentTimeMillis() + totalDurationMillis
            prefs.edit().putLong("session_end_time", endTime).apply()

            pointsToEarn = ((totalDurationMillis / 60000) * 100) / 60
            prefs.edit().putLong("session_points", pointsToEarn).apply()
            prefs.edit().putLong("session_original_duration", totalDurationMillis).apply()

            // Wake up the Bouncer
            val serviceIntent = Intent(this, AppBlockerService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        } else {
            // Re-opening a running session! Calculate remaining time.
            totalDurationMillis = endTime - System.currentTimeMillis()
            pointsToEarn = prefs.getLong("session_points", 0L)
        }

        binding.tvPointsPotential.text = "Earning: +$pointsToEarn pts"
        startCountDown(totalDurationMillis)

        // NEW: Trigger Zen Mode when the timer starts!
        setZenMode(true)

        binding.btnGiveUp.setOnClickListener {
            val userId = auth.currentUser?.uid
            if (userId != null) {
                db.collection("users").document(userId).get()
                    .addOnSuccessListener { document ->
                        val currentPoints = document.getLong("points") ?: 0L

                        if (currentPoints >= 1000) {
                            AlertDialog.Builder(this@TimerActivity)
                                .setTitle("Break Focus?")
                                .setMessage("Escaping the domain will cost you 1000 points. Are you sure?")
                                .setPositiveButton("Yes, Pay 1000 Pts") { _, _ ->
                                    db.collection("users").document(userId)
                                        .update("points", com.google.firebase.firestore.FieldValue.increment(-1000))
                                        .addOnSuccessListener {
                                            Toast.makeText(this@TimerActivity, "-1000 Pts. Domain broken.", Toast.LENGTH_SHORT).show()
                                            cleanUpAndFinish() // Completely kill session
                                        }
                                }
                                .setNegativeButton("Cancel", null)
                                .show()
                        } else {
                            Toast.makeText(this@TimerActivity, "You need 1000 Pts to exit!", Toast.LENGTH_SHORT).show()
                        }
                    }
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                Toast.makeText(this@TimerActivity, "Use the Give Up button to exit!", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun startCountDown(millisToRun: Long) {
        val prefs = getSharedPreferences("DetoxPrefs", Context.MODE_PRIVATE)
        val originalDuration = prefs.getLong("session_original_duration", millisToRun)

        countDownTimer = object : CountDownTimer(millisToRun, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val h = TimeUnit.MILLISECONDS.toHours(millisUntilFinished)
                val m = TimeUnit.MILLISECONDS.toMinutes(millisUntilFinished) % 60
                val s = TimeUnit.MILLISECONDS.toSeconds(millisUntilFinished) % 60

                val timeString = if (h > 0) {
                    String.format("%02d:%02d:%02d", h, m, s)
                } else {
                    String.format("%02d:%02d", m, s)
                }

                binding.tvTimer.text = timeString
                val progress = (millisUntilFinished.toFloat() / originalDuration.toFloat()) * 100
                binding.progressBar.progress = progress.toInt()
            }

            override fun onFinish() {
                savePointsToDatabase()
            }
        }.start()
    }

    private fun savePointsToDatabase() {
        val userId = auth.currentUser?.uid
        if (userId != null && pointsToEarn > 0) {
            val userRef = db.collection("users").document(userId)
            userRef.update("points", com.google.firebase.firestore.FieldValue.increment(pointsToEarn))

            val historyData = hashMapOf(
                "timestamp" to System.currentTimeMillis(),
                "points" to pointsToEarn.toInt(),
                "duration" to totalDurationMillis
            )

            userRef.collection("history").add(historyData)
                .addOnSuccessListener {
                    Toast.makeText(this@TimerActivity, "Session Complete! +$pointsToEarn pts", Toast.LENGTH_LONG).show()
                    cleanUpAndFinish()
                }
                .addOnFailureListener { cleanUpAndFinish() }
        } else {
            cleanUpAndFinish()
        }
    }

    private fun cleanUpAndFinish() {
        // Erase the vault and kill the bouncer
        val prefs = getSharedPreferences("DetoxPrefs", Context.MODE_PRIVATE)
        prefs.edit().remove("session_end_time").apply()
        stopService(Intent(this, AppBlockerService::class.java))

        // NEW: Restore normal notifications when timer ends or user gives up!
        setZenMode(false)

        finish()
    }

    private fun setZenMode(activate: Boolean) {
        val prefs = getSharedPreferences("DetoxPrefs", Context.MODE_PRIVATE)
        val dndEnabledInSettings = prefs.getBoolean("dnd_enabled", false)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

        if (dndEnabledInSettings && notificationManager.isNotificationPolicyAccessGranted) {
            try {
                if (activate) {
                    // 1. Save the user's original phone settings so we don't break them!
                    val currentPolicy = notificationManager.notificationPolicy
                    prefs.edit().putInt("original_dnd_effects", currentPolicy.suppressedVisualEffects).apply()

                    // 2. Apply "True Silence" - hide from status bar, notification list, and badges
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                        val strictPolicy = android.app.NotificationManager.Policy(
                            currentPolicy.priorityCategories,
                            currentPolicy.priorityCallSenders,
                            currentPolicy.priorityMessageSenders,
                            android.app.NotificationManager.Policy.SUPPRESSED_EFFECT_STATUS_BAR or
                                    android.app.NotificationManager.Policy.SUPPRESSED_EFFECT_NOTIFICATION_LIST or
                                    android.app.NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or
                                    android.app.NotificationManager.Policy.SUPPRESSED_EFFECT_BADGE
                        )
                        notificationManager.notificationPolicy = strictPolicy
                    }

                    // 3. Turn on the Mute switch
                    notificationManager.setInterruptionFilter(android.app.NotificationManager.INTERRUPTION_FILTER_ALARMS)
                    Toast.makeText(this, "🔕 True Zen: Notifications Hidden", Toast.LENGTH_SHORT).show()

                } else {
                    // 1. Turn off the Mute switch
                    notificationManager.setInterruptionFilter(android.app.NotificationManager.INTERRUPTION_FILTER_ALL)

                    // 2. Restore the user's normal visual settings
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                        val currentPolicy = notificationManager.notificationPolicy
                        val originalEffects = prefs.getInt("original_dnd_effects", currentPolicy.suppressedVisualEffects)

                        val restoredPolicy = android.app.NotificationManager.Policy(
                            currentPolicy.priorityCategories,
                            currentPolicy.priorityCallSenders,
                            currentPolicy.priorityMessageSenders,
                            originalEffects
                        )
                        notificationManager.notificationPolicy = restoredPolicy
                    }
                }
            } catch (e: SecurityException) {
                Toast.makeText(this, "OS Blocked Zen Mode: ${e.message}", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
        // NOTICE: We do NOT stop the Bouncer service here anymore!
        // It will survive the app being swiped away!
    }
}