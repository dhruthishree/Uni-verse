package com.universe.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.universe.databinding.ItemAuditLogBinding
import com.universe.models.AuditLog
import java.text.SimpleDateFormat
import java.util.*

class AuditLogAdapter(private val logs: List<AuditLog>) : RecyclerView.Adapter<AuditLogAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemAuditLogBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAuditLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val log = logs[position]
        val date = Date(log.timestamp)
        val format = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())

        holder.binding.apply {
            tvAction.text = "Action: ${log.action}"
            tvDetails.text = "Target: ${log.targetId}"
            tvAdminAndTime.text = "Admin: ${log.adminId} | ${format.format(date)}"
        }
    }

    override fun getItemCount() = logs.size
}
