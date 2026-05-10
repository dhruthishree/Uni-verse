package com.universe.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Model class for Posts and Discussions stored in Firestore.
 * MODIFIED: Added score, commentCount, tags fields for new features.
 * All original fields and methods are unchanged.
 */
public class Post implements Serializable {
    // ── ORIGINAL FIELDS (unchanged) ──────────────────────────────────────────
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

    // ── NEW FIELDS ────────────────────────────────────────────────────────────
    private int score;          // trending: likeCount + commentCount
    private int commentCount;   // tracked when comments are added/removed
    private List<String> tags = new ArrayList<>(); // extracted #hashtags

    // ── ORIGINAL CONSTRUCTOR (unchanged) ─────────────────────────────────────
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

    // ── ORIGINAL GETTERS/SETTERS (unchanged) ─────────────────────────────────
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

    // ── NEW GETTERS/SETTERS ───────────────────────────────────────────────────
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public int getCommentCount() { return commentCount; }
    public void setCommentCount(int commentCount) { this.commentCount = commentCount; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) {
        this.tags = tags != null ? tags : new ArrayList<>();
    }

    /**
     * Extracts #hashtags from a string.
     * e.g. "Hello #dbms and #os" → ["dbms", "os"]
     * Call this in CreatePostActivity before saving the post.
     */
    public static List<String> extractTags(String text) {
        List<String> found = new ArrayList<>();
        if (text == null || text.isEmpty()) return found;
        for (String word : text.split("\\s+")) {
            if (word.startsWith("#") && word.length() > 1)
                found.add(word.substring(1).toLowerCase());
        }
        return found;
    }
}
