package com.universe.models;

/**
 * Model class for Comments stored as a subcollection under each post.
 *
 * ADDED: commentId field so we can delete a specific comment from Firestore.
 * Firestore doesn't auto-populate the document ID into the object,
 * so we set it manually after fetching: comment.setCommentId(doc.getId())
 */
public class Comment {
    // ORIGINAL fields
    private String userId;
    private String username;
    private String text;
    private long timestamp;

    // NEW: document ID from Firestore subcollection
    private String commentId;

    public Comment() {} // Required for Firestore

    public Comment(String userId, String username, String text, long timestamp) {
        this.userId    = userId;
        this.username  = username;
        this.text      = text;
        this.timestamp = timestamp;
    }

    // ORIGINAL getters/setters
    public String getUserId()   { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getText()     { return text; }
    public void setText(String text) { this.text = text; }

    public long getTimestamp()  { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    // NEW
    public String getCommentId() { return commentId; }
    public void setCommentId(String commentId) { this.commentId = commentId; }
}
