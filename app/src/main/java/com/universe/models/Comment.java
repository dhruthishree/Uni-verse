package com.universe.models;

/**
 * Model class for Comments stored as a subcollection under each post.
 */
public class Comment {
    private String userId;
    private String username;
    private String text;
    private long timestamp;

    public Comment() {} // Required for Firestore

    public Comment(String userId, String username, String text, long timestamp) {
        this.userId = userId;
        this.username = username;
        this.text = text;
        this.timestamp = timestamp;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
