package com.universe.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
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
import com.universe.models.Post;

import java.util.ArrayList;
import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * Modern Instagram-style Adapter for the Social Feed.
 * Optimised for high-quality image loading and real-time likes.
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
        this.postList = postList;
        this.listener = listener;
        this.currentUserId = FirebaseAuth.getInstance().getUid();
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post post = postList.get(position);
        
        holder.userName.setText(post.getUsername());
        holder.postTitle.setText(post.getTitle());
        holder.postDesc.setText(post.getDescription());
        holder.likeCount.setText(post.getLikeCount() + " likes");

        // Like status check - Heart turns RED if liked
        boolean isLiked = post.getLikedBy() != null && currentUserId != null && post.getLikedBy().contains(currentUserId);
        if (isLiked) {
            holder.btnLike.setImageResource(R.drawable.ic_heart);
            holder.btnLike.setColorFilter(holder.itemView.getContext().getResources().getColor(android.R.color.holo_red_dark));
        } else {
            holder.btnLike.setImageResource(R.drawable.ic_heart);
            holder.btnLike.setColorFilter(holder.itemView.getContext().getResources().getColor(R.color.primary));
        }

        // Load post image with High Quality settings
        if (post.getImageUrl() != null && !post.getImageUrl().isEmpty()) {
            holder.postImage.setVisibility(View.VISIBLE);
            Glide.with(holder.itemView.getContext())
                    .load(post.getImageUrl())
                    .centerCrop()
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.bg_gradient)
                    .error(R.drawable.bg_gradient)
                    .into(holder.postImage);
        } else {
            holder.postImage.setVisibility(View.GONE);
        }

        // Handle profile click
        View.OnClickListener profileClickListener = v -> listener.onProfileClick(post.getUserId());
        holder.userImage.setOnClickListener(profileClickListener);
        holder.userName.setOnClickListener(profileClickListener);

        // Handle post click
        holder.itemView.setOnClickListener(v -> listener.onPostClick(post));
        
        // Like logic with Firestore Sync
        holder.btnLike.setOnClickListener(v -> {
            if (currentUserId == null) {
                Toast.makeText(holder.itemView.getContext(), "Login to like posts!", Toast.LENGTH_SHORT).show();
                return;
            }

            FirebaseFirestore db = FirebaseFirestore.getInstance();
            boolean currentlyLiked = post.getLikedBy() != null && post.getLikedBy().contains(currentUserId);

            if (currentlyLiked) {
                // Unlike
                db.collection("posts").document(post.getPostId())
                        .update("likedBy", FieldValue.arrayRemove(currentUserId),
                                "likeCount", FieldValue.increment(-1));
                post.getLikedBy().remove(currentUserId);
                post.setLikeCount(post.getLikeCount() - 1);
            } else {
                // Like
                if (post.getLikedBy() == null) post.setLikedBy(new ArrayList<>());
                db.collection("posts").document(post.getPostId())
                        .update("likedBy", FieldValue.arrayUnion(currentUserId),
                                "likeCount", FieldValue.increment(1));
                post.getLikedBy().add(currentUserId);
                post.setLikeCount(post.getLikeCount() + 1);
            }
            notifyItemChanged(position);
        });
    }

    @Override
    public int getItemCount() {
        return postList.size();
    }

    static class PostViewHolder extends RecyclerView.ViewHolder {
        CircleImageView userImage;
        TextView userName, postTitle, postDesc, likeCount;
        ImageView postImage, btnLike, btnComment, btnShare;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            userImage = itemView.findViewById(R.id.post_user_image);
            userName = itemView.findViewById(R.id.post_user_name);
            postImage = itemView.findViewById(R.id.post_display_image);
            postTitle = itemView.findViewById(R.id.post_display_title);
            postDesc = itemView.findViewById(R.id.post_display_desc);
            likeCount = itemView.findViewById(R.id.post_like_count);
            btnLike = itemView.findViewById(R.id.btn_like);
            btnComment = itemView.findViewById(R.id.btn_comment);
            btnShare = itemView.findViewById(R.id.btn_share);
        }
    }
}
