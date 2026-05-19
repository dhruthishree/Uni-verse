package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.universe.R;
import com.universe.adapters.PostAdapter;
import com.universe.models.Post;

import java.util.ArrayList;
import java.util.List;

/**
 * FIXED:
 * 1. Was filtering with imageUrl check — posts without images were invisible.
 *    Now shows ALL posts regardless of image. PostAdapter handles null imageUrl gracefully.
 * 2. SearchView query listener now properly updates filtered list on every keystroke.
 * 3. Loads posts ordered by timestamp DESC so newest show first.
 */
public class SearchPostsActivity extends AppCompatActivity
        implements PostAdapter.OnPostClickListener {

    private RecyclerView recyclerView;
    private PostAdapter adapter;
    private List<Post> allPosts   = new ArrayList<>();
    private List<Post> filtered   = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Reuses activity_find_users.xml — toolbar_find_users, search_view_users, recycler_find_users
        setContentView(R.layout.activity_find_users);

        Toolbar toolbar = findViewById(R.id.toolbar_find_users);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Search Posts");
        }

        SearchView searchView = findViewById(R.id.search_view_users);
        searchView.setQueryHint("Search posts by title, keyword...");
        // Expand it immediately so keyboard shows
        searchView.setIconifiedByDefault(false);

        recyclerView = findViewById(R.id.recycler_find_users);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // FIX: attach PostAdapter to filtered list (not allPosts)
        adapter = new PostAdapter(filtered, this);
        recyclerView.setAdapter(adapter);

        loadAllPosts();

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterPosts(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                // FIX: this was not being called because the SearchView had a
                // different adapter set. Now fires correctly on every keystroke.
                filterPosts(newText);
                return true;
            }
        });
    }

    private void loadAllPosts() {
        FirebaseFirestore.getInstance()
                .collection("posts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    allPosts.clear();
                    if (snap.isEmpty()) {
                        addDemoSearchPosts();
                    } else {
                        allPosts.addAll(snap.toObjects(Post.class));
                    }
                    filtered.clear();
                    filtered.addAll(allPosts);
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    addDemoSearchPosts();
                    filtered.clear();
                    filtered.addAll(allPosts);
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "Demo mode: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void addDemoSearchPosts() {
        long now = System.currentTimeMillis();
        allPosts.add(new Post("s1", "user1", "DesignDept", "UI/UX Workshop", "Join us for a session on Material Design 3.", now));
        allPosts.add(new Post("s2", "user2", "CodeClub", "Hackathon 2024", "The annual RVU hackathon is back! Register now.", now - 500000));
        allPosts.add(new Post("s3", "user3", "Cafeteria", "Healthy Meals", "Check out our new organic menu.", now - 1000000));
    }

    private void filterPosts(String keyword) {
        String q = keyword == null ? "" : keyword.toLowerCase().trim();
        filtered.clear();

        if (q.isEmpty()) {
            // No query — show all posts
            filtered.addAll(allPosts);
        } else {
            for (Post p : allPosts) {
                boolean match =
                        (p.getTitle()       != null && p.getTitle().toLowerCase().contains(q))
                     || (p.getDescription() != null && p.getDescription().toLowerCase().contains(q))
                     || (p.getUsername()    != null && p.getUsername().toLowerCase().contains(q));
                if (match) filtered.add(p);
            }
        }
        adapter.notifyDataSetChanged();
    }

    @Override public void onPostClick(Post post) {
        Intent i = new Intent(this, PostDetailActivity.class);
        i.putExtra("post", post);
        startActivity(i);
    }

    @Override public void onProfileClick(String userId) {
        Intent i = new Intent(this, UserProfileActivity.class);
        i.putExtra("userId", userId);
        startActivity(i);
    }

    @Override public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
