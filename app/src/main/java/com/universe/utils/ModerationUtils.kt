package com.universe.utils

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

object ModerationUtils {
    private val BANNED_WORDS = listOf("badword1", "badword2", "spam", "scam") // Add more as needed

    fun containsBannedWords(text: String): Boolean {
        val lowerText = text.lowercase(Locale.ROOT)
        return BANNED_WORDS.any { lowerText.contains(it) }
    }

    fun showStrikeWarning(context: Context, strikes: Int, onConfirm: () -> Unit) {
        val message = when (strikes) {
            1 -> "This is your first violation. Please follow community guidelines."
            2 -> "This is your second violation. One more will result in a permanent block."
            3 -> "Account has been blocked due to multiple violations."
            else -> "Violation detected."
        }
        MaterialAlertDialogBuilder(context)
            .setTitle("Community Guideline Violation")
            .setMessage(message)
            .setPositiveButton("OK") { _, _ -> onConfirm() }
            .show()
    }

    fun logAdminAction(adminId: String, action: String, targetId: String) {
        val db = FirebaseFirestore.getInstance()
        val log = hashMapOf(
            "adminId" to adminId,
            "action" to action,
            "targetId" to targetId,
            "timestamp" to System.currentTimeMillis()
        )
        db.collection("admin_logs").add(log)
    }
}
