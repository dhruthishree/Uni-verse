package com.universe.activities;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.universe.R;
import com.universe.models.Post;

/**
 * PostDetailActivity displays the full content of a selected discussion post.
 */
public class PostDetailActivity extends AppCompatActivity {

    private TextView titleTextView, authorTextView, descriptionTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_detail);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Post Details");
        }

        titleTextView = findViewById(R.id.detailPostTitle);
        authorTextView = findViewById(R.id.detailPostAuthor);
        descriptionTextView = findViewById(R.id.detailPostDescription);

        // Retrieve the Post object passed via Intent
        Post post = (Post) getIntent().getSerializableExtra("post");

        if (post != null) {
            titleTextView.setText(post.getTitle());
            authorTextView.setText("Posted by: " + post.getAuthor());
            descriptionTextView.setText(post.getDescription());
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
