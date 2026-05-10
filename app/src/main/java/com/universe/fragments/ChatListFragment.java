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

/**
 * ChatListFragment — shows all conversations.
 *
 * FIX: Demo bots (Fest Assistant, Campus Support) were disappearing
 * when the user had real chats in Firestore because addDemoChats()
 * was only called inside the "else" branch (when Firestore returned empty).
 *
 * Fix: Demo bots are now ALWAYS pinned at the top of the list,
 * followed by real chats ordered by most recent message.
 * Original logic for loading real chats and blocked users is unchanged.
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

        fetchBlockedUsersAndChats();

        fabAddChat.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), FindUsersActivity.class)));

        return view;
    }

    private void fetchBlockedUsersAndChats() {
        if (currentUserId == null) return;
        db.collection("users").document(currentUserId).get()
                .addOnSuccessListener(doc -> {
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
                    if (!isAdded()) return;

                    chatList.clear();

                    // FIX: ALWAYS add demo bots at the top first
                    // They were disappearing when real chats existed
                    addDemoBots();

                    if (value != null && !value.isEmpty()) {
                        // Add real chats below the demo bots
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

                            // Skip blocked users
                            if (blockedUsers.contains(otherUserId)) continue;

                            final ChatContact finalChat = chat;
                            final String finalOtherUid  = otherUserId;

                            db.collection("users").document(finalOtherUid).get()
                                    .addOnSuccessListener(userDoc -> {
                                        if (!isAdded()) return;
                                        finalChat.setOtherUserName(userDoc.getString("username"));
                                        // Avoid duplicates (Firestore listener fires multiple times)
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

    /**
     * Always-visible pinned demo bots at the top of the chat list.
     * Added regardless of whether the user has real chats.
     */
    private void addDemoBots() {
        ChatContact festBot = new ChatContact();
        festBot.setOtherUserId("fest_bot");
        festBot.setOtherUserName("🎉 Fest Assistant");
        festBot.setLastMessage("Ask me anything about campus events!");
        festBot.setLastMessageTime(System.currentTimeMillis());
        festBot.setParticipants(Arrays.asList(currentUserId, "fest_bot"));
        chatList.add(festBot);

        ChatContact support = new ChatContact();
        support.setOtherUserId("campus_support");
        support.setOtherUserName("🎓 Campus Support");
        support.setLastMessage("How can I help you today?");
        support.setLastMessageTime(System.currentTimeMillis() - 3600000);
        support.setParticipants(Arrays.asList(currentUserId, "campus_support"));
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
