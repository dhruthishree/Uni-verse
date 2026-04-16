package com.universe.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.universe.R;
import com.universe.models.Post;
import com.universe.utils.DataHolder;
import com.universe.utils.SharedPrefManager;

/**
 * CreatePostActivity allows users to add a new post to the discussion list.
 */
public class CreatePostActivity extends AppCompatActivity {

    private TextInputEditText titleEditText, descriptionEditText;
    private MaterialButton submitButton;
    private SharedPrefManager sharedPrefManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_post);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Create Post");
        }

        sharedPrefManager = new SharedPrefManager(this);
        titleEditText = findViewById(R.id.editPostTitle);
        descriptionEditText = findViewById(R.id.editPostDescription);
        submitButton = findViewById(R.id.submitPostButton);

        submitButton.setOnClickListener(v -> {
            String title = titleEditText.getText().toString().trim();
            String desc = descriptionEditText.getText().toString().trim();

            if (TextUtils.isEmpty(title)) {
                titleEditText.setError("Title required");
                return;
            }
            if (TextUtils.isEmpty(desc)) {
                descriptionEditText.setError("Description required");
                return;
            }

            // Create post and add to singleton
            Post newPost = new Post(title, desc, sharedPrefManager.getUsername());
            DataHolder.getInstance().addPost(newPost);

            Toast.makeText(this, "Post Created!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
