package com.detox.app

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.detox.app.databinding.ActivityLeaderboardBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class LeaderboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLeaderboardBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: LeaderboardAdapter
    private val userList = ArrayList<User>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLeaderboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 1. Setup RecyclerView
        binding.rvLeaderboard.layoutManager = LinearLayoutManager(this)
        adapter = LeaderboardAdapter(userList)
        binding.rvLeaderboard.adapter = adapter

        // 2. Load Data
        loadLeaderboardData()
    }

    private fun loadLeaderboardData() {
        db = FirebaseFirestore.getInstance()

        // Get users, order by 'points' (Highest to Lowest)
        db.collection("users")
            .orderBy("points", Query.Direction.DESCENDING)
            .limit(50) // Only show top 50 to keep it fast
            .get()
            .addOnSuccessListener { documents ->
                userList.clear()
                for (document in documents) {
                    // Convert Firestore data to our User object
                    val name = document.getString("name") ?: "Unknown Sorcerer"
                    val points = document.getLong("points") ?: 0

                    userList.add(User(name, points))
                }
                adapter.notifyDataSetChanged()

                binding.rvLeaderboard.scheduleLayoutAnimation()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load rankings", Toast.LENGTH_SHORT).show()
            }
    }
}