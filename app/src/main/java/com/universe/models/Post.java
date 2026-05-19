package com.universe.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Model class for Posts and Discussions stored in Firestore.
 * Integrated with trending scores, tags, and moderation fields.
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
    private List<String> likedBy = new ArrayList<>();
    private long timestamp;

    // Trending and Tags
    private int score;          
    private int commentCount;   
    private List<String> tags = new ArrayList<>(); 

    // Moderation Fields
    private boolean isHidden = false;
    private boolean isFlagged = false;
    private int reportCount = 0;
    private List<String> reportedBy = new ArrayList<>();

    public Post() {} // Required for Firestore

    public Post(String postId, String userId, String username, String title, String description, long timestamp) {
        this.postId = postId;
        this.userId = userId;
        this.username = username;
        this.title = title;
        this.description = description;
        this.timestamp = timestamp;
        this.type = "post";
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
    public void setLikedBy(List<String> likedBy) { this.likedBy = likedBy != null ? likedBy : new ArrayList<>(); }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public int getCommentCount() { return commentCount; }
    public void setCommentCount(int commentCount) { this.commentCount = commentCount; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) {
        this.tags = tags != null ? tags : new ArrayList<>();
    }

    public boolean isHidden() { return isHidden; }
    public void setHidden(boolean hidden) { isHidden = hidden; }

    public boolean isFlagged() { return isFlagged; }
    public void setFlagged(boolean flagged) { isFlagged = flagged; }

    public int getReportCount() { return reportCount; }
    public void setReportCount(int reportCount) { this.reportCount = reportCount; }

    public List<String> getReportedBy() { return reportedBy; }
    public void setReportedBy(List<String> reportedBy) { this.reportedBy = reportedBy != null ? reportedBy : new ArrayList<>(); }

    /**
     * Extracts #hashtags from a string.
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
