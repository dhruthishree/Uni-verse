package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.models.User;

import java.util.ArrayList;

/**
 * SignupActivity handles new user registration using Firebase Auth and Firestore.
 */
public class SignupActivity extends AppCompatActivity {

    private TextInputEditText usernameEdit, emailEdit, passwordEdit;
    private MaterialButton signupButton;
    private TextView loginLink;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        usernameEdit = findViewById(R.id.signupUsername);
        emailEdit = findViewById(R.id.signupEmail);
        passwordEdit = findViewById(R.id.signupPassword);
        signupButton = findViewById(R.id.signupButton);
        loginLink = findViewById(R.id.goToLogin);

        signupButton.setOnClickListener(v -> createAccount());

        loginLink.setOnClickListener(v -> finish());
    }

    private void createAccount() {
        String username = usernameEdit.getText().toString().trim();
        String email = emailEdit.getText().toString().trim();
        String password = passwordEdit.getText().toString().trim();

        if (TextUtils.isEmpty(username)) {
            usernameEdit.setError("Username is required");
            return;
        }
        if (TextUtils.isEmpty(email)) {
            emailEdit.setError("Email is required");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            passwordEdit.setError("Password is required");
            return;
        }
        if (password.length() < 6) {
            passwordEdit.setError("Password must be at least 6 characters");
            return;
        }

        signupButton.setEnabled(false);
        
        // Check if username exists first
        db.collection("users")
                .whereEqualTo("username_lowercase", username.toLowerCase())
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && !task.getResult().isEmpty()) {
                        usernameEdit.setError("Username already taken");
                        signupButton.setEnabled(true);
                    } else {
                        mAuth.createUserWithEmailAndPassword(email, password)
                                .addOnCompleteListener(this, authTask -> {
                                    if (authTask.isSuccessful()) {
                                        FirebaseUser firebaseUser = mAuth.getCurrentUser();
                                        if (firebaseUser != null) {
                                            saveUserToFirestore(firebaseUser.getUid(), username, email);
                                        }
                                    } else {
                                        Toast.makeText(SignupActivity.this, "Signup Failed: " + authTask.getException().getMessage(), Toast.LENGTH_LONG).show();
                                        signupButton.setEnabled(true);
                                    }
                                });
                    }
                });
    }

    private void saveUserToFirestore(String uid, String username, String email) {
        User user = new User(uid, username, email, System.currentTimeMillis());
        // Initialize fields
        user.setBlockedUsers(new ArrayList<>());
        user.setFollowing(new ArrayList<>());
        user.setFollowers(new ArrayList<>());
        user.setPrivate(false);

        db.collection("users").document(uid)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(SignupActivity.this, "Account Created Successfully", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(SignupActivity.this, MainActivity.class));
                    finishAffinity();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(SignupActivity.this, "Error saving user: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    signupButton.setEnabled(true);
                });
    }
}
