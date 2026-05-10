package com.universe.adapters;

import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.models.Comment;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * CommentAdapter
 *
 * ORIGINAL: binds username, text, timestamp.
 *
 * ADDED: Delete button (✕) shown only to the comment owner.
 * Requires Comment model to have commentId set (done in PostDetailActivity).
 * Also requires postId passed in constructor to build the Firestore path:
 *   posts/{postId}/comments/{commentId}
 */
public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.CommentViewHolder> {

    private List<Comment> commentList;
    private String postId;          // needed to build Firestore delete path
    private String currentUserId;   // to check comment ownership

    // ORIGINAL constructor kept + overloaded with postId for delete support
    public CommentAdapter(List<Comment> commentList) {
        this.commentList   = commentList;
        this.currentUserId = FirebaseAuth.getInstance().getUid();
        this.postId        = null; // delete disabled if postId not set
    }

    // NEW constructor — use this one in PostDetailActivity
    public CommentAdapter(List<Comment> commentList, String postId) {
        this.commentList   = commentList;
        this.postId        = postId;
        this.currentUserId = FirebaseAuth.getInstance().getUid();
    }

    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_comment, parent, false);
        return new CommentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        Comment comment = commentList.get(position);

        // ORIGINAL: bind text fields
        holder.username.setText(comment.getUsername() != null ? comment.getUsername() : "");
        holder.text.setText(comment.getText() != null ? comment.getText() : "");

        // ORIGINAL: format timestamp
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault());
        holder.timestamp.setText(sdf.format(new Date(comment.getTimestamp())));

        // NEW: show delete ✕ only if current user owns this comment
        boolean isOwner = currentUserId != null
                && currentUserId.equals(comment.getUserId());

        if (holder.btnDelete != null) {
            holder.btnDelete.setVisibility(isOwner ? View.VISIBLE : View.GONE);

            holder.btnDelete.setOnClickListener(v -> {
                new AlertDialog.Builder(holder.itemView.getContext())
                        .setTitle("Delete Comment")
                        .setMessage("Delete this comment?")
                        .setPositiveButton("Delete", (d, w) -> deleteComment(comment, position))
                        .setNegativeButton("Cancel", null)
                        .show();
            });
        }
    }

    private void deleteComment(Comment comment, int position) {
        // Need both postId and commentId to build the correct Firestore path
        if (postId == null || comment.getCommentId() == null) {
            Toast.makeText(null, "Cannot delete: missing ID", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("posts")
                .document(postId)
                .collection("comments")
                .document(comment.getCommentId())
                .delete()
                .addOnSuccessListener(unused -> {
                    if (position < commentList.size()) {
                        commentList.remove(position);
                        notifyItemRemoved(position);
                        notifyItemRangeChanged(position, commentList.size());
                    }
                })
                .addOnFailureListener(e -> { /* silently ignore */ });
    }

    @Override
    public int getItemCount() { return commentList.size(); }

    static class CommentViewHolder extends RecyclerView.ViewHolder {
        // ORIGINAL
        TextView username, text, timestamp;
        // NEW
        TextView btnDelete;

        public CommentViewHolder(@NonNull View view) {
            super(view);
            username  = view.findViewById(R.id.comment_username);
            text      = view.findViewById(R.id.comment_text);
            timestamp = view.findViewById(R.id.comment_timestamp);
            // NEW
            btnDelete = view.findViewById(R.id.btn_delete_comment);
        }
    }
}
