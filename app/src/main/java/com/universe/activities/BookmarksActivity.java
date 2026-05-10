package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.universe.R;
import com.universe.adapters.PostAdapter;
import com.universe.managers.BookmarkManager;
import com.universe.models.Post;

import java.util.ArrayList;
import java.util.List;

/**
 * FIX: Uses activity_archive's own Toolbar as ActionBar.
 * Title "🔖 Saved Posts" now shows correctly even with NoActionBar theme.
 */
public class BookmarksActivity extends AppCompatActivity
        implements PostAdapter.OnPostClickListener {

    private RecyclerView recyclerView;
    private PostAdapter adapter;
    private List<Post> postList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_archive);

        // FIX: set the Toolbar inside activity_archive.xml as ActionBar
        Toolbar toolbar = findViewById(R.id.archive_toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("🔖 Saved Posts");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        recyclerView = findViewById(R.id.archiveRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PostAdapter(postList, this);
        recyclerView.setAdapter(adapter);

        BookmarkManager.getSavedPosts(posts -> {
            postList.clear();
            postList.addAll(posts);
            adapter.notifyDataSetChanged();
            if (posts.isEmpty())
                Toast.makeText(this,
                        "No saved posts yet. Tap ★ on any post to save it.",
                        Toast.LENGTH_LONG).show();
        });
    }

    @Override public void onPostClick(Post post) {
        Intent i = new Intent(this, PostDetailActivity.class);
        i.putExtra("post", post); startActivity(i);
    }
    @Override public void onProfileClick(String userId) {
        Intent i = new Intent(this, UserProfileActivity.class);
        i.putExtra("userId", userId); startActivity(i);
    }
    @Override public boolean onSupportNavigateUp() { finish(); return true; }
}
