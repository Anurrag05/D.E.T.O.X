package com.detox.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class BlockActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_block)

        val btnReturn = findViewById<Button>(R.id.btnReturnToTimer)
        btnReturn.setOnClickListener {
            // THE FIX: Route safely back to the existing TimerActivity
            val intent = Intent(this, TimerActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
        }
    }

    override fun onBackPressed() {
        // Do nothing. The trap cannot be escaped via the back button.
    }
}