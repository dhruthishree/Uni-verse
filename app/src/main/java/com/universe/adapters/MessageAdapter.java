package com.universe.adapters;

import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.universe.R;
import com.universe.models.Message;
import java.util.List;

/**
 * Modern Adapter for Chat Messages using Firestore data.
 * Enhanced with Markdown-to-HTML formatting for cleaner AI responses.
 */
public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_SENT = 1;
    private static final int TYPE_RECEIVED = 2;

    private List<Message> messageList;
    private String currentUserId;

    public MessageAdapter(List<Message> messageList) {
        this.messageList = messageList;
        this.currentUserId = FirebaseAuth.getInstance().getUid();
    }

    @Override
    public int getItemViewType(int position) {
        if (messageList.get(position).getSenderId().equals(currentUserId)) {
            return TYPE_SENT;
        } else {
            return TYPE_RECEIVED;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_SENT) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_sent, parent, false);
            return new SentMessageViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_received, parent, false);
            return new ReceivedMessageViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message message = messageList.get(position);
        CharSequence formattedText = formatMessage(message.getText());
        
        if (holder instanceof SentMessageViewHolder) {
            ((SentMessageViewHolder) holder).messageText.setText(formattedText);
        } else {
            ((ReceivedMessageViewHolder) holder).messageText.setText(formattedText);
        }
    }

    private CharSequence formatMessage(String text) {
        if (text == null) return "";

        // 1. Clean up: normalize spacing and handle AI artifacts
        String formatted = text.trim()
                .replaceAll("(?m)^\\*\\s+", "• ") // Convert "* item" to "• item"
                .replaceAll("(?m)^[\\s\\t]*\\r?\\n", ""); // Remove empty lines
        
        // 2. Simple Markdown to HTML conversion
        // Bold: **text** -> <b>text</b>
        formatted = formatted.replaceAll("\\*\\*(.*?)\\*\\*", "<b>$1</b>");
        
        // Italic: *text* -> <i>text</i>
        formatted = formatted.replaceAll("(?<![\\*•])\\*(?!\\s)(.*?)(?<!\\s)\\*(?!\\*)", "<i>$1</i>");

        // Convert newlines to HTML breaks
        formatted = formatted.replace("\n", "<br/>");

        // 3. Convert to Spanned object
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            return Html.fromHtml(formatted, Html.FROM_HTML_MODE_LEGACY);
        } else {
            return Html.fromHtml(formatted);
        }
    }

    @Override
    public int getItemCount() {
        return messageList.size();
    }

    static class SentMessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageText;
        SentMessageViewHolder(View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.messageSentTextView);
        }
    }

    static class ReceivedMessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageText;
        ReceivedMessageViewHolder(View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.messageReceivedTextView);
        }
    }
}
