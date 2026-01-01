package com.example.myapplication.UI.admin;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.myapplication.R;
import com.example.myapplication.adapter.AdminCategoryAdapter;
import com.example.myapplication.adapter.CategoryIconAdapter;
import com.example.myapplication.model.Category;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AdminCategoryActivity extends AppCompatActivity {

    private RecyclerView rcvCategories;
    private AdminCategoryAdapter adapter;
    private List<Category> categoryList;
    private DatabaseReference categoriesRef;
    private ProgressBar progressBar;
    private View emptyStateLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_category);

        initToolbar();
        initViews();
        initFirebase();
        loadCategories();
    }

    private void initToolbar() {
        View btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }
    }

    private void initViews() {
        rcvCategories = findViewById(R.id.rcv_categories);
        progressBar = findViewById(R.id.progress_bar);
        emptyStateLayout = findViewById(R.id.layout_empty);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add_category);

        rcvCategories.setLayoutManager(new LinearLayoutManager(this));
        categoryList = new ArrayList<>();
        
        adapter = new AdminCategoryAdapter(this, categoryList, new AdminCategoryAdapter.OnCategoryActionListener() {
            @Override
            public void onEdit(Category category) {
                showAddEditDialog(category);
            }

            @Override
            public void onDelete(Category category) {
                showDeleteConfirmDialog(category);
            }
        });
        rcvCategories.setAdapter(adapter);

        fabAdd.setOnClickListener(v -> showAddEditDialog(null));
    }

    private void initFirebase() {
        categoriesRef = FirebaseDatabase.getInstance().getReference("categories");
    }

    private void loadCategories() {
        progressBar.setVisibility(View.VISIBLE);
        categoriesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                categoryList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Category category = data.getValue(Category.class);
                    if (category != null) {
                        if (category.getId() == null || category.getId().isEmpty()) {
                            category.setId(data.getKey());
                        }
                        categoryList.add(category);
                    }
                }
                adapter.notifyDataSetChanged();
                progressBar.setVisibility(View.GONE);
                checkEmptyState();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(AdminCategoryActivity.this, "Lỗi tải danh mục: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void checkEmptyState() {
        if (emptyStateLayout != null) {
            boolean isEmpty = categoryList.isEmpty();
            emptyStateLayout.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
            rcvCategories.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        }
    }

    private void showAddEditDialog(final Category category) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_category, null);
        builder.setView(view);

        final TextView tvTitle = view.findViewById(R.id.tv_dialog_title);
        final Spinner spinnerIcon = view.findViewById(R.id.spinner_category_selector);
        final ImageView ivPreview = view.findViewById(R.id.iv_icon_preview);
        
        MaterialButton btnSave = view.findViewById(R.id.btn_save);
        MaterialButton btnCancel = view.findViewById(R.id.btn_cancel);

        List<CategoryIconAdapter.CategoryIcon> iconList = new ArrayList<>();
        // Dùng icon local trong res/drawable (lưu vào DB dưới dạng tên drawable)
        iconList.add(new CategoryIconAdapter.CategoryIcon("Cà phê", "ic_coffee"));
        iconList.add(new CategoryIconAdapter.CategoryIcon("Trà", "ic_tea"));
        iconList.add(new CategoryIconAdapter.CategoryIcon("Trà sữa", "ic_milktea"));
        iconList.add(new CategoryIconAdapter.CategoryIcon("Nước ép", "ic_juice"));
        iconList.add(new CategoryIconAdapter.CategoryIcon("Sinh tố", "ic_smoothie"));
        iconList.add(new CategoryIconAdapter.CategoryIcon("Matcha / Đá xay", "ic_matcha"));
        iconList.add(new CategoryIconAdapter.CategoryIcon("Bánh", "ic_cake"));
        iconList.add(new CategoryIconAdapter.CategoryIcon("Khác", "ic_category_default"));

        CategoryIconAdapter iconAdapter = new CategoryIconAdapter(this, iconList);
        spinnerIcon.setAdapter(iconAdapter);

        spinnerIcon.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                CategoryIconAdapter.CategoryIcon selectedIcon = iconList.get(position);
                String imageValue = selectedIcon != null ? selectedIcon.getImageUrl() : null;
                if (imageValue != null) imageValue = imageValue.trim();
                int resId = (imageValue != null && !imageValue.isEmpty())
                        ? getResources().getIdentifier(imageValue, "drawable", getPackageName())
                        : 0;
                if (resId != 0) {
                    ivPreview.setImageResource(resId);
                } else {
                    Glide.with(AdminCategoryActivity.this)
                            .load(imageValue)
                            .placeholder(R.drawable.ic_coffee_placeholder)
                            .error(R.drawable.ic_coffee_placeholder)
                            .into(ivPreview);
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        if (category != null) {
            tvTitle.setText("Cập nhật Danh mục");
            btnSave.setText("Lưu thay đổi");
            for (int i = 0; i < iconList.size(); i++) {
                if (iconList.get(i).getImageUrl().equals(category.getImageUrl())) {
                    spinnerIcon.setSelection(i);
                    break;
                }
            }
        } else {
            tvTitle.setText("Thêm Danh mục mới");
            btnSave.setText("Thêm mới");
        }

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        }
        dialog.show();

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            CategoryIconAdapter.CategoryIcon selectedItem = (CategoryIconAdapter.CategoryIcon) spinnerIcon.getSelectedItem();
            if (selectedItem == null) return;

            String name = selectedItem.getName();
            String imageUrl = selectedItem.getImageUrl();

            if (category == null) {
                String id = categoriesRef.push().getKey();
                if (id != null) {
                    Category newCategory = new Category(id, name, imageUrl);
                    categoriesRef.child(id).setValue(newCategory)
                            .addOnSuccessListener(aVoid -> Toast.makeText(this, "Thêm thành công", Toast.LENGTH_SHORT).show());
                }
            } else {
                Category updatedCategory = new Category(category.getId(), name, imageUrl);
                categoriesRef.child(category.getId()).setValue(updatedCategory)
                        .addOnSuccessListener(aVoid -> Toast.makeText(this, "Cập nhật thành công", Toast.LENGTH_SHORT).show());
            }
            dialog.dismiss();
        });
    }

    private void showDeleteConfirmDialog(final Category category) {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận xóa")
                .setMessage("Bạn có chắc muốn xóa danh mục \"" + category.getName() + "\"?")
                .setPositiveButton("Xóa", (dialog, which) -> {
                    categoriesRef.child(category.getId()).removeValue()
                        .addOnSuccessListener(aVoid -> Toast.makeText(this, "Đã xóa danh mục", Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}
