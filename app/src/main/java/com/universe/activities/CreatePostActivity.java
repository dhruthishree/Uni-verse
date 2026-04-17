package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.models.Post;

import java.util.ArrayList;
import java.util.UUID;

/**
 * CreatePostActivity handles creating a new post or discussion topic.
 * Uses image URLs instead of file uploads to stay on the free tier.
 */
public class CreatePostActivity extends AppCompatActivity {

    private ProgressBar progressBar;
    private TextInputEditText titleEdit, descEdit, imageUrlEdit;
    private MaterialButton publishButton;
    private String postType = "post"; // Default type

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_post);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Check if we are creating a discussion or a regular post
        if (getIntent().hasExtra("type")) {
            postType = getIntent().getStringExtra("type");
        }

        progressBar = findViewById(R.id.progress_publish);
        titleEdit = findViewById(R.id.post_title_edit);
        descEdit = findViewById(R.id.post_description_edit);
        imageUrlEdit = findViewById(R.id.post_image_url_edit);
        publishButton = findViewById(R.id.btn_publish_post);

        publishButton.setOnClickListener(v -> uploadPost());

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(postType.equals("discussion") ? "New Discussion" : "Create Post");
        }
    }

    private void uploadPost() {
        String title = titleEdit.getText().toString().trim();
        String desc = descEdit.getText().toString().trim();
        String imageUrl = imageUrlEdit.getText().toString().trim();

        if (title.isEmpty()) {
            titleEdit.setError("Title is required");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        publishButton.setEnabled(false);

        // Direct save to Firestore with the provided URL (or null if empty)
        savePostToFirestore(title, desc, imageUrl.isEmpty() ? null : imageUrl);
    }

    private void savePostToFirestore(String title, String desc, String imageUrl) {
        String uid = mAuth.getUid();
        if (uid == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String postId = UUID.randomUUID().toString();
        
        db.collection("users").document(uid).get().addOnSuccessListener(documentSnapshot -> {
            String username = documentSnapshot.getString("username");
            if (username == null) username = "Anonymous";

            Post post = new Post(postId, uid, username, title, desc, System.currentTimeMillis());
            post.setImageUrl(imageUrl);
            post.setLikeCount(0);
            post.setLikedBy(new ArrayList<>());
            post.setType(postType);
            
            db.collection("posts").document(postId).set(post)
                    .addOnSuccessListener(aVoid -> {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "Published Successfully", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        progressBar.setVisibility(View.GONE);
                        publishButton.setEnabled(true);
                        Toast.makeText(this, "Firestore Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
