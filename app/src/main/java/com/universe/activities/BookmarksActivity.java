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
            if (posts.isEmpty()) {
                addDemoBookmarks();
            } else {
                postList.addAll(posts);
            }
            adapter.notifyDataSetChanged();
        });
    }

    private void addDemoBookmarks() {
        long now = System.currentTimeMillis();
        Post p1 = new Post("b1", "system", "Library Hub", "Quiet Study Vibes", "The library has extended its hours for finals week.", now - 86400000);
        p1.setImageUrl("https://images.unsplash.com/photo-1481627834876-b7833e8f5570?auto=format&fit=crop&q=80&w=1200");
        p1.setLikeCount(52); postList.add(p1);

        Post p2 = new Post("b2", "admin", "Community", "Campus Guidelines", "Important updates regarding the new cafeteria timings.", now - 172800000);
        postList.add(p2);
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
