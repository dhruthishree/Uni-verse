package com.universe.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.universe.R
import com.universe.databinding.ItemUserManagementBinding
import com.universe.models.User

class UserManagementAdapter(
    private var users: List<User>,
    private val onAction: (User, String) -> Unit
) : RecyclerView.Adapter<UserManagementAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemUserManagementBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemUserManagementBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val user = users[position]
        holder.binding.apply {
            tvUsername.text = user.username
            tvEmail.text = user.email
            tvRole.text = "Role: ${user.role.capitalize()}"
            tvStrikes.text = "Strikes: ${user.strikes}"

            if (user.isVerified) {
                tvUsername.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_verified, 0)
            } else {
                tvUsername.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0)
            }

            Glide.with(ivProfile.context)
                .load(user.profileImageUrl)
                .placeholder(R.drawable.ic_person)
                .into(ivProfile)

            btnBlock.text = if (user.isBlocked) "Unblock" else "Block"
            btnBlock.setBackgroundColor(
                ContextCompat.getColor(root.context, if (user.isBlocked) R.color.teal_700 else R.color.error)
            )

            btnBlock.setOnClickListener { onAction(user, "block") }
            btnVerify.setOnClickListener { onAction(user, "verify") }
            btnPromote.setOnClickListener { onAction(user, "promote") }
        }
    }

    override fun getItemCount() = users.size

    fun updateData(newUsers: List<User>) {
        users = newUsers
        notifyDataSetChanged()
    }
}
