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

                    if (postList.isEmpty()) {
                        addDemoTrendingPosts();
                    }
                    
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    addDemoTrendingPosts();
                    Toast.makeText(this, "Demo mode: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void addDemoTrendingPosts() {
        long now = System.currentTimeMillis();
        Post p1 = new Post("t1", "user1", "TrendSetter", "The Future of AI at RVU", "Exploring how OpenRouter integration changes campus life. #AI #RVU", now - 3600000);
        p1.setLikeCount(450); p1.setCommentCount(85); p1.setScore(535);
        p1.setImageUrl("https://images.unsplash.com/photo-1677442136019-21780ecad995?auto=format&fit=crop&q=80&w=800");

        Post p2 = new Post("t2", "user2", "CampusHub", "Celestial Fest '24 - Teaser!", "Get ready for the biggest event of the year. Registrations opening soon!", now - 7200000);
        p2.setLikeCount(380); p2.setCommentCount(120); p2.setScore(500);
        p2.setImageUrl("https://images.unsplash.com/photo-1492684223066-81342ee5ff30?auto=format&fit=crop&q=80&w=800");

        Post p3 = new Post("t3", "user3", "EcoWatch", "New Waste Management System", "RVU is going green! Check out the new recycling stations near the cafeteria.", now - 10800000);
        p3.setLikeCount(210); p3.setCommentCount(45); p3.setScore(255);

        postList.add(p1); postList.add(p2); postList.add(p3);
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
