package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.universe.R;
import com.universe.adapters.UserAdapter;
import com.universe.models.User;
import java.util.ArrayList;
import java.util.List;

public class FindUsersActivity extends AppCompatActivity implements UserAdapter.OnUserClickListener {

    private RecyclerView recyclerView;
    private UserAdapter adapter;
    private List<User> userList = new ArrayList<>();
    private FirebaseFirestore db;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_find_users);

        Toolbar toolbar = findViewById(R.id.toolbar_find_users);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Search Users");
        }

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        recyclerView = findViewById(R.id.recycler_find_users);
        adapter = new UserAdapter(userList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        SearchView searchView = findViewById(R.id.search_view_users);
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                if (query.length() > 0) {
                    searchUsers(query);
                }
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.length() > 0) {
                    searchUsers(newText);
                } else {
                    loadAllUsers();
                }
                return true;
            }
        });

        loadAllUsers();
    }

    private void loadAllUsers() {
        db.collection("users")
                .limit(50)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    userList.clear();
                    for (com.google.firebase.firestore.QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        User user = doc.toObject(User.class);
                        if (user.getUserId() == null) user.setUserId(doc.getId());
                        
                        if (user.getUserId() != null && !user.getUserId().equals(currentUserId)) {
                            userList.add(user);
                        }
                    }
                    if (userList.isEmpty()) {
                        Toast.makeText(this, "No other users found. Found " + queryDocumentSnapshots.size() + " total docs.", Toast.LENGTH_SHORT).show();
                    } else {
                        Log.d("FindUsers", "Found " + userList.size() + " users.");
                    }
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Log.e("FindUsers", "Error loading users", e);
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void searchUsers(String query) {
        String queryLower = query.toLowerCase().trim();
        // Try searching by username_lowercase first
        db.collection("users")
                .orderBy("username_lowercase")
                .startAt(queryLower)
                .endAt(queryLower + "\uf8ff")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    userList.clear();
                    for (com.google.firebase.firestore.QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        User user = doc.toObject(User.class);
                        if (user.getUserId() == null) user.setUserId(doc.getId());
                        
                        if (user.getUserId() != null && !user.getUserId().equals(currentUserId)) {
                            userList.add(user);
                        }
                    }
                    
                    // Fallback: If no results by username, try searching by email
                    if (userList.isEmpty()) {
                        searchByEmail(queryLower);
                    } else {
                        adapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("FindUsers", "Search failed", e);
                    // If index is missing, it will fail here. Provide helpful message.
                    if (e.getMessage() != null && e.getMessage().contains("index")) {
                        Toast.makeText(this, "Search index is building. Try again in a minute.", Toast.LENGTH_LONG).show();
                    }
                    // Fallback to basic load
                    loadAllUsers();
                });
    }

    private void searchByEmail(String emailQuery) {
        db.collection("users")
                .orderBy("email")
                .startAt(emailQuery)
                .endAt(emailQuery + "\uf8ff")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (com.google.firebase.firestore.QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        User user = doc.toObject(User.class);
                        if (user.getUserId() == null) user.setUserId(doc.getId());
                        if (user.getUserId() != null && !user.getUserId().equals(currentUserId)) {
                            // Check for duplicates
                            boolean exists = false;
                            for (User u : userList) {
                                if (u.getUserId().equals(user.getUserId())) {
                                    exists = true;
                                    break;
                                }
                            }
                            if (!exists) userList.add(user);
                        }
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    @Override
    public void onUserClick(User user) {
        Intent intent = new Intent(this, UserProfileActivity.class);
        intent.putExtra("userId", user.getUserId());
        startActivity(intent);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
