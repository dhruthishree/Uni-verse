package com.universe.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.universe.R;
import com.universe.activities.ChatActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ChatNotificationManager — background listener for incoming messages.
 *
 * HOW IT WORKS (no FCM, no backend, no cost):
 *
 *   1. Called from MainActivity.onResume()
 *   2. Fetches all chat rooms where currentUser is a participant
 *   3. For EACH chat room, attaches a Firestore snapshot listener
 *   4. Records the timestamp when the listener was attached (sessionStart)
 *   5. When a NEW message arrives (timestamp > sessionStart) from the OTHER person:
 *      → Shows a local system notification
 *      → Tapping it opens ChatActivity with that person
 *
 * WHY PREVIOUS VERSION FAILED:
 *   - The listener was inside ChatActivity, so it only ran while you were
 *     actively looking at that one chat. If you went to the Home tab,
 *     ChatActivity was paused/destroyed and no listener was active.
 *   - isActivityVisible check was backwards — notifications were blocked
 *     exactly when you needed them (when not in the chat).
 *
 * CALL:
 *   ChatNotificationManager.start(context)  → in MainActivity.onResume()
 *   ChatNotificationManager.stop()          → in MainActivity.onDestroy()
 */
public class ChatNotificationManager {

    private static final String CHANNEL_ID = "chat_notifications";
    private static Context appContext;

    // Map of chatRoomId → ListenerRegistration so we can clean them up
    private static final Map<String, ListenerRegistration> listeners = new HashMap<>();

    // The time we started listening — only notify for messages AFTER this
    private static long sessionStart;

    // Track which chat is currently open (set by ChatActivity)
    // Notifications suppressed for the currently open chat
    private static String activeChatRoomId = null;

    public static void setActiveChatRoom(String chatRoomId) {
        activeChatRoomId = chatRoomId;
    }

    public static void clearActiveChatRoom() {
        activeChatRoomId = null;
    }

    /**
     * Start listening to all chat rooms for this user.
     * Call from MainActivity.onResume().
     */
    public static void start(Context context) {
        appContext = context.getApplicationContext();
        sessionStart = System.currentTimeMillis();
        createNotificationChannel();

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        // Fetch all chats where this user is a participant
        FirebaseFirestore.getInstance()
                .collection("chats")
                .whereArrayContains("participants", uid)
                .get()
                .addOnSuccessListener(snap -> {
                    for (QueryDocumentSnapshot chatDoc : snap) {
                        String chatRoomId = chatDoc.getId();
                        attachMessageListener(uid, chatRoomId, chatDoc);
                    }
                });
    }

    private static void attachMessageListener(String myUid, String chatRoomId,
                                               QueryDocumentSnapshot chatDoc) {
        // Avoid duplicate listeners
        if (listeners.containsKey(chatRoomId)) return;

        // Get the other person's ID from participants
        List<String> participants = (List<String>) chatDoc.get("participants");
        String otherUid = "";
        if (participants != null) {
            for (String p : participants) {
                if (!p.equals(myUid)) { otherUid = p; break; }
            }
        }
        final String finalOtherUid = otherUid;

        // Listen to messages in this chat room
        ListenerRegistration reg = FirebaseFirestore.getInstance()
                .collection("chats")
                .document(chatRoomId)
                .collection("messages")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) return;

                    for (DocumentChange change : snapshots.getDocumentChanges()) {
                        if (change.getType() != DocumentChange.Type.ADDED) continue;

                        String senderId = change.getDocument().getString("senderId");
                        String text     = change.getDocument().getString("text");
                        Long   ts       = change.getDocument().getLong("timestamp");

                        // Only notify if:
                        // 1. Message is from the OTHER person (not self)
                        // 2. Message was sent AFTER we started listening (not old history)
                        // 3. This chat is NOT the one currently open on screen
                        boolean fromOther    = finalOtherUid.equals(senderId);
                        boolean isNewMessage = ts != null && ts > sessionStart;
                        boolean notInChat    = !chatRoomId.equals(activeChatRoomId);

                        if (fromOther && isNewMessage && notInChat) {
                            // Fetch the sender's username for the notification title
                            FirebaseFirestore.getInstance()
                                    .collection("users")
                                    .document(finalOtherUid)
                                    .get()
                                    .addOnSuccessListener(userDoc -> {
                                        String senderName = userDoc.getString("username");
                                        if (senderName == null) senderName = "Someone";
                                        showNotification(chatRoomId, finalOtherUid,
                                                senderName, text != null ? text : "📷 Image");
                                    });
                        }
                    }
                });

        listeners.put(chatRoomId, reg);
    }

    private static void showNotification(String chatRoomId, String otherUid,
                                          String senderName, String message) {
        if (appContext == null) return;

        NotificationManager mgr = (NotificationManager)
                appContext.getSystemService(Context.NOTIFICATION_SERVICE);

        // Tap → open ChatActivity for that person
        Intent intent = new Intent(appContext, ChatActivity.class);
        intent.putExtra("receiverId",   otherUid);
        intent.putExtra("receiverName", senderName);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pi = PendingIntent.getActivity(
                appContext,
                chatRoomId.hashCode(), // unique per chat room
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(appContext, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_chat)
                        .setContentTitle("💬 " + senderName)
                        .setContentText(message)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setDefaults(NotificationCompat.DEFAULT_ALL) // sound + vibrate
                        .setContentIntent(pi);

        // Use chatRoomId hashcode as notification ID so each chat has its own notification
        mgr.notify(chatRoomId.hashCode(), builder.build());
    }

    /**
     * Remove all listeners. Call from MainActivity.onDestroy().
     */
    public static void stop() {
        for (ListenerRegistration reg : listeners.values()) {
            reg.remove();
        }
        listeners.clear();
        activeChatRoomId = null;
    }

    private static void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Chat Messages", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Notifications for new chat messages");
            ch.enableVibration(true);
            ch.enableLights(true);
            NotificationManager mgr = (NotificationManager)
                    appContext.getSystemService(Context.NOTIFICATION_SERVICE);
            mgr.createNotificationChannel(ch);
        }
    }
}
