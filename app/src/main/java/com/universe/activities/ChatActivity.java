package com.universe.activities;

import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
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
import com.universe.BuildConfig;
import com.universe.R;
import com.universe.adapters.MessageAdapter;
import com.universe.api.ChatApiService;
import com.universe.api.OpenRouterResponse;
import com.universe.api.QuoteResponse;
import com.universe.models.Message;
import com.universe.models.User;
import com.universe.utils.ChatNotificationManager;
import com.universe.utils.NotificationHelper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import de.hdodenhof.circleimageview.CircleImageView;
import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * ChatActivity handles real-time bidirectional communication.
 * Integrated with OpenRouter AI and OneSignal Push Notifications.
 */
public class ChatActivity extends AppCompatActivity {

    private static final String TAG = "UniVerseAI";

    private RecyclerView recyclerView;
    private MessageAdapter adapter;
    private List<Message> messageList;
    private EditText inputEditText;
    private ImageView sendButton;

    private String receiverId;
    private String receiverName;
    private String senderId;
    private String senderName; 
    private String chatRoomId;

    private CircleImageView headerImage;
    private TextView headerName;
    private ImageView btnBack, btnBlock;

    private FirebaseFirestore db;
    private boolean isDemoChat = false;

    private ChatApiService apiService;
    // OpenRouter API Key fetched from local.properties via BuildConfig
    private final String OPENROUTER_KEY = BuildConfig.OPENROUTER_KEY;
    
    private TextView tvTypingIndicator;
    private View quickReplyContainer;
    private List<String> conversationHistory = new ArrayList<>();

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
        tvTypingIndicator = findViewById(R.id.tvTypingIndicator);
        quickReplyContainer = findViewById(R.id.horizontalQuickReplies);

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

        initRetrofit();
        setupQuickReplies();
        fetchSenderName();

