package com.universe.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.universe.R;
import com.universe.utils.SharedPrefManager;

/**
 * EditProfileActivity allows the user to update their username in SharedPreferences.
 */
public class EditProfileActivity extends AppCompatActivity {

    private TextInputEditText editUsernameEditText;
    private MaterialButton saveProfileButton;
    private SharedPrefManager sharedPrefManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Edit Profile");
        }

        sharedPrefManager = new SharedPrefManager(this);

        editUsernameEditText = findViewById(R.id.editUsernameEditText);
        saveProfileButton = findViewById(R.id.saveProfileButton);

        // Pre-fill with current username
        editUsernameEditText.setText(sharedPrefManager.getUsername());

        saveProfileButton.setOnClickListener(v -> {
            String newUsername = editUsernameEditText.getText().toString().trim();

            if (TextUtils.isEmpty(newUsername)) {
                editUsernameEditText.setError("Username cannot be empty");
                return;
            }

            // Update SharedPreferences
            sharedPrefManager.setLogin(true, newUsername);

            Toast.makeText(this, "Profile Updated!", Toast.LENGTH_SHORT).show();
            finish(); // Go back to ProfileActivity
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
