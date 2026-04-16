package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.universe.R;
import com.universe.utils.SharedPrefManager;

/**
 * HomeActivity serves as the dashboard for the Uni-Verse app.
 * It provides navigation to all main features.
 */
public class HomeActivity extends AppCompatActivity {

    private TextView welcomeTextView;
    private SharedPrefManager sharedPrefManager;
    private MaterialCardView discussionCard, archiveCard, profileCard, chatCard, settingsCard, aboutCard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        sharedPrefManager = new SharedPrefManager(this);

        welcomeTextView = findViewById(R.id.welcomeTextView);
        welcomeTextView.setText("Welcome, " + sharedPrefManager.getUsername() + "!");

        discussionCard = findViewById(R.id.discussionCard);
        archiveCard = findViewById(R.id.archiveCard);
        profileCard = findViewById(R.id.profileCard);
        chatCard = findViewById(R.id.chatCard);
        settingsCard = findViewById(R.id.settingsCard);
        aboutCard = findViewById(R.id.aboutCard);

        discussionCard.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, DiscussionActivity.class)));
        archiveCard.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, ArchiveActivity.class)));
        profileCard.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, ProfileActivity.class)));
        chatCard.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, ChatListActivity.class)));
        settingsCard.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, SettingsActivity.class)));
        aboutCard.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, AboutActivity.class)));
    }
}
