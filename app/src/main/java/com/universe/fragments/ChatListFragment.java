package com.universe.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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

public class ChatListFragment extends Fragment implements ChatContactAdapter.OnContactClickListener {

    private RecyclerView recyclerView;
    private ChatContactAdapter adapter;
    private List<ChatContact> chatList;
    private FirebaseFirestore db;
    private String currentUserId;
    private List<String> blockedUsers = new ArrayList<>();
    private FloatingActionButton fabAddChat;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat_list, container, false);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        recyclerView = view.findViewById(R.id.recycler_chat_list);
        fabAddChat = view.findViewById(R.id.fab_add_chat);
        
        chatList = new ArrayList<>();
        adapter = new ChatContactAdapter(chatList, this);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        fetchBlockedUsersAndChats();

        fabAddChat.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), FindUsersActivity.class));
        });

        return view;
    }

    private void fetchBlockedUsersAndChats() {
        if (currentUserId == null) return;

        db.collection("users").document(currentUserId).get().addOnSuccessListener(documentSnapshot -> {
            User user = documentSnapshot.toObject(User.class);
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
                    if (isAdded()) {
                        chatList.clear();
                        if (value != null && !value.isEmpty()) {
                            for (com.google.firebase.firestore.QueryDocumentSnapshot doc : value) {
                                ChatContact chat = doc.toObject(ChatContact.class);
                                chat.setChatRoomId(doc.getId());
                                
                                String otherUserId = "";
                                for (String p : chat.getParticipants()) {
                                    if (!p.equals(currentUserId)) {
                                        otherUserId = p;
                                        break;
                                    }
                                }
                                chat.setOtherUserId(otherUserId);

                                if (!blockedUsers.contains(otherUserId)) {
                                    final ChatContact finalChat = chat;
                                    db.collection("users").document(otherUserId).get().addOnSuccessListener(userDoc -> {
                                        if (isAdded()) {
                                            finalChat.setOtherUserName(userDoc.getString("username"));
                                            if (!chatList.contains(finalChat)) {
                                                chatList.add(finalChat);
                                                adapter.notifyDataSetChanged();
                                            }
                                        }
                                    });
                                }
                            }
                        } else {
                            addDemoChats();
                        }
                    }
                });
    }

    private void addDemoChats() {
        ChatContact demo1 = new ChatContact();
        demo1.setOtherUserId("fest_bot");
        demo1.setOtherUserName("Fest Assistant");
        demo1.setLastMessage("Welcome! How can I help you today?");
        demo1.setLastMessageTime(System.currentTimeMillis());
        demo1.setParticipants(Arrays.asList(currentUserId, "fest_bot"));
        chatList.add(demo1);

        ChatContact demo2 = new ChatContact();
        demo2.setOtherUserId("campus_support");
        demo2.setOtherUserName("Campus Support");
        demo2.setLastMessage("Your inquiry has been received.");
        demo2.setLastMessageTime(System.currentTimeMillis() - 3600000);
        demo2.setParticipants(Arrays.asList(currentUserId, "campus_support"));
        chatList.add(demo2);
        
        adapter.notifyDataSetChanged();
    }

    @Override
    public void onContactClick(ChatContact contact) {
        Intent intent = new Intent(getActivity(), ChatActivity.class);
        intent.putExtra("receiverId", contact.getOtherUserId());
        intent.putExtra("receiverName", contact.getOtherUserName());
        startActivity(intent);
    }
}
