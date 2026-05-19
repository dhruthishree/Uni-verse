package com.universe.activities;

import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.universe.R;
import com.universe.models.PyqModel;

import java.util.UUID;

public class UploadActivity extends AppCompatActivity {

    private TextInputEditText etSubject, etDescription;
    private AutoCompleteTextView spinnerBranch, spinnerSemester, spinnerYear;
    private MaterialButton btnSelectFile, btnUpload;
    private TextView tvFileName;
    private ProgressBar progressBar;
    
    private Uri pdfUri;
    private static final int PICK_PDF_REQUEST = 1;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Upload PYQ");
        }

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // Initialize Views
        etSubject = findViewById(R.id.etSubject);
        etDescription = findViewById(R.id.etDescription);
        spinnerBranch = findViewById(R.id.spinnerBranch);
        spinnerSemester = findViewById(R.id.spinnerSemester);
        spinnerYear = findViewById(R.id.spinnerYear);
        btnSelectFile = findViewById(R.id.btnSelectFile);
        btnUpload = findViewById(R.id.btnUpload);
        tvFileName = findViewById(R.id.tvFileName);
        progressBar = findViewById(R.id.uploadProgressBar);

        setupSpinners();

        btnSelectFile.setOnClickListener(v -> selectPdf());
        btnUpload.setOnClickListener(v -> validateAndUpload());
    }

    private void setupSpinners() {
        String[] branches = {"CSE", "ECE", "ME", "CE", "EE", "IT"};
        String[] semesters = {"1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th"};
        String[] years = {"2024", "2023", "2022", "2021", "2020", "2019"};

        spinnerBranch.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, branches));
        spinnerSemester.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, semesters));
        spinnerYear.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, years));
    }

    private void selectPdf() {
        Intent intent = new Intent();
        intent.setType("application/pdf");
        intent.setAction(Intent.ACTION_GET_CONTENT);
        startActivityForResult(Intent.createChooser(intent, "Select PDF"), PICK_PDF_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_PDF_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            pdfUri = data.getData();
            tvFileName.setText("Selected: " + pdfUri.getLastPathSegment());
        }
    }

    private void validateAndUpload() {
        String subject = etSubject.getText().toString().trim();
        String branch = spinnerBranch.getText().toString();
        String semester = spinnerSemester.getText().toString();
        String year = spinnerYear.getText().toString();
        String description = etDescription.getText().toString().trim();

        if (TextUtils.isEmpty(subject)) {
            etSubject.setError("Enter subject name");
            return;
        }
        if (TextUtils.isEmpty(branch)) {
            Toast.makeText(this, "Select Branch", Toast.LENGTH_SHORT).show();
            return;
        }
        if (pdfUri == null) {
            Toast.makeText(this, "Please select a PDF file", Toast.LENGTH_SHORT).show();
            return;
        }

        uploadFile(subject, branch, semester, year, description);
    }

    private void uploadFile(String subject, String branch, String semester, String year, String description) {
        progressBar.setVisibility(View.VISIBLE);
        btnUpload.setEnabled(false);

        com.universe.utils.CloudinaryUploader.upload(this, pdfUri, "pyqs",
                new com.universe.utils.CloudinaryUploader.UploadCallback() {
                    @Override
                    public void onSuccess(String fileUrl) {
                        saveToFirestore(subject, branch, semester, year, description, fileUrl);
                    }

                    @Override
                    public void onFailure(String error) {
                        progressBar.setVisibility(View.GONE);
                        btnUpload.setEnabled(true);
                        Toast.makeText(UploadActivity.this, "Upload failed: " + error, Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onProgress(int percent) {
                        progressBar.setProgress(percent);
                    }
                });
    }

    private void saveToFirestore(String subject, String branch, String semester, String year, String description, String url) {
        String id = db.collection("PYQs").document().getId();
        String userId = auth.getUid() != null ? auth.getUid() : "Anonymous";
        
        PyqModel pyq = new PyqModel(id, subject, branch, semester, year, description, url, userId, System.currentTimeMillis());

        db.collection("PYQs").document(id).set(pyq)
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(UploadActivity.this, "PYQ Uploaded Successfully! 🎉", Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    btnUpload.setEnabled(true);
                    String errorMsg = e.getMessage() != null && e.getMessage().contains("PERMISSION_DENIED") 
                            ? "Permission Denied! Check Firebase Rules." : e.getMessage();
                    Toast.makeText(UploadActivity.this, "Error saving data: " + errorMsg, Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
