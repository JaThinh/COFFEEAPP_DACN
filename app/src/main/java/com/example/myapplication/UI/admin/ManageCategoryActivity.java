package com.example.myapplication.UI.admin;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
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
import java.text.Normalizer;
import java.util.Locale;

public class ManageCategoryActivity extends AppCompatActivity {

    private RecyclerView rcvCategories;
    private AdminCategoryAdapter adapter;
    private List<Category> allCategories;
    private List<Category> visibleCategories;
    private DatabaseReference categoriesRef;
    private View emptyStateLayout;
    private EditText edtSearchCategory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_category);

        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setTitle("Quản Lý Danh Mục");
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        rcvCategories = findViewById(R.id.rcv_categories);
        emptyStateLayout = findViewById(R.id.layout_empty);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add_category);
        edtSearchCategory = findViewById(R.id.edt_search_category);

        rcvCategories.setLayoutManager(new GridLayoutManager(this, 2));
        allCategories = new ArrayList<>();
        visibleCategories = new ArrayList<>();
        adapter = new AdminCategoryAdapter(this, visibleCategories, new AdminCategoryAdapter.OnCategoryActionListener() {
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

        categoriesRef = FirebaseDatabase.getInstance().getReference("categories");
        loadCategories();

        fabAdd.setOnClickListener(v -> showAddEditDialog(null));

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
    }

    private void loadCategories() {
        categoriesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allCategories.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Category category = data.getValue(Category.class);
                    if (category != null) {
                        category.setId(data.getKey());
                        allCategories.add(category);
                    }
                }
                applySearchFilter(edtSearchCategory != null ? edtSearchCategory.getText().toString() : "");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ManageCategoryActivity.this, "Lỗi tải danh mục", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void checkEmptyState() {
        boolean isEmpty = visibleCategories == null || visibleCategories.isEmpty();
        emptyStateLayout.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rcvCategories.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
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
        checkEmptyState();
    }

    private String normalizeForSearch(String input) {
        if (input == null) return "";
        String lower = input.trim().toLowerCase(Locale.ROOT);
        String normalized = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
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

        // --- CẬP NHẬT DỮ LIỆU THẬT CLOUDINARY ---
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
                CategoryIconAdapter.CategoryIcon selected = iconList.get(position);
                String imageValue = selected != null ? selected.getImageUrl() : null;
                if (imageValue != null) imageValue = imageValue.trim();
                int resId = (imageValue != null && !imageValue.isEmpty())
                        ? getResources().getIdentifier(imageValue, "drawable", getPackageName())
                        : 0;
                if (resId != 0) {
                    ivPreview.setImageResource(resId);
                } else {
                    Glide.with(ManageCategoryActivity.this)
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
                    categoriesRef.child(id).setValue(new Category(id, name, imageUrl))
                            .addOnSuccessListener(aVoid -> Toast.makeText(this, "Thêm thành công", Toast.LENGTH_SHORT).show());
                }
            } else {
                categoriesRef.child(category.getId()).setValue(new Category(category.getId(), name, imageUrl))
                        .addOnSuccessListener(aVoid -> Toast.makeText(this, "Cập nhật thành công", Toast.LENGTH_SHORT).show());
            }
            dialog.dismiss();
        });
    }

    private void showDeleteConfirmDialog(final Category category) {
        new AlertDialog.Builder(this, R.style.RoundedAlertDialog)
                .setTitle("Xác nhận xóa")
                .setMessage("Bạn có chắc muốn xóa danh mục \"" + category.getName() + "\"?")
                .setPositiveButton("Xóa", (dialog, which) -> {
                    categoriesRef.child(category.getId()).removeValue();
                    Toast.makeText(this, "Đã xóa danh mục", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}
