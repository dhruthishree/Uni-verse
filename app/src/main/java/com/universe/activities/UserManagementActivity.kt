package com.universe.activities

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import com.universe.adapters.UserManagementAdapter
import com.universe.databinding.ActivityUserManagementBinding
import com.universe.models.User
import com.universe.utils.ModerationUtils

class UserManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUserManagementBinding
    private val db = FirebaseFirestore.getInstance()
    private lateinit var adapter: UserManagementAdapter
    private var userList = mutableListOf<User>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupRecyclerView()
        loadUsers()
        setupSearch()
    }

    private fun setupRecyclerView() {
        adapter = UserManagementAdapter(userList) { user, action ->
            when (action) {
                "block" -> handleBlockUser(user)
                "verify" -> handleVerifyUser(user)
                "promote" -> handlePromoteUser(user)
            }
        }
        binding.rvUsers.layoutManager = LinearLayoutManager(this)
        binding.rvUsers.adapter = adapter
    }

    private fun loadUsers() {
        binding.progressBar.visibility = View.VISIBLE
        db.collection("users").get().addOnSuccessListener { documents ->
            userList.clear()
            for (doc in documents) {
                val user = doc.toObject(User::class.java)
                userList.add(user)
            }
            adapter.updateData(userList)
            binding.progressBar.visibility = View.GONE
        }.addOnFailureListener {
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this, "Failed to load users", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val query = s.toString().lowercase()
                val filtered = userList.filter { 
                    it.username.lowercase().contains(query) || it.email.lowercase().contains(query)
                }
                adapter.updateData(filtered)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun handleBlockUser(user: User) {
        val newState = !user.isBlocked
        db.collection("users").document(user.userId).update("isBlocked", newState)
            .addOnSuccessListener {
                user.isBlocked = newState
                adapter.notifyDataSetChanged()
                val action = if (newState) "Blocked" else "Unblocked"
                Toast.makeText(this, "User $action", Toast.LENGTH_SHORT).show()
                ModerationUtils.logAdminAction("admin_id", "$action user", user.userId)
            }
    }

    private fun handleVerifyUser(user: User) {
        val newState = !user.isVerified
        db.collection("users").document(user.userId).update("isVerified", newState)
            .addOnSuccessListener {
                user.isVerified = newState
                adapter.notifyDataSetChanged()
                val action = if (newState) "Verified" else "Unverified"
                Toast.makeText(this, "User $action", Toast.LENGTH_SHORT).show()
                ModerationUtils.logAdminAction("admin_id", "$action user", user.userId)
            }
    }

    private fun handlePromoteUser(user: User) {
        val newRole = if (user.role == "student") "moderator" else if (user.role == "moderator") "admin" else "student"
        db.collection("users").document(user.userId).update("role", newRole)
            .addOnSuccessListener {
                user.role = newRole
                adapter.notifyDataSetChanged()
                Toast.makeText(this, "User promoted to $newRole", Toast.LENGTH_SHORT).show()
                ModerationUtils.logAdminAction("admin_id", "Promoted user to $newRole", user.userId)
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
