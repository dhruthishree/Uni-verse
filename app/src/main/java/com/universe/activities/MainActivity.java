package com.universe.activities;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.onesignal.OneSignal;
import com.universe.R;
import com.universe.fragments.ChatListFragment;
import com.universe.fragments.DiscussionFragment;
import com.universe.fragments.HomeFragment;
import com.universe.fragments.MapsFragment;
import com.universe.fragments.ProfileFragment;
import com.universe.managers.StreakManager;
import com.universe.utils.ChatNotificationManager;

/**
 * MainActivity — adds OneSignal init + saves player ID to Firestore.
 *
 * ORIGINAL: bottom nav, fragment switching — unchanged.
 * ADDED:
 *   1. OneSignal.initWithContext() — initializes SDK
 *   2. Saves OneSignal Player ID to Firestore users/{uid}/oneSignalId
 *      so other users can send notifications to this device
 *   3. StreakManager + ChatNotificationManager (from previous version)
 */
public class MainActivity extends AppCompatActivity {

    private static final String POST_CHANNEL_ID = "new_post_channel";
    private static final String TAG = "MainActivity";

    private ListenerRegistration postListener;
    private long appOpenTime;
    private boolean isFirstLoad = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        appOpenTime = System.currentTimeMillis();
        createPostNotificationChannel();

        // ── OneSignal init (ADD THIS) ─────────────────────────────────────────
        // Replace "YOUR_ONESIGNAL_APP_ID" with your actual App ID from OneSignal dashboard
        // This is the SAME ID you put in app/build.gradle manifestPlaceholders
        OneSignal.initWithContext(this,
                "7d716017-3dc4-490c-9004-9650d30343ff");


        // Save this device's OneSignal Player ID to Firestore
        // Other users fetch this ID to send notifications to this device
        savePlayerIdToFirestore();
        // ─────────────────────────────────────────────────────────────────────

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
        }

        // ORIGINAL: bottom nav switching (unchanged)
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();
            if      (id == R.id.nav_home)       selectedFragment = new HomeFragment();
            else if (id == R.id.nav_discussion) selectedFragment = new DiscussionFragment();
            else if (id == R.id.nav_maps)       selectedFragment = new MapsFragment();
            else if (id == R.id.nav_chat)       selectedFragment = new ChatListFragment();
            else if (id == R.id.nav_profile)    selectedFragment = new ProfileFragment();
            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment).commit();
            }
            return true;
        });

        startNewPostListener();
    }

    @Override
    protected void onResume() {
        super.onResume();
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) {
            StreakManager.updateStreak(uid);
            ChatNotificationManager.start(this);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (postListener != null) postListener.remove();
        ChatNotificationManager.stop();
    }

    /**
     * Saves this device's OneSignal Player ID into Firestore.
     * When someone messages this user, their ChatActivity reads this ID
     * and calls NotificationHelper.sendToPlayer() to push a notification.
     */
    private void savePlayerIdToFirestore() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        // OneSignal Player ID (device token — unique per install)
        String playerId = OneSignal.getUser().getPushSubscription().getId();

        if (playerId != null && !playerId.isEmpty()) {
            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(uid)
                    .update("oneSignalId", playerId)
                    .addOnSuccessListener(a -> Log.d(TAG, "Player ID saved: " + playerId))
                    .addOnFailureListener(e -> Log.e(TAG, "Failed to save player ID: " + e.getMessage()));
        } else {
            // Player ID might not be ready immediately — retry after 3 seconds
            new android.os.Handler().postDelayed(this::savePlayerIdToFirestore, 3000);
        }
    }

    // ── New post notification (unchanged from previous version) ───────────────
    private void startNewPostListener() {
        String currentUid = FirebaseAuth.getInstance().getUid();
        postListener = FirebaseFirestore.getInstance()
                .collection("posts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(1)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) return;
                    if (isFirstLoad) { isFirstLoad = false; return; }
                    for (com.google.firebase.firestore.DocumentChange change : snapshots.getDocumentChanges()) {
                        if (change.getType() == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                            String postUserId = change.getDocument().getString("userId");
                            String postTitle  = change.getDocument().getString("title");
                            String poster     = change.getDocument().getString("username");
                            Long   timestamp  = change.getDocument().getLong("timestamp");
                            boolean isNew       = timestamp != null && timestamp > appOpenTime;
                            boolean isOtherUser = postUserId != null && !postUserId.equals(currentUid);
                            if (isNew && isOtherUser) {
                                String title = (poster != null ? poster : "Someone") + " posted something new!";
                                String body  = postTitle != null ? postTitle : "Tap to see it";
                                showPostNotification(title, body);
                            }
                        }
                    }
                });
    }

    private void showPostNotification(String title, String body) {
        NotificationManager mgr = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(this, POST_CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setContentTitle(title).setContentText(body)
                        .setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setContentIntent(pi);
        mgr.notify((int) System.currentTimeMillis(), builder.build());
    }

    private void createPostNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    POST_CHANNEL_ID, "New Posts", NotificationManager.IMPORTANCE_DEFAULT);
            ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        }
    }
}
