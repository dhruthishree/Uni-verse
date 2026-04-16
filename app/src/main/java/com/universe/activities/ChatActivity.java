package com.universe.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.universe.R;
import com.universe.adapters.MessageAdapter;
import com.universe.models.Message;

import java.util.ArrayList;
import java.util.List;

/**
 * ChatActivity displays the conversation with a specific contact.
 */
public class ChatActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private MessageAdapter adapter;
    private List<Message> messages;
    private EditText inputEditText;
    private ImageButton sendButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        String contactName = getIntent().getStringExtra("contactName");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(contactName != null ? contactName : "Chat");
        }

        recyclerView = findViewById(R.id.chatRecyclerView);
        inputEditText = findViewById(R.id.chatInputEditText);
        sendButton = findViewById(R.id.sendMessageButton);

        messages = new ArrayList<>();
        // Dummy conversation
        messages.add(new Message("Hi there!", false));
        messages.add(new Message("Hello! How can I help you?", true));
        messages.add(new Message("I was wondering about the project deadline.", false));

        adapter = new MessageAdapter(messages);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true); // Start from bottom
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);

        sendButton.setOnClickListener(v -> {
            String text = inputEditText.getText().toString().trim();
            if (!TextUtils.isEmpty(text)) {
                messages.add(new Message(text, true));
                adapter.notifyItemInserted(messages.size() - 1);
                recyclerView.scrollToPosition(messages.size() - 1);
                inputEditText.setText("");
                
                // Simulated auto-reply
                v.postDelayed(() -> {
                    messages.add(new Message("Got it. Thanks!", false));
                    adapter.notifyItemInserted(messages.size() - 1);
                    recyclerView.scrollToPosition(messages.size() - 1);
                }, 1000);
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
