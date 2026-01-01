package com.example.myapplication.UI.support;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView; // Thêm import TextView để sửa tiêu đề
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.adapter.MessageAdapter;
import com.example.myapplication.model.Message;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class SupportActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private EditText editText;
    private View buttonSend;
    private ImageButton btnBack;
    private TextView tvTitle; // Tiêu đề Toolbar
    
    private MessageAdapter adapter;
    private List<Message> messages;
    
    private DatabaseReference chatRef;
    private String currentUserId; // ID của người đang cầm máy
    private String chatRoomId;    // ID phòng chat (Luôn là UID của Khách hàng)
    private boolean isAdmin = false; // Cờ đánh dấu nếu đang ở chế độ Admin

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_support);

        // 1. Xác thực người dùng
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            currentUserId = user.getUid();
        } else {
            Toast.makeText(this, "Vui lòng đăng nhập để chat", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        
        // 2. Xác định phòng chat & Chế độ (User hay Admin)
        // Admin sẽ nhận được "target_user_id" khi bấm từ danh sách hỗ trợ
        String targetUserId = getIntent().getStringExtra("target_user_id");
        
        if (targetUserId != null) {
            // --- CHẾ ĐỘ ADMIN ---
            isAdmin = true;
            chatRoomId = targetUserId; // Vào phòng của khách hàng
            if (tvTitle != null) tvTitle.setText("Chat với Khách hàng");
        } else {
            // --- CHẾ ĐỘ KHÁCH HÀNG ---
            isAdmin = false;
            chatRoomId = currentUserId; // Vào phòng của chính mình
            if (tvTitle != null) tvTitle.setText("Hỗ trợ khách hàng");
        }

        // 3. Kết nối Firebase
        chatRef = FirebaseDatabase.getInstance().getReference("chats").child(chatRoomId);

        setupRecyclerView();
        setupEvents();
        
        // 4. Lắng nghe tin nhắn
        loadMessages();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        recyclerView = findViewById(R.id.recyclerViewMessages);
        editText = findViewById(R.id.editTextMessage);
        buttonSend = findViewById(R.id.buttonSend);
        
        // Tìm tiêu đề trong layout (nếu bạn dùng layout activity_support.xml chuẩn tôi gửi)
        // Nếu layout bạn dùng Toolbar thì findViewById(R.id.toolbar_title) hoặc tương tự
        // Ở đây tôi giả định bạn có TextView tiêu đề cạnh nút Back như layout mẫu
        // Nếu không có, dòng setText bên trên sẽ bị bỏ qua (an toàn).
        View headerView = findViewById(R.id.header_container); // Ví dụ ID container
        if (headerView != null) {
             // Tìm TextView con nếu cần, hoặc để mặc định layout
        }
    }

    private void setupRecyclerView() {
        messages = new ArrayList<>();
        // Adapter cần biết currentUserId để biết tin nhắn nào là CỦA MÌNH (hiện bên phải)
        adapter = new MessageAdapter(messages, currentUserId);
        
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true); // Luôn hiện tin mới nhất ở đáy
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);
    }

    private void setupEvents() {
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        if (buttonSend != null) {
            buttonSend.setOnClickListener(v -> {
                String msgContent = editText.getText().toString().trim();
                if (!TextUtils.isEmpty(msgContent)) {
                    sendMessage(msgContent);
                    editText.setText("");
                }
            });
        }
    }

    private void loadMessages() {
        chatRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                messages.clear();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    try {
                        Message message = dataSnapshot.getValue(Message.class);
                        if (message != null) {
                            messages.add(message);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                adapter.notifyDataSetChanged();
                if (!messages.isEmpty()) {
                    recyclerView.scrollToPosition(messages.size() - 1);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(SupportActivity.this, "Lỗi tải tin nhắn", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void sendMessage(String content) {
        String messageId = chatRef.push().getKey();
        if (messageId == null) return;
        
        // Logic Người Nhận:
        // - Nếu tôi là Khách (chủ phòng) -> Gửi cho "ADMIN"
        // - Nếu tôi là Admin -> Gửi cho Khách (chatRoomId)
        String receiverId = isAdmin ? chatRoomId : "ADMIN";

        // Tạo tin nhắn text
        Message message = new Message(currentUserId, receiverId, content, System.currentTimeMillis());
        
        chatRef.child(messageId).setValue(message)
                .addOnFailureListener(e -> 
                    Toast.makeText(SupportActivity.this, "Gửi thất bại", Toast.LENGTH_SHORT).show()
                );
    }
}