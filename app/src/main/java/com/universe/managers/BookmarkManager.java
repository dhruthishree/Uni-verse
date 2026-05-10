package com.universe.managers;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.models.Post;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * FIXED:
 *
 * Your saved post IDs: "demo_nasa", "disc1", "demo1"
 * - "demo_nasa" and "demo1" are ghost documents (exist as IDs in savedPosts
 *    but are NOT real Firestore documents — they were only created in-memory
 *    by addProperDemoPosts() in HomeFragment and never saved to Firestore).
 * - Firebase console shows "demo1" with message: "This document does not exist."
 *
 * Fix: fetch by document ID, check doc.exists() before adding to results.
 * Ghost docs are silently skipped. Only real Firestore posts are returned.
 */
public class BookmarkManager {

    public interface PostsCallback { void onResult(List<Post> posts); }
    public interface CheckCallback { void onResult(boolean isSaved); }

    public static void savePost(String postId) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null || postId == null) return;
        FirebaseFirestore.getInstance().collection("users").document(uid)
                .update("savedPosts", FieldValue.arrayUnion(postId));
    }

    public static void unsavePost(String postId) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null || postId == null) return;
        FirebaseFirestore.getInstance().collection("users").document(uid)
                .update("savedPosts", FieldValue.arrayRemove(postId));
    }

    public static void isPostSaved(String postId, CheckCallback callback) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null || postId == null) { callback.onResult(false); return; }
        FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    List<String> saved = (List<String>) doc.get("savedPosts");
                    callback.onResult(saved != null && saved.contains(postId));
                })
                .addOnFailureListener(e -> callback.onResult(false));
    }

    public static void getSavedPosts(PostsCallback callback) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) { callback.onResult(new ArrayList<>()); return; }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("users").document(uid).get()
                .addOnSuccessListener(userDoc -> {
                    List<String> ids = (List<String>) userDoc.get("savedPosts");
                    if (ids == null || ids.isEmpty()) {
                        callback.onResult(new ArrayList<>());
                        return;
                    }

                    List<Post> results = new ArrayList<>();
                    AtomicInteger remaining = new AtomicInteger(ids.size());

                    for (String postId : ids) {
                        db.collection("posts").document(postId).get()
                                .addOnSuccessListener(postDoc -> {
                                    // KEY FIX: skip ghost/demo documents that don't exist in Firestore
                                    if (postDoc.exists()) {
                                        Post post = postDoc.toObject(Post.class);
                                        if (post != null) {
                                            if (post.getPostId() == null || post.getPostId().isEmpty()) {
                                                post.setPostId(postDoc.getId());
                                            }
                                            results.add(post);
                                        }
                                    }
                                    if (remaining.decrementAndGet() == 0) {
                                        callback.onResult(results);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    if (remaining.decrementAndGet() == 0) {
                                        callback.onResult(results);
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> callback.onResult(new ArrayList<>()));
    }
}
