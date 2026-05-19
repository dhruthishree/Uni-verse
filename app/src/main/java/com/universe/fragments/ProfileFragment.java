package com.universe.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.activities.AdminDashboardActivity;
import com.universe.activities.EditProfileActivity;
import com.universe.activities.LoginActivity;
import com.universe.activities.SettingsActivity;
import com.universe.models.User;

import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * ProfileFragment — redesigned beautiful profile.
 * Integrated with streak, social counts, and admin features.
 */
public class ProfileFragment extends Fragment {

    private CircleImageView profileImage;
    private TextView usernameText, emailText, tvUsernameDetail, tvEmailDetail;
    private MaterialButton btnEditProfile, btnLogout, btnAdminDashboard;
    private ImageButton btnSettings;

    private TextView tvStreakDisplay, tvStreakCard;
    private TextView tvPostCount, tvFollowersCount, tvFollowingCount;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        profileImage     = view.findViewById(R.id.profile_image_large);
        usernameText     = view.findViewById(R.id.profile_name);
        emailText        = view.findViewById(R.id.profile_email);
        tvUsernameDetail = view.findViewById(R.id.tv_username_detail);
        tvEmailDetail    = view.findViewById(R.id.tv_email_detail);
        btnEditProfile   = view.findViewById(R.id.btn_edit_profile);
        btnAdminDashboard = view.findViewById(R.id.btn_admin_dashboard);
        btnLogout        = view.findViewById(R.id.btn_logout);
        btnSettings      = view.findViewById(R.id.btn_settings);

        tvStreakDisplay  = view.findViewById(R.id.tv_streak_display);
        tvStreakCard     = view.findViewById(R.id.tv_streak_card);
        tvPostCount      = view.findViewById(R.id.tv_post_count);
        tvFollowersCount = view.findViewById(R.id.tv_followers_count);
        tvFollowingCount = view.findViewById(R.id.tv_following_count);

        loadUserData();

        btnEditProfile.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), EditProfileActivity.class)));

        btnAdminDashboard.setOnClickListener(v -> 
                startActivity(new Intent(getActivity(), AdminDashboardActivity.class)));

        btnSettings.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), SettingsActivity.class)));

        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(getActivity(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            if (getActivity() != null) getActivity().finish();
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadUserData();
    }

    private void loadUserData() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null || !isAdded()) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("users").document(uid).addSnapshotListener((doc, error) -> {
            if (error != null) {
                Log.e("ProfileFragment", "Error fetching profile", error);
                return;
            }
            if (doc != null && doc.exists() && isAdded()) {
                User user = doc.toObject(User.class);
                if (user != null) {
                    usernameText.setText(user.getUsername() != null ? user.getUsername() : "User");
                    emailText.setText(user.getEmail() != null ? user.getEmail() : "");
                    tvUsernameDetail.setText(user.getUsername() != null ? user.getUsername() : "Not set");
                    tvEmailDetail.setText(user.getEmail() != null ? user.getEmail() : "Not set");

                    // Admin Dashboard visibility
                    if ("admin".equals(user.getRole()) || "moderator".equals(user.getRole())) {
                        btnAdminDashboard.setVisibility(View.VISIBLE);
                    } else {
                        btnAdminDashboard.setVisibility(View.GONE);
                    }

                    // Profile Image
                    String imageUrl = user.getProfileImageUrl();
                    if (imageUrl != null && !imageUrl.isEmpty()) {
                        Glide.with(requireContext())
                                .load(imageUrl)
                                .placeholder(R.drawable.ic_person)
                                .error(R.drawable.ic_person)
                                .into(profileImage);
                    } else {
                        Glide.with(requireContext()).clear(profileImage);
                        profileImage.setImageResource(R.drawable.ic_person);
                    }

                    // Streak
                    int days = user.getStreak();
                    String streakLabel = days + (days == 1 ? " day" : " days");
                    if (tvStreakDisplay != null) tvStreakDisplay.setText("🔥 Streak: " + streakLabel);
                    if (tvStreakCard != null) tvStreakCard.setText(streakLabel);

                    // Social counts
                    if (tvFollowersCount != null) tvFollowersCount.setText(String.valueOf(user.getFollowers().size()));
                    if (tvFollowingCount != null) tvFollowingCount.setText(String.valueOf(user.getFollowing().size()));
                }
            }
        });

        // Posts Count
        db.collection("posts")
                .whereEqualTo("userId", uid)
                .whereEqualTo("type", "post")
                .get()
                .addOnSuccessListener(snap -> {
                    if (tvPostCount != null && isAdded()) {
                        tvPostCount.setText(String.valueOf(snap.size()));
                    }
                });
    }
}
