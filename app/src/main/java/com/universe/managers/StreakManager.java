package com.universe.managers;

import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Package: com.universe.managers
 *
 * STREAK LOGIC — how it works:
 *   - Call updateStreak(uid) from BOTH LoginActivity AND MainActivity.onResume()
 *   - This ensures streak updates whether user logs in fresh OR just opens the app
 *
 * Rules:
 *   Same day open  → no change (already counted today)
 *   Yesterday open → streak + 1  (consecutive!)
 *   Older / first  → reset to 1  (streak broken)
 *
 * The "only on login" bug:
 *   If you call this ONLY in LoginActivity, then opening the app on day 2
 *   without logging out+in again won't update the streak because Firebase
 *   remembers the session and skips LoginActivity entirely.
 *   Fix: also call from MainActivity.onResume().
 */
public class StreakManager {

    private static final String DATE_FORMAT = "yyyy-MM-dd";

    public static void updateStreak(String userId) {
        if (userId == null) return;
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("users").document(userId).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;

                    String lastLogin = doc.getString("lastLoginDate");
                    Long cur = doc.getLong("streak");
                    int streak = (cur != null) ? cur.intValue() : 1;

                    String today = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
                            .format(new Date());

                    if (lastLogin == null || lastLogin.isEmpty()) {
                        // Very first login ever
                        streak = 1;
                    } else if (lastLogin.equals(today)) {
                        // Already counted today — do nothing
                        return;
                    } else {
                        // Check if last login was yesterday
                        Calendar cal = Calendar.getInstance();
                        cal.add(Calendar.DAY_OF_YEAR, -1);
                        String yesterday = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
                                .format(cal.getTime());
                        // Consecutive day → increment, otherwise reset
                        streak = lastLogin.equals(yesterday) ? streak + 1 : 1;
                    }

                    Map<String, Object> update = new HashMap<>();
                    update.put("streak", streak);
                    update.put("lastLoginDate", today);
                    db.collection("users").document(userId).update(update);
                });
    }
}
