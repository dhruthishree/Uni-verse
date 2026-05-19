package com.universe.adapters;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.activities.CreatePostActivity;
import com.universe.activities.PostDetailActivity;
import com.universe.activities.TrendingPostsActivity;
import com.universe.managers.BookmarkManager;
import com.universe.models.Post;
import com.universe.models.Report;
import com.universe.utils.TimeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * PostAdapter — displays posts with interactions (like, comment, bookmark, report).
 * Integrated with owner menus and trending score sync.
 */
public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {

    private List<Post> postList;
    private OnPostClickListener listener;
    private String currentUserId;

    public interface OnPostClickListener {
        void onPostClick(Post post);
        void onProfileClick(String userId);
    }

    public PostAdapter(List<Post> postList, OnPostClickListener listener) {
        this.postList      = postList;
        this.listener      = listener;
        this.currentUserId = FirebaseAuth.getInstance().getUid();
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post post  = postList.get(position);
        Context ctx = holder.itemView.getContext();

        holder.userName.setText(post.getUsername() != null ? post.getUsername() : "");
        holder.postTitle.setText(post.getTitle() != null ? post.getTitle() : "");
        holder.postDesc.setText(post.getDescription() != null ? post.getDescription() : "");
        holder.likeCount.setText(post.getLikeCount() + " likes");

        if (holder.postTimestamp != null) {
            holder.postTimestamp.setText(TimeUtils.getRelativeTime(post.getTimestamp()));
        }

        // Verified Badge logic
        FirebaseFirestore.getInstance().collection("users").document(post.getUserId()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Boolean isVerified = doc.getBoolean("isVerified");
                        if (isVerified != null && isVerified) {
                            holder.userName.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_verified, 0);
                            holder.userName.setCompoundDrawablePadding(8);
                        } else {
                            holder.userName.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
                        }
                    }
                });

        // Like status check
        boolean isLiked = post.getLikedBy() != null && currentUserId != null && post.getLikedBy().contains(currentUserId);
        holder.btnLike.setColorFilter(isLiked ? Color.RED : ctx.getResources().getColor(R.color.primary));

        // Bookmark visual state
        if (holder.btnBookmark != null && post.getPostId() != null) {
            BookmarkManager.isPostSaved(post.getPostId(), isSaved ->
                    updateBookmarkIcon(holder.btnBookmark, isSaved));
        }

        // Edit/Delete/Report menu
        if (holder.btnMore != null) {
            String postOwnerId = post.getUserId();
            boolean isOwner    = currentUserId != null && postOwnerId != null && currentUserId.equals(postOwnerId);

            holder.btnMore.setOnClickListener(v -> {
                PopupMenu popup = new PopupMenu(ctx, holder.btnMore);
                if (isOwner) {
                    popup.getMenu().add(0, 1, 0, "✏️  Edit post");
                    popup.getMenu().add(0, 2, 1, "🗑️  Delete post");
                }
                popup.getMenu().add(0, 3, 2, "🚩  Report post");
                
                popup.setOnMenuItemClickListener(item -> {
                    if (item.getItemId() == 1) {
                        Intent intent = new Intent(ctx, CreatePostActivity.class);
                        intent.putExtra("post", post);
                        intent.putExtra("mode", "edit");
                        ctx.startActivity(intent);
                        return true;
                    } else if (item.getItemId() == 2) {
                        new AlertDialog.Builder(ctx)
                                .setTitle("Delete Post")
                                .setMessage("This cannot be undone. Delete this post?")
                                .setPositiveButton("Delete", (d, w) -> {
                                    if (post.getPostId() == null) return;
                                    FirebaseFirestore.getInstance()
                                            .collection("posts")
                                            .document(post.getPostId())
                                            .delete()
                                            .addOnSuccessListener(unused -> {
                                                int idx = postList.indexOf(post);
                                                if (idx >= 0) {
                                                    postList.remove(idx);
                                                    notifyItemRemoved(idx);
                                                    notifyItemRangeChanged(idx, postList.size());
                                                }
                                                Toast.makeText(ctx, "Post deleted", Toast.LENGTH_SHORT).show();
                                            });
                                })
                                .setNegativeButton("Cancel", null)
                                .show();
                        return true;
                    } else if (item.getItemId() == 3) {
                        showReportDialog(post, ctx);
                        return true;
                    }
                    return false;
                });
                popup.show();
            });
        }

        // Image loading
        if (post.getImageUrl() != null && !post.getImageUrl().isEmpty()) {
            holder.postImage.setVisibility(View.VISIBLE);
            Glide.with(ctx)
                    .load(post.getImageUrl())
                    .centerCrop()
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.bg_gradient)
                    .error(R.drawable.bg_gradient)
                    .into(holder.postImage);
        } else {
            holder.postImage.setVisibility(View.GONE);
        }

        // Profile click
        View.OnClickListener profileClick = v -> {
            if (post.getUserId() != null) listener.onProfileClick(post.getUserId());
        };
        holder.userImage.setOnClickListener(profileClick);
        holder.userName.setOnClickListener(profileClick);

        // Post detail click
        holder.itemView.setOnClickListener(v -> listener.onPostClick(post));

        // Like logic
        holder.btnLike.setOnClickListener(v -> {
            if (currentUserId == null || post.getPostId() == null) return;
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            boolean currentlyLiked = post.getLikedBy() != null && post.getLikedBy().contains(currentUserId);
            if (currentlyLiked) {
                db.collection("posts").document(post.getPostId())
                        .update("likedBy", FieldValue.arrayRemove(currentUserId),
                                "likeCount", FieldValue.increment(-1));
                post.getLikedBy().remove(currentUserId);
                post.setLikeCount(post.getLikeCount() - 1);
                TrendingPostsActivity.syncScore(post.getPostId(), db);
            } else {
                if (post.getLikedBy() == null) post.setLikedBy(new ArrayList<>());
                db.collection("posts").document(post.getPostId())
                        .update("likedBy", FieldValue.arrayUnion(currentUserId),
                                "likeCount", FieldValue.increment(1));
                post.getLikedBy().add(currentUserId);
                post.setLikeCount(post.getLikeCount() + 1);
                TrendingPostsActivity.syncScore(post.getPostId(), db);
            }
            notifyItemChanged(position);
        });

        // Share post
        if (holder.btnShare != null) {
            holder.btnShare.setOnClickListener(v -> {
                String shareText = "Check this post on Uni-Verse!\n\n"
                        + (post.getTitle() != null ? post.getTitle() : "") + "\n"
                        + (post.getDescription() != null ? post.getDescription() : "");
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                ctx.startActivity(Intent.createChooser(shareIntent, "Share via"));
            });
        }

        // Bookmark toggle
        if (holder.btnBookmark != null && post.getPostId() != null) {
            holder.btnBookmark.setOnClickListener(v -> {
                BookmarkManager.isPostSaved(post.getPostId(), isSaved -> {
                    if (isSaved) {
                        BookmarkManager.unsavePost(post.getPostId());
                        updateBookmarkIcon(holder.btnBookmark, false);
                        Toast.makeText(ctx, "Removed from bookmarks", Toast.LENGTH_SHORT).show();
                    } else {
                        BookmarkManager.savePost(post.getPostId());
                        updateBookmarkIcon(holder.btnBookmark, true);
                        Toast.makeText(ctx, "🔖 Bookmarked!", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        }
    }

    private void updateBookmarkIcon(ImageView btn, boolean isSaved) {
        if (isSaved) {
            btn.setImageResource(android.R.drawable.btn_star_big_on);
            btn.setColorFilter(0xFFFF9800); 
        } else {
            btn.setImageResource(android.R.drawable.btn_star_big_off);
            btn.setColorFilter(0xFF9E9E9E); 
        }
    }

    private void showReportDialog(Post post, Context context) {
        String[] reasons = {"Spam", "Harassment", "Inappropriate Content", "Misinformation"};
        new MaterialAlertDialogBuilder(context)
                .setTitle("Report Post")
                .setItems(reasons, (dialog, which) -> {
                    submitReport(post, reasons[which], context);
                }).show();
    }

    private void submitReport(Post post, String reason, Context context) {
        if (currentUserId == null) return;
        String reportId = UUID.randomUUID().toString();
        Report report = new Report(reportId, currentUserId, post.getPostId(), "post", reason, System.currentTimeMillis());
        FirebaseFirestore.getInstance().collection("reports").document(reportId).set(report)
                .addOnSuccessListener(aVoid -> Toast.makeText(context, "Reported successfully", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(context, "Report failed", Toast.LENGTH_SHORT).show());
    }

    @Override
    public int getItemCount() { return postList.size(); }

    static class PostViewHolder extends RecyclerView.ViewHolder {
        CircleImageView userImage;
        TextView userName, postTitle, postDesc, likeCount, postTimestamp, btnMore;
        ImageView postImage, btnLike, btnComment, btnShare, btnBookmark;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            userImage     = itemView.findViewById(R.id.post_user_image);
            userName      = itemView.findViewById(R.id.post_user_name);
            postImage     = itemView.findViewById(R.id.post_display_image);
            postTitle     = itemView.findViewById(R.id.post_display_title);
            postDesc      = itemView.findViewById(R.id.post_display_desc);
            likeCount     = itemView.findViewById(R.id.post_like_count);
            btnLike       = itemView.findViewById(R.id.btn_like);
            btnComment    = itemView.findViewById(R.id.btn_comment);
            btnShare      = itemView.findViewById(R.id.btn_share);
            btnBookmark   = itemView.findViewById(R.id.btn_bookmark);
            postTimestamp = itemView.findViewById(R.id.post_timestamp);
            btnMore       = itemView.findViewById(R.id.btn_more);
        }
    }
}
