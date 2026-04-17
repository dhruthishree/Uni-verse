package com.universe.utils;

import com.universe.models.Post;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Singleton class to hold temporary runtime data (Posts).
 */
public class DataHolder {
    private static DataHolder instance;
    private List<Post> postList;

    private DataHolder() {
        postList = new ArrayList<>();
        // Initial Dummy Data
        postList.add(new Post(UUID.randomUUID().toString(), "admin_uid", "Admin", "Java vs Kotlin", "Which one is better for Android in 2024?", System.currentTimeMillis()));
        postList.add(new Post(UUID.randomUUID().toString(), "student_uid", "Student123", "Study Group", "Anyone interested in joining a group for OS?", System.currentTimeMillis()));
    }

    public static synchronized DataHolder getInstance() {
        if (instance == null) {
            instance = new DataHolder();
        }
        return instance;
    }

    public List<Post> getPostList() {
        return postList;
    }

    public void addPost(Post post) {
        postList.add(0, post); // Add to top
    }
}
