package com.universe.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import com.google.firebase.firestore.DocumentSnapshot;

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
import com.universe.activities.BookmarksActivity;
import com.universe.activities.CreatePostActivity;
import com.universe.activities.PostDetailActivity;
import com.universe.activities.SearchPostsActivity;
import com.universe.activities.TrendingPostsActivity;
import com.universe.activities.UserProfileActivity;
import com.universe.adapters.PostAdapter;
import com.universe.models.Post;
import com.universe.models.User;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * HomeFragment — main campus feed.
 *
 * FIXED:
 *   fetchPosts() no longer filters out posts with null imageUrl.
 *   Real posts ALWAYS appear. Demo only when Firestore has zero real posts.
 *
 * ADDED:
 *   Header icons: 🔍 Search | 🔥 Trending | 🔖 Bookmarks
 *   🔥 uses a TextView (emoji) in layout, wired by id btn_trending.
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

    private String NASA_API_KEY = "DEMO_KEY";

    // Header buttons
    private ImageView btnSearch, btnBookmarks;
    private TextView btnTrending; // TextView so we can use 🔥 emoji

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        recyclerView       = view.findViewById(R.id.recycler_home_feed);
        recyclerTrending   = view.findViewById(R.id.recycler_trending);
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_home);
        fabCreatePost      = view.findViewById(R.id.fab_create_post);
        imgEventWeek       = view.findViewById(R.id.img_event_week);
        tvEventTitle       = view.findViewById(R.id.tv_event_title);
        tvEventSubtitle    = view.findViewById(R.id.tv_event_subtitle);

        db            = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();
        postList      = new ArrayList<>();
        adapter       = new PostAdapter(postList, this);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        setupTrendingTopics();
        setupEventOfTheWeek();
        fetchBlockedUsersAndPosts();

        fabCreatePost.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), CreatePostActivity.class)));

        swipeRefreshLayout.setOnRefreshListener(this::fetchBlockedUsersAndPosts);

        // Header icon wiring
        btnSearch    = view.findViewById(R.id.btn_search_posts);
        btnTrending  = view.findViewById(R.id.btn_trending);
        btnBookmarks = view.findViewById(R.id.btn_bookmarks);

        if (btnSearch != null) {
            btnSearch.setOnClickListener(v ->
                    startActivity(new Intent(getActivity(), SearchPostsActivity.class)));
        }
        if (btnTrending != null) {
            btnTrending.setOnClickListener(v ->
                    startActivity(new Intent(getActivity(), TrendingPostsActivity.class)));
        }
        if (btnBookmarks != null) {
            btnBookmarks.setOnClickListener(v ->
                    startActivity(new Intent(getActivity(), BookmarksActivity.class)));
        }

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh feed when returning from CreatePostActivity
        fetchBlockedUsersAndPosts();
    }

    private void setupTrendingTopics() {
        List<String> trending = Arrays.asList(
                "#RVUCampus", "#PhotographyClub", "#LibraryLife",
                "#CelestialFest", "#BangaloreVibes", "#StudentSuccess");
        TrendingTopicAdapter trendingAdapter = new TrendingTopicAdapter(trending);
        recyclerTrending.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        recyclerTrending.setAdapter(trendingAdapter);
    }

    private void setupEventOfTheWeek() {
        tvEventTitle.setText("RVU Cultural Fest '24");
        tvEventSubtitle.setText("Experience the magic of Bangalore's talent! Main Stage at 6 PM.");
        Glide.with(this)
                .load("https://images.unsplash.com/photo-1533174072545-7a4b6ad7a6c3?auto=format&fit=crop&q=80&w=1200")
                .placeholder(R.drawable.ic_launcher_background)
                .error(R.drawable.ic_launcher_background)
                .centerCrop()
                .into(imgEventWeek);
    }

    private void fetchBlockedUsersAndPosts() {
        if (currentUserId == null) { fetchPosts(); return; }
        db.collection("users").document(currentUserId).get()
                .addOnSuccessListener(doc -> {
                    User user = doc.toObject(User.class);
                    if (user != null && user.getBlockedUsers() != null)
                        blockedUsers = user.getBlockedUsers();
                    fetchPosts();
                })
                .addOnFailureListener(e -> fetchPosts());
    }

    /**
     * KEY FIX: removed `&& post.getImageUrl() != null && !post.getImageUrl().isEmpty()`
     * filter that was blocking all real posts from showing in the feed.
     * Posts without images are shown as text-only cards (PostAdapter handles null imageUrl).
     */
    private void fetchPosts() {
        if (!isAdded()) return;
        swipeRefreshLayout.setRefreshing(true);

        db.collection("posts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    if (!isAdded()) return;
                    postList.clear();

                    if (snap.isEmpty()) {
                        addProperDemoPosts();
                    } else {
                        int realCount = 0;
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            Post post = doc.toObject(Post.class);
                            if (post == null) continue;

                            // 🔥 CRITICAL FIX
                            post.setPostId(doc.getId());

                            if (blockedUsers.contains(post.getUserId())) continue;

                            // 🔥 FIX TYPE ISSUE (IMPORTANT)
                            if (post.getType() == null) post.setType("post");

                            // OPTIONAL: if you want only posts
                            // if (!"post".equals(post.getType())) continue;

                            if (post.getTitle() == null && post.getUsername() == null) continue;

                            postList.add(post);
                            realCount++;
                        }
                        if (realCount == 0) addProperDemoPosts();
                    }

                    adapter.notifyDataSetChanged();
                    swipeRefreshLayout.setRefreshing(false);
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    postList.clear();
                    addProperDemoPosts();
                    adapter.notifyDataSetChanged();
                    swipeRefreshLayout.setRefreshing(false);
                });
    }

    private void addProperDemoPosts() {
        long now = System.currentTimeMillis();
        Post p1 = new Post("demo1", "system", "Photography Club", "Golden Hour at Admin Block",
                "Caught this breathtaking view at the Admin Block during the golden hour. #RVU #GoldenHour", now);
        p1.setImageUrl("https://images.unsplash.com/photo-1554048612-b6a482bc67e5?auto=format&fit=crop&q=80&w=1200");
        p1.setLikeCount(1204); p1.setType("post"); postList.add(p1);

        Post p2 = new Post("demo_nasa", "nasa_api", "Astronomy Club", "NASA Picture of the Day",
                "Integrating the NASA API into Uni-Verse! Exploring the depths of space from RVU campus.", now - 1800000);
        p2.setImageUrl("https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&q=80&w=1200");
        p2.setLikeCount(3452); p2.setType("post"); postList.add(p2);

        Post p3 = new Post("demo2", "system", "Campus Eats", "New Cafeteria Menu!",
                "Our signature dish is finally here! Try the Mediterranean Harvest Bowl today.", now - 3600000);
        p3.setImageUrl("https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&q=80&w=1200");
        p3.setLikeCount(856); p3.setType("post"); postList.add(p3);

        Post p4 = new Post("demo3", "system", "Library Hub", "Quiet Study Vibes",
                "Finals are coming! The library has extended hours and added charging ports.", now - 7200000);
        p4.setImageUrl("https://images.unsplash.com/photo-1481627834876-b7833e8f5570?auto=format&fit=crop&q=80&w=1200");
        p4.setLikeCount(521); p4.setType("post"); postList.add(p4);
    }

    @Override public void onPostClick(Post post) {
        Intent i = new Intent(getActivity(), PostDetailActivity.class);
        i.putExtra("post", post); startActivity(i);
    }

    @Override public void onProfileClick(String userId) {
        Intent i = new Intent(getActivity(), UserProfileActivity.class);
        i.putExtra("userId", userId); startActivity(i);
    }

    // Inner trending chips adapter (unchanged from original)
    private class TrendingTopicAdapter extends RecyclerView.Adapter<TrendingTopicAdapter.VH> {
        private List<String> items;
        TrendingTopicAdapter(List<String> items) { this.items = items; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup parent, int vt) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_trending_topic, parent, false);
            return new VH(v);
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) { h.text.setText(items.get(pos)); }
        @Override public int getItemCount() { return items.size(); }
        class VH extends RecyclerView.ViewHolder {
            TextView text;
            VH(View v) { super(v); text = v.findViewById(R.id.tv_trending_name); }
        }
    }
}
