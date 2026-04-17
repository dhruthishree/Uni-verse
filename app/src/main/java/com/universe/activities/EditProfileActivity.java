package com.universe.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.models.User;

import java.util.HashMap;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * EditProfileActivity allows users to update their username and profile picture.
 * Uses image URLs to stay on the free tier without requiring Firebase Storage.
 */
public class EditProfileActivity extends AppCompatActivity {

    private CircleImageView profileImage;
    private TextInputEditText usernameInput, imageUrlInput;
    private MaterialButton btnSave;
    private ProgressBar progressBar;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Edit Profile");
        }

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        currentUserId = mAuth.getUid();

        profileImage = findViewById(R.id.edit_profile_image);
        usernameInput = findViewById(R.id.edit_username_input);
        imageUrlInput = findViewById(R.id.edit_profile_url_input);
        btnSave = findViewById(R.id.btn_save_profile);
        progressBar = findViewById(R.id.progress_edit_profile);

        loadCurrentUserData();

        btnSave.setOnClickListener(v -> saveProfileChanges());
    }

    private void loadCurrentUserData() {
        if (currentUserId == null) return;

        db.collection("users").document(currentUserId).get().addOnSuccessListener(documentSnapshot -> {
            User user = documentSnapshot.toObject(User.class);
            if (user != null) {
                usernameInput.setText(user.getUsername());
                if (user.getProfileImageUrl() != null && !user.getProfileImageUrl().isEmpty()) {
                    imageUrlInput.setText(user.getProfileImageUrl());
                    Glide.with(this).load(user.getProfileImageUrl()).placeholder(R.drawable.ic_person).into(profileImage);
                }
            }
        });
    }

    private void saveProfileChanges() {
        String newUsername = usernameInput.getText().toString().trim();
        String newImageUrl = imageUrlInput.getText().toString().trim();

        if (newUsername.isEmpty()) {
            usernameInput.setError("Username required");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);

        updateFirestore(newUsername, newImageUrl.isEmpty() ? null : newImageUrl);
    }

    private void updateFirestore(String username, String imageUrl) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("username", username);
        updates.put("username_lowercase", username.toLowerCase());
        updates.put("profileImageUrl", imageUrl);

        db.collection("users").document(currentUserId).update(updates)
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Profile Updated", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    btnSave.setEnabled(true);
                    Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
