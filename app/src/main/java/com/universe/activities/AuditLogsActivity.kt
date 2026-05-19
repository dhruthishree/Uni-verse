package com.universe.activities

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.universe.adapters.AuditLogAdapter
import com.universe.databinding.ActivityAuditLogsBinding
import com.universe.models.AuditLog

class AuditLogsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuditLogsBinding
    private val db = FirebaseFirestore.getInstance()
    private lateinit var adapter: AuditLogAdapter
    private var logList = mutableListOf<AuditLog>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuditLogsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupRecyclerView()
        loadLogs()
    }

    private fun setupRecyclerView() {
        adapter = AuditLogAdapter(logList)
        binding.rvLogs.layoutManager = LinearLayoutManager(this)
        binding.rvLogs.adapter = adapter
    }

    private fun loadLogs() {
        binding.progressBar.visibility = View.VISIBLE
        db.collection("admin_logs")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                logList.clear()
                for (doc in documents) {
                    val log = doc.toObject(AuditLog::class.java)
                    logList.add(log)
                }
                adapter.notifyDataSetChanged()
                binding.progressBar.visibility = View.GONE
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Error loading logs", Toast.LENGTH_SHORT).show()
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
