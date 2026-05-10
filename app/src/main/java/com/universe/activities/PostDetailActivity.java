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
import com.google.firebase.firestore.QueryDocumentSnapshot;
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

/**
 * PostDetailActivity — view post, like, comment.
 *
 * CHANGED (minimal, original logic untouched):
 *   1. setupComments() now uses new CommentAdapter(commentList, post.getPostId())
 *      so the adapter knows the Firestore path for deleting comments.
 *   2. When fetching comments from Firestore, each Comment gets its
 *      document ID set via comment.setCommentId(doc.getId()).
 *      Without this, the delete button in CommentAdapter can't find
 *      which Firestore document to delete.
 *
 * All original like logic, displayPostDetails(), postComment() — unchanged.
 */
public class PostDetailActivity extends AppCompatActivity {

    // ORIGINAL fields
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

        db            = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        // ORIGINAL: bind all views
        userImage        = findViewById(R.id.detail_user_image);
        userName         = findViewById(R.id.detail_user_name);
        postTitle        = findViewById(R.id.detail_post_title);
        postDescription  = findViewById(R.id.detail_post_description);
        likeCountText    = findViewById(R.id.txt_detail_like_count);
        timestampText    = findViewById(R.id.detail_timestamp);
        postImage        = findViewById(R.id.detail_post_image);
        likeIcon         = findViewById(R.id.img_detail_like);
        btnLike          = findViewById(R.id.btn_detail_like);
        etComment        = findViewById(R.id.et_comment);
        btnSendComment   = findViewById(R.id.btn_send_comment);
        recyclerComments = findViewById(R.id.recycler_comments);

        post = (Post) getIntent().getSerializableExtra("post");

        if (post != null) {
            displayPostDetails();
            setupLikeFeature();
            setupComments();       // CHANGED: now sets commentId on each comment
            fetchCurrentUserName();
        }
    }

    // ORIGINAL — unchanged
    private void fetchCurrentUserName() {
        if (currentUserId != null) {
            db.collection("users").document(currentUserId).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) currentUserName = doc.getString("username");
                    });
        }
    }

    // ORIGINAL — unchanged
    private void displayPostDetails() {
        userName.setText(post.getUsername());
        postTitle.setText(post.getTitle());
        postDescription.setText(post.getDescription());
        likeCountText.setText(post.getLikeCount() + " likes");

        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        timestampText.setText(sdf.format(new Date(post.getTimestamp())));

        if (post.getImageUrl() != null && !post.getImageUrl().isEmpty()) {
            postImage.setVisibility(View.VISIBLE);
            Glide.with(this).load(post.getImageUrl())
                    .placeholder(R.drawable.bg_gradient).into(postImage);
        }

        if (post.getUserId() != null) {
            db.collection("users").document(post.getUserId()).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null && user.getProfileImageUrl() != null) {
                            Glide.with(this).load(user.getProfileImageUrl())
                                    .placeholder(R.drawable.ic_person).into(userImage);
                        }
                    });
        }
    }

    // ORIGINAL — unchanged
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

    // ORIGINAL — unchanged
    private void updateLikeUI() {
        likeCountText.setText(post.getLikeCount() + " likes");
        if (post.getLikedBy() != null && post.getLikedBy().contains(currentUserId)) {
            likeIcon.setImageResource(android.R.drawable.btn_star_big_on);
        } else {
            likeIcon.setImageResource(android.R.drawable.btn_star_big_off);
        }
    }

    /**
     * CHANGED:
     *   - Uses CommentAdapter(commentList, post.getPostId()) so delete path is known.
     *   - Manually iterates documents to set comment.setCommentId(doc.getId())
     *     because toObjects() doesn't populate non-Firestore-field properties.
     */
    private void setupComments() {
        commentList    = new ArrayList<>();
        // CHANGED: pass postId so adapter can build delete path
        commentAdapter = new CommentAdapter(commentList, post.getPostId());
        recyclerComments.setLayoutManager(new LinearLayoutManager(this));
        recyclerComments.setAdapter(commentAdapter);

        db.collection("posts").document(post.getPostId())
                .collection("comments")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        commentList.clear();

                        // CHANGED: iterate documents to set commentId from doc.getId()
                        for (QueryDocumentSnapshot doc : value) {
                            Comment comment = doc.toObject(Comment.class);
                            comment.setCommentId(doc.getId()); // ← KEY FIX for delete
                            commentList.add(comment);
                        }

                        // ORIGINAL: demo comments for demo posts
                        if (commentList.isEmpty() && post.getPostId() != null
                                && post.getPostId().startsWith("demo")) {
                            addDemoComments();
                        }

                        commentAdapter.notifyDataSetChanged();
                    }
                });

        btnSendComment.setOnClickListener(v -> {
            String text = etComment.getText().toString().trim();
            if (!text.isEmpty()) postComment(text);
        });
    }

    // ORIGINAL — unchanged
    private void addDemoComments() {
        commentList.add(new Comment("sys1", "Prof. Brown",
                "Excellent question! This topic is very relevant today.",
                System.currentTimeMillis() - 500000));
        commentList.add(new Comment("sys2", "Student Council",
                "We're discussing this in our next meeting too.",
                System.currentTimeMillis() - 100000));
    }

    // ORIGINAL — unchanged
    private void postComment(String text) {
        if (currentUserId == null) return;
        String name = (currentUserName != null) ? currentUserName : "User";
        Comment comment = new Comment(currentUserId, name, text, System.currentTimeMillis());
        db.collection("posts").document(post.getPostId()).collection("comments")
                .add(comment)
                .addOnSuccessListener(ref -> {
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
