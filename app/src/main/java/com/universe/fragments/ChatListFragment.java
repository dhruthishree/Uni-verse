package com.universe.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.universe.R;
import com.universe.activities.ChatActivity;
import com.universe.activities.FindUsersActivity;
import com.universe.adapters.ChatContactAdapter;
import com.universe.models.ChatContact;
import com.universe.models.User;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * ChatListFragment — shows all conversations.
 * Integrated with pinned demo bots and real-time chat updates.
 */
public class ChatListFragment extends Fragment
        implements ChatContactAdapter.OnContactClickListener {

    private RecyclerView recyclerView;
    private ChatContactAdapter adapter;
    private List<ChatContact> chatList;
    private FirebaseFirestore db;
    private String currentUserId;
    private List<String> blockedUsers = new ArrayList<>();
    private FloatingActionButton fabAddChat;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat_list, container, false);

        db            = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        recyclerView = view.findViewById(R.id.recycler_chat_list);
        fabAddChat   = view.findViewById(R.id.fab_add_chat);

        chatList = new ArrayList<>();
        adapter  = new ChatContactAdapter(chatList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        // Always add demo bots immediately
        addDemoBots();

        if (currentUserId != null) {
            fetchBlockedUsersAndChats();
        }

        fabAddChat.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), FindUsersActivity.class)));

        return view;
    }

    private void fetchBlockedUsersAndChats() {
        if (currentUserId == null) return;
        db.collection("users").document(currentUserId).get()
                .addOnSuccessListener(doc -> {
                    if (!isAdded()) return;
                    User user = doc.toObject(User.class);
                    if (user != null && user.getBlockedUsers() != null) {
                        blockedUsers = user.getBlockedUsers();
                    }
                    loadChats();
                });
    }

    private void loadChats() {
        db.collection("chats")
                .whereArrayContains("participants", currentUserId)
                .orderBy("lastMessageTime", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        if (error.getMessage() != null && error.getMessage().contains("index")) {
                            if (getContext() != null)
                                Toast.makeText(getContext(), "Setting up database...", Toast.LENGTH_LONG).show();
                        }
                        return;
                    }
                    if (!isAdded()) return;

                    chatList.clear();
                    addDemoBots();

                    if (value != null && !value.isEmpty()) {
                        for (com.google.firebase.firestore.QueryDocumentSnapshot doc : value) {
                            ChatContact chat = doc.toObject(ChatContact.class);
                            chat.setChatRoomId(doc.getId());

                            String otherUserId = "";
                            if (chat.getParticipants() != null) {
                                for (String p : chat.getParticipants()) {
                                    if (!p.equals(currentUserId)) {
                                        otherUserId = p;
                                        break;
                                    }
                                }
                            }
                            chat.setOtherUserId(otherUserId);

                            // Skip blocked or empty or demo bot IDs from Firestore to avoid duplication
                            if (otherUserId.isEmpty() || otherUserId.equals("fest_bot") || 
                                otherUserId.equals("campus_support") || blockedUsers.contains(otherUserId)) {
                                continue;
                            }

                            final ChatContact finalChat = chat;
                            final String finalOtherUid  = otherUserId;

                            db.collection("users").document(finalOtherUid).get()
                                    .addOnSuccessListener(userDoc -> {
                                        if (!isAdded()) return;
                                        finalChat.setOtherUserName(userDoc.getString("username"));
                                        
                                        boolean alreadyAdded = false;
                                        for (ChatContact c : chatList) {
                                            if (finalOtherUid.equals(c.getOtherUserId())) {
                                                alreadyAdded = true;
                                                break;
                                            }
                                        }
                                        if (!alreadyAdded) {
                                            chatList.add(finalChat);
                                            adapter.notifyDataSetChanged();
                                        }
                                    });
                        }
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    private void addDemoBots() {
        ChatContact festBot = new ChatContact();
        festBot.setOtherUserId("fest_bot");
        festBot.setOtherUserName("🎉 Fest Assistant (AI)");
        festBot.setLastMessage("Ask me anything about campus events!");
        festBot.setLastMessageTime(System.currentTimeMillis());
        festBot.setParticipants(Arrays.asList(currentUserId != null ? currentUserId : "guest", "fest_bot"));
        chatList.add(festBot);

        ChatContact support = new ChatContact();
        support.setOtherUserId("campus_support");
        support.setOtherUserName("🎓 Campus Support (AI)");
        support.setLastMessage("How can I help you today?");
        support.setLastMessageTime(System.currentTimeMillis() - 3600000);
        support.setParticipants(Arrays.asList(currentUserId != null ? currentUserId : "guest", "campus_support"));
        chatList.add(support);
    }

    @Override
    public void onContactClick(ChatContact contact) {
        Intent intent = new Intent(getActivity(), ChatActivity.class);
        intent.putExtra("receiverId",   contact.getOtherUserId());
        intent.putExtra("receiverName", contact.getOtherUserName());
        startActivity(intent);
    }
}
