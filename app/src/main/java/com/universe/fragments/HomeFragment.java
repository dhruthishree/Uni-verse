package com.universe.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bumptech.glide.Glide;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.universe.R;
import com.universe.activities.ArchiveActivity;
import com.universe.activities.BookmarksActivity;
import com.universe.activities.CreatePostActivity;
import com.universe.activities.PostDetailActivity;
import com.universe.activities.SearchPostsActivity;
import com.universe.activities.TrendingPostsActivity;
import com.universe.activities.UploadActivity;
import com.universe.activities.UserProfileActivity;
import com.universe.adapters.PostAdapter;
import com.universe.models.Post;
import com.universe.models.User;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * HomeFragment displays the main campus feed with images.
 * Integrated with Search, Trending, Bookmarks, and Quick Actions for PYQs.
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
    private View cardArchive, cardUpload;

    // Header buttons
    private ImageView btnSearch, btnBookmarks;
    private TextView btnTrending; 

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

        cardArchive = view.findViewById(R.id.card_pyq_archive);
        cardUpload = view.findViewById(R.id.card_upload_pyq);

        db            = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();
        postList      = new ArrayList<>();
        adapter       = new PostAdapter(postList, this);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        setupTrendingTopics();
        setupEventOfTheWeek();
        setupQuickActions();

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
        fetchBlockedUsersAndPosts();
    }

    private void setupQuickActions() {
        if (cardArchive != null) {
            cardArchive.setOnClickListener(v -> {
                startActivity(new Intent(getActivity(), ArchiveActivity.class));
            });
        }
        if (cardUpload != null) {
            cardUpload.setOnClickListener(v -> {
                startActivity(new Intent(getActivity(), UploadActivity.class));
            });
        }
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

    private void fetchPosts() {
        if (!isAdded()) return;
        swipeRefreshLayout.setRefreshing(true);

        // Fetch without orderBy to avoid index requirements, then sort locally
        db.collection("posts")
                .get()
                .addOnSuccessListener(snap -> {
                    if (!isAdded()) return;
                    postList.clear();

                    List<Post> fetched = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Post post = doc.toObject(Post.class);
                        if (post == null) continue;

                        post.setPostId(doc.getId());

                        if (blockedUsers.contains(post.getUserId())) continue;

                        if (post.getType() == null) post.setType("post");

                        // Show if it has content
                        if (post.getTitle() != null || post.getDescription() != null) {
                            fetched.add(post);
                        }
                    }

                    // Local sort by timestamp DESC
                    Collections.sort(fetched, new Comparator<Post>() {
                        @Override
                        public int compare(Post a, Post b) {
                            return Long.compare(b.getTimestamp(), a.getTimestamp());
                        }
                    });
                    postList.addAll(fetched);

                    // Always add campus demo posts at the end to keep the feed lively
                    addProperDemoPosts();

                    adapter.notifyDataSetChanged();
                    swipeRefreshLayout.setRefreshing(false);
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    postList.clear();
                    addProperDemoPosts();
                    adapter.notifyDataSetChanged();
                    swipeRefreshLayout.setRefreshing(false);
                    if (e.getMessage() != null && e.getMessage().contains("PERMISSION_DENIED")) {
                        Toast.makeText(getContext(), "Feed restricted. Check Firebase Rules.", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(getContext(), "Showing offline feed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void addProperDemoPosts() {
        long now = System.currentTimeMillis();
        
        Post p1 = new Post("demo1", "system", "Photography Club", "Golden Hour at Admin Block", "Caught this breathtaking view at the Admin Block during the golden hour. Join our photowalk! 📸", now);
        p1.setImageUrl("https://images.unsplash.com/photo-1554048612-b6a482bc67e5?auto=format&fit=crop&q=80&w=1200");
        p1.setLikeCount(1204); postList.add(p1);

        Post p5 = new Post("demo5", "system", "Music Dept", "New Elective: Guitar Basics", "Enrollments for 'Strings & Soul' elective are open. Limited slots! 🎸", now - 600000);
        p5.setImageUrl("https://images.unsplash.com/photo-1510915361894-db8b60106cb1?auto=format&fit=crop&q=80&w=1200");
        p5.setLikeCount(452); postList.add(p5);

        Post p6 = new Post("demo6", "system", "Rhythm Club", "Drums Workshop 🥁", "Master the beats this weekend in the auditorium. Open to all!", now - 1200000);
        p6.setImageUrl("https://images.unsplash.com/photo-1519892300165-cb5542fb47c7?auto=format&fit=crop&q=80&w=1200");
        p6.setLikeCount(389); postList.add(p6);

        Post p7 = new Post("demo7", "system", "Campus Buzz", "Who is the mystery pianist?", "Someone plays the piano in the music room at 11 PM every night. The talent is insane! Who is it? 🎹", now - 1800000);
        p7.setImageUrl("https://images.unsplash.com/photo-1520523839897-bd0b52f945a0?auto=format&fit=crop&q=80&w=1200");
        p7.setLikeCount(2105); postList.add(p7);

        Post p8 = new Post("demo8", "system", "Foodie", "Wait, the coffee price went up?!", "Wasn't the cold coffee 40 rupees yesterday? Now it's 55? This is a campus-wide crisis! ☕️", now - 3600000);
        p8.setImageUrl("https://images.unsplash.com/photo-1541167760496-162955ed8a9f?auto=format&fit=crop&q=80&w=1200");
        p8.setLikeCount(5672); postList.add(p8);

        Post p9 = new Post("demo9", "system", "Fashion Society", "Outfit of the Day: Fusion Wear", "Saw so many amazing fusion outfits today near the amphitheater. The campus style is evolving! ✨", now - 7200000);
        p9.setImageUrl("https://images.unsplash.com/photo-1523381210434-271e8be1f52b?auto=format&fit=crop&q=80&w=1200");
        p9.setLikeCount(1521); postList.add(p9);

        Post p10 = new Post("demo10", "system", "Sports Central", "That last minute goal! ⚽️", "Did you see the final 10 seconds of the inter-branch match? Civil vs CSE was legendary!", now - 14400000);
        p10.setImageUrl("https://images.unsplash.com/photo-1574629810360-7efbbe195018?auto=format&fit=crop&q=80&w=1200");
        p10.setLikeCount(892); postList.add(p10);

        Post p11 = new Post("demo11", "system", "Art Club", "Mural Painting in Progress", "We are transforming the back wall of Block B. Come help us paint tomorrow! 🎨", now - 21600000);
        p11.setImageUrl("https://images.unsplash.com/photo-1525909002-1b05e0c869d8?auto=format&fit=crop&q=80&w=1200");
        p11.setLikeCount(643); postList.add(p11);

        Post p12 = new Post("demo12", "system", "Gaming Soc", "Late Night Valorant Tournament", "The ping was high but the energy was higher! GG to all teams. 🎮", now - 43200000);
        p12.setImageUrl("https://images.unsplash.com/photo-1542751371-adc38448a05e?auto=format&fit=crop&q=80&w=1200");
        p12.setLikeCount(3412); postList.add(p12);

        Post p13 = new Post("demo13", "system", "Environment Cell", "Tree Plantation Drive", "Planted 50 saplings today. Let's make the campus greener! 🌿", now - 86400000);
        p13.setImageUrl("https://images.unsplash.com/photo-1542601906990-b4d3fb773b09?auto=format&fit=crop&q=80&w=1200");
        p13.setLikeCount(721); postList.add(p13);

        Post p14 = new Post("demo14", "system", "Tech News", "Uni-Verse App Launch! 🚀", "Our very own campus app is finally live. Explore and connect with your peers like never before!", now - 172800000);
        p14.setImageUrl("https://images.unsplash.com/photo-1512428559087-560fa5ceab42?auto=format&fit=crop&q=80&w=1200");
        p14.setLikeCount(9999); postList.add(p14);
    }

    @Override public void onPostClick(Post post) {
        Intent i = new Intent(getActivity(), PostDetailActivity.class);
        i.putExtra("post", post); startActivity(i);
    }

    @Override public void onProfileClick(String userId) {
        Intent i = new Intent(getActivity(), UserProfileActivity.class);
        i.putExtra("userId", userId); startActivity(i);
    }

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
