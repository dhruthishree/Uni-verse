package com.universe.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.universe.R;
import com.universe.models.ArchiveItem;

import java.util.List;

/**
 * Adapter for the Study Materials Archive RecyclerView.
 */
public class ArchiveAdapter extends RecyclerView.Adapter<ArchiveAdapter.ArchiveViewHolder> {

    private List<ArchiveItem> archiveList;

    public ArchiveAdapter(List<ArchiveItem> archiveList) {
        this.archiveList = archiveList;
    }

    @NonNull
    @Override
    public ArchiveViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_archive, parent, false);
        return new ArchiveViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ArchiveViewHolder holder, int position) {
        ArchiveItem item = archiveList.get(position);
        holder.titleTextView.setText(item.getTitle());
        holder.descriptionTextView.setText(item.getDescription());

        holder.downloadButton.setOnClickListener(v -> {
            Toast.makeText(v.getContext(), "Downloading: " + item.getTitle(), Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public int getItemCount() {
        return archiveList.size();
    }

    static class ArchiveViewHolder extends RecyclerView.ViewHolder {
        TextView titleTextView, descriptionTextView;
        MaterialButton downloadButton;

        public ArchiveViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.archiveTitleTextView);
            descriptionTextView = itemView.findViewById(R.id.archiveDescriptionTextView);
            downloadButton = itemView.findViewById(R.id.downloadButton);
        }
    }
}
