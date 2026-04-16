package com.universe.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.universe.R;

/**
 * UploadActivity simulates the process of uploading study materials.
 */
public class UploadActivity extends AppCompatActivity {

    private TextInputEditText titleEditText;
    private MaterialButton selectFileButton, uploadConfirmButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Upload Material");
        }

        titleEditText = findViewById(R.id.uploadTitleEditText);
        selectFileButton = findViewById(R.id.selectFileButton);
        uploadConfirmButton = findViewById(R.id.uploadConfirmButton);

        selectFileButton.setOnClickListener(v -> {
            Toast.makeText(this, "File Picker Opened (Simulated)", Toast.LENGTH_SHORT).show();
        });

        uploadConfirmButton.setOnClickListener(v -> {
            String title = titleEditText.getText().toString().trim();
            if (TextUtils.isEmpty(title)) {
                titleEditText.setError("Title is required");
                return;
            }

            Toast.makeText(this, "Uploading: " + title + "...", Toast.LENGTH_SHORT).show();
            
            // Simulate delay and finish
            v.postDelayed(() -> {
                Toast.makeText(UploadActivity.this, "Upload Successful!", Toast.LENGTH_SHORT).show();
                finish();
            }, 1500);
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
