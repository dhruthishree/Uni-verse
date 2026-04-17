package com.universe.activities;

import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.universe.R;
import com.universe.adapters.MessageAdapter;
import com.universe.models.Message;
import com.universe.models.User;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * ChatActivity handles real-time bidirectional communication.
 * Now supports blocking users and simulated replies for demo contacts.
 */
public class ChatActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private MessageAdapter adapter;
    private List<Message> messageList;
    private EditText inputEditText;
    private ImageView sendButton;

    private String receiverId;
    private String receiverName;
    private String senderId;
    private String chatRoomId;

    private CircleImageView headerImage;
    private TextView headerName;
    private ImageView btnBack, btnBlock;

    private FirebaseFirestore db;
    private boolean isDemoChat = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        db = FirebaseFirestore.getInstance();
        senderId = FirebaseAuth.getInstance().getUid();
        receiverId = getIntent().getStringExtra("receiverId");
        receiverName = getIntent().getStringExtra("receiverName");

        if (senderId == null || receiverId == null) {
            Toast.makeText(this, "Session invalid", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        isDemoChat = receiverId.equals("fest_bot") || receiverId.equals("campus_support") || receiverId.startsWith("dummy_");

        String[] ids = {senderId, receiverId};
        Arrays.sort(ids);
        chatRoomId = ids[0] + "_" + ids[1];

        recyclerView = findViewById(R.id.chatRecyclerView);
        inputEditText = findViewById(R.id.chatInputEditText);
        sendButton = findViewById(R.id.sendMessageButton);
        headerImage = findViewById(R.id.chat_user_image);
        headerName = findViewById(R.id.chat_user_name);
        btnBack = findViewById(R.id.btn_back_chat);
        btnBlock = findViewById(R.id.btn_block_user);

        if (receiverName != null) {
            headerName.setText(receiverName);
        }

        btnBack.setOnClickListener(v -> finish());
        
        btnBlock.setOnClickListener(v -> showBlockDialog());

        messageList = new ArrayList<>();
        adapter = new MessageAdapter(messageList);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);

        if (isDemoChat) {
            loadDemoMessages();
        } else {
            loadReceiverInfo();
            listenForMessages();
        }

        sendButton.setOnClickListener(v -> sendMessage());
    }

    private void showBlockDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Block " + receiverName + "?")
                .setMessage("They will no longer be able to message you, and their posts will be hidden from your feed.")
                .setPositiveButton("Block", (dialog, which) -> blockUser())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void blockUser() {
        if (isDemoChat) {
            Toast.makeText(this, "You cannot block support bots.", Toast.LENGTH_SHORT).show();
            return;
        }
        
        db.collection("users").document(senderId)
                .update("blockedUsers", FieldValue.arrayUnion(receiverId))
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, receiverName + " blocked", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to block user", Toast.LENGTH_SHORT).show());
    }

    private void loadDemoMessages() {
        messageList.add(new Message(receiverId, senderId, "Hi! I'm your " + receiverName + ". How can I help you with the Uni-Verse app today?", System.currentTimeMillis() - 10000));
        adapter.notifyDataSetChanged();
    }

    private void loadReceiverInfo() {
        db.collection("users").document(receiverId).get().addOnSuccessListener(documentSnapshot -> {
            User user = documentSnapshot.toObject(User.class);
            if (user != null) {
                headerName.setText(user.getUsername());
                if (user.getProfileImageUrl() != null && !user.getProfileImageUrl().isEmpty()) {
                    Glide.with(this).load(user.getProfileImageUrl()).placeholder(R.drawable.ic_person).into(headerImage);
                }
            }
        });
    }

    private void listenForMessages() {
        db.collection("chats").document(chatRoomId)
                .collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null) {
                        messageList.clear();
                        messageList.addAll(value.toObjects(Message.class));
                        adapter.notifyDataSetChanged();
                        recyclerView.scrollToPosition(messageList.size() - 1);
                    }
                });
    }

    private void sendMessage() {
        String text = inputEditText.getText().toString().trim();
        if (TextUtils.isEmpty(text)) return;

        long timestamp = System.currentTimeMillis();
        Message message = new Message(senderId, receiverId, text, timestamp);
        inputEditText.setText("");

        if (isDemoChat) {
            messageList.add(message);
            adapter.notifyDataSetChanged();
            recyclerView.scrollToPosition(messageList.size() - 1);
            
            new Handler().postDelayed(() -> {
                String replyText = "Created for UNI support by UniVerse team to make ur uni life a bit more easier.";
                if (receiverId.equals("fest_bot")) {
                    replyText = "The Celestial Fest is going to be amazing! Don't forget to check the OAT at 7 PM. " + replyText;
                }
                Message reply = new Message(receiverId, senderId, replyText, System.currentTimeMillis());
                messageList.add(reply);
                adapter.notifyDataSetChanged();
                recyclerView.scrollToPosition(messageList.size() - 1);
            }, 1500);
        } else {
            CollectionReference chatRef = db.collection("chats").document(chatRoomId).collection("messages");
            chatRef.add(message).addOnSuccessListener(documentReference -> {
                updateChatMetaData(text, timestamp);
            });
        }
    }

    private void updateChatMetaData(String lastMsg, long timestamp) {
        Map<String, Object> chatData = new HashMap<>();
        chatData.put("participants", Arrays.asList(senderId, receiverId));
        chatData.put("lastMessage", lastMsg);
        chatData.put("lastMessageTime", timestamp);
        chatData.put("lastMessageSenderId", senderId);

        db.collection("chats").document(chatRoomId).set(chatData);
    }
}
