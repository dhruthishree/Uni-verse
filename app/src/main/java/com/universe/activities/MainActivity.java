package com.universe.activities;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.universe.R;
import com.universe.fragments.ChatListFragment;
import com.universe.fragments.DiscussionFragment;
import com.universe.fragments.HomeFragment;
import com.universe.fragments.MapsFragment;
import com.universe.fragments.ProfileFragment;

/**
 * MainActivity serves as the primary container for the app's core features.
 * It manages the BottomNavigationView and switches between different Fragments.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        
        // Initial fragment
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
        }

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();

            if (id == R.id.nav_home) {
                selectedFragment = new HomeFragment();
            } else if (id == R.id.nav_discussion) {
                selectedFragment = new DiscussionFragment();
            } else if (id == R.id.nav_maps) {
                selectedFragment = new MapsFragment();
            } else if (id == R.id.nav_chat) {
                selectedFragment = new ChatListFragment();
            } else if (id == R.id.nav_profile) {
                selectedFragment = new ProfileFragment();
            }

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
            }
            return true;
        });
    }
}
