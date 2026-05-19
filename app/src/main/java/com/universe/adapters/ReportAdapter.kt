package com.universe.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.universe.databinding.ItemReportBinding
import com.universe.models.Report
import java.text.SimpleDateFormat
import java.util.*

class ReportAdapter(
    private var reports: List<Report>,
    private val onAction: (Report, String) -> Unit
) : RecyclerView.Adapter<ReportAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemReportBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemReportBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val report = reports[position]
        val date = Date(report.timestamp)
        val format = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

        holder.binding.apply {
            tvReason.text = "Reason: ${report.reason}"
            tvTarget.text = "Target: ${report.targetType} (${report.targetId})"
            tvReportedBy.text = "Reported by: ${report.reportedBy}\nAt: ${format.format(date)}"

            btnViewTarget.setOnClickListener { onAction(report, "view") }
            btnDismiss.setOnClickListener { onAction(report, "dismiss") }
            btnTakeAction.setOnClickListener { onAction(report, "action") }
        }
    }

    override fun getItemCount() = reports.size

    fun updateData(newReports: List<Report>) {
        reports = newReports
        notifyDataSetChanged()
    }
}
