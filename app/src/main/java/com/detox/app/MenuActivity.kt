package com.detox.app

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class MenuActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu)

        // The IDs now perfectly match your custom XML!
        val btnHistory = findViewById<TextView>(R.id.btnMenuHistory)
        val btnProfile = findViewById<TextView>(R.id.btnMenuProfile)
        val btnLogout = findViewById<TextView>(R.id.btnMenuLogout)
        val switchDnd = findViewById<Switch>(R.id.switchDnd)

        // 1. Focus History
        btnHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        // 2. Edit Profile
        btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileSettingsActivity::class.java))
        }

        // 3. Zen Mode Logic
        val prefs = getSharedPreferences("DetoxPrefs", Context.MODE_PRIVATE)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Set initial state based on saved preference and actual OS permission
        switchDnd.isChecked = prefs.getBoolean("dnd_enabled", false) && notificationManager.isNotificationPolicyAccessGranted

        switchDnd.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (!notificationManager.isNotificationPolicyAccessGranted) {
                    Toast.makeText(this, "Please grant Do Not Disturb access to enable Zen Mode.", Toast.LENGTH_LONG).show()
                    val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    startActivity(intent)

                    switchDnd.isChecked = false
                } else {
                    prefs.edit().putBoolean("dnd_enabled", true).apply()
                    Toast.makeText(this, "Zen Mode enabled for focus sessions.", Toast.LENGTH_SHORT).show()
                }
            } else {
                prefs.edit().putBoolean("dnd_enabled", false).apply()
            }
        }

        // 4. Logout Logic
        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}