package com.universe.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.universe.R;
import com.universe.activities.UploadActivity;
import com.universe.adapters.PyqAdapter;
import com.universe.models.PyqModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * PyqFragment provides a searchable and filterable archive of Previous Year Questions.
 * Now accessible directly from the bottom navigation bar.
 */
public class PyqFragment extends Fragment {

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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_pyq, container, false);

        db = FirebaseFirestore.getInstance();

        // Initialize Views
        recyclerView = view.findViewById(R.id.archiveRecyclerView);
        uploadFab = view.findViewById(R.id.uploadFab);
        etSearch = view.findViewById(R.id.etSearch);
        filterBranch = view.findViewById(R.id.filterBranch);
        filterSemester = view.findViewById(R.id.filterSemester);
        filterYear = view.findViewById(R.id.filterYear);
        btnClearFilters = view.findViewById(R.id.btnClearFilters);
        progressBar = view.findViewById(R.id.archiveProgressBar);
        tvNoResults = view.findViewById(R.id.tvNoResults);

        setupRecyclerView();
        setupFilters();
        fetchPyqs();

        uploadFab.setOnClickListener(v -> startActivity(new Intent(getActivity(), UploadActivity.class)));
        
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

        return view;
    }

    private void setupRecyclerView() {
        adapter = new PyqAdapter(filteredList);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);
    }

    private void setupFilters() {
        String[] branches = {"CSE", "ECE", "ME", "CE", "EE", "IT"};
        String[] semesters = {"1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th"};
        String[] years = {"2024", "2023", "2022", "2021", "2020", "2019"};

        if (getContext() != null) {
            filterBranch.setAdapter(new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1, branches));
            filterSemester.setAdapter(new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1, semesters));
            filterYear.setAdapter(new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1, years));
        }

        filterBranch.setOnItemClickListener((parent, view, position, id) -> applyFilters());
        filterSemester.setOnItemClickListener((parent, view, position, id) -> applyFilters());
        filterYear.setOnItemClickListener((parent, view, position, id) -> applyFilters());
    }

    private void fetchPyqs() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection("PYQs")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (isAdded()) {
                        pyqList.clear();
                        List<PyqModel> fetched = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            PyqModel pyq = doc.toObject(PyqModel.class);
                            if (pyq != null) fetched.add(pyq);
                        }

                        // Local sort
                        Collections.sort(fetched, new Comparator<PyqModel>() {
                            @Override
                            public int compare(PyqModel a, PyqModel b) {
                                return Long.compare(b.getTimestamp(), a.getTimestamp());
                            }
                        });
                        pyqList.addAll(fetched);

                        if (pyqList.isEmpty()) {
                            addDemoPyqs();
                        }
                        applyFilters();
                        progressBar.setVisibility(View.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        addDemoPyqs();
                        applyFilters();
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Local Archive Mode", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void addDemoPyqs() {
        long now = System.currentTimeMillis();
        pyqList.add(new PyqModel("d1", "Data Structures", "CSE", "3rd", "2023", "End semester exam paper for DS.", "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf", "admin", now));
        pyqList.add(new PyqModel("d2", "Machine Learning", "CSE", "5th", "2022", "Internal Assessment 2 papers.", "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf", "user1", now - 100000));
        pyqList.add(new PyqModel("d3", "Analog Electronics", "ECE", "4th", "2021", "Comprehensive set of previous year questions.", "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf", "admin", now - 200000));
        pyqList.add(new PyqModel("d4", "Thermodynamics", "ME", "3rd", "2023", "2023 Main Exam paper.", "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf", "user2", now - 300000));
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
    public void onResume() {
        super.onResume();
        fetchPyqs(); // Refresh list when returning from upload
    }
}
