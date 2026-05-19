package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.universe.R;
import com.universe.adapters.PyqAdapter;
import com.universe.models.PyqModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ArchiveActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private PyqAdapter adapter;
    private FloatingActionButton uploadFab;
    private List<PyqModel> pyqList = new ArrayList<>();
    private List<PyqModel> filteredList = new ArrayList<>();

    private TextInputEditText etSearch;
    private AutoCompleteTextView filterBranch, filterSemester, filterYear;
    private MaterialButton btnClearFilters;
    private ProgressBar progressBar;
    private TextView tvNoResults;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_archive);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("PYQ Archive");
        }

        db = FirebaseFirestore.getInstance();

        // Initialize Views
        recyclerView = findViewById(R.id.archiveRecyclerView);
        uploadFab = findViewById(R.id.uploadFab);
        etSearch = findViewById(R.id.etSearch);
        filterBranch = findViewById(R.id.filterBranch);
        filterSemester = findViewById(R.id.filterSemester);
        filterYear = findViewById(R.id.filterYear);
        btnClearFilters = findViewById(R.id.btnClearFilters);
        progressBar = findViewById(R.id.archiveProgressBar);
        tvNoResults = findViewById(R.id.tvNoResults);

        setupRecyclerView();
        setupFilters();
        fetchPyqs();

        uploadFab.setOnClickListener(v -> startActivity(new Intent(ArchiveActivity.this, UploadActivity.class)));
        
        btnClearFilters.setOnClickListener(v -> {
            filterBranch.setText("", false);
            filterSemester.setText("", false);
            filterYear.setText("", false);
            etSearch.setText("");
            applyFilters();
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupRecyclerView() {
        adapter = new PyqAdapter(filteredList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void setupFilters() {
        String[] branches = {"CSE", "ECE", "ME", "CE", "EE", "IT"};
        String[] semesters = {"1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th"};
        String[] years = {"2024", "2023", "2022", "2021", "2020", "2019"};

        filterBranch.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, branches));
        filterSemester.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, semesters));
        filterYear.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, years));

        filterBranch.setOnItemClickListener((parent, view, position, id) -> applyFilters());
        filterSemester.setOnItemClickListener((parent, view, position, id) -> applyFilters());
        filterYear.setOnItemClickListener((parent, view, position, id) -> applyFilters());
    }

    private void fetchPyqs() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection("PYQs")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    pyqList.clear();
                    List<PyqModel> fetched = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        PyqModel pyq = doc.toObject(PyqModel.class);
                        fetched.add(pyq);
                    }
                    
                    // Local sort
                    Collections.sort(fetched, new Comparator<PyqModel>() {
                        @Override
                        public int compare(PyqModel a, PyqModel b) {
                            return Long.compare(b.getTimestamp(), a.getTimestamp());
                        }
                    });
                    
                    pyqList.addAll(fetched);
                    applyFilters();
                    progressBar.setVisibility(View.GONE);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Syncing local archive...", Toast.LENGTH_SHORT).show();
                });
    }

    private void applyFilters() {
        String query = etSearch.getText().toString().toLowerCase().trim();
        String branch = filterBranch.getText().toString();
        String semester = filterSemester.getText().toString();
        String year = filterYear.getText().toString();

        filteredList.clear();
        for (PyqModel pyq : pyqList) {
            boolean matchesSearch = pyq.getSubject().toLowerCase().contains(query);
            boolean matchesBranch = branch.isEmpty() || pyq.getBranch().equals(branch);
            boolean matchesSemester = semester.isEmpty() || pyq.getSemester().equals(semester);
            boolean matchesYear = year.isEmpty() || pyq.getYear().equals(year);

            if (matchesSearch && matchesBranch && matchesSemester && matchesYear) {
                filteredList.add(pyq);
            }
        }

        adapter.updateList(filteredList);
        tvNoResults.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchPyqs(); // Refresh list when returning from upload
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
