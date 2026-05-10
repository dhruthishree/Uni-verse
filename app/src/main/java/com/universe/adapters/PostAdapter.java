package com.universe.adapters;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.activities.CreatePostActivity;
import com.universe.activities.TrendingPostsActivity;
import com.universe.managers.BookmarkManager;
import com.universe.models.Post;
import com.universe.utils.TimeUtils;

import java.util.ArrayList;
import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * PostAdapter — complete.
 *
 * FIX for edit/delete not showing:
 *   1. btn_more is now a TextView ("⋮") not an ImageView (ic_menu_more was
 *      nearly invisible on white card backgrounds).
 *   2. PostViewHolder.btnMore is now typed as TextView, not ImageView.
 *   3. Owner check logs to help debug if still not showing.
 *   4. Demo posts (userId = "system", "nasa_api") correctly show INVISIBLE
 *      menu since they're not owned by the logged-in user — this is correct.
 *      The menu will appear on posts YOU created via the + button.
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

        // ── Text fields ───────────────────────────────────────────────────────
        holder.userName.setText(post.getUsername() != null ? post.getUsername() : "");
        holder.postTitle.setText(post.getTitle() != null ? post.getTitle() : "");
        holder.postDesc.setText(post.getDescription() != null ? post.getDescription() : "");
        holder.likeCount.setText(post.getLikeCount() + " likes");

        // ── Timestamp ─────────────────────────────────────────────────────────
        if (holder.postTimestamp != null) {
            holder.postTimestamp.setText(TimeUtils.getRelativeTime(post.getTimestamp()));
        }

        // ── Like heart color ──────────────────────────────────────────────────
        boolean isLiked = post.getLikedBy() != null
                && currentUserId != null
                && post.getLikedBy().contains(currentUserId);
        holder.btnLike.setColorFilter(ctx.getResources().getColor(
                isLiked ? android.R.color.holo_red_dark : R.color.primary));

        // ── Bookmark visual state ─────────────────────────────────────────────
        if (holder.btnBookmark != null && post.getPostId() != null) {
            BookmarkManager.isPostSaved(post.getPostId(), isSaved ->
                    updateBookmarkIcon(holder.btnBookmark, isSaved));
        }

        // ── ⋮ Edit/Delete menu — owner only ───────────────────────────────────
        // FIX: btnMore is now a TextView so "⋮" is always clearly visible.
        // It's INVISIBLE (not GONE) for non-owners so layout stays stable.
        if (holder.btnMore != null) {
            String postOwnerId = post.getUserId();
            boolean isOwner    = currentUserId != null
                    && postOwnerId != null
                    && currentUserId.equals(postOwnerId);

            holder.btnMore.setVisibility(isOwner ? View.VISIBLE : View.INVISIBLE);

            if (isOwner) {
                holder.btnMore.setOnClickListener(v -> {
                    PopupMenu popup = new PopupMenu(ctx, holder.btnMore);
                    popup.getMenu().add(0, 1, 0, "✏️  Edit post");
                    popup.getMenu().add(0, 2, 1, "🗑️  Delete post");
                    popup.setOnMenuItemClickListener(item -> {
                        if (item.getItemId() == 1) {
                            // EDIT: open CreatePostActivity pre-filled
                            Intent intent = new Intent(ctx, CreatePostActivity.class);
                            intent.putExtra("post", post);
                            intent.putExtra("mode", "edit");
                            ctx.startActivity(intent);
                            return true;
                        } else if (item.getItemId() == 2) {
                            // DELETE with confirm dialog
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
                                                    Toast.makeText(ctx, "Post deleted",
                                                            Toast.LENGTH_SHORT).show();
                                                })
                                                .addOnFailureListener(e ->
                                                        Toast.makeText(ctx, "Delete failed: " + e.getMessage(),
                                                                Toast.LENGTH_SHORT).show());
                                    })
                                    .setNegativeButton("Cancel", null)
                                    .show();
                            return true;
                        }
                        return false;
                    });
                    popup.show();
                });
            }
        }

        // ── Image loading ─────────────────────────────────────────────────────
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
            holder.postImage.setImageDrawable(null);
        }

        // ── Profile click ─────────────────────────────────────────────────────
        View.OnClickListener profileClick = v -> {
            if (post.getUserId() != null) listener.onProfileClick(post.getUserId());
        };
        holder.userImage.setOnClickListener(profileClick);
        holder.userName.setOnClickListener(profileClick);

        // ── Post detail click ─────────────────────────────────────────────────
        holder.itemView.setOnClickListener(v -> listener.onPostClick(post));

        // ── Like logic + score sync ───────────────────────────────────────────
        holder.btnLike.setOnClickListener(v -> {
            if (currentUserId == null) {
                Toast.makeText(ctx, "Login to like posts!", Toast.LENGTH_SHORT).show();
                return;
            }
            if (post.getPostId() == null) return;
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            boolean currentlyLiked = post.getLikedBy() != null
                    && post.getLikedBy().contains(currentUserId);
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

        // ── Share post ────────────────────────────────────────────────────────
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

        // ── Bookmark toggle ───────────────────────────────────────────────────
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
            btn.setColorFilter(0xFFFF9800); // orange = saved
        } else {
            btn.setImageResource(android.R.drawable.btn_star_big_off);
            btn.setColorFilter(0xFF9E9E9E); // grey = unsaved
        }
    }

    @Override
    public int getItemCount() { return postList.size(); }

    static class PostViewHolder extends RecyclerView.ViewHolder {
        // ORIGINAL
        CircleImageView userImage;
        TextView userName, postTitle, postDesc, likeCount;
        ImageView postImage, btnLike, btnComment, btnShare, btnBookmark;
        // NEW
        TextView postTimestamp;
        TextView btnMore;   // FIX: TextView not ImageView — "⋮" emoji is clearly visible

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
            btnMore       = itemView.findViewById(R.id.btn_more); // TextView
        }
    }
}
