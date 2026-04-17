package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.models.User;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * UserProfileActivity allows viewing another user's profile,
 * following them, sending a message, or blocking them.
 */
public class UserProfileActivity extends AppCompatActivity {

    private CircleImageView profileImage;
    private TextView usernameText, emailText;
    private MaterialButton btnMessage, btnBlock, btnFollow;

    private FirebaseFirestore db;
    private String currentUserId;
    private String targetUserId;
    private User targetUser;
    private boolean isFollowing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_profile);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();
        targetUserId = getIntent().getStringExtra("userId");

        if (targetUserId == null || targetUserId.equals(currentUserId)) {
            finish();
            return;
        }

        profileImage = findViewById(R.id.user_profile_image);
        usernameText = findViewById(R.id.user_profile_name);
        emailText = findViewById(R.id.user_profile_email);
        btnMessage = findViewById(R.id.btn_message_user);
        btnBlock = findViewById(R.id.btn_block_user);
        btnFollow = findViewById(R.id.btn_follow_user);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("User Profile");
        }

        loadTargetUserData();
        checkFollowStatus();

        btnMessage.setOnClickListener(v -> {
            if (targetUser != null) {
                Intent intent = new Intent(this, ChatActivity.class);
                intent.putExtra("receiverId", targetUserId);
                intent.putExtra("receiverName", targetUser.getUsername());
                startActivity(intent);
            }
        });

        btnFollow.setOnClickListener(v -> toggleFollow());
        btnBlock.setOnClickListener(v -> showBlockConfirmation());
    }

    private void loadTargetUserData() {
        db.collection("users").document(targetUserId).get().addOnSuccessListener(documentSnapshot -> {
            targetUser = documentSnapshot.toObject(User.class);
            if (targetUser != null) {
                usernameText.setText(targetUser.getUsername());
                emailText.setText(targetUser.getEmail());
                if (targetUser.getProfileImageUrl() != null && !targetUser.getProfileImageUrl().isEmpty()) {
                    Glide.with(this).load(targetUser.getProfileImageUrl()).placeholder(R.drawable.ic_person).into(profileImage);
                }
                checkIfBlocked();
            }
        });
    }

    private void checkFollowStatus() {
        db.collection("users").document(currentUserId).get().addOnSuccessListener(doc -> {
            User currentUser = doc.toObject(User.class);
            if (currentUser != null && currentUser.getFollowing() != null) {
                isFollowing = currentUser.getFollowing().contains(targetUserId);
                updateFollowButton();
            }
        });
    }

    private void updateFollowButton() {
        if (isFollowing) {
            btnFollow.setText("Following");
            btnFollow.setBackgroundTintList(getColorStateList(android.R.color.darker_gray));
        } else {
            btnFollow.setText("Follow");
            btnFollow.setBackgroundTintList(getColorStateList(R.color.accent)); // Olive
        }
    }

    private void toggleFollow() {
        if (isFollowing) {
            // Unfollow
            db.collection("users").document(currentUserId)
                    .update("following", FieldValue.arrayRemove(targetUserId));
            db.collection("users").document(targetUserId)
                    .update("followers", FieldValue.arrayRemove(currentUserId))
                    .addOnSuccessListener(aVoid -> {
                        isFollowing = false;
                        updateFollowButton();
                        Toast.makeText(this, "Unfollowed", Toast.LENGTH_SHORT).show();
                    });
        } else {
            // Follow
            db.collection("users").document(currentUserId)
                    .update("following", FieldValue.arrayUnion(targetUserId));
            db.collection("users").document(targetUserId)
                    .update("followers", FieldValue.arrayUnion(currentUserId))
                    .addOnSuccessListener(aVoid -> {
                        isFollowing = true;
                        updateFollowButton();
                        Toast.makeText(this, "Following " + targetUser.getUsername(), Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private void checkIfBlocked() {
        db.collection("users").document(currentUserId).get().addOnSuccessListener(documentSnapshot -> {
            User currentUser = documentSnapshot.toObject(User.class);
            if (currentUser != null && currentUser.getBlockedUsers() != null && currentUser.getBlockedUsers().contains(targetUserId)) {
                btnBlock.setText("Unblock User");
                btnBlock.setOnClickListener(v -> unblockUser());
            }
        });
    }

    private void showBlockConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Block User")
                .setMessage("Are you sure you want to block " + targetUser.getUsername() + "?")
                .setPositiveButton("Block", (dialog, which) -> blockUser())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void blockUser() {
        db.collection("users").document(currentUserId)
                .update("blockedUsers", FieldValue.arrayUnion(targetUserId))
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "User Blocked", Toast.LENGTH_SHORT).show();
                    btnBlock.setText("Unblock User");
                    btnBlock.setOnClickListener(v -> unblockUser());
                });
    }

    private void unblockUser() {
        db.collection("users").document(currentUserId)
                .update("blockedUsers", FieldValue.arrayRemove(targetUserId))
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "User Unblocked", Toast.LENGTH_SHORT).show();
                    btnBlock.setText("Block User");
                    btnBlock.setOnClickListener(v -> showBlockConfirmation());
                });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
