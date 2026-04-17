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
        
        ChatContact contact1 = new ChatContact("John Doe", "Hey, did you finish the assignment?");
        contact1.setOtherUserId("dummy_id_1");
        contacts.add(contact1);

        ChatContact contact2 = new ChatContact("Jane Smith", "The link is broken. Can you re-upload?");
        contact2.setOtherUserId("dummy_id_2");
        contacts.add(contact2);

        ChatContact contact3 = new ChatContact("Professor X", "Great job on the discussion post!");
        contact3.setOtherUserId("dummy_id_3");
        contacts.add(contact3);

        ChatContact contact4 = new ChatContact("Study Group", "Meet at the library at 5 PM?");
        contact4.setOtherUserId("dummy_id_4");
        contacts.add(contact4);

        adapter = new ChatContactAdapter(contacts, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    @Override
    public void onContactClick(ChatContact contact) {
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra("receiverId", contact.getOtherUserId());
        intent.putExtra("receiverName", contact.getOtherUserName());
        startActivity(intent);
    }
}
