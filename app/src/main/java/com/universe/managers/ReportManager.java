package com.universe.managers;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * NEW UTILITY — Submits post reports to the "reports" Firestore collection.
 *
 * Firebase collection created: "reports"
 * Each document contains:
 *   postId     (String) — the reported post
 *   reportedBy (String) — UID of the reporter
 *   reason     (String) — e.g. "spam", "inappropriate"
 *   timestamp  (long)   — epoch millis
 *   status     (String) — "pending" (for admin review)
 *
 * Usage:
 *   ReportManager.reportPost(postId, "spam", success -> { ... });
 *
 * Show a dialog example (in PostDetailActivity):
 *   new AlertDialog.Builder(this)
 *       .setTitle("Report Post")
 *       .setItems(new String[]{"Spam","Inappropriate","Harassment","Other"},
 *           (d, which) -> {
 *               String[] reasons = {"spam","inappropriate","harassment","other"};
 *               ReportManager.reportPost(post.getPostId(), reasons[which], ok ->
 *                   Toast.makeText(this, ok ? "Reported" : "Failed", Toast.LENGTH_SHORT).show());
 *           })
 *       .setNegativeButton("Cancel", null).show();
 */
public class ReportManager {

    public interface Callback {
        void onDone(boolean success);
    }

    public static void reportPost(String postId, String reason, Callback callback) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) { callback.onDone(false); return; }

        Map<String, Object> report = new HashMap<>();
        report.put("postId", postId);
        report.put("reportedBy", uid);
        report.put("reason", reason);
        report.put("timestamp", System.currentTimeMillis());
        report.put("status", "pending");

        FirebaseFirestore.getInstance()
                .collection("reports")
                .add(report)
                .addOnSuccessListener(ref -> callback.onDone(true))
                .addOnFailureListener(e -> callback.onDone(false));
    }
}
