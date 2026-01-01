package com.example.myapplication.UI.admin;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton; // Sửa lại loại view cho đúng layout
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.adapter.AdminCategoryAdapter;
import com.example.myapplication.model.Category;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AdminCategoryListActivity extends AppCompatActivity implements AdminCategoryAdapter.OnCategoryActionListener {

    private RecyclerView recyclerView;
    private FloatingActionButton fabAddCategory;
    private DatabaseReference databaseReference;
    private List<Category> allCategories;     // Danh sách gốc
    private List<Category> visibleCategories; // Danh sách hiển thị (đã lọc)
    private AdminCategoryAdapter adapter;
    private EditText edtSearchCategory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_category_list);

        // Header back button
        ImageButton btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // Ánh xạ View
        recyclerView = findViewById(R.id.rv_categories);
        fabAddCategory = findViewById(R.id.fab_add_category);
        edtSearchCategory = findViewById(R.id.edt_search_category);

        // Firebase Config
        databaseReference = FirebaseDatabase.getInstance().getReference("categories");

        // Init List & Adapter
        allCategories = new ArrayList<>();
        visibleCategories = new ArrayList<>();
        adapter = new AdminCategoryAdapter(this, visibleCategories, this);
        
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Xử lý Tìm kiếm
        if (edtSearchCategory != null) {
            edtSearchCategory.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    applySearchFilter(s == null ? "" : s.toString());
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        // Nút Thêm mới
        fabAddCategory.setOnClickListener(v -> {
            startActivity(new Intent(AdminCategoryListActivity.this, AdminAddCategoryActivity.class));
        });

        // Tải dữ liệu
        fetchCategories();
    }

    private void fetchCategories() {
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                allCategories.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Category category = snapshot.getValue(Category.class);
                    if (category != null) {
                        // Gán ID từ key Firebase vào object để dùng cho Sửa/Xóa
                        category.setId(snapshot.getKey());
                        allCategories.add(category);
                    }
                }
                // Refresh lại list hiển thị theo từ khóa tìm kiếm hiện tại
                applySearchFilter(edtSearchCategory != null ? edtSearchCategory.getText().toString() : "");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(AdminCategoryListActivity.this, "Lỗi tải dữ liệu", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void applySearchFilter(String rawQuery) {
        String query = normalizeForSearch(rawQuery);
        visibleCategories.clear();

        if (query.isEmpty()) {
            visibleCategories.addAll(allCategories);
        } else {
            for (Category category : allCategories) {
                String name = normalizeForSearch(category != null ? category.getName() : null);
                if (!name.isEmpty() && name.contains(query)) {
                    visibleCategories.add(category);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    // Hàm chuẩn hóa chuỗi (bỏ dấu, lowercase) để tìm kiếm chính xác hơn
    private String normalizeForSearch(String input) {
        if (input == null) return "";
        String lower = input.trim().toLowerCase(Locale.ROOT);
        String normalized = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    // --- SỬA LỖI LOGIC TẠI ĐÂY ---
    @Override
    public void onEdit(Category category) {
        Intent intent = new Intent(this, AdminEditCategoryActivity.class);
        // [QUAN TRỌNG] Phải gửi toàn bộ Object với key là "category_object"
        // Key này phải khớp với key bên AdminEditCategoryActivity nhận
        intent.putExtra("category_object", category); 
        startActivity(intent);
    }

    @Override
    public void onDelete(Category category) {
        new AlertDialog.Builder(this)
                .setTitle("Xóa danh mục")
                .setMessage("Bạn có chắc chắn muốn xóa danh mục \"" + category.getName() + "\"?")
                .setPositiveButton("Xóa", (dialog, which) -> {
                    if (category.getId() != null) {
                        databaseReference.child(category.getId()).removeValue()
                                .addOnSuccessListener(aVoid -> Toast.makeText(AdminCategoryListActivity.this, "Đã xóa danh mục", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e -> Toast.makeText(AdminCategoryListActivity.this, "Xóa thất bại", Toast.LENGTH_SHORT).show());
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}