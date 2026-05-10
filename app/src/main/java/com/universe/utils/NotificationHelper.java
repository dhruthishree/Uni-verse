package com.universe.utils;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * NotificationHelper — sends push notifications via OneSignal REST API.
 *
 * This runs on a background thread and posts to OneSignal's free API.
 * OneSignal then delivers the notification to the target device even
 * when the app is completely closed/killed.
 *
 * ═══════════════════════════════════════════════════════════
 * FILL IN THESE 2 VALUES after OneSignal setup:
 * ═══════════════════════════════════════════════════════════
 *   ONESIGNAL_APP_ID   → from OneSignal Dashboard → Settings → Keys & IDs
 *   REST_API_KEY       → from OneSignal Dashboard → Settings → Keys & IDs
 * ═══════════════════════════════════════════════════════════
 */
public class NotificationHelper {

    // ── REPLACE THESE WITH YOUR ONESIGNAL VALUES ─────────────
    private static final String ONESIGNAL_APP_ID = "7d716017-3dc4-490c-9004-9650d30343ff"; // e.g. "a1b2c3d4-..."
    private static final String REST_API_KEY     = "os_v2_app_pvywafz5yreqzeaeszinga2d75yj4nnr4sbeugnucki3fqtec32ilnxra3nwbzjm3ovyzueso4zmbbot6ute4yvikdoxr4ir47bgppi";      // e.g. "NjY1..."
    // ─────────────────────────────────────────────────────────

    private static final String API_URL = "https://onesignal.com/api/v1/notifications";
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    /**
     * Sends a push notification to a specific OneSignal player ID.
     *
     * @param targetPlayerId  OneSignal player ID of the recipient device
     *                        (saved to Firestore when app opens: users/{uid}/oneSignalId)
     * @param title           Notification title  e.g. "💬 ds"
     * @param message         Notification body   e.g. "hey how are you?"
     */
    public static void sendToPlayer(String targetPlayerId, String title, String message) {
        if (targetPlayerId == null || targetPlayerId.isEmpty()) return;
        if (ONESIGNAL_APP_ID.equals("YOUR_ONESIGNAL_APP_ID")) {
            Log.w("NotificationHelper", "OneSignal App ID not set — skipping notification");
            return;
        }

        executor.execute(() -> {
            try {
                JSONObject payload = new JSONObject();
                payload.put("app_id", ONESIGNAL_APP_ID);

                // Target a specific device by player ID
                JSONArray players = new JSONArray();
                players.put(targetPlayerId);
                payload.put("include_player_ids", players);

                // Notification content
                JSONObject headings = new JSONObject();
                headings.put("en", title);
                payload.put("headings", headings);

                JSONObject contents = new JSONObject();
                contents.put("en", message);
                payload.put("contents", contents);

                // Android specific
                payload.put("android_channel_id", "chat_notifications");
                payload.put("priority", 10); // high priority

                // Send HTTP POST
                URL url = new URL(API_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setUseCaches(false);
                conn.setDoOutput(true);
                conn.setDoInput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setRequestProperty("Authorization", "Basic " + REST_API_KEY);
                conn.setRequestMethod("POST");

                OutputStream os = conn.getOutputStream();
                os.write(payload.toString().getBytes("UTF-8"));
                os.close();

                int responseCode = conn.getResponseCode();
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(responseCode == 200
                                ? conn.getInputStream()
                                : conn.getErrorStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                conn.disconnect();

                Log.d("NotificationHelper", "Response " + responseCode + ": " + sb);

            } catch (Exception e) {
                Log.e("NotificationHelper", "Send failed: " + e.getMessage());
            }
        });
    }
}
