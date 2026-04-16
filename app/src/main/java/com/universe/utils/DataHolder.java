package com.universe.utils;

import com.universe.models.Post;
import java.util.ArrayList;
import java.util.List;

/**
 * Singleton class to hold temporary runtime data (Posts).
 */
public class DataHolder {
    private static DataHolder instance;
    private List<Post> postList;

    private DataHolder() {
        postList = new ArrayList<>();
        // Initial Dummy Data
        postList.add(new Post("Java vs Kotlin", "Which one is better for Android in 2024?", "Admin"));
        postList.add(new Post("Study Group", "Anyone interested in joining a group for OS?", "Student123"));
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
