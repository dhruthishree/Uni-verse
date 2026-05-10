package com.universe.activities;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.models.User;
import com.universe.utils.CloudinaryUploader;

import java.util.HashMap;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * EditProfileActivity — profile photo from device, uploaded via Cloudinary (free).
 * Username update logic unchanged.
 * UPDATED: Added remove profile photo feature.
 */
public class EditProfileActivity extends AppCompatActivity {

    private CircleImageView profileImage;
    private TextInputEditText usernameInput, imageUrlInput;
    private MaterialButton btnSave;
    private Button btnRemovePhoto;
    private ProgressBar progressBar;
    private LinearLayout btnPickProfileImage;
    private TextView progressLabel;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String currentUserId;
    private String existingImageUrl = null;
    private Uri selectedImageUri = null;

    private final ActivityResultLauncher<String> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;

                    Glide.with(this)
                            .load(uri)
                            .placeholder(R.drawable.ic_person)
                            .into(profileImage);
                }
            });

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
        btnRemovePhoto = findViewById(R.id.btn_remove_photo);
        progressBar = findViewById(R.id.progress_edit_profile);
        btnPickProfileImage = findViewById(R.id.btn_pick_profile_image);
        progressLabel = findViewById(R.id.tv_upload_progress_profile);

        loadCurrentUserData();

        // Open gallery
        btnPickProfileImage.setOnClickListener(v ->
                imagePickerLauncher.launch("image/*"));

        profileImage.setOnClickListener(v ->
                imagePickerLauncher.launch("image/*"));

        // Save changes
        btnSave.setOnClickListener(v -> saveProfileChanges());

        // Remove profile photo
        btnRemovePhoto.setOnClickListener(v -> {

            selectedImageUri = null;
            existingImageUrl = null;

            profileImage.setImageResource(R.drawable.ic_person);

            Map<String, Object> updates = new HashMap<>();
            updates.put("profileImageUrl", null);

            db.collection("users")
                    .document(currentUserId)
                    .update(updates)
                    .addOnSuccessListener(aVoid ->
                            Toast.makeText(this,
                                    "Profile photo removed",
                                    Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e ->
                            Toast.makeText(this,
                                    "Failed: " + e.getMessage(),
                                    Toast.LENGTH_SHORT).show());
        });
    }

    private void loadCurrentUserData() {

        if (currentUserId == null) return;

        db.collection("users")
                .document(currentUserId)
                .get()
                .addOnSuccessListener(doc -> {

                    User user = doc.toObject(User.class);

                    if (user != null) {

                        usernameInput.setText(user.getUsername());

                        existingImageUrl = user.getProfileImageUrl();

                        if (existingImageUrl != null &&
                                !existingImageUrl.isEmpty()) {

                            Glide.with(this)
                                    .load(existingImageUrl)
                                    .placeholder(R.drawable.ic_person)
                                    .into(profileImage);
                        }
                    }
                });
    }

    private void saveProfileChanges() {

        String newUsername =
                usernameInput.getText().toString().trim();

        if (newUsername.isEmpty()) {
            usernameInput.setError("Username required");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);

        // Upload new image if selected
        if (selectedImageUri != null) {

            setProgress("Uploading photo...");

            CloudinaryUploader.upload(
                    this,
                    selectedImageUri,
                    "profiles",

                    new CloudinaryUploader.UploadCallback() {

                        @Override
                        public void onSuccess(String imageUrl) {
                            updateFirestore(newUsername, imageUrl);
                        }

                        @Override
                        public void onFailure(String error) {

                            progressBar.setVisibility(View.GONE);
                            btnSave.setEnabled(true);
                            clearProgress();

                            Toast.makeText(
                                    EditProfileActivity.this,
                                    "Photo upload failed: " + error,
                                    Toast.LENGTH_LONG
                            ).show();
                        }

                        @Override
                        public void onProgress(int progress) {
                            setProgress("Uploading... " + progress + "%");
                        }
                    });

        } else {

            // No new image selected
            updateFirestore(newUsername, existingImageUrl);
        }
    }

    private void updateFirestore(String username, String imageUrl) {

        Map<String, Object> updates = new HashMap<>();

        updates.put("username", username);
        updates.put("username_lowercase", username.toLowerCase());
        updates.put("profileImageUrl", imageUrl);

        db.collection("users")
                .document(currentUserId)
                .update(updates)

                .addOnSuccessListener(aVoid -> {

                    progressBar.setVisibility(View.GONE);
                    clearProgress();

                    Toast.makeText(
                            this,
                            "Profile Updated! ✅",
                            Toast.LENGTH_SHORT
                    ).show();

                    finish();
                })

                .addOnFailureListener(e -> {

                    progressBar.setVisibility(View.GONE);
                    btnSave.setEnabled(true);
                    clearProgress();

                    Toast.makeText(
                            this,
                            "Update failed: " + e.getMessage(),
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    private void setProgress(String msg) {

        if (progressLabel != null) {
            progressLabel.setVisibility(View.VISIBLE);
            progressLabel.setText(msg);
        }
    }

    private void clearProgress() {

        if (progressLabel != null) {
            progressLabel.setVisibility(View.GONE);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}