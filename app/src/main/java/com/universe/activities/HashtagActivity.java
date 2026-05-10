package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.adapters.PostAdapter;
import com.universe.models.Post;

import java.util.ArrayList;
import java.util.List;

/**
 * NEW ACTIVITY — Filters posts by a specific hashtag.
 * Launch example:
 *   Intent i = new Intent(ctx, HashtagActivity.class);
 *   i.putExtra("tag", "dbms");  // pass tag WITHOUT the # symbol
 *   startActivity(i);
 * Registered in AndroidManifest.xml as .activities.HashtagActivity
 */
public class HashtagActivity extends AppCompatActivity
        implements PostAdapter.OnPostClickListener {

    private RecyclerView recyclerView;
    private PostAdapter adapter;
    private List<Post> postList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Reuses activity_archive.xml
        setContentView(R.layout.activity_archive);

        recyclerView = findViewById(R.id.archiveRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PostAdapter(postList, this);
        recyclerView.setAdapter(adapter);

        String tag = getIntent().getStringExtra("tag");
        if (tag == null || tag.isEmpty()) {
            finish();
            return;
        }

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("#" + tag);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        FirebaseFirestore.getInstance().collection("posts")
                .whereArrayContains("tags", tag.toLowerCase())
                .get()
                .addOnSuccessListener(snap -> {
                    postList.clear();
                    postList.addAll(snap.toObjects(Post.class));
                    adapter.notifyDataSetChanged();
                    if (postList.isEmpty())
                        Toast.makeText(this, "No posts found for #" + tag,
                                Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onPostClick(Post post) {
        Intent i = new Intent(this, PostDetailActivity.class);
        i.putExtra("post", post);
        startActivity(i);
    }

    @Override
    public void onProfileClick(String userId) {
        Intent i = new Intent(this, UserProfileActivity.class);
        i.putExtra("userId", userId);
        startActivity(i);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
