package com.universe.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.universe.R;
import com.universe.models.ChatContact;
import java.util.List;

/**
 * Adapter for the Chat List in ChatListFragment.
 */
public class ChatContactAdapter extends RecyclerView.Adapter<ChatContactAdapter.ContactViewHolder> {

    private List<ChatContact> contactList;
    private OnContactClickListener listener;

    public interface OnContactClickListener {
        void onContactClick(ChatContact contact);
    }

    public ChatContactAdapter(List<ChatContact> contactList, OnContactClickListener listener) {
        this.contactList = contactList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contact, parent, false);
        return new ContactViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        ChatContact contact = contactList.get(position);
        holder.nameTextView.setText(contact.getOtherUserName() != null ? contact.getOtherUserName() : "User");
        holder.lastMessageTextView.setText(contact.getLastMessage());

        holder.itemView.setOnClickListener(v -> listener.onContactClick(contact));
    }

    @Override
    public int getItemCount() {
        return contactList.size();
    }

    static class ContactViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView, lastMessageTextView;

        public ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.contactNameTextView);
            lastMessageTextView = itemView.findViewById(R.id.lastMessageTextView);
        }
    }
}
