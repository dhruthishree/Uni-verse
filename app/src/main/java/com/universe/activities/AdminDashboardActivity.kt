package com.universe.activities

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.universe.databinding.ActivityAdminDashboardBinding

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDashboardBinding
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        loadStatistics()
        setupClickListeners()
    }

    private fun loadStatistics() {
        // Total Users
        db.collection("users").get().addOnSuccessListener { 
            binding.tvTotalUsers.text = it.size().toString()
        }

        // Total Posts
        db.collection("posts").get().addOnSuccessListener { 
            binding.tvTotalPosts.text = it.size().toString()
        }

        // Total Reports
        db.collection("reports").whereEqualTo("resolved", false).get().addOnSuccessListener { 
            binding.tvTotalReports.text = it.size().toString()
        }
    }

    private fun setupClickListeners() {
        binding.btnManageUsers.setOnClickListener {
            // Intent to UserManagementActivity (To be created)
            Toast.makeText(this, "Opening User Management...", Toast.LENGTH_SHORT).show()
        }

        binding.btnViewReports.setOnClickListener {
            // Intent to ReportManagementActivity (To be created)
            Toast.makeText(this, "Opening Reports...", Toast.LENGTH_SHORT).show()
        }

        binding.btnAuditLogs.setOnClickListener {
            // Intent to AuditLogsActivity
            Toast.makeText(this, "Opening Audit Logs...", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
