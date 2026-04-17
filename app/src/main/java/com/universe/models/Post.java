package com.universe.models;

import java.io.Serializable;
import java.util.List;

/**
 * Model class for Posts and Discussions stored in Firestore.
 */
public class Post implements Serializable {
    private String postId;
    private String userId;
    private String username;
    private String title;
    private String description;
    private String imageUrl;
    private String type; // "post" or "discussion"
    private int likeCount;
    private List<String> likedBy;
    private long timestamp;

    public Post() {} // Required for Firestore

    public Post(String postId, String userId, String username, String title, String description, long timestamp) {
        this.postId = postId;
        this.userId = userId;
        this.username = username;
        this.title = title;
        this.description = description;
        this.timestamp = timestamp;
        this.type = "post"; // Default
    }

    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public int getLikeCount() { return likeCount; }
    public void setLikeCount(int likeCount) { this.likeCount = likeCount; }

    public List<String> getLikedBy() { return likedBy; }
    public void setLikedBy(List<String> likedBy) { this.likedBy = likedBy; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
