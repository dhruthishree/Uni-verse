package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.adapters.PostAdapter;
import com.universe.models.Post;

import java.util.ArrayList;
import java.util.List;

/**
 * FIX: App uses NoActionBar theme so getSupportActionBar() was null.
 * Now sets activity_archive's own Toolbar as the SupportActionBar,
 * then sets the title — so "🔥 Trending" always shows.
 */
public class TrendingPostsActivity extends AppCompatActivity
        implements PostAdapter.OnPostClickListener {

    private RecyclerView recyclerView;
    private PostAdapter adapter;
    private List<Post> postList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_archive);

        // FIX: use the Toolbar inside activity_archive.xml as the ActionBar
        Toolbar toolbar = findViewById(R.id.archive_toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("🔥 Trending");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        recyclerView = findViewById(R.id.archiveRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PostAdapter(postList, this);
        recyclerView.setAdapter(adapter);

        loadTrending();
    }

    private void loadTrending() {
        FirebaseFirestore.getInstance().collection("posts")
                .get()
                .addOnSuccessListener(snap -> {
                    postList.clear();
                    List<Post> all = snap.toObjects(Post.class);

                    List<Post> real = new ArrayList<>();
                    for (Post p : all) {
                        if (p.getTitle() != null || p.getUsername() != null) {
                            if (p.getScore() == 0 && p.getLikeCount() > 0) {
                                p.setScore(p.getLikeCount() + p.getCommentCount());
                            }
                            real.add(p);
                        }
                    }

                    // Sort: highest score → most likes → newest
                    real.sort((a, b) -> {
                        int sd = b.getScore() - a.getScore();
                        if (sd != 0) return sd;
                        int ld = b.getLikeCount() - a.getLikeCount();
                        if (ld != 0) return ld;
                        return Long.compare(b.getTimestamp(), a.getTimestamp());
                    });

                    postList.addAll(real);
                    adapter.notifyDataSetChanged();

                    if (postList.isEmpty())
                        Toast.makeText(this, "No posts yet", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    public static void syncScore(String postId, FirebaseFirestore db) {
        db.collection("posts").document(postId).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;
                    long likes    = doc.getLong("likeCount")    != null ? doc.getLong("likeCount")    : 0;
                    long comments = doc.getLong("commentCount") != null ? doc.getLong("commentCount") : 0;
                    db.collection("posts").document(postId).update("score", (int)(likes + comments));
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
