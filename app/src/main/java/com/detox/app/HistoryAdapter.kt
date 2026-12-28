package com.detox.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class HistoryAdapter(private val historyList: List<HistoryItem>) :
    RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDate: TextView = view.findViewById(R.id.tvHistoryDate)
        val tvDuration: TextView = view.findViewById(R.id.tvHistoryDuration)
        val tvPoints: TextView = view.findViewById(R.id.tvHistoryPoints)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = historyList[position]

        // 1. Format Date (e.g., "Dec 27, 2025")
        val dateFormat = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
        holder.tvDate.text = dateFormat.format(Date(item.timestamp))

        // 2. Format Duration (e.g., "1 hr 30 mins")
        val minutes = TimeUnit.MILLISECONDS.toMinutes(item.duration)
        val hours = minutes / 60
        val remainingMinutes = minutes % 60

        val durationText = if (hours > 0) {
            "$hours hr $remainingMinutes mins"
        } else {
            "$remainingMinutes mins"
        }
        holder.tvDuration.text = "Focused for $durationText"

        // 3. Set Points
        holder.tvPoints.text = "+${item.points} pts"
    }

    override fun getItemCount() = historyList.size
}