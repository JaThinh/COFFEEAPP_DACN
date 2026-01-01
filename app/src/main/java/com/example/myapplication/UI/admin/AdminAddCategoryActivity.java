package com.example.myapplication.UI.admin;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button; // Hoặc com.google.android.material.button.MaterialButton
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide; // [QUAN TRỌNG] Thêm thư viện Glide
import com.example.myapplication.R;
import com.example.myapplication.model.Category;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

public class AdminAddCategoryActivity extends AppCompatActivity {

    // Khai báo biến giao diện
    private EditText etCategoryName;
    private EditText etImageUrl; // [MỚI] Ô nhập URL ảnh
    private ImageView ivCategoryPreview;
    private ImageButton btnBack;
    private View btnAddCategory;
    private View btnPreviewUrl; // [MỚI] Nút xem trước
    private ProgressBar progressBar;

    // Khai báo biến xử lý logic
    private Uri imageUri; // Lưu đường dẫn ảnh từ thư viện
    private DatabaseReference databaseRef;
    private StorageReference storageRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_add_category);

        // 1. Khởi tạo Firebase
        databaseRef = FirebaseDatabase.getInstance().getReference("categories");
        storageRef = FirebaseStorage.getInstance().getReference("category_images");

        // 2. Ánh xạ và cài đặt sự kiện
        initViews();
        setupEvents();
    }

    private void initViews() {
        etCategoryName = findViewById(R.id.et_category_name);
        etImageUrl = findViewById(R.id.et_image_url); // [MỚI]
        ivCategoryPreview = findViewById(R.id.iv_category_preview);
        btnBack = findViewById(R.id.btn_back);
        btnAddCategory = findViewById(R.id.btn_add_category);
        btnPreviewUrl = findViewById(R.id.btn_preview_url); // [MỚI]
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupEvents() {
        // Nút quay lại
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        // 1. Chọn ảnh từ thư viện máy
        if (ivCategoryPreview != null) {
            ivCategoryPreview.setOnClickListener(v -> openGallery());
        }

        // 2. Xem trước ảnh từ URL [MỚI]
        if (btnPreviewUrl != null) {
            btnPreviewUrl.setOnClickListener(v -> loadUrlPreview());
        }

        // 3. Lưu danh mục
        if (btnAddCategory != null) {
            btnAddCategory.setOnClickListener(v -> validateAndUpload());
        }
    }

    // --- LOGIC XỬ LÝ ẢNH ---

    // Hàm load ảnh từ URL nhập vào để xem trước
    private void loadUrlPreview() {
        String url = etImageUrl.getText().toString().trim();
        if (url.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập URL ảnh trước", Toast.LENGTH_SHORT).show();
            return;
        }
        // Dùng Glide để load ảnh từ URL
        Glide.with(this)
             .load(url)
             .placeholder(R.drawable.ic_coffee_placeholder)
             .error(R.drawable.ic_coffee_placeholder) // Nếu link lỗi thì hiện ảnh mặc định
             .into(ivCategoryPreview);
        
        ivCategoryPreview.setPadding(0, 0, 0, 0);
        
        // Reset imageUri để hệ thống biết đang dùng URL chứ không phải file từ máy
        imageUri = null; 
    }

    // Bộ khởi chạy để mở thư viện
    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    imageUri = result.getData().getData();
                    
                    if (ivCategoryPreview != null) {
                        ivCategoryPreview.setImageURI(imageUri);
                        ivCategoryPreview.setPadding(0, 0, 0, 0);
                    }
                    // Xóa text trong ô URL để tránh nhầm lẫn
                    if (etImageUrl != null) etImageUrl.setText(""); 
                }
            }
    );

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        galleryLauncher.launch(intent);
    }

    // --- LOGIC UPLOAD VÀ LƯU ---

    private void validateAndUpload() {
        String name = etCategoryName.getText().toString().trim();
        String manualUrl = "";
        if (etImageUrl != null) {
            manualUrl = etImageUrl.getText().toString().trim();
        }

        if (name.isEmpty()) {
            etCategoryName.setError("Vui lòng nhập tên danh mục");
            etCategoryName.requestFocus();
            return;
        }

        setLoading(true);

        // ƯU TIÊN 1: Nếu có URL nhập tay -> Lưu trực tiếp (Nhanh nhất)
        if (!manualUrl.isEmpty()) {
            saveCategoryToDatabase(name, manualUrl);
        } 
        // ƯU TIÊN 2: Nếu có ảnh chọn từ máy -> Upload lên Firebase Storage
        else if (imageUri != null) {
            uploadImageToStorage(name);
        } 
        // TRƯỜNG HỢP 3: Không có ảnh -> Lưu ảnh rỗng
        else {
            saveCategoryToDatabase(name, "");
        }
    }

    private void uploadImageToStorage(String categoryName) {
        StorageReference fileRef = storageRef.child(System.currentTimeMillis() + ".jpg");

        fileRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String imageUrl = uri.toString();
                        saveCategoryToDatabase(categoryName, imageUrl);
                    });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Lỗi upload ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void saveCategoryToDatabase(String name, String imageUrl) {
        String categoryId = databaseRef.push().getKey();

        if (categoryId != null) {
            Category category = new Category(categoryId, name, imageUrl);

            databaseRef.child(categoryId).setValue(category)
                    .addOnSuccessListener(aVoid -> {
                        setLoading(false);
                        Toast.makeText(this, "Thêm danh mục thành công!", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        setLoading(false);
                        Toast.makeText(this, "Lỗi lưu DB: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        } else {
            setLoading(false);
            Toast.makeText(this, "Lỗi tạo ID", Toast.LENGTH_SHORT).show();
        }
    }

    private void setLoading(boolean isLoading) {
        if (progressBar == null) return;
        
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            if (btnAddCategory != null) btnAddCategory.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            if (btnAddCategory != null) btnAddCategory.setEnabled(true);
        }
    }
}