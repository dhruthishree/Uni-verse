package com.universe.activities

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.universe.adapters.ReportAdapter
import com.universe.databinding.ActivityReportManagementBinding
import com.universe.models.Report
import com.universe.utils.ModerationUtils

class ReportManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReportManagementBinding
    private val db = FirebaseFirestore.getInstance()
    private val mAuth = FirebaseAuth.getInstance()
    private lateinit var adapter: ReportAdapter
    private var reportList = mutableListOf<Report>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReportManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupRecyclerView()
        loadReports()
    }

    private fun setupRecyclerView() {
        adapter = ReportAdapter(reportList) { report, action ->
            when (action) {
                "view" -> viewReportTarget(report)
                "dismiss" -> dismissReport(report)
                "action" -> takeModerationAction(report)
            }
        }
        binding.rvReports.layoutManager = LinearLayoutManager(this)
        binding.rvReports.adapter = adapter
    }

    private fun loadReports() {
        binding.progressBar.visibility = View.VISIBLE
        db.collection("reports")
            .whereEqualTo("resolved", false)
            .get()
            .addOnSuccessListener { documents ->
                reportList.clear()
                for (doc in documents) {
                    val report = doc.toObject(Report::class.java)
                    reportList.add(report)
                }
                adapter.updateData(reportList)
                binding.progressBar.visibility = View.GONE
                binding.tvNoReports.visibility = if (reportList.isEmpty()) View.VISIBLE else View.GONE
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Error loading reports", Toast.LENGTH_SHORT).show()
            }
    }

    private fun viewReportTarget(report: Report) {
        // Logic to open the post or user profile based on targetType
        Toast.makeText(this, "Opening ${report.targetType} detail...", Toast.LENGTH_SHORT).show()
    }

    private fun dismissReport(report: Report) {
        db.collection("reports").document(report.reportId)
            .update("resolved", true, "resolvedBy", mAuth.uid)
            .addOnSuccessListener {
                reportList.remove(report)
                adapter.notifyDataSetChanged()
                binding.tvNoReports.visibility = if (reportList.isEmpty()) View.VISIBLE else View.GONE
                Toast.makeText(this, "Report dismissed", Toast.LENGTH_SHORT).show()
            }
    }

    private fun takeModerationAction(report: Report) {
        val options = arrayOf("Delete Content", "Issue Warning", "Block User")
        MaterialAlertDialogBuilder(this)
            .setTitle("Moderation Action")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> deleteContent(report)
                    1 -> issueWarning(report)
                    2 -> blockUserFromReport(report)
                }
            }
            .show()
    }

    private fun deleteContent(report: Report) {
        val collection = if (report.targetType == "post") "posts" else "comments"
        db.collection(collection).document(report.targetId).delete()
            .addOnSuccessListener {
                dismissReport(report)
                ModerationUtils.logAdminAction(mAuth.uid!!, "Deleted ${report.targetType}", report.targetId)
                Toast.makeText(this, "Content deleted and report resolved", Toast.LENGTH_SHORT).show()
            }
    }

    private fun issueWarning(report: Report) {
        // Find the owner of the content and increase strikes
        db.collection(if (report.targetType == "post") "posts" else "comments")
            .document(report.targetId).get().addOnSuccessListener { doc ->
                val userId = doc.getString("userId")
                if (userId != null) {
                    db.collection("users").document(userId).get().addOnSuccessListener { userDoc ->
                        val currentStrikes = userDoc.getLong("strikes") ?: 0
                        db.collection("users").document(userId).update("strikes", currentStrikes + 1)
                            .addOnSuccessListener {
                                dismissReport(report)
                                ModerationUtils.logAdminAction(mAuth.uid!!, "Issued warning", userId)
                                Toast.makeText(this, "Warning issued to user", Toast.LENGTH_SHORT).show()
                            }
                    }
                }
            }
    }

    private fun blockUserFromReport(report: Report) {
        // Logic similar to issueWarning but sets isBlocked to true
        db.collection(if (report.targetType == "post") "posts" else "comments")
            .document(report.targetId).get().addOnSuccessListener { doc ->
                val userId = doc.getString("userId")
                if (userId != null) {
                    db.collection("users").document(userId).update("isBlocked", true)
                        .addOnSuccessListener {
                            dismissReport(report)
                            ModerationUtils.logAdminAction(mAuth.uid!!, "Blocked user", userId)
                            Toast.makeText(this, "User blocked", Toast.LENGTH_SHORT).show()
                        }
                }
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
