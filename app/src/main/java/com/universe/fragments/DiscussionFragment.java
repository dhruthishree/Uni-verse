package com.universe.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.universe.R;
import com.universe.activities.CreatePostActivity;
import com.universe.activities.PostDetailActivity;
import com.universe.activities.UserProfileActivity;
import com.universe.adapters.PostAdapter;
import com.universe.models.Post;
import com.universe.models.User;
import java.util.ArrayList;
import java.util.List;

/**
 * DiscussionFragment displays campus-wide discussions and forum topics.
 * Advanced UI with demo topics for a lively feel.
 */
public class DiscussionFragment extends Fragment implements PostAdapter.OnPostClickListener {

    private RecyclerView recyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ExtendedFloatingActionButton fabNewTopic;
    private PostAdapter adapter;
    private List<Post> discussionList;
    private FirebaseFirestore db;
    private String currentUserId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_discussion, container, false);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        recyclerView = view.findViewById(R.id.recycler_discussions);
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_discussion);
        fabNewTopic = view.findViewById(R.id.fab_new_discussion);

        discussionList = new ArrayList<>();
        adapter = new PostAdapter(discussionList, this);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        fetchDiscussions();

        fabNewTopic.setOnClickListener(v -> {
            // Reusing CreatePostActivity for now, but targeting 'discussions' collection
            Intent intent = new Intent(getActivity(), CreatePostActivity.class);
            intent.putExtra("type", "discussion");
            startActivity(intent);
        });

        swipeRefreshLayout.setOnRefreshListener(this::fetchDiscussions);

        return view;
    }

    private void fetchDiscussions() {
        swipeRefreshLayout.setRefreshing(true);
        // In a real app, this might be a separate 'discussions' collection
        db.collection("posts")
                .whereEqualTo("type", "discussion")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (isAdded()) {
                        discussionList.clear();
                        if (queryDocumentSnapshots.isEmpty()) {
                            addDemoDiscussions();
                        } else {
                            discussionList.addAll(queryDocumentSnapshots.toObjects(Post.class));
                        }
                        adapter.notifyDataSetChanged();
                        swipeRefreshLayout.setRefreshing(false);
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        swipeRefreshLayout.setRefreshing(false);
                        addDemoDiscussions();
                        Toast.makeText(getContext(), "Showing demo topics.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void addDemoDiscussions() {
        Post d1 = new Post("disc1", "admin", "Community Mgr", "Java or Kotlin for Android?", "I'm starting my first project and can't decide. What are the pros of each in 2024?", System.currentTimeMillis());
        discussionList.add(d1);

        Post d2 = new Post("disc2", "user1", "Alex Chen", "Best places to study on campus?", "The library is always full. Any secret spots with good Wi-Fi and coffee?", System.currentTimeMillis() - 86400000);
        discussionList.add(d2);

        Post d3 = new Post("disc3", "sports", "Sports Capt", "Football Trials Tomorrow!", "Freshers trials at the main stadium. Don't forget your gear!", System.currentTimeMillis() - 172800000);
        discussionList.add(d3);
    }

    @Override
    public void onPostClick(Post post) {
        Intent intent = new Intent(getActivity(), PostDetailActivity.class);
        intent.putExtra("post", post);
        startActivity(intent);
    }

    @Override
    public void onProfileClick(String userId) {
        Intent intent = new Intent(getActivity(), UserProfileActivity.class);
        intent.putExtra("userId", userId);
        startActivity(intent);
    }
}
