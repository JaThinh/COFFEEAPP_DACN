package com.example.myapplication.UI.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.UI.support.SupportActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AdminSupportListActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ImageButton btnBack;
    private List<String> userIds;
    private SupportListAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_support_list);

        btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rv_support_list);
        userIds = new ArrayList<>();
        adapter = new SupportListAdapter(userIds);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        loadChatRooms();
    }

    private void loadChatRooms() {
        DatabaseReference chatsRef = FirebaseDatabase.getInstance().getReference("chats");
        chatsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userIds.clear();
                for (DataSnapshot userChatSnapshot : snapshot.getChildren()) {
                    String uid = userChatSnapshot.getKey();
                    if (uid != null) userIds.add(uid);
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    private class SupportListAdapter extends RecyclerView.Adapter<SupportListAdapter.ViewHolder> {
        private List<String> list;
        public SupportListAdapter(List<String> list) { this.list = list; }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_support_user, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String uid = list.get(position);

            // [ĐÃ SỬA] Dùng .setText() thay vì .text = ...
            holder.tvUserId.setText("Khách hàng: " + uid);

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(AdminSupportListActivity.this, SupportActivity.class);
                intent.putExtra("target_user_id", uid);
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() { return list.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvUserId;
            ViewHolder(View itemView) {
                super(itemView);
                tvUserId = itemView.findViewById(R.id.tv_user_id);
            }
        }
    }
}