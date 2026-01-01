package com.example.myapplication.UI.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.User;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

public class ManageUsersActivity extends AppCompatActivity {

    private RecyclerView rvUsers;
    private TextView tvEmpty;
    private UserAdapter userAdapter;
    private List<User> userList;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_users);

        // Setup Toolbar (consistent style & back)
        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setTitle("Quản Lý Người Dùng");
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        rvUsers = findViewById(R.id.rv_users);
        tvEmpty = findViewById(R.id.tv_empty);

        mDatabase = FirebaseDatabase.getInstance().getReference("users");
        userList = new ArrayList<>();
        
        setupRecyclerView();
        loadUsers();
    }

    private void setupRecyclerView() {
        userAdapter = new UserAdapter(userList);
        rvUsers.setLayoutManager(new LinearLayoutManager(this));
        rvUsers.setAdapter(userAdapter);
    }

    private void loadUsers() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userList.clear();
                for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                    User user = userSnapshot.getValue(User.class);
                    if (user != null) {
                        userList.add(user);
                    }
                }
                userAdapter.notifyDataSetChanged();
                
                if (userList.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    rvUsers.setVisibility(View.GONE);
                } else {
                    tvEmpty.setVisibility(View.GONE);
                    rvUsers.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ManageUsersActivity.this, "Lỗi tải dữ liệu: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Inner Adapter Class
    private class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {
        private List<User> users;

        public UserAdapter(List<User> users) {
            this.users = users;
        }

        @NonNull
        @Override
        public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false);
            return new UserViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
            User user = users.get(position);
            String name = user.getName() != null ? user.getName() : "No Name";
            String email = user.getEmail() != null ? user.getEmail() : "No Email";
            holder.tvName.setText(name);
            holder.tvEmail.setText(email);
            
            String role = user.getRole() != null ? user.getRole() : "user";
            holder.tvRole.setText("Role: " + role);

            String imageUrl = user.getImageUrl();
            if (imageUrl != null) imageUrl = imageUrl.trim();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                holder.tvInitials.setVisibility(View.GONE);
                holder.imgAvatar.setVisibility(View.VISIBLE);
                com.bumptech.glide.Glide.with(holder.itemView.getContext())
                        .load(imageUrl)
                        .placeholder(R.drawable.ic_dash_user)
                        .error(R.drawable.ic_dash_user)
                        .centerCrop()
                        .into(holder.imgAvatar);
            } else {
                // Hiển thị chữ cái viết tắt trên nền tròn màu
                String initials = getInitials(name, email);
                holder.tvInitials.setText(initials);
                holder.tvInitials.setVisibility(View.VISIBLE);
                holder.imgAvatar.setVisibility(View.GONE);
                int color = pickColor(initials);
                android.graphics.drawable.Drawable bg = holder.tvInitials.getBackground();
                if (bg instanceof android.graphics.drawable.GradientDrawable) {
                    ((android.graphics.drawable.GradientDrawable) bg).setColor(color);
                }
            }
            
            // Xử lý sự kiện click vào user nếu cần (ví dụ: xem chi tiết, xóa)
            holder.itemView.setOnClickListener(v -> {
                Toast.makeText(ManageUsersActivity.this, "User: " + user.getName(), Toast.LENGTH_SHORT).show();
            });
        }

        @Override
        public int getItemCount() {
            return users.size();
        }

        class UserViewHolder extends RecyclerView.ViewHolder {
            ImageView imgAvatar;
            TextView tvName, tvEmail, tvRole, tvInitials;

            public UserViewHolder(@NonNull View itemView) {
                super(itemView);
                imgAvatar = itemView.findViewById(R.id.img_user_avatar);
                tvInitials = itemView.findViewById(R.id.tv_initials);
                tvName = itemView.findViewById(R.id.tv_user_name);
                tvEmail = itemView.findViewById(R.id.tv_user_email);
                tvRole = itemView.findViewById(R.id.tv_user_role);
            }
        }

        private String getInitials(String name, String email) {
            String source = (name != null && !name.trim().isEmpty()) ? name : email;
            if (source == null || source.trim().isEmpty()) return "?";
            String[] parts = source.trim().split("\\s+");
            if (parts.length == 1) {
                return parts[0].substring(0, 1).toUpperCase();
            }
            String first = parts[0];
            String last = parts[parts.length - 1];
            return (first.substring(0, 1) + last.substring(0, 1)).toUpperCase();
        }

        private int pickColor(String seed) {
            int[] palette = new int[]{
                    0xFFE57373, // red
                    0xFFFFB74D, // orange
                    0xFFFFF176, // yellow
                    0xFFAED581, // light green
                    0xFF64B5F6, // blue
                    0xFF9575CD, // purple
                    0xFF4DB6AC  // teal
            };
            int hash = 0;
            for (int i = 0; i < seed.length(); i++) {
                hash = 31 * hash + seed.charAt(i);
            }
            int idx = Math.abs(hash) % palette.length;
            return palette[idx];
        }
    }
}