        if (isDemoChat) {
            loadDemoMessages();
            quickReplyContainer.setVisibility(View.VISIBLE);
        } else {
            loadReceiverInfo();
            listenForMessages();
            quickReplyContainer.setVisibility(View.GONE);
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

    private void initRetrofit() {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://openrouter.ai/api/v1/")
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        apiService = retrofit.create(ChatApiService.class);
    }

    private void setupQuickReplies() {
        findViewById(R.id.chipHelp).setOnClickListener(v -> quickSendMessage("Help me"));
        findViewById(R.id.chipJoke).setOnClickListener(v -> quickSendMessage("Tell me a joke"));
        findViewById(R.id.chipMotivate).setOnClickListener(v -> quickSendMessage("Motivate me"));
        findViewById(R.id.chipPyq).setOnClickListener(v -> quickSendMessage("Show me PYQs"));
        findViewById(R.id.chipClear).setOnClickListener(v -> {
            conversationHistory.clear();
            Toast.makeText(this, "AI Memory Cleared", Toast.LENGTH_SHORT).show();
        });
    }

    private void quickSendMessage(String text) {
        inputEditText.setText(text);
        sendMessage();
    }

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
        messageList.add(new Message(receiverId, senderId, "Hi! I'm your " + receiverName + ". Ask me anything about Uni-Verse!", System.currentTimeMillis() - 10000));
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
            
            processSmartReply(text);
        } else {
            CollectionReference chatRef = db.collection("chats").document(chatRoomId).collection("messages");
            chatRef.add(message).addOnSuccessListener(documentReference -> {
                updateChatMetaData(text, timestamp);
                
                // Send Push Notification
                db.collection("users").document(receiverId).get()
                        .addOnSuccessListener(userDoc -> {
                            String playerId = userDoc.getString("oneSignalId");
                            if (playerId != null && !playerId.isEmpty()) {
                                String notifTitle = "💬 " + (senderName != null ? senderName : "Someone");
                                NotificationHelper.sendToPlayer(playerId, notifTitle, text);
                            }
                        });
            }).addOnFailureListener(e -> {
                Log.e(TAG, "Chat send failed: " + e.getMessage());
                Toast.makeText(this, "Failed to send: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void processSmartReply(String userMessage) {
        String lowerMsg = userMessage.toLowerCase();
        
        showTyping(true);

        if (lowerMsg.contains("pyq")) {
            addBotReply("You can find Previous Year Questions in the Archive section from the main navigation bar! 📚");
            return;
        }
        if (lowerMsg.contains("motivate")) {
            fetchQuote();
            return;
        }

        generateAiResponse(userMessage);
    }

    private void showTyping(boolean isTyping) {
        tvTypingIndicator.setVisibility(isTyping ? View.VISIBLE : View.GONE);
        tvTypingIndicator.setText(receiverName + " is thinking...");
    }

    private void fetchQuote() {
        apiService.getRandomQuote("https://api.quotable.io/random").enqueue(new Callback<QuoteResponse>() {
            @Override
            public void onResponse(@NonNull Call<QuoteResponse> call, @NonNull Response<QuoteResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    addBotReply(response.body().getContent() + " — Motivating you to succeed in Uni-Verse! ✨");
                } else {
                    generateAiResponse("Inspire me with a quote.");
                }
            }

            @Override
            public void onFailure(@NonNull Call<QuoteResponse> call, @NonNull Throwable t) {
                generateAiResponse("Inspire me with a quote.");
            }
        });
    }

    private void generateAiResponse(String text) {
        List<Map<String, String>> messages = new ArrayList<>();
        
        Map<String, String> systemMsg = new HashMap<>();
        systemMsg.put("role", "system");
        systemMsg.put("content", "You are a helpful assistant for 'Uni-Verse' app.");
        messages.add(systemMsg);

        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", text);
        messages.add(userMsg);

        Map<String, Object> body = new HashMap<>();
        body.put("model", "openrouter/auto"); 
        body.put("messages", messages);

        apiService.getOpenRouterResponse(OPENROUTER_KEY, "https://github.com/dhrut/Uni-Verse", "Uni-Verse App", body)
                .enqueue(new Callback<OpenRouterResponse>() {
            @Override
            public void onResponse(@NonNull Call<OpenRouterResponse> call, @NonNull Response<OpenRouterResponse> response) {
                showTyping(false);
                if (response.isSuccessful() && response.body() != null && response.body().getChoices() != null && !response.body().getChoices().isEmpty()) {
                    String aiReply = response.body().getChoices().get(0).getMessage().getContent();
                    if (aiReply != null) aiReply = aiReply.trim();
                    addBotReply(aiReply != null ? aiReply : "I'm here to help!");
                } else {
                    Log.e(TAG, "OpenRouter Error: " + response.code());
                    addBotReply("I'm having a bit of a brain freeze. Try again in a second?");
                }
            }

            @Override
            public void onFailure(@NonNull Call<OpenRouterResponse> call, @NonNull Throwable t) {
                showTyping(false);
                Log.e(TAG, "Network failure", t);
                addBotReply("I lost my connection! Please check your internet.");
            }
        });
    }

    private void addBotReply(String replyText) {
        new Handler().postDelayed(() -> {
            Message reply = new Message(receiverId, senderId, replyText, System.currentTimeMillis());
            messageList.add(reply);
            adapter.notifyDataSetChanged();
            recyclerView.scrollToPosition(messageList.size() - 1);
            showTyping(false);
        }, 800);
    }

    private void updateChatMetaData(String lastMsg, long timestamp) {
        Map<String, Object> chatData = new HashMap<>();
        chatData.put("participants", Arrays.asList(senderId, receiverId));
        chatData.put("lastMessage", lastMsg);
        chatData.put("lastMessageTime", timestamp);
        chatData.put("lastMessageSenderId", senderId);

        db.collection("chats").document(chatRoomId)
                .set(chatData, com.google.firebase.firestore.SetOptions.merge());
    }
}
