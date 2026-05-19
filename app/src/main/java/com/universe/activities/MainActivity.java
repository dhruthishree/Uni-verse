package com.universe.activities;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.onesignal.OneSignal;
import com.google.firebase.firestore.SetOptions;
import com.universe.R;
import com.universe.fragments.ChatListFragment;
import com.universe.fragments.DiscussionFragment;
import com.universe.fragments.HomeFragment;
import com.universe.fragments.MapsFragment;
import com.universe.fragments.ProfileFragment;
import com.universe.fragments.PyqFragment;
import com.universe.models.User;
import com.universe.managers.StreakManager;
import com.universe.utils.ChatNotificationManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MainActivity serves as the primary container for the app's core features.
 * Custom implementation to support 6 items in the navigation bar.
 * Integrated with OneSignal notifications and streak management.
 */
public class MainActivity extends AppCompatActivity {

    private static final String POST_CHANNEL_ID = "new_post_channel";
    private static final String TAG = "MainActivity";

    private LinearLayout navHome, navDiscussion, navPyq, navMaps, navChat, navProfile;
    private List<LinearLayout> navItems = new ArrayList<>();
    private int primaryColor, secondaryColor;

    private ListenerRegistration postListener;
    private long appOpenTime;
    private boolean isFirstLoad = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Security Check: Redirect to login if not authenticated
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        appOpenTime = System.currentTimeMillis();
        createPostNotificationChannel();

        // OneSignal Initialization
        OneSignal.initWithContext(this, "7d716017-3dc4-490c-9004-9650d30343ff");
        savePlayerIdToFirestore();

        primaryColor = ContextCompat.getColor(this, R.color.primary);
        secondaryColor = ContextCompat.getColor(this, R.color.text_secondary);

        navHome = findViewById(R.id.nav_home_custom);
        navDiscussion = findViewById(R.id.nav_discussion_custom);
        navPyq = findViewById(R.id.nav_pyq_custom);
        navMaps = findViewById(R.id.nav_maps_custom);
        navChat = findViewById(R.id.nav_chat_custom);
        navProfile = findViewById(R.id.nav_profile_custom);

        navItems.add(navHome);
        navItems.add(navDiscussion);
        navItems.add(navPyq);
        navItems.add(navMaps);
        navItems.add(navChat);
        navItems.add(navProfile);

        setupClickListeners();

        // Initial fragment
        if (savedInstanceState == null) {
            selectNavItem(navHome, new HomeFragment());
        }

        ensureUserProfileUpToDate();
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
    protected void onPause() {
        super.onPause();
        ChatNotificationManager.clearActiveChatRoom();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (postListener != null) postListener.remove();
        ChatNotificationManager.stop();
    }

    private void ensureUserProfileUpToDate() {
        com.google.firebase.auth.FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            db.collection("users").document(user.getUid()).get().addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    String username = doc.getString("username");
                    String lower = doc.getString("username_lowercase");
                    if (username != null && lower == null) {
                        db.collection("users").document(user.getUid())
                                .update("username_lowercase", username.toLowerCase());
                    }
                } else {
                    // Create basic profile if missing
                    User newUser = new User(user.getUid(), user.getDisplayName() != null ? user.getDisplayName() : "New User", user.getEmail(), System.currentTimeMillis());
                    db.collection("users").document(user.getUid()).set(newUser);
                }
            }).addOnFailureListener(e -> Log.e(TAG, "Profile check failed: " + e.getMessage()));
        }
    }

    private void savePlayerIdToFirestore() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        try {
            String playerId = OneSignal.getUser().getPushSubscription().getId();

            if (playerId != null && !playerId.isEmpty()) {
                FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(uid)
                        .update("oneSignalId", playerId)
                        .addOnSuccessListener(a -> Log.d(TAG, "Player ID saved: " + playerId))
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Failed to save player ID: " + e.getMessage());
                            if (e.getMessage() != null && e.getMessage().contains("NOT_FOUND")) {
                                // If doc doesn't exist, try setting it
                                Map<String, Object> update = new HashMap<>();
                                update.put("oneSignalId", playerId);
                                FirebaseFirestore.getInstance().collection("users").document(uid)
                                        .set(update, SetOptions.merge());
                            }
                        });
            } else {
                new android.os.Handler().postDelayed(this::savePlayerIdToFirestore, 5000);
            }
        } catch (Exception e) {
            Log.e(TAG, "OneSignal not ready: " + e.getMessage());
            new android.os.Handler().postDelayed(this::savePlayerIdToFirestore, 5000);
        }
    }

    private void setupClickListeners() {
        navHome.setOnClickListener(v -> selectNavItem(navHome, new HomeFragment()));
        navDiscussion.setOnClickListener(v -> selectNavItem(navDiscussion, new DiscussionFragment()));
        navPyq.setOnClickListener(v -> selectNavItem(navPyq, new PyqFragment()));
        navMaps.setOnClickListener(v -> selectNavItem(navMaps, new MapsFragment()));
        navChat.setOnClickListener(v -> selectNavItem(navChat, new ChatListFragment()));
        navProfile.setOnClickListener(v -> selectNavItem(navProfile, new ProfileFragment()));
    }

    private void selectNavItem(LinearLayout selectedItem, Fragment fragment) {
        // Update UI for all items
        for (LinearLayout item : navItems) {
            boolean isSelected = (item == selectedItem);
            int color = isSelected ? primaryColor : secondaryColor;
            
            // Find ImageView and TextView in the item
            for (int i = 0; i < item.getChildCount(); i++) {
                View child = item.getChildAt(i);
                if (child instanceof ImageView) {
                    ((ImageView) child).setImageTintList(ColorStateList.valueOf(color));
                } else if (child instanceof TextView) {
                    ((TextView) child).setTextColor(color);
                }
            }
        }

        // Switch Fragment
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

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
