package com.universe.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.universe.R;
import com.universe.adapters.CommentAdapter;
import com.universe.models.Comment;
import com.universe.models.Post;
import com.universe.models.User;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import de.hdodenhof.circleimageview.CircleImageView;

public class PostDetailActivity extends AppCompatActivity {

    private CircleImageView userImage;
    private TextView userName, postTitle, postDescription, likeCountText, timestampText;
    private ImageView postImage, likeIcon, btnSendComment;
    private View btnLike;
    private EditText etComment;
    private RecyclerView recyclerComments;
    private CommentAdapter commentAdapter;
    private List<Comment> commentList;

    private FirebaseFirestore db;
    private String currentUserId, currentUserName;
    private Post post;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_detail);

        Toolbar toolbar = findViewById(R.id.detail_toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        userImage = findViewById(R.id.detail_user_image);
        userName = findViewById(R.id.detail_user_name);
        postTitle = findViewById(R.id.detail_post_title);
        postDescription = findViewById(R.id.detail_post_description);
        likeCountText = findViewById(R.id.txt_detail_like_count);
        timestampText = findViewById(R.id.detail_timestamp);
        postImage = findViewById(R.id.detail_post_image);
        likeIcon = findViewById(R.id.img_detail_like);
        btnLike = findViewById(R.id.btn_detail_like);
        etComment = findViewById(R.id.et_comment);
        btnSendComment = findViewById(R.id.btn_send_comment);
        recyclerComments = findViewById(R.id.recycler_comments);

        post = (Post) getIntent().getSerializableExtra("post");

        if (post != null) {
            displayPostDetails();
            setupLikeFeature();
            setupComments();
            fetchCurrentUserName();
        }
    }

    private void fetchCurrentUserName() {
        if (currentUserId != null) {
            db.collection("users").document(currentUserId).get().addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    currentUserName = doc.getString("username");
                }
            });
        }
    }

    private void displayPostDetails() {
        userName.setText(post.getUsername());
        postTitle.setText(post.getTitle());
        postDescription.setText(post.getDescription());
        likeCountText.setText(post.getLikeCount() + " likes");
        
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        timestampText.setText(sdf.format(new Date(post.getTimestamp())));

        if (post.getImageUrl() != null && !post.getImageUrl().isEmpty()) {
            postImage.setVisibility(View.VISIBLE);
            Glide.with(this).load(post.getImageUrl()).placeholder(R.drawable.bg_gradient).into(postImage);
        }

        db.collection("users").document(post.getUserId()).get().addOnSuccessListener(documentSnapshot -> {
            User user = documentSnapshot.toObject(User.class);
            if (user != null && user.getProfileImageUrl() != null) {
                Glide.with(this).load(user.getProfileImageUrl()).placeholder(R.drawable.ic_person).into(userImage);
            }
        });
    }

    private void setupLikeFeature() {
        updateLikeUI();
        btnLike.setOnClickListener(v -> {
            if (post.getLikedBy() != null && post.getLikedBy().contains(currentUserId)) {
                db.collection("posts").document(post.getPostId())
                        .update("likedBy", FieldValue.arrayRemove(currentUserId),
                                "likeCount", FieldValue.increment(-1))
                        .addOnSuccessListener(aVoid -> {
                            post.getLikedBy().remove(currentUserId);
                            post.setLikeCount(post.getLikeCount() - 1);
                            updateLikeUI();
                        });
            } else {
                if (post.getLikedBy() == null) post.setLikedBy(new ArrayList<>());
                db.collection("posts").document(post.getPostId())
                        .update("likedBy", FieldValue.arrayUnion(currentUserId),
                                "likeCount", FieldValue.increment(1))
                        .addOnSuccessListener(aVoid -> {
                            post.getLikedBy().add(currentUserId);
                            post.setLikeCount(post.getLikeCount() + 1);
                            updateLikeUI();
                        });
            }
        });
    }

    private void updateLikeUI() {
        likeCountText.setText(post.getLikeCount() + " likes");
        if (post.getLikedBy() != null && post.getLikedBy().contains(currentUserId)) {
            likeIcon.setImageResource(android.R.drawable.btn_star_big_on);
        } else {
            likeIcon.setImageResource(android.R.drawable.btn_star_big_off);
        }
    }

    private void setupComments() {
        commentList = new ArrayList<>();
        commentAdapter = new CommentAdapter(commentList);
        recyclerComments.setLayoutManager(new LinearLayoutManager(this));
        recyclerComments.setAdapter(commentAdapter);

        db.collection("posts").document(post.getPostId()).collection("comments")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        commentList.clear();
                        commentList.addAll(value.toObjects(Comment.class));
                        if (commentList.isEmpty() && post.getPostId().startsWith("demo")) {
                            addDemoComments();
                        }
                        commentAdapter.notifyDataSetChanged();
                    }
                });

        btnSendComment.setOnClickListener(v -> {
            String text = etComment.getText().toString().trim();
            if (!text.isEmpty()) {
                postComment(text);
            }
        });
    }

    private void addDemoComments() {
        commentList.add(new Comment("sys1", "Prof. Brown", "Excellent question! This topic is very relevant today.", System.currentTimeMillis() - 500000));
        commentList.add(new Comment("sys2", "Student Council", "We're discussing this in our next meeting too.", System.currentTimeMillis() - 100000));
    }

    private void postComment(String text) {
        if (currentUserId == null) return;
        
        // Use a fallback if username isn't fetched yet
        String name = (currentUserName != null) ? currentUserName : "User";
        
        Comment comment = new Comment(currentUserId, name, text, System.currentTimeMillis());
        db.collection("posts").document(post.getPostId()).collection("comments")
                .add(comment)
                .addOnSuccessListener(documentReference -> {
                    etComment.setText("");
                    Toast.makeText(this, "Comment posted!", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
