package com.example.myapplication.UI.admin;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.myapplication.R;
import com.example.myapplication.model.Category;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

public class AdminEditCategoryActivity extends AppCompatActivity {

    private EditText etCategoryName, etImageUrl;
    private ImageView ivCategoryPreview;
    private ImageButton btnBack;
    private View btnUpdateCategory;
    private View btnPreviewUrl;
    private ProgressBar progressBar;

    private Category currentCategory;
    private Uri newImageUri; // Ảnh mới từ máy (nếu có)
    private DatabaseReference databaseRef;
    private StorageReference storageRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_edit_category);

        // Nhận dữ liệu từ màn hình danh sách
        currentCategory = (Category) getIntent().getSerializableExtra("category_object");

        if (currentCategory == null) {
            Toast.makeText(this, "Lỗi: Không tìm thấy danh mục", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        databaseRef = FirebaseDatabase.getInstance().getReference("categories");
        storageRef = FirebaseStorage.getInstance().getReference("category_images");

        initViews();
        loadCurrentData();
        setupEvents();
    }

    private void initViews() {
        etCategoryName = findViewById(R.id.et_category_name);
        etImageUrl = findViewById(R.id.et_image_url);
        ivCategoryPreview = findViewById(R.id.iv_category_preview);
        btnBack = findViewById(R.id.btn_back);
        btnUpdateCategory = findViewById(R.id.btn_update_category);
        btnPreviewUrl = findViewById(R.id.btn_preview_url);
        progressBar = findViewById(R.id.progressBar);
    }

    private void loadCurrentData() {
        etCategoryName.setText(currentCategory.getName());

        // Hiển thị ảnh hiện tại
        if (currentCategory.getImageUrl() != null && !currentCategory.getImageUrl().isEmpty()) {
            Glide.with(this)
                    .load(currentCategory.getImageUrl())
                    .placeholder(R.drawable.ic_coffee_placeholder)
                    .into(ivCategoryPreview);
            ivCategoryPreview.setPadding(0, 0, 0, 0);
        }
    }

    private void setupEvents() {
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        // Chọn ảnh mới từ máy
        if (ivCategoryPreview != null) {
            ivCategoryPreview.setOnClickListener(v -> openGallery());
        }

        // Xem thử URL mới
        if (btnPreviewUrl != null) {
            btnPreviewUrl.setOnClickListener(v -> loadUrlPreview());
        }

        // Bấm nút Cập nhật
        if (btnUpdateCategory != null) {
            btnUpdateCategory.setOnClickListener(v -> validateAndUpdate());
        }
    }

    // --- LOGIC ẢNH ---
    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    newImageUri = result.getData().getData();
                    ivCategoryPreview.setImageURI(newImageUri);
                    ivCategoryPreview.setPadding(0, 0, 0, 0);
                    // Xóa URL text để tránh nhầm lẫn
                    if (etImageUrl != null) etImageUrl.setText(""); 
                }
            }
    );

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        galleryLauncher.launch(intent);
    }

    private void loadUrlPreview() {
        String url = etImageUrl.getText().toString().trim();
        if (url.isEmpty()) return;
        
        Glide.with(this).load(url).into(ivCategoryPreview);
        ivCategoryPreview.setPadding(0,0,0,0);
        newImageUri = null; // Đã dùng URL thì bỏ qua ảnh từ máy
    }

    // --- LOGIC CẬP NHẬT ---
    private void validateAndUpdate() {
        String newName = etCategoryName.getText().toString().trim();
        String manualUrl = etImageUrl.getText().toString().trim();

        if (newName.isEmpty()) {
            etCategoryName.setError("Tên không được để trống");
            return;
        }

        setLoading(true);

        // 1. Có nhập URL mới -> Dùng URL này
        if (!manualUrl.isEmpty()) {
            updateCategoryToDatabase(newName, manualUrl);
        } 
        // 2. Có chọn ảnh mới từ máy -> Upload -> Lấy URL -> Update
        else if (newImageUri != null) {
            uploadImageToStorage(newName);
        } 
        // 3. Không đổi ảnh -> Dùng lại URL cũ
        else {
            updateCategoryToDatabase(newName, currentCategory.getImageUrl());
        }
    }

    private void uploadImageToStorage(String newName) {
        StorageReference fileRef = storageRef.child(System.currentTimeMillis() + ".jpg");
        fileRef.putFile(newImageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        updateCategoryToDatabase(newName, uri.toString());
                    });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Lỗi upload ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void updateCategoryToDatabase(String newName, String finalImageUrl) {
        // Cập nhật object
        currentCategory.setName(newName);
        currentCategory.setImageUrl(finalImageUrl);

        // Đẩy lên Firebase
        databaseRef.child(currentCategory.getId()).setValue(currentCategory)
                .addOnSuccessListener(aVoid -> {
                    setLoading(false);
                    Toast.makeText(this, "Cập nhật thành công!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Lỗi cập nhật: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void setLoading(boolean isLoading) {
        if (progressBar != null) progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        if (btnUpdateCategory != null) btnUpdateCategory.setEnabled(!isLoading);
    }
}