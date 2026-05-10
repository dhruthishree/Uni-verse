package com.universe.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.managers.StreakManager;

/**
 * LoginActivity — handles user authentication.
 * ADDED: StreakManager.updateStreak() called after successful login.
 * All original logic unchanged.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputEditText loginInput, passwordEdit;
    private MaterialButton loginButton;
    private TextView signupLink;
    private ProgressBar progressBar;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharedPreferences prefs = getSharedPreferences("UniVersePrefs", MODE_PRIVATE);
        boolean isDarkMode = prefs.getBoolean("dark_mode_enabled", false);
        if (isDarkMode) AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        else            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        super.onCreate(savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            // Already logged in — update streak even on auto-login
            StreakManager.updateStreak(currentUser.getUid());
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);
        db = FirebaseFirestore.getInstance();

        loginInput    = findViewById(R.id.loginIdentifier);
        passwordEdit  = findViewById(R.id.loginPassword);
        loginButton   = findViewById(R.id.loginButton);
        signupLink    = findViewById(R.id.goToSignup);
        progressBar   = findViewById(R.id.loginProgress);

        loginButton.setOnClickListener(v -> loginUser());
        signupLink.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, SignupActivity.class)));
    }

    private void loginUser() {
        String input    = loginInput.getText().toString().trim();
        String password = passwordEdit.getText().toString().trim();

        if (TextUtils.isEmpty(input)) {
            loginInput.setError("Username or Email is required"); return;
        }
        if (TextUtils.isEmpty(password)) {
            passwordEdit.setError("Password is required"); return;
        }

        loginButton.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);

        if (input.contains("@")) {
            performEmailLogin(input, password);
        } else {
            db.collection("users")
                    .whereEqualTo("username_lowercase", input.toLowerCase())
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && !task.getResult().isEmpty()) {
                            String email = task.getResult().getDocuments().get(0).getString("email");
                            performEmailLogin(email, password);
                        } else {
                            Toast.makeText(this, "Username not found.", Toast.LENGTH_LONG).show();
                            loginButton.setEnabled(true);
                            progressBar.setVisibility(View.GONE);
                        }
                    });
        }
    }

    private void performEmailLogin(String email, String password) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Welcome back!", Toast.LENGTH_SHORT).show();
                        // Update streak on login
                        StreakManager.updateStreak(mAuth.getCurrentUser().getUid());
                        startActivity(new Intent(this, MainActivity.class));
                        finish();
                    } else {
                        Toast.makeText(this,
                                "Login failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                        loginButton.setEnabled(true);
                    }
                });
    }
}
