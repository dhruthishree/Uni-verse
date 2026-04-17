package com.universe.activities;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.adapters.BlockedUserAdapter;
import com.universe.models.User;
import java.util.ArrayList;
import java.util.List;

/**
 * BlockedUsersActivity displays a list of users blocked by the current user
 * and allows unblocking them.
 */
public class BlockedUsersActivity extends AppCompatActivity implements BlockedUserAdapter.OnUnblockClickListener {

    private RecyclerView recyclerView;
    private BlockedUserAdapter adapter;
    private List<User> blockedUsersList;
    private FirebaseFirestore db;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_blocked_users);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Blocked Users");
        }

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        recyclerView = findViewById(R.id.recycler_blocked_users);
        blockedUsersList = new ArrayList<>();
        adapter = new BlockedUserAdapter(blockedUsersList, this);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        fetchBlockedUsers();
    }

    private void fetchBlockedUsers() {
        if (currentUserId == null) return;

        db.collection("users").document(currentUserId).get().addOnSuccessListener(documentSnapshot -> {
            List<String> blockedIds = (List<String>) documentSnapshot.get("blockedUsers");
            if (blockedIds != null && !blockedIds.isEmpty()) {
                blockedUsersList.clear();
                for (String id : blockedIds) {
                    db.collection("users").document(id).get().addOnSuccessListener(userDoc -> {
                        User user = userDoc.toObject(User.class);
                        if (user != null) {
                            blockedUsersList.add(user);
                            adapter.notifyDataSetChanged();
                        }
                    });
                }
            } else {
                blockedUsersList.clear();
                adapter.notifyDataSetChanged();
            }
        });
    }

    @Override
    public void onUnblockClick(User user) {
        db.collection("users").document(currentUserId)
                .update("blockedUsers", FieldValue.arrayRemove(user.getUserId()))
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Unblocked " + user.getUsername(), Toast.LENGTH_SHORT).show();
                    fetchBlockedUsers();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
