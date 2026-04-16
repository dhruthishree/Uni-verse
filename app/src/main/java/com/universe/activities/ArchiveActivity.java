package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.universe.R;
import com.universe.adapters.ArchiveAdapter;
import com.universe.models.ArchiveItem;

import java.util.ArrayList;
import java.util.List;

/**
 * ArchiveActivity displays a list of study materials.
 */
public class ArchiveActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ArchiveAdapter adapter;
    private FloatingActionButton uploadFab;
    private List<ArchiveItem> archiveList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_archive);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Study Materials");
        }

        recyclerView = findViewById(R.id.archiveRecyclerView);
        uploadFab = findViewById(R.id.uploadFab);

        // Dummy data for archive
        archiveList = new ArrayList<>();
        archiveList.add(new ArchiveItem("Calculus Notes", "Full semester notes for Calculus I."));
        archiveList.add(new ArchiveItem("Operating Systems PDF", "Core concepts and process management."));
        archiveList.add(new ArchiveItem("Data Structures Cheat Sheet", "Quick reference for big-O and algorithms."));
        archiveList.add(new ArchiveItem("Database Management Systems", "SQL queries and normalization guide."));

        adapter = new ArchiveAdapter(archiveList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        uploadFab.setOnClickListener(v -> startActivity(new Intent(ArchiveActivity.this, UploadActivity.class)));
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
