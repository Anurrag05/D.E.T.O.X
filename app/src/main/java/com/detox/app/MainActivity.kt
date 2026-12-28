package com.detox.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import android.provider.Settings
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.detox.app.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        saveUserNameToDatabase()
        setupUserGreeting()

        // --- NEW: RE-ENTRY PROTOCOL ---
        // If a session is already running in the background, jump straight to the Timer!
        val prefs = getSharedPreferences("DetoxPrefs", Context.MODE_PRIVATE)
        if (prefs.getLong("session_end_time", 0L) > System.currentTimeMillis()) {
            startActivity(Intent(this, TimerActivity::class.java))
        }

        // --- BUTTON LISTENERS ---

        // 1. Profile / Settings
        binding.ivProfile.setOnClickListener {
            startActivity(Intent(this, MenuActivity::class.java))
        }

        // 2. Leaderboard
        binding.btnLeaderboard.setOnClickListener {
            startActivity(Intent(this, LeaderboardActivity::class.java))
        }

        // 3. The Unified Start Session Button
        binding.btnStartSession.setOnClickListener {
            showTimeSelectorDialog()
        }

        // 4. The Whitelist (App Selector) Button
        binding.btnWhitelist.setOnClickListener {
            startActivity(Intent(this, WhitelistActivity::class.java))
        }

        // Check permissions quietly in the background
        checkAndRequestPermissions()
    }

    // --- THE NEW TIME SELECTOR POP-UP ---
    private fun showTimeSelectorDialog() {
        val options = arrayOf("1 Hour", "2 Hours", "Custom Time")

        AlertDialog.Builder(this)
            .setTitle("Select Focus Duration")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> startTimer(3600000L) // 1 Hour
                    1 -> startTimer(7200000L) // 2 Hours
                    2 -> showCustomKeypad()   // Opens your Keypad!
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun checkAndRequestPermissions() {
        if (!hasUsageStatsPermission()) {
            Toast.makeText(this, "Please grant Usage Access to enable the App Locker", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Please allow DETOX to Display Over Other Apps", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
            return
        }
        // No auto-jump anymore. Just quietly verifies permissions.
    }

    private fun hasUsageStatsPermission(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    // --- HELPER FUNCTIONS ---
    private fun showCustomKeypad() {
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_custom_keypad, null)
        dialog.setContentView(view)

        val tvDisplay = view.findViewById<TextView>(R.id.tvTimeDisplay)
        val btnStart = view.findViewById<Button>(R.id.btnStartCustom)
        val btnDelete = view.findViewById<Button>(R.id.btnDelete)

        var inputString = ""

        fun updateDisplay() {
            val padded = inputString.padStart(6, '0')
            val hh = padded.substring(0, 2)
            val mm = padded.substring(2, 4)
            val ss = padded.substring(4, 6)
            tvDisplay.text = "${hh}h ${mm}m ${ss}s"
        }

        val listener = { v: android.view.View ->
            if (inputString.length < 6) {
                val button = v as Button
                inputString += button.text
                updateDisplay()
            }
        }

        val buttonIds = listOf(
            R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
            R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9, R.id.btn00
        )
        for (id in buttonIds) {
            view.findViewById<Button>(id).setOnClickListener(listener)
        }

        btnDelete.setOnClickListener {
            if (inputString.isNotEmpty()) {
                inputString = inputString.dropLast(1)
                updateDisplay()
            }
        }

        btnStart.setOnClickListener {
            if (inputString.isNotEmpty()) {
                val padded = inputString.padStart(6, '0')
                val hours = padded.substring(0, 2).toLong()
                val minutes = padded.substring(2, 4).toLong()
                val seconds = padded.substring(4, 6).toLong()

                val totalMillis = (hours * 3600000L) + (minutes * 60000L) + (seconds * 1000L)

                if (totalMillis >= 60000) {
                    startTimer(totalMillis)
                    dialog.dismiss()
                } else {
                    Toast.makeText(this, "Minimum detox time is 1 minute.", Toast.LENGTH_SHORT).show()
                }
            }
        }
        dialog.show()

        binding.btnStore.setOnClickListener {
            startActivity(Intent(this, StoreActivity::class.java))
        }
    }

    private fun setupUserGreeting() {
        val user = auth.currentUser
        if (user != null) {
            val name = if (!user.displayName.isNullOrEmpty()) {
                user.displayName
            } else {
                user.email?.split("@")?.get(0) ?: "User"
            }
            binding.tvUserName.text = "Hello,\n$name"
        }
    }

    override fun onResume() {
        super.onResume()
        loadUserPoints()
    }

    private fun loadUserPoints() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            db.collection("users").document(userId)
                .get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        val points = document.getLong("points") ?: 0
                        binding.tvTotalPoints.text = points.toString()
                    }
                }
                .addOnFailureListener {
                    binding.tvTotalPoints.text = "-"
                }
        }
    }

    private fun startTimer(durationInMillis: Long) {
        val minutes = durationInMillis / 60000

        AlertDialog.Builder(this)
            .setTitle("Commit to Focus?")
            .setMessage("You are about to start a $minutes minute session.\n\nOnce started, leaving the app or quitting will result in a lost session.\n\nAre you ready to lock in?")
            .setPositiveButton("I'M READY") { _, _ ->
                navigateToTimer(durationInMillis)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun navigateToTimer(durationInMillis: Long) {
        val intent = Intent(this, TimerActivity::class.java)
        intent.putExtra("TIME_DURATION", durationInMillis)
        startActivity(intent)
    }

    private fun saveUserNameToDatabase() {
        val user = auth.currentUser
        if (user != null) {
            var currentName = user.displayName
            if (currentName.isNullOrBlank()) {
                currentName = user.email?.split("@")?.get(0) ?: "User"
            }

            val data = hashMapOf("name" to currentName)
            db.collection("users").document(user.uid)
                .set(data, SetOptions.merge())
        }
    }
}