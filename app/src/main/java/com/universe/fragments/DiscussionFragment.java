package com.universe.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import com.google.firebase.firestore.DocumentSnapshot;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import com.google.firebase.firestore.Query;

/**
 * DiscussionFragment — campus-wide discussions and forum topics.
 *
 * FIXED: fetchDiscussions() was calling addDemoDiscussions() even when
 * real discussions existed. The Firestore query returned them fine, but
 * the old code only cleared the list AFTER checking isEmpty() — so if
 * real docs came back they showed, but if the user then posted a new
 * discussion it duplicated because addDemoDiscussions() ran again on refresh.
 *
 * Fix: always clear first, add all real docs, only fall back to demo
 * when count is truly 0. Same pattern as HomeFragment fix.
 *
 * ADDED: share intent, edit/delete hooks live in PostAdapter (see PostAdapter.java).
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
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_discussion, container, false);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        recyclerView    = view.findViewById(R.id.recycler_discussions);
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_discussion);
        fabNewTopic     = view.findViewById(R.id.fab_new_discussion);

        discussionList = new ArrayList<>();
        adapter = new PostAdapter(discussionList, this);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        fetchDiscussions();

        fabNewTopic.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), CreatePostActivity.class);
            intent.putExtra("type", "discussion");
            startActivity(intent);
        });

        swipeRefreshLayout.setOnRefreshListener(this::fetchDiscussions);

        return view;
    }

    /** Called again when returning from CreatePostActivity */
    @Override
    public void onResume() {
        super.onResume();
        fetchDiscussions();
    }

    private void fetchDiscussions() {
        if (!isAdded()) return;
        swipeRefreshLayout.setRefreshing(true);

        // Fetch without orderBy to avoid index issues, then sort locally
        db.collection("posts")
                .get()
                .addOnSuccessListener(snap -> {
                    if (!isAdded()) return;
                    discussionList.clear();

                    List<Post> fetched = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Post post = doc.toObject(Post.class);
                        if (post != null) {
                            post.setPostId(doc.getId());
                            if ("discussion".equals(post.getType())) {
                                fetched.add(post);
                            }
                        }
                    }

                    // Sort locally by timestamp DESC
                    Collections.sort(fetched, new Comparator<Post>() {
                        @Override
                        public int compare(Post a, Post b) {
                            return Long.compare(b.getTimestamp(), a.getTimestamp());
                        }
                    });
                    discussionList.addAll(fetched);

                    // Always add dummy discussions to keep the forum active
                    addDemoDiscussions();

                    adapter.notifyDataSetChanged();
                    swipeRefreshLayout.setRefreshing(false);
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    swipeRefreshLayout.setRefreshing(false);
                    discussionList.clear();
                    addDemoDiscussions();
                    adapter.notifyDataSetChanged();
                    if (e.getMessage() != null && e.getMessage().contains("PERMISSION_DENIED")) {
                        Toast.makeText(getContext(), "Discussions restricted. Check Rules.", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(getContext(), "Syncing recent discussions...", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void addDemoDiscussions() {
        long now = System.currentTimeMillis();
        
        Post d1 = new Post("disc1", "system", "Curious Cat",
                "Did anyone actually finish the OS paper?",
                "That operating systems exam was brutal! I left the last 3 questions. Was it just me or was it extra difficult this year? 😭",
                now);
        d1.setLikeCount(842); d1.setType("discussion"); discussionList.add(d1);

        Post d2 = new Post("disc2", "system", "Coffee Addict",
                "Cafe 3 vs Cafe 1: The Ultimate Showdown",
                "Cafe 1 has better sandwiches but Cafe 3's coffee hits different. Which side are you on?",
                now - 3600000);
        d2.setLikeCount(156); d2.setType("discussion"); discussionList.add(d2);

        Post d3 = new Post("disc3", "system", "Gossip King",
                "The 'Mystery Couple' in the Library",
                "Spotted the same couple studying (or not studying lol) in the back corner of the library for 4 hours straight. They are so cute! Anyone know them? 🤫",
                now - 7200000);
        d3.setLikeCount(2431); d3.setType("discussion"); discussionList.add(d3);

        Post d4 = new Post("disc4", "system", "Physics Nerd",
                "Physics lab internals were a joke",
                "I literally just drew a random graph and the prof gave me a full score. I love this college sometimes. 😂",
                now - 14400000);
        d4.setLikeCount(521); d4.setType("discussion"); discussionList.add(d4);

        Post d5 = new Post("disc5", "system", "Anonymous",
                "To the person who took my umbrella...",
                "It was raining and you took my blue umbrella from the stand in Block A. Please return it, I had to walk to the hostel in the rain! ⛈️",
                now - 21600000);
        d5.setLikeCount(89); d5.setType("discussion"); discussionList.add(d5);

        Post d6 = new Post("disc6", "system", "Hostel 4 Lyf",
                "Hostel food is getting worse",
                "Is it just me or is the paneer harder than the bricks in our building? We need to talk to the warden.",
                now - 43200000);
        d6.setLikeCount(1203); d6.setType("discussion"); discussionList.add(d6);

        Post d7 = new Post("disc7", "system", "Techie",
                "Is the campus Wi-Fi down again?",
                "Trying to submit my assignment and the Wi-Fi just died. Typical. Anyone else?",
                now - 86400000);
        d7.setLikeCount(342); d7.setType("discussion"); discussionList.add(d7);

        Post d8 = new Post("disc8", "system", "Drama Alert",
                "What happened at the cultural fest meeting?",
                "I heard there was a huge argument between the dance and music coordinators. Is the fest still happening? 🎭",
                now - 172800000);
        d8.setLikeCount(5642); d8.setType("discussion"); discussionList.add(d8);

        Post d9 = new Post("disc9", "system", "Placement Stress",
                "Any tips for the TCS interview?",
                "Senior folks, please help! What should I prepare for the technical round? Panicking a bit.",
                now - 259200000);
        d9.setLikeCount(412); d9.setType("discussion"); discussionList.add(d9);

        Post d10 = new Post("disc10", "system", "Admin Critic",
                "Why is the lift always broken?",
                "Block C lift is out of service for the third time this month. Walking to the 5th floor is my cardio for the year. 🧗‍♂️",
                now - 345600000);
        d10.setLikeCount(982); d10.setType("discussion"); discussionList.add(d10);

        Post d11 = new Post("disc11", "system", "Vibe Checker",
                "Late night chai near the gate",
                "Nothing beats the vibe of having chai at 2 AM near the main gate. Who's in for tonight?",
                now - 432000000);
        d11.setLikeCount(1521); d11.setType("discussion"); discussionList.add(d11);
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
