package com.universe.adapters;

import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.universe.R;
import com.universe.activities.PdfViewerActivity;
import com.universe.models.PyqModel;

import java.util.List;

public class PyqAdapter extends RecyclerView.Adapter<PyqAdapter.PyqViewHolder> {

    private List<PyqModel> pyqList;

    public PyqAdapter(List<PyqModel> pyqList) {
        this.pyqList = pyqList;
    }

    @NonNull
    @Override
    public PyqViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pyq, parent, false);
        return new PyqViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PyqViewHolder holder, int position) {
        PyqModel pyq = pyqList.get(position);
        holder.tvSubject.setText(pyq.getSubject());
        holder.tvDetails.setText(String.format("%s | %s | %s", pyq.getBranch(), pyq.getSemester(), pyq.getYear()));
        holder.tvDescription.setText(pyq.getDescription());

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), PdfViewerActivity.class);
            intent.putExtra("pdfUrl", pyq.getFileURL());
            intent.putExtra("subject", pyq.getSubject());
            v.getContext().startActivity(intent);
        });

        holder.btnDownload.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(pyq.getFileURL()));
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return pyqList.size();
    }

    public void updateList(List<PyqModel> newList) {
        this.pyqList = newList;
        notifyDataSetChanged();
    }

    static class PyqViewHolder extends RecyclerView.ViewHolder {
        TextView tvSubject, tvDetails, tvDescription;
        ImageButton btnDownload;

        public PyqViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSubject = itemView.findViewById(R.id.tvSubject);
            tvDetails = itemView.findViewById(R.id.tvDetails);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            btnDownload = itemView.findViewById(R.id.btnDownload);
        }
    }
}
