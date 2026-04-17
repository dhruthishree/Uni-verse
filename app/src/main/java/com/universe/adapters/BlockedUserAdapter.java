package com.universe.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.universe.R;
import com.universe.models.User;
import java.util.List;

/**
 * Adapter for the list of blocked users.
 */
public class BlockedUserAdapter extends RecyclerView.Adapter<BlockedUserAdapter.ViewHolder> {

    private List<User> blockedUsers;
    private OnUnblockClickListener listener;

    public interface OnUnblockClickListener {
        void onUnblockClick(User user);
    }

    public BlockedUserAdapter(List<User> blockedUsers, OnUnblockClickListener listener) {
        this.blockedUsers = blockedUsers;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_blocked_user, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User user = blockedUsers.get(position);
        holder.username.setText(user.getUsername());
        holder.unblockButton.setOnClickListener(v -> listener.onUnblockClick(user));
    }

    @Override
    public int getItemCount() {
        return blockedUsers.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView username;
        MaterialButton unblockButton;

        ViewHolder(View itemView) {
            super(itemView);
            username = itemView.findViewById(R.id.blocked_username);
            unblockButton = itemView.findViewById(R.id.btn_unblock);
        }
    }
}
