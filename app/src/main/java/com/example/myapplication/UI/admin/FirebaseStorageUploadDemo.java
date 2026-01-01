package com.example.myapplication.UI.admin;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivityAddEditProductBinding;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

/**
 * Demo Activity: Upload ảnh lên Firebase Storage
 * Cách dùng: Copy phần code upload này vào AddEditProductActivity
 */
public class FirebaseStorageUploadDemo extends AppCompatActivity {

    private static final String TAG = "FirebaseStorageDemo";
    private ActivityAddEditProductBinding binding;
    
    // Firebase Storage
    private FirebaseStorage storage;
    private StorageReference storageRef;
    private String currentImageUrl = null;

    // Image Picker Launcher
    private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    Log.d(TAG, "Image selected: " + uri);
                    uploadImageToFirebaseStorage(uri);
                } else {
                    Log.d(TAG, "Image selection cancelled");
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddEditProductBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 1. Khởi tạo Firebase Storage
        storage = FirebaseStorage.getInstance();
        storageRef = storage.getReference();

        setupToolbar();
        setupImagePicker();
        setupSaveButton();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Demo Firebase Storage Upload");
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupImagePicker() {
        // Bấm vào ảnh để chọn
        binding.imgPreview.setOnClickListener(v -> {
            Log.d(TAG, "Image preview clicked, opening image picker...");
            pickImageLauncher.launch("image/*");
        });
    }

    private void setupSaveButton() {
        binding.btnSaveProduct.setOnClickListener(v -> {
            if (currentImageUrl != null) {
                Toast.makeText(this, "URL ảnh: " + currentImageUrl, Toast.LENGTH_LONG).show();
                // Tại đây có thể lưu vào Firebase Database
                // saveProductToDatabase(name, price, currentImageUrl);
            } else {
                Toast.makeText(this, "Chưa upload ảnh", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Hàm upload ảnh lên Firebase Storage
     * @param imageUri Uri của ảnh đã chọn từ điện thoại
     */
    private void uploadImageToFirebaseStorage(Uri imageUri) {
        if (imageUri == null) {
            Toast.makeText(this, "Chưa chọn ảnh", Toast.LENGTH_SHORT).show();
            return;
        }

        // Hiển thị progress bar
        binding.progressBar.setVisibility(View.VISIBLE);
        Toast.makeText(this, "Đang tải ảnh lên Firebase Storage...", Toast.LENGTH_SHORT).show();

        // Tạo tên file duy nhất (dùng timestamp)
        String fileName = "products/" + System.currentTimeMillis() + ".jpg";
        
        // Tạo tham chiếu đến vị trí lưu trữ
        StorageReference imageRef = storageRef.child(fileName);

        // Bắt đầu upload
        imageRef.putFile(imageUri)
                .addOnProgressListener(snapshot -> {
                    // Theo dõi tiến trình upload
                    double progress = (100.0 * snapshot.getBytesTransferred()) / snapshot.getTotalByteCount();
                    Log.d(TAG, "Upload progress: " + (int) progress + "%");
                })
                .addOnSuccessListener(taskSnapshot -> {
                    // ✅ Upload thành công!
                    Log.d(TAG, "Upload successful");
                    
                    // Lấy Download URL (link công khai để truy cập ảnh)
                    imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        currentImageUrl = uri.toString();
                        
                        // Hiển thị ảnh preview
                        Glide.with(FirebaseStorageUploadDemo.this)
                                .load(currentImageUrl)
                                .placeholder(R.drawable.ic_coffee_placeholder)
                                .error(R.drawable.ic_coffee_placeholder)
                                .into(binding.imgPreview);
                        
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "✓ Upload thành công!", Toast.LENGTH_SHORT).show();
                        
                        Log.d(TAG, "Download URL: " + currentImageUrl);
                    }).addOnFailureListener(e -> {
                        // ❌ Lấy URL thất bại
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "Lỗi lấy URL: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Failed to get download URL", e);
                    });
                })
                .addOnFailureListener(e -> {
                    // ❌ Upload thất bại
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "✗ Lỗi upload: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Upload failed", e);
                });
    }

    /**
     * (Optional) Hàm xóa ảnh cũ trên Storage khi update sản phẩm
     */
    private void deleteOldImageFromStorage(String oldImageUrl) {
        if (oldImageUrl != null && oldImageUrl.contains("firebasestorage")) {
            try {
                StorageReference oldImageRef = FirebaseStorage.getInstance().getReferenceFromUrl(oldImageUrl);
                oldImageRef.delete()
                        .addOnSuccessListener(aVoid -> Log.d(TAG, "Old image deleted"))
                        .addOnFailureListener(e -> Log.e(TAG, "Failed to delete old image", e));
            } catch (Exception e) {
                Log.e(TAG, "Error parsing old image URL", e);
            }
        }
    }
}
