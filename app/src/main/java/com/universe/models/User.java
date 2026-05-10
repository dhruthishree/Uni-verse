package com.universe.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Model class for User data stored in Firestore.
 * MODIFIED: Added streak, lastLoginDate, savedPosts for new features.
 * All original fields and methods are unchanged.
 */
public class User implements Serializable {
    // ── ORIGINAL FIELDS (unchanged) ──────────────────────────────────────────
    private String userId;
    private String username;
    private String username_lowercase; // For case-insensitive search
    private String email;
    private String profileImageUrl;
    private String bio;
    private List<String> blockedUsers = new ArrayList<>();
    private List<String> following = new ArrayList<>();
    private List<String> followers = new ArrayList<>();
    private boolean isPrivate = false;
    private long createdAt;

    // ── NEW FIELDS ────────────────────────────────────────────────────────────
    private int streak = 1;                  // consecutive login days
    private String lastLoginDate = "";       // format: yyyy-MM-dd
    private List<String> savedPosts = new ArrayList<>(); // bookmarked post IDs

    // ── ORIGINAL CONSTRUCTORS (unchanged) ────────────────────────────────────
    public User() {} // Required for Firestore

    public User(String userId, String username, String email, long createdAt) {
        this.userId = userId;
        this.username = username;
        this.username_lowercase = username.toLowerCase();
        this.email = email;
        this.createdAt = createdAt;
    }

    // ── ORIGINAL GETTERS/SETTERS (unchanged) ─────────────────────────────────
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) {
        this.username = username;
        this.username_lowercase = username != null ? username.toLowerCase() : null;
    }

    public String getUsername_lowercase() { return username_lowercase; }
    public void setUsername_lowercase(String username_lowercase) { this.username_lowercase = username_lowercase; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getProfileImageUrl() { return profileImageUrl; }
    public void setProfileImageUrl(String profileImageUrl) { this.profileImageUrl = profileImageUrl; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public List<String> getBlockedUsers() { return blockedUsers; }
    public void setBlockedUsers(List<String> blockedUsers) { this.blockedUsers = blockedUsers != null ? blockedUsers : new ArrayList<>(); }

    public List<String> getFollowing() { return following; }
    public void setFollowing(List<String> following) { this.following = following != null ? following : new ArrayList<>(); }

    public List<String> getFollowers() { return followers; }
    public void setFollowers(List<String> followers) { this.followers = followers != null ? followers : new ArrayList<>(); }

    public boolean isPrivate() { return isPrivate; }
    public void setPrivate(boolean aPrivate) { isPrivate = aPrivate; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    // ── NEW GETTERS/SETTERS ───────────────────────────────────────────────────
    public int getStreak() { return streak; }
    public void setStreak(int streak) { this.streak = streak; }

    public String getLastLoginDate() { return lastLoginDate; }
    public void setLastLoginDate(String lastLoginDate) { this.lastLoginDate = lastLoginDate; }

    public List<String> getSavedPosts() { return savedPosts; }
    public void setSavedPosts(List<String> savedPosts) {
        this.savedPosts = savedPosts != null ? savedPosts : new ArrayList<>();
    }
}
