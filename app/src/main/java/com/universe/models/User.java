package com.universe.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Model class for User data stored in Firestore.
 * Integrated with streaks, bookmarks, and moderation fields.
 */
public class User implements Serializable {
    private String userId;
    private String username;
    private String username_lowercase;
    private String email;
    private String profileImageUrl;
    private String bio;
    private List<String> blockedUsers = new ArrayList<>();
    private List<String> following = new ArrayList<>();
    private List<String> followers = new ArrayList<>();
    private boolean isPrivate = false;
    private long createdAt;

    // Streaks and Bookmarks
    private int streak = 1;                  
    private String lastLoginDate = "";       
    private List<String> savedPosts = new ArrayList<>(); 
    
    // OneSignal Push ID
    private String oneSignalId = "";

    // Admin & Moderation Fields
    private String role = "student"; // student, moderator, admin
    private boolean isBlocked = false;
    private int strikes = 0;
    private boolean isVerified = false;
    private String verificationType = ""; // CR, Faculty, Moderator, Admin

    public User() {} // Required for Firestore

    public User(String userId, String username, String email, long createdAt) {
        this.userId = userId;
        this.username = username;
        this.username_lowercase = username != null ? username.toLowerCase() : null;
        this.email = email;
        this.createdAt = createdAt;
    }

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

    public int getStreak() { return streak; }
    public void setStreak(int streak) { this.streak = streak; }

    public String getLastLoginDate() { return lastLoginDate; }
    public void setLastLoginDate(String lastLoginDate) { this.lastLoginDate = lastLoginDate; }

    public List<String> getSavedPosts() { return savedPosts; }
    public void setSavedPosts(List<String> savedPosts) {
        this.savedPosts = savedPosts != null ? savedPosts : new ArrayList<>();
    }

    public String getOneSignalId() { return oneSignalId; }
    public void setOneSignalId(String oneSignalId) { this.oneSignalId = oneSignalId; }

    // Admin Getters & Setters
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isBlocked() { return isBlocked; }
    public void setBlocked(boolean blocked) { isBlocked = blocked; }

    public int getStrikes() { return strikes; }
    public void setStrikes(int strikes) { this.strikes = strikes; }

    public boolean isVerified() { return isVerified; }
    public void setVerified(boolean verified) { isVerified = verified; }

    public String getVerificationType() { return verificationType; }
    public void setVerificationType(String verificationType) { this.verificationType = verificationType; }
}
