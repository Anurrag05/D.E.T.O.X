package com.detox.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class WhitelistActivity : AppCompatActivity() {

    private lateinit var rvApps: RecyclerView
    private lateinit var btnSave: Button
    private lateinit var adapter: WhitelistAdapter
    private val installedApps = mutableListOf<AppInfo>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_whitelist)

        // Update the UI text dynamically so we don't have to change XML
        findViewById<TextView>(R.id.tvTitle).text = "Select Apps to Block"
        btnSave = findViewById(R.id.btnSaveWhitelist)
        btnSave.text = "Save Blocklist"

        rvApps = findViewById(R.id.rvApps)
        rvApps.layoutManager = LinearLayoutManager(this)

        loadInstalledApps()

        btnSave.setOnClickListener { saveBlacklist() }
    }

    private fun loadInstalledApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolvedInfos = pm.queryIntentActivities(intent, 0)

        // Fetch the user's saved BLACKLIST
        val prefs = getSharedPreferences("DetoxPrefs", Context.MODE_PRIVATE)
        val savedBlacklist = prefs.getStringSet("blacklist", setOf()) ?: setOf()

        for (resolveInfo in resolvedInfos) {
            val packageName = resolveInfo.activityInfo.packageName
            if (packageName == this.packageName) continue // Hide DETOX app

            val appName = resolveInfo.loadLabel(pm).toString()
            val icon = resolveInfo.loadIcon(pm)

            // If it's in the blacklist, the checkbox will be ticked
            val isBlocked = savedBlacklist.contains(packageName)

            installedApps.add(AppInfo(appName, packageName, icon, isBlocked))
        }

        installedApps.sortBy { it.appName.lowercase() }
        adapter = WhitelistAdapter(installedApps)
        rvApps.adapter = adapter
    }

    private fun saveBlacklist() {
        // Grab package names of all CHECKED apps
        val blockedPackages = installedApps.filter { it.isAllowed }.map { it.packageName }.toSet()

        // Save to SharedPreferences as "blacklist"
        val prefs = getSharedPreferences("DetoxPrefs", Context.MODE_PRIVATE)
        prefs.edit().putStringSet("blacklist", blockedPackages).apply()

        Toast.makeText(this, "Blocklist saved! ${blockedPackages.size} apps blocked.", Toast.LENGTH_SHORT).show()
        finish()
    }
}