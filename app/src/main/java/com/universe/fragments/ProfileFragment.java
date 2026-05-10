package com.universe.fragments;

import android.content.Intent;
import android.os.Bundle;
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
import com.universe.activities.EditProfileActivity;
import com.universe.activities.LoginActivity;
import com.universe.activities.SettingsActivity;

import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * ProfileFragment — redesigned beautiful profile.
 *
 * ORIGINAL logic fully preserved.
 * FIXED:
 * - profile image not resetting after remove
 * - Glide cache issue
 * - refresh on resume
 */
public class ProfileFragment extends Fragment {

    // ORIGINAL
    private CircleImageView profileImage;
    private TextView usernameText, emailText, tvUsernameDetail, tvEmailDetail;
    private MaterialButton btnEditProfile, btnLogout;
    private ImageButton btnSettings;

    // NEW
    private TextView tvStreakDisplay, tvStreakCard;
    private TextView tvPostCount, tvFollowersCount, tvFollowingCount;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        // ORIGINAL bindings
        profileImage     = view.findViewById(R.id.profile_image_large);
        usernameText     = view.findViewById(R.id.profile_name);
        emailText        = view.findViewById(R.id.profile_email);
        tvUsernameDetail = view.findViewById(R.id.tv_username_detail);
        tvEmailDetail    = view.findViewById(R.id.tv_email_detail);
        btnEditProfile   = view.findViewById(R.id.btn_edit_profile);
        btnLogout        = view.findViewById(R.id.btn_logout);
        btnSettings      = view.findViewById(R.id.btn_settings);

        // NEW bindings
        tvStreakDisplay  = view.findViewById(R.id.tv_streak_display);
        tvStreakCard     = view.findViewById(R.id.tv_streak_card);
        tvPostCount      = view.findViewById(R.id.tv_post_count);
        tvFollowersCount = view.findViewById(R.id.tv_followers_count);
        tvFollowingCount = view.findViewById(R.id.tv_following_count);

        loadUserData();

        // Edit profile
        btnEditProfile.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), EditProfileActivity.class)));

        // Settings
        btnSettings.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), SettingsActivity.class)));

        // Logout
        btnLogout.setOnClickListener(v -> {

            FirebaseAuth.getInstance().signOut();

            Intent intent = new Intent(getActivity(), LoginActivity.class);

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();

        // Refresh profile when returning
        loadUserData();
    }

    private void loadUserData() {

        String uid = FirebaseAuth.getInstance().getUid();

        if (uid == null || !isAdded()) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Load user document
        db.collection("users")
                .document(uid)
                .get()

                .addOnSuccessListener(doc -> {

                    if (!doc.exists() || !isAdded()) return;

                    // Username + email
                    String username = doc.getString("username");
                    String email    = doc.getString("email");

                    usernameText.setText(
                            username != null ? username : "User"
                    );

                    emailText.setText(
                            email != null ? email : ""
                    );

                    tvUsernameDetail.setText(
                            username != null ? username : "Not set"
                    );

                    tvEmailDetail.setText(
                            email != null ? email : "Not set"
                    );

                    // 🔥 PROFILE IMAGE FIX
                    String imageUrl = doc.getString("profileImageUrl");

                    if (imageUrl != null && !imageUrl.isEmpty()) {

                        Glide.with(requireContext())
                                .load(imageUrl)
                                .placeholder(R.drawable.ic_person)
                                .error(R.drawable.ic_person)
                                .into(profileImage);

                    } else {

                        // CLEAR OLD GLIDE CACHE IMAGE
                        Glide.with(requireContext()).clear(profileImage);

                        // SET DEFAULT AVATAR
                        profileImage.setImageResource(R.drawable.ic_person);
                    }

                    // STREAK
                    Long streak = doc.getLong("streak");

                    int days = (streak != null)
                            ? streak.intValue()
                            : 1;

                    String streakLabel =
                            days + (days == 1 ? " day" : " days");

                    if (tvStreakDisplay != null) {
                        tvStreakDisplay.setText("🔥 Streak: " + streakLabel);
                    }

                    if (tvStreakCard != null) {
                        tvStreakCard.setText(streakLabel);
                    }

                    // FOLLOWERS / FOLLOWING
                    List<String> followers =
                            (List<String>) doc.get("followers");

                    List<String> following =
                            (List<String>) doc.get("following");

                    if (tvFollowersCount != null) {

                        tvFollowersCount.setText(
                                String.valueOf(
                                        followers != null
                                                ? followers.size()
                                                : 0
                                )
                        );
                    }

                    if (tvFollowingCount != null) {

                        tvFollowingCount.setText(
                                String.valueOf(
                                        following != null
                                                ? following.size()
                                                : 0
                                )
                        );
                    }
                });

        // POSTS COUNT
        db.collection("posts")
                .whereEqualTo("userId", uid)
                .whereEqualTo("type", "post")
                .get()

                .addOnSuccessListener(snap -> {

                    if (tvPostCount != null && isAdded()) {

                        tvPostCount.setText(
                                String.valueOf(snap.size())
                        );
                    }
                });
    }
}