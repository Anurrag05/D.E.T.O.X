package com.detox.app

import android.app.AlertDialog
import android.app.ProgressDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class StoreActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_store)

        // Notice we changed these to open the Confirmation Dialog first!
        findViewById<Button>(R.id.btnTier1).setOnClickListener { showPurchaseDialog(100, "₹60") }
        findViewById<Button>(R.id.btnTier2).setOnClickListener { showPurchaseDialog(350, "₹200") }
        findViewById<Button>(R.id.btnTier3).setOnClickListener { showPurchaseDialog(800, "₹380") }
        findViewById<Button>(R.id.btnTier4).setOnClickListener { showPurchaseDialog(1500, "₹650") }
    }

    // NEW: The Safety Check Dialog
    private fun showPurchaseDialog(pointsToAdd: Long, price: String) {
        AlertDialog.Builder(this)
            .setTitle("Confirm Purchase")
            .setMessage("Are you sure you want to securely purchase $pointsToAdd Points for $price?")
            .setPositiveButton("PAY $price") { _, _ ->
                processMockPayment(pointsToAdd, price)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun processMockPayment(pointsToAdd: Long, price: String) {
        val progressDialog = ProgressDialog(this)
        progressDialog.setMessage("Processing payment of $price via secure gateway...")
        progressDialog.setCancelable(false)
        progressDialog.show()

        // Wait 1.5 seconds to simulate bank processing
        Handler(Looper.getMainLooper()).postDelayed({
            addPointsToFirebase(pointsToAdd, progressDialog)
        }, 1500)
    }

    private fun addPointsToFirebase(pointsToAdd: Long, dialog: ProgressDialog) {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            db.collection("users").document(userId)
                .update("points", com.google.firebase.firestore.FieldValue.increment(pointsToAdd))
                .addOnSuccessListener {
                    dialog.dismiss()
                    Toast.makeText(this, "Payment Successful! +$pointsToAdd Points", Toast.LENGTH_LONG).show()
                    finish()
                }
                .addOnFailureListener {
                    dialog.dismiss()
                    Toast.makeText(this, "Transaction failed. Try again.", Toast.LENGTH_SHORT).show()
                }
        } else {
            dialog.dismiss()
            Toast.makeText(this, "Authentication error.", Toast.LENGTH_SHORT).show()
        }
    }
}