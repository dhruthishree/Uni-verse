package com.universe.activities;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.universe.R;
import com.universe.adapters.ChatContactAdapter;
import com.universe.models.ChatContact;

import java.util.ArrayList;
import java.util.List;

/**
 * ChatListActivity displays a list of people the user can chat with.
 */
public class ChatListActivity extends AppCompatActivity implements ChatContactAdapter.OnContactClickListener {

    private RecyclerView recyclerView;
    private ChatContactAdapter adapter;
    private List<ChatContact> contacts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_list);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Messages");
        }

        recyclerView = findViewById(R.id.chatListRecyclerView);
        
        // Dummy contacts data
        contacts = new ArrayList<>();
        contacts.add(new ChatContact("John Doe", "Hey, did you finish the assignment?"));
        contacts.add(new ChatContact("Jane Smith", "The link is broken. Can you re-upload?"));
        contacts.add(new ChatContact("Professor X", "Great job on the discussion post!"));
        contacts.add(new ChatContact("Study Group", "Meet at the library at 5 PM?"));

        adapter = new ChatContactAdapter(contacts, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    @Override
    public void onContactClick(ChatContact contact) {
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra("contactName", contact.getName());
        startActivity(intent);
    }
}
