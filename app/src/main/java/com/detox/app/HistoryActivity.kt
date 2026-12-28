package com.detox.app

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.detox.app.databinding.ActivityHistoryBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private val historyList = ArrayList<HistoryItem>()
    private lateinit var adapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup List
        binding.rvHistory.layoutManager = LinearLayoutManager(this)
        adapter = HistoryAdapter(historyList)
        binding.rvHistory.adapter = adapter

        loadHistory()
    }

    private fun loadHistory() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = FirebaseFirestore.getInstance()

        // Go into your specific "history" folder
        db.collection("users").document(userId).collection("history")
            .orderBy("timestamp", Query.Direction.DESCENDING) // Newest first
            .get()
            .addOnSuccessListener { documents ->
                historyList.clear()
                for (doc in documents) {
                    val timestamp = doc.getLong("timestamp") ?: 0
                    val points = doc.getLong("points")?.toInt() ?: 0
                    val duration = doc.getLong("duration") ?: 0

                    historyList.add(HistoryItem(timestamp, points, duration))
                }
                adapter.notifyDataSetChanged()

                binding.rvHistory.scheduleLayoutAnimation()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load history", Toast.LENGTH_SHORT).show()
            }
    }
}