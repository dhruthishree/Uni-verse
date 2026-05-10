package com.universe;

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
import com.universe.activities.PostDetailActivity;
import com.universe.activities.UserProfileActivity;
import com.universe.adapters.PostAdapter;
import com.universe.models.Post;
import java.util.ArrayList;
import java.util.List;

/**
 * FIXED: Loads ALL real posts (skips ghost docs), no imageUrl filter.
 * Search filters title, description, username case-insensitively.
 */
public class SearchPostsActivity extends AppCompatActivity implements PostAdapter.OnPostClickListener {

    private RecyclerView recyclerView;
    private PostAdapter adapter;
    private List<Post> allPosts = new ArrayList<>();
    private List<Post> filtered = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_find_users);

        Toolbar toolbar = findViewById(R.id.toolbar_find_users);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Search Posts");
        }

        SearchView searchView = findViewById(R.id.search_view_users);
        searchView.setQueryHint("Search posts by title, keyword...");
        searchView.setIconifiedByDefault(false);

        recyclerView = findViewById(R.id.recycler_find_users);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PostAdapter(filtered, this);
        recyclerView.setAdapter(adapter);

        loadAllPosts();

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String query) { filterPosts(query); return true; }
            @Override public boolean onQueryTextChange(String newText) { filterPosts(newText); return true; }
        });
    }

    private void loadAllPosts() {
        FirebaseFirestore.getInstance().collection("posts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    allPosts.clear();
                    for (Post post : snap.toObjects(Post.class)) {
                        // Skip ghost documents (empty docs with no content)
                        if (post.getTitle() != null || post.getUsername() != null) {
                            allPosts.add(post);
                        }
                    }
                    filtered.clear();
                    filtered.addAll(allPosts);
                    adapter.notifyDataSetChanged();
                    if (allPosts.isEmpty())
                        Toast.makeText(this, "No posts yet. Create a post first!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load posts", Toast.LENGTH_SHORT).show());
    }

    private void filterPosts(String keyword) {
        String q = keyword == null ? "" : keyword.toLowerCase().trim();
        filtered.clear();
        if (q.isEmpty()) {
            filtered.addAll(allPosts);
        } else {
            for (Post p : allPosts) {
                boolean match = (p.getTitle() != null && p.getTitle().toLowerCase().contains(q))
                        || (p.getDescription() != null && p.getDescription().toLowerCase().contains(q))
                        || (p.getUsername() != null && p.getUsername().toLowerCase().contains(q));
                if (match) filtered.add(p);
            }
        }
        adapter.notifyDataSetChanged();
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
