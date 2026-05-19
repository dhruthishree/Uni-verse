package com.universe.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.activities.AboutActivity;
import com.universe.activities.BlockedUsersActivity;
import com.universe.activities.ChangePasswordActivity;

/**
 * SettingsFragment allows users to manage account settings, app preferences,
 * privacy, and contact syncing.
 */
public class SettingsFragment extends Fragment {

    private SharedPreferences prefs;
    private FirebaseFirestore db;
    private String currentUserId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        prefs = getActivity().getSharedPreferences("UniVersePrefs", Context.MODE_PRIVATE);
        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        View changePassword = view.findViewById(R.id.setting_change_password);
        View blockedUsers = view.findViewById(R.id.setting_blocked_users);
        View syncContacts = view.findViewById(R.id.setting_sync_contacts);
        MaterialButton helpCenter = view.findViewById(R.id.btn_help_center);
        MaterialButton logoutButton = view.findViewById(R.id.btn_logout);
        SwitchMaterial privateAccountSwitch = view.findViewById(R.id.switch_private_account);
        SwitchMaterial darkModeSwitch = view.findViewById(R.id.switch_dark_mode);

        // Load saved preferences
        darkModeSwitch.setChecked(prefs.getBoolean("dark_mode_enabled", false));
        
        // Fetch privacy status from Firestore
        if (currentUserId != null) {
            db.collection("users").document(currentUserId).get().addOnSuccessListener(documentSnapshot -> {
                if (isAdded() && documentSnapshot.exists()) {
                    Boolean isPrivate = documentSnapshot.getBoolean("private");
                    if (isPrivate != null) {
                        privateAccountSwitch.setChecked(isPrivate);
                    }
                }
            });
        }

        if (changePassword != null) {
            changePassword.setOnClickListener(v -> startActivity(new Intent(getActivity(), ChangePasswordActivity.class)));
        }
        
        if (blockedUsers != null) {
            blockedUsers.setOnClickListener(v -> startActivity(new Intent(getActivity(), BlockedUsersActivity.class)));
        }

        if (syncContacts != null) {
            syncContacts.setOnClickListener(v -> {
                Toast.makeText(getContext(), "Syncing contacts... Created for UNI support by UniVerse team", Toast.LENGTH_SHORT).show();
                // Logic to upload contacts would go here
            });
        }
        
        if (helpCenter != null) {
            helpCenter.setOnClickListener(v -> startActivity(new Intent(getActivity(), AboutActivity.class)));
        }

        if (logoutButton != null) {
            logoutButton.setOnClickListener(v -> {
                FirebaseAuth.getInstance().signOut();
                Intent intent = new Intent(getActivity(), com.universe.activities.LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                getActivity().finish();
            });
        }

        privateAccountSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (currentUserId != null) {
                db.collection("users").document(currentUserId)
                        .update("private", isChecked)
                        .addOnSuccessListener(aVoid -> {
                            String status = isChecked ? "Private" : "Public";
                            Toast.makeText(getContext(), "Account is now " + status, Toast.LENGTH_SHORT).show();
                        });
            }
        });

        darkModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("dark_mode_enabled", isChecked).apply();
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
        });

        return view;
    }
}
