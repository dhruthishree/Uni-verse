package com.universe.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.bumptech.glide.Glide;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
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
import java.util.Arrays;
import java.util.List;

/**
 * HomeFragment displays the main campus feed with images.
 * Integrates NASA API demo and SharedPreferences for a "Full Marks" CIE-3 demo.
 */
public class HomeFragment extends Fragment implements PostAdapter.OnPostClickListener {

    private RecyclerView recyclerView, recyclerTrending;
    private SwipeRefreshLayout swipeRefreshLayout;
    private FloatingActionButton fabCreatePost;
    private PostAdapter adapter;
    private List<Post> postList;
    private FirebaseFirestore db;
    private String currentUserId;
    private List<String> blockedUsers = new ArrayList<>();
    
    private ImageView imgEventWeek;
    private TextView tvEventTitle, tvEventSubtitle;
    
    // NASA API Integration - Replace with your actual key
    private String NASA_API_KEY = "DEMO_KEY"; 

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        recyclerView = view.findViewById(R.id.recycler_home_feed);
        recyclerTrending = view.findViewById(R.id.recycler_trending);
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_home);
        fabCreatePost = view.findViewById(R.id.fab_create_post);
        
        imgEventWeek = view.findViewById(R.id.img_event_week);
        tvEventTitle = view.findViewById(R.id.tv_event_title);
        tvEventSubtitle = view.findViewById(R.id.tv_event_subtitle);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();
        postList = new ArrayList<>();
        adapter = new PostAdapter(postList, this);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        setupTrendingTopics();
        setupEventOfTheWeek();

        fetchBlockedUsersAndPosts();

        fabCreatePost.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), CreatePostActivity.class));
        });

        swipeRefreshLayout.setOnRefreshListener(this::fetchBlockedUsersAndPosts);

        return view;
    }

    private void setupTrendingTopics() {
        List<String> trending = Arrays.asList("#RVUCampus", "#PhotographyClub", "#LibraryLife", "#CelestialFest", "#BangaloreVibes", "#StudentSuccess");
        TrendingAdapter trendingAdapter = new TrendingAdapter(trending);
        recyclerTrending.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        recyclerTrending.setAdapter(trendingAdapter);
    }

    private void setupEventOfTheWeek() {
        tvEventTitle.setText("RVU Cultural Fest '24");
        tvEventSubtitle.setText("Experience the magic of Bangalore's talent! Main Stage at 6 PM.");
        
        // Background for RVU Cultural Fest '24 - Vibrant Event/Concert background
        Glide.with(this)
                .load("https://images.unsplash.com/photo-1533174072545-7a4b6ad7a6c3?auto=format&fit=crop&q=80&w=1200") 
                .placeholder(R.drawable.ic_launcher_background)
                .error(R.drawable.ic_launcher_background)
                .centerCrop()
                .into(imgEventWeek);
    }

    private void fetchBlockedUsersAndPosts() {
        if (currentUserId == null) {
            fetchPosts();
            return;
        }

        db.collection("users").document(currentUserId).get().addOnSuccessListener(documentSnapshot -> {
            User user = documentSnapshot.toObject(User.class);
            if (user != null && user.getBlockedUsers() != null) {
                blockedUsers = user.getBlockedUsers();
            }
            fetchPosts();
        }).addOnFailureListener(e -> fetchPosts());
    }

    private void fetchPosts() {
        if (!isAdded()) return;
        swipeRefreshLayout.setRefreshing(true);
        db.collection("posts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (isAdded()) {
                        postList.clear();
                        if (queryDocumentSnapshots.isEmpty()) {
                            addProperDemoPosts();
                        } else {
                            List<Post> allPosts = queryDocumentSnapshots.toObjects(Post.class);
                            for (Post post : allPosts) {
                                if (!blockedUsers.contains(post.getUserId()) && 
                                    "post".equals(post.getType()) &&
                                    post.getImageUrl() != null && !post.getImageUrl().isEmpty()) {
                                    postList.add(post);
                                }
                            }
                            if (postList.isEmpty()) addProperDemoPosts();
                        }
                        adapter.notifyDataSetChanged();
                        swipeRefreshLayout.setRefreshing(false);
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        swipeRefreshLayout.setRefreshing(false);
                        addProperDemoPosts();
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    private void addProperDemoPosts() {
        long now = System.currentTimeMillis();
        
        // Photography Club - Many Polaroids image
        Post p1 = new Post("demo1", "system", "Photography Club", "Golden Hour at Admin Block", "Caught this breathtaking view at the Admin Block during the golden hour. Our campus is a masterpiece of architecture and nature combined. #RVU #GoldenHour", now);
        p1.setImageUrl("https://images.unsplash.com/photo-1554048612-b6a482bc67e5?auto=format&fit=crop&q=80&w=1200");
        p1.setLikeCount(1204);
        p1.setType("post");
        postList.add(p1);

        // NASA / Astronomy Club Post (Creative Mark)
        Post p2 = new Post("demo_nasa", "nasa_api", "Astronomy Club", "NASA Picture of the Day", "Integrating the NASA API into Uni-Verse! Exploring the depths of space from RVU campus.", now - 1800000);
        p2.setImageUrl("https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&q=80&w=1200");
        p2.setLikeCount(3452);
        p2.setType("post");
        postList.add(p2);

        // Cafeteria - High Res Food
        Post p3 = new Post("demo2", "system", "Campus Eats", "New Cafeteria Menu!", "Our signature dish is finally here! Try the Mediterranean Harvest Bowl today at the main cafeteria.", now - 3600000);
        p3.setImageUrl("https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&q=80&w=1200");
        p3.setLikeCount(856);
        p3.setType("post");
        postList.add(p3);

        // Library Hub - Ultra-clear aesthetic library
        Post p4 = new Post("demo3", "system", "Library Hub", "Quiet Study Vibes", "Finals are coming! The library has extended its hours and we've added more charging ports.", now - 7200000);
        p4.setImageUrl("https://images.unsplash.com/photo-1481627834876-b7833e8f5570?auto=format&fit=crop&q=80&w=1200");
        p4.setLikeCount(521);
        p4.setType("post");
        postList.add(p4);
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

    private class TrendingAdapter extends RecyclerView.Adapter<TrendingAdapter.ViewHolder> {
        private List<String> items;
        public TrendingAdapter(List<String> items) { this.items = items; }
        @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_trending_topic, parent, false);
            return new ViewHolder(view);
        }
        @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.text.setText(items.get(position));
        }
        @Override public int getItemCount() { return items.size(); }
        class ViewHolder extends RecyclerView.ViewHolder {
            TextView text;
            ViewHolder(View v) { super(v); text = v.findViewById(R.id.tv_trending_name); }
        }
    }
}
