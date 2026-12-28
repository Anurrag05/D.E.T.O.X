package com.detox.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class AppInfo(
    val appName: String,
    val packageName: String,
    val icon: android.graphics.drawable.Drawable,
    var isAllowed: Boolean = false
)

class WhitelistAdapter(private val appList: List<AppInfo>) : RecyclerView.Adapter<WhitelistAdapter.AppViewHolder>() {

    class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView = view.findViewById(R.id.ivAppIcon)
        val tvName: TextView = view.findViewById(R.id.tvAppName)
        val cbAllow: CheckBox = view.findViewById(R.id.cbAllow)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val app = appList[position]
        holder.tvName.text = app.appName
        holder.ivIcon.setImageDrawable(app.icon)

        // Clear listener to avoid recycling glitches
        holder.cbAllow.setOnCheckedChangeListener(null)

        // Set the checkbox state based on saved data
        holder.cbAllow.isChecked = app.isAllowed

        // Listen for the user checking/unchecking the box
        // No more grey text or transparency changes here!
        holder.cbAllow.setOnCheckedChangeListener { _, isChecked ->
            app.isAllowed = isChecked
        }
    }

    override fun getItemCount(): Int = appList.size
}