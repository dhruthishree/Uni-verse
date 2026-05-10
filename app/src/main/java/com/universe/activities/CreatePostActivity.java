package com.universe.activities;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.models.Post;
import com.universe.utils.CloudinaryUploader;

import java.util.ArrayList;
import java.util.UUID;

/**
 * CreatePostActivity — image picker using Cloudinary (100% free, no Firebase Storage).
 *
 * Flow:
 *   Tap dashed box → gallery opens → pick photo → preview shown
 *   → Publish → upload to Cloudinary → get URL → save post to Firestore
 *
 * If no image picked → post saved without image (same as original).
 */
public class CreatePostActivity extends AppCompatActivity {

    private ProgressBar progressBar;
    private TextInputEditText titleEdit, descEdit, imageUrlEdit;
    private MaterialButton publishButton;
    private TextView progressLabel;
    private String postType = "post";

    // Image picker views
    private LinearLayout btnPickImage;
    private ImageView postImagePreview;
    private TextView btnRemoveImage;
    private Uri selectedImageUri = null;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private final ActivityResultLauncher<String> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    postImagePreview.setImageURI(uri);
                    postImagePreview.setVisibility(View.VISIBLE);
                    btnPickImage.setVisibility(View.GONE);
                    btnRemoveImage.setVisibility(View.VISIBLE);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_post);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        if (getIntent().hasExtra("type")) {
            postType = getIntent().getStringExtra("type");
        }

        // Original views
        progressBar   = findViewById(R.id.progress_publish);
        titleEdit     = findViewById(R.id.post_title_edit);
        descEdit      = findViewById(R.id.post_description_edit);
        imageUrlEdit  = findViewById(R.id.post_image_url_edit);
        publishButton = findViewById(R.id.btn_publish_post);
        progressLabel = findViewById(R.id.tv_upload_progress);

        // Image picker views
        btnPickImage     = findViewById(R.id.btn_pick_image);
        postImagePreview = findViewById(R.id.post_image_preview);
        btnRemoveImage   = findViewById(R.id.btn_remove_image);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("post".equals(postType) ? "Create Post" : "New Discussion");
        }

        btnPickImage.setOnClickListener(v     -> imagePickerLauncher.launch("image/*"));
        postImagePreview.setOnClickListener(v -> imagePickerLauncher.launch("image/*"));
        btnRemoveImage.setOnClickListener(v   -> clearImage());
        publishButton.setOnClickListener(v    -> uploadPost());

        // Edit mode support
        Post editPost = (Post) getIntent().getSerializableExtra("post");
        String mode   = getIntent().getStringExtra("mode");
        if ("edit".equals(mode) && editPost != null) {
            titleEdit.setText(editPost.getTitle());
            descEdit.setText(editPost.getDescription());
            publishButton.setText("Update Post");
            publishButton.setOnClickListener(v -> updatePost(editPost));
        }
    }

    private void clearImage() {
        selectedImageUri = null;
        postImagePreview.setVisibility(View.GONE);
        btnPickImage.setVisibility(View.VISIBLE);
        btnRemoveImage.setVisibility(View.GONE);
    }

    private void uploadPost() {
        String title = titleEdit.getText().toString().trim();
        String desc  = descEdit.getText().toString().trim();
        if (title.isEmpty()) { titleEdit.setError("Title is required"); return; }

        progressBar.setVisibility(View.VISIBLE);
        publishButton.setEnabled(false);

        if (selectedImageUri != null) {
            setProgress("Uploading image...");
            CloudinaryUploader.upload(this, selectedImageUri, "posts",
                    new CloudinaryUploader.UploadCallback() {
                        @Override public void onSuccess(String imageUrl) {
                            setProgress("Saving post...");
                            savePostToFirestore(title, desc, imageUrl);
                        }
                        @Override public void onFailure(String error) {
                            progressBar.setVisibility(View.GONE);
                            publishButton.setEnabled(true);
                            clearProgress();
                            Toast.makeText(CreatePostActivity.this,
                                    "Image upload failed: " + error, Toast.LENGTH_LONG).show();
                        }
                        @Override public void onProgress(int percent) {
                            setProgress("Uploading... " + percent + "%");
                        }
                    });
        } else {
            savePostToFirestore(title, desc, null);
        }
    }

    private void savePostToFirestore(String title, String desc, String imageUrl) {
        String uid = mAuth.getUid();
        if (uid == null) { finish(); return; }

        String postId = UUID.randomUUID().toString();
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    String username = doc.getString("username");
                    if (username == null) username = "Anonymous";

                    Post post = new Post(postId, uid, username, title, desc, System.currentTimeMillis());
                    post.setImageUrl(imageUrl);
                    post.setLikeCount(0);
                    post.setLikedBy(new ArrayList<>());
                    post.setType(postType);
                    post.setScore(0);
                    post.setCommentCount(0);
                    post.setTags(Post.extractTags(desc));

                    db.collection("posts").document(postId).set(post)
                            .addOnSuccessListener(aVoid -> {
                                progressBar.setVisibility(View.GONE);
                                clearProgress();
                                Toast.makeText(this, "Published! 🎉", Toast.LENGTH_SHORT).show();
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                publishButton.setEnabled(true);
                                clearProgress();
                                Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                });
    }

    private void updatePost(Post editPost) {
        String title = titleEdit.getText().toString().trim();
        String desc  = descEdit.getText().toString().trim();
        if (title.isEmpty()) { titleEdit.setError("Title required"); return; }

        progressBar.setVisibility(View.VISIBLE);
        publishButton.setEnabled(false);

        if (selectedImageUri != null) {
            setProgress("Uploading new image...");
            CloudinaryUploader.upload(this, selectedImageUri, "posts",
                    new CloudinaryUploader.UploadCallback() {
                        @Override public void onSuccess(String imageUrl) {
                            doUpdate(editPost.getPostId(), title, desc, imageUrl);
                        }
                        @Override public void onFailure(String error) {
                            progressBar.setVisibility(View.GONE);
                            publishButton.setEnabled(true);
                            clearProgress();
                            Toast.makeText(CreatePostActivity.this, "Upload failed", Toast.LENGTH_SHORT).show();
                        }
                        @Override public void onProgress(int p) { setProgress("Uploading... " + p + "%"); }
                    });
        } else {
            doUpdate(editPost.getPostId(), title, desc, editPost.getImageUrl());
        }
    }

    private void doUpdate(String postId, String title, String desc, String imageUrl) {
        db.collection("posts").document(postId)
                .update("title", title, "description", desc,
                        "imageUrl", imageUrl, "tags", Post.extractTags(desc))
                .addOnSuccessListener(a -> {
                    progressBar.setVisibility(View.GONE);
                    clearProgress();
                    Toast.makeText(this, "Post updated!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    publishButton.setEnabled(true);
                    clearProgress();
                });
    }

    private void setProgress(String msg) {
        if (progressLabel != null) {
            progressLabel.setVisibility(View.VISIBLE);
            progressLabel.setText(msg);
        }
    }

    private void clearProgress() {
        if (progressLabel != null) progressLabel.setVisibility(View.GONE);
    }

    @Override public boolean onSupportNavigateUp() { finish(); return true; }
}
