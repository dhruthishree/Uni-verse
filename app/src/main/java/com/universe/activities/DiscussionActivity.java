package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.universe.R;
import com.universe.adapters.PostAdapter;
import com.universe.models.Post;
import com.universe.utils.DataHolder;

import java.util.List;

/**
 * DiscussionActivity displays a list of forum posts.
 * Demonstrates RecyclerView and FAB navigation.
 */
public class DiscussionActivity extends AppCompatActivity implements PostAdapter.OnPostClickListener {

    private RecyclerView recyclerView;
    private PostAdapter adapter;
    private FloatingActionButton fab;
    private List<Post> posts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_discussion);

        // Add back button to ActionBar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Discussion Forum");
        }

        recyclerView = findViewById(R.id.discussionRecyclerView);
        fab = findViewById(R.id.createPostFab);

        // Get singleton data
        posts = DataHolder.getInstance().getPostList();

        adapter = new PostAdapter(posts, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        fab.setOnClickListener(v -> {
            startActivity(new Intent(DiscussionActivity.this, CreatePostActivity.class));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh data when returning from CreatePostActivity
        adapter.notifyDataSetChanged();
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    @Override
    public void onPostClick(Post post) {
        Intent intent = new Intent(this, PostDetailActivity.class);
        intent.putExtra("post", post);
        startActivity(intent);
    }

    @Override
    public void onProfileClick(String userId) {
        // Handle profile click - e.g., open user profile activity
        Toast.makeText(this, "Profile click: " + userId, Toast.LENGTH_SHORT).show();
    }
}
