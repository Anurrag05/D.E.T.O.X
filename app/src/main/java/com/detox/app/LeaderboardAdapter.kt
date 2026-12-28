package com.detox.app

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class LeaderboardAdapter(private val userList: List<User>) :
    RecyclerView.Adapter<LeaderboardAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvRank: TextView = view.findViewById(R.id.tvRank)
        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvPoints: TextView = view.findViewById(R.id.tvPoints)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_leaderboard, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val user = userList[position]
        val rank = position + 1

        holder.tvRank.text = "#$rank"
        holder.tvName.text = user.name
        holder.tvPoints.text = "${user.points} pts"

        // --- VISUAL FLAMES: Color the Top 3 ---
        when (rank) {
            1 -> { // GOLD
                holder.tvRank.setTextColor(Color.parseColor("#FFD700"))
                holder.tvName.setTextColor(Color.parseColor("#FFD700"))
            }
            2 -> { // SILVER
                holder.tvRank.setTextColor(Color.parseColor("#C0C0C0"))
                holder.tvName.setTextColor(Color.parseColor("#C0C0C0"))
            }
            3 -> { // BRONZE
                holder.tvRank.setTextColor(Color.parseColor("#CD7F32"))
                holder.tvName.setTextColor(Color.parseColor("#CD7F32"))
            }
            else -> { // EVERYONE ELSE (Default White/Grey)
                holder.tvRank.setTextColor(Color.parseColor("#00E5FF")) // Neon Blue for rank
                holder.tvName.setTextColor(Color.WHITE)
            }
        }
    }

    override fun getItemCount() = userList.size
}