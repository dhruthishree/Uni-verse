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
import com.universe.utils.ChatNotificationManager;
import com.universe.utils.NotificationHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * ChatActivity — sends OneSignal push notification to recipient when message sent.
 *
 * ORIGINAL: all message loading, sending, block, demo chat — unchanged.
 *
 * ADDED in sendMessage():
 *   After saving message to Firestore, fetches recipient's oneSignalId
 *   from Firestore and calls NotificationHelper.sendToPlayer() to push
 *   a notification to their device even if app is fully closed.
 */
public class ChatActivity extends AppCompatActivity {

    // ORIGINAL fields
    private RecyclerView recyclerView;
    private MessageAdapter adapter;
    private List<Message> messageList;
    private EditText inputEditText;
    private ImageView sendButton;

    private String receiverId;
    private String receiverName;
    private String senderId;
    private String senderName; // fetched for notification title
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

        db         = FirebaseFirestore.getInstance();
        senderId   = FirebaseAuth.getInstance().getUid();
        receiverId   = getIntent().getStringExtra("receiverId");
        receiverName = getIntent().getStringExtra("receiverName");

        if (senderId == null || receiverId == null) {
            Toast.makeText(this, "Session invalid", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        isDemoChat = receiverId.equals("fest_bot")
                || receiverId.equals("campus_support")
                || receiverId.startsWith("dummy_");

        String[] ids = {senderId, receiverId};
        Arrays.sort(ids);
        chatRoomId = ids[0] + "_" + ids[1];

        // ORIGINAL view bindings
        recyclerView  = findViewById(R.id.chatRecyclerView);
        inputEditText = findViewById(R.id.chatInputEditText);
        sendButton    = findViewById(R.id.sendMessageButton);
        headerImage   = findViewById(R.id.chat_user_image);
        headerName    = findViewById(R.id.chat_user_name);
        btnBack       = findViewById(R.id.btn_back_chat);
        btnBlock      = findViewById(R.id.btn_block_user);

        if (receiverName != null) headerName.setText(receiverName);

        btnBack.setOnClickListener(v -> finish());
        btnBlock.setOnClickListener(v -> showBlockDialog());

        messageList = new ArrayList<>();
        adapter     = new MessageAdapter(messageList);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        recyclerView.setLayoutManager(lm);
        recyclerView.setAdapter(adapter);

        // Fetch sender's own username for notification title
        fetchSenderName();

        if (isDemoChat) {
            loadDemoMessages();
        } else {
            loadReceiverInfo();
            listenForMessages();
        }

        sendButton.setOnClickListener(v -> sendMessage());
    }

    @Override protected void onResume() {
        super.onResume();
        if (chatRoomId != null) ChatNotificationManager.setActiveChatRoom(chatRoomId);
    }

    @Override protected void onPause() {
        super.onPause();
        ChatNotificationManager.clearActiveChatRoom();
    }

    private void fetchSenderName() {
        db.collection("users").document(senderId).get()
                .addOnSuccessListener(doc -> senderName = doc.getString("username"));
    }

    // ── ALL BELOW: ORIGINAL UNCHANGED ────────────────────────────────────────

    private void showBlockDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Block " + receiverName + "?")
                .setMessage("They will no longer be able to message you.")
                .setPositiveButton("Block", (dialog, which) -> blockUser())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void blockUser() {
        if (isDemoChat) {
            Toast.makeText(this, "Cannot block support bots.", Toast.LENGTH_SHORT).show();
            return;
        }
        db.collection("users").document(senderId)
                .update("blockedUsers", FieldValue.arrayUnion(receiverId))
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, receiverName + " blocked", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    private void loadDemoMessages() {
        messageList.add(new Message(receiverId, senderId,
                "Hi! I'm your " + receiverName + ". How can I help you today?",
                System.currentTimeMillis() - 10000));
        adapter.notifyDataSetChanged();
    }

    private void loadReceiverInfo() {
        db.collection("users").document(receiverId).get()
                .addOnSuccessListener(doc -> {
                    User user = doc.toObject(User.class);
                    if (user != null) {
                        headerName.setText(user.getUsername());
                        if (user.getProfileImageUrl() != null && !user.getProfileImageUrl().isEmpty()) {
                            Glide.with(this).load(user.getProfileImageUrl())
                                    .placeholder(R.drawable.ic_person).into(headerImage);
                        }
                    }
                });
    }

    private void listenForMessages() {
        db.collection("chats").document(chatRoomId)
                .collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;
                    messageList.clear();
                    messageList.addAll(value.toObjects(Message.class));
                    adapter.notifyDataSetChanged();
                    if (!messageList.isEmpty())
                        recyclerView.scrollToPosition(messageList.size() - 1);
                });
    }

    private void sendMessage() {
        String text = inputEditText.getText().toString().trim();
        if (TextUtils.isEmpty(text)) return;

        long timestamp  = System.currentTimeMillis();
        Message message = new Message(senderId, receiverId, text, timestamp);
        inputEditText.setText("");

        if (isDemoChat) {
            messageList.add(message);
            adapter.notifyDataSetChanged();
            recyclerView.scrollToPosition(messageList.size() - 1);
            new Handler().postDelayed(() -> {
                String reply = receiverId.equals("fest_bot")
                        ? "The Celestial Fest is going to be amazing! OAT stage at 7 PM. Stay tuned!"
                        : "Thanks for reaching out! UniVerse support is here to help.";
                messageList.add(new Message(receiverId, senderId, reply, System.currentTimeMillis()));
                adapter.notifyDataSetChanged();
                recyclerView.scrollToPosition(messageList.size() - 1);
            }, 1500);
        } else {
            CollectionReference chatRef = db.collection("chats")
                    .document(chatRoomId).collection("messages");

            chatRef.add(message).addOnSuccessListener(ref -> {
                updateChatMetaData(text, timestamp);

                // ── SEND PUSH NOTIFICATION TO RECIPIENT ──────────────────────
                // Fetch recipient's OneSignal player ID from Firestore,
                // then push a notification to their device even if app is closed
                db.collection("users").document(receiverId).get()
                        .addOnSuccessListener(userDoc -> {
                            String playerId = userDoc.getString("oneSignalId");
                            if (playerId != null && !playerId.isEmpty()) {
                                String notifTitle = "💬 " + (senderName != null ? senderName : "Someone");
                                NotificationHelper.sendToPlayer(playerId, notifTitle, text);
                            }
                        });
                // ─────────────────────────────────────────────────────────────
            });
        }
    }

    private void updateChatMetaData(String lastMsg, long timestamp) {
        Map<String, Object> chatData = new HashMap<>();
        chatData.put("participants",        Arrays.asList(senderId, receiverId));
        chatData.put("lastMessage",         lastMsg);
        chatData.put("lastMessageTime",     timestamp);
        chatData.put("lastMessageSenderId", senderId);
        db.collection("chats").document(chatRoomId).set(chatData);
    }
}
