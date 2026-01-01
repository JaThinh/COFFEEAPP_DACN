package com.example.myapplication.UI.admin;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import androidx.core.content.FileProvider;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;

import com.bumptech.glide.Glide;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.example.myapplication.R;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import com.example.myapplication.databinding.ActivityAddEditProductBinding;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Product;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AddEditProductActivity extends AppCompatActivity {

    private static final String TAG = "AddEditProduct";
    private ActivityAddEditProductBinding binding;
    private DatabaseReference productsRefUpper, productsRefLower, activeProductsRef;
    private DatabaseReference categoriesRef;
    private String productId = null;

    private List<Category> categoryList = new ArrayList<>();
    private ArrayAdapter<Category> categoryAdapter;
    private String currentImageUrl = null;
    private Uri capturedImageUri = null;
    
    // Firebase Storage
    private StorageReference storageRef;

    // Sử dụng GetContent ổn định hơn trên các máy đời mới
    private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    Log.d(TAG, "Image selected (Cloudinary): " + uri);
                    uploadImageToCloudinary(uri);
                } else {
                    Log.d(TAG, "Image selection cancelled");
                }
            }
    );
    
    // Launcher riêng cho Firebase Storage
    private final ActivityResultLauncher<String> pickImageFirebaseLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    Log.d(TAG, "Image selected (Firebase Storage): " + uri);
                    uploadImageToFirebaseStorage(uri);
                } else {
                    Log.d(TAG, "Image selection cancelled");
                }
            }
    );
    
    // Launcher cho camera
    private final ActivityResultLauncher<Uri> takePictureLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicture(),
            success -> {
                if (success && capturedImageUri != null) {
                    Log.d(TAG, "Photo captured: " + capturedImageUri);
                    // Hiển thị dialog chọn upload lên Cloudinary hay Firebase
                    showUploadOptionsForCaptured();
                } else {
                    Log.d(TAG, "Photo capture cancelled");
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddEditProductBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Cloudinary đã được init ở MyApplication, không cần gọi lại ở đây
        // Khởi tạo Firebase Storage
        storageRef = FirebaseStorage.getInstance().getReference();

        productsRefUpper = FirebaseDatabase.getInstance().getReference("Products");
        productsRefLower = FirebaseDatabase.getInstance().getReference("products");
        categoriesRef = FirebaseDatabase.getInstance().getReference("categories");

        setupToolbar();
        setupCategorySpinner();
        loadCategories();

        if (getIntent().hasExtra("PRODUCT_ID")) {
            productId = getIntent().getStringExtra("PRODUCT_ID");
            Log.d(TAG, "Editing product: " + productId);
            loadProductForEdit(productId);
        }

        // 2. Xử lý Chọn ảnh - có thể click vào ảnh hoặc nút
        binding.imgPreview.setOnClickListener(v -> showUploadOptions());

        if (binding.btnPasteUrl != null) {
            binding.btnPasteUrl.setOnClickListener(v -> promptPasteUrl());
        }

        // 4. Xử lý Lưu sản phẩm
        binding.btnSaveProduct.setOnClickListener(v -> saveProduct());
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(productId == null ? "Thêm Sản Phẩm" : "Sửa Sản Phẩm");
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupCategorySpinner() {
        categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categoryList);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerCategory.setAdapter(categoryAdapter);
    }

    private void loadCategories() {
        categoriesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                categoryList.clear();
                for (DataSnapshot categorySnapshot : snapshot.getChildren()) {
                    Category category = categorySnapshot.getValue(Category.class);
                    if (category != null) categoryList.add(category);
                }
                categoryAdapter.notifyDataSetChanged();
                Log.d(TAG, "Loaded " + categoryList.size() + " categories");
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Load categories failed: " + error.getMessage());
            }
        });
    }

    // Cho phép dán URL Cloudinary trực tiếp
    private void promptPasteUrl() {
        final EditText input = new EditText(this);
        input.setHint("https://res.cloudinary.com/...");

        new AlertDialog.Builder(this)
                .setTitle("Dán URL Cloudinary")
                .setMessage("Dán link ảnh (https://...) từ Cloudinary")
                .setView(input)
                .setPositiveButton("Dán", (dialog, which) -> {
                    String url = input.getText().toString().trim();
                    if (!TextUtils.isEmpty(url) && url.startsWith("http")) {
                        currentImageUrl = url.trim();
                        Glide.with(this)
                                .load(currentImageUrl)
                                .placeholder(R.drawable.ic_coffee_placeholder)
                                .error(R.drawable.ic_coffee_placeholder)
                                .into(binding.imgPreview);
                        Toast.makeText(this, "Đã dán URL", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "URL không hợp lệ", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void loadProductForEdit(String id) {
        // Ưu tiên node "Products" nếu có dữ liệu, fallback "products"
        productsRefUpper.child(id).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    activeProductsRef = productsRefUpper;
                    bindProduct(snapshot.getValue(Product.class));
                } else {
                    productsRefLower.child(id).addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            activeProductsRef = productsRefLower;
                            bindProduct(snapshot.getValue(Product.class));
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Log.e(TAG, "Load product failed: " + error.getMessage());
                        }
                    });
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Load product failed: " + error.getMessage());
            }
        });
    }

    private void bindProduct(Product product) {
        if (product == null) return;

        binding.etProductName.setText(product.getName());
        binding.etProductPrice.setText(String.valueOf(product.getPrice()));
        binding.etProductDescription.setText(product.getDescription());

        // Load image using compatibility getter that checks multiple fields
        currentImageUrl = product.getProductImageUrl();
        if (!TextUtils.isEmpty(currentImageUrl)) {
            if (currentImageUrl.startsWith("http")) {
                Glide.with(AddEditProductActivity.this)
                        .load(currentImageUrl)
                        .placeholder(R.drawable.ic_coffee_placeholder)
                        .error(R.drawable.ic_coffee_placeholder)
                        .into(binding.imgPreview);
            } else {
                int resId = getResources().getIdentifier(currentImageUrl, "drawable", getPackageName());
                if (resId != 0) {
                    binding.imgPreview.setImageResource(resId);
                } else {
                    binding.imgPreview.setImageResource(R.drawable.ic_coffee_placeholder);
                }
            }
        } else {
            binding.imgPreview.setImageResource(R.drawable.ic_coffee_placeholder);
        }

        // Select correct category in spinner
        if (product.getCategoryName() != null && !product.getCategoryName().isEmpty()) {
            for (int i = 0; i < categoryList.size(); i++) {
                if (categoryList.get(i).getName().equals(product.getCategoryName())) {
                    binding.spinnerCategory.setSelection(i);
                    break;
                }
            }
        }
    }

    // Hiển thị dialog chọn Cloudinary hoặc Firebase Storage
    private void showUploadOptions() {
        new AlertDialog.Builder(this)
                .setTitle("Chọn cách tải ảnh")
                .setItems(new String[]{
                    "📷 Chụp ảnh mới",
                    "🖼️ Chọn từ thư viện (Cloudinary)",
                    "☁️ Chọn từ thư viện (Firebase)"
                }, (dialog, which) -> {
                    if (which == 0) {
                        // Chụp ảnh mới
                        Log.d(TAG, "User chose to take photo");
                        openCamera();
                    } else if (which == 1) {
                        // Cloudinary
                        Log.d(TAG, "User chose Cloudinary");
                        pickImageLauncher.launch("image/*");
                    } else {
                        // Firebase Storage
                        Log.d(TAG, "User chose Firebase Storage");
                        pickImageFirebaseLauncher.launch("image/*");
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
    
    // Mở camera để chụp ảnh
    private void openCamera() {
        try {
            // Tạo file tạm để lưu ảnh chụp
            java.io.File photoFile = new java.io.File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), 
                "temp_photo_" + System.currentTimeMillis() + ".jpg");
            capturedImageUri = FileProvider.getUriForFile(this, 
                getApplicationContext().getPackageName() + ".fileprovider", photoFile);
            takePictureLauncher.launch(capturedImageUri);
        } catch (Exception e) {
            Log.e(TAG, "Error opening camera: " + e.getMessage());
            Toast.makeText(this, "Lỗi mở camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    // Dialog chọn upload sau khi chụp ảnh
    private void showUploadOptionsForCaptured() {
        new AlertDialog.Builder(this)
                .setTitle("Upload ảnh đã chụp lên đâu?")
                .setItems(new String[]{"Cloudinary", "Firebase Storage"}, (dialog, which) -> {
                    if (which == 0) {
                        uploadImageToCloudinary(capturedImageUri);
                    } else {
                        uploadImageToFirebaseStorage(capturedImageUri);
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // 3a. Xử lý Upload ảnh lên Firebase Storage
    private void uploadImageToFirebaseStorage(Uri imageUri) {
        binding.progressBar.setVisibility(View.VISIBLE);
        Toast.makeText(this, "Đang tải ảnh lên Firebase Storage...", Toast.LENGTH_SHORT).show();
        Log.d(TAG, "Uploading image to Firebase Storage: " + imageUri);

        // Đặt tên file theo timestamp để tránh trùng
        String fileName = "products/" + System.currentTimeMillis() + ".jpg";
        StorageReference imageRef = storageRef.child(fileName);

        UploadTask uploadTask = imageRef.putFile(imageUri);
        
        uploadTask.addOnProgressListener(taskSnapshot -> {
            double progress = (100.0 * taskSnapshot.getBytesTransferred()) / taskSnapshot.getTotalByteCount();
            Log.d(TAG, "Upload progress: " + (int) progress + "%");
        }).addOnSuccessListener(taskSnapshot -> {
            Log.d(TAG, "Upload to Firebase Storage successful");
            // Lấy download URL
            imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                binding.progressBar.setVisibility(View.GONE);
                currentImageUrl = uri.toString();
                Log.d(TAG, "Download URL: " + currentImageUrl);
                
                Glide.with(AddEditProductActivity.this)
                    .load(currentImageUrl)
                    .placeholder(R.drawable.ic_coffee_placeholder)
                    .error(R.drawable.ic_coffee_placeholder)
                    .into(binding.imgPreview);
                
                Toast.makeText(AddEditProductActivity.this, "Tải ảnh lên Firebase thành công!", Toast.LENGTH_SHORT).show();
            }).addOnFailureListener(e -> {
                binding.progressBar.setVisibility(View.GONE);
                Log.e(TAG, "Get download URL failed: " + e.getMessage());
                Toast.makeText(AddEditProductActivity.this, "Lỗi lấy URL: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
        }).addOnFailureListener(e -> {
            binding.progressBar.setVisibility(View.GONE);
            Log.e(TAG, "Upload to Firebase Storage failed: " + e.getMessage());
            Toast.makeText(AddEditProductActivity.this, "Lỗi tải ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    // 3b. Xử lý Upload ảnh lên Cloudinary
    private void uploadImageToCloudinary(Uri imageUri) {
        binding.progressBar.setVisibility(View.VISIBLE);
        Toast.makeText(this, "Đang tải ảnh lên Cloudinary...", Toast.LENGTH_SHORT).show();
        Log.d(TAG, "Uploading image to Cloudinary: " + imageUri);

        MediaManager.get().upload(imageUri)
                .unsigned("unsigned_upload") 
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) {
                        Log.d(TAG, "Upload started: " + requestId);
                    }
                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                        Log.d(TAG, "Upload progress: " + bytes + "/" + totalBytes);
                    }
                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        binding.progressBar.setVisibility(View.GONE);
                        currentImageUrl = resultData.get("secure_url").toString();
                        Log.d(TAG, "Upload success: " + currentImageUrl);
                        
                        Glide.with(AddEditProductActivity.this)
                            .load(currentImageUrl)
                            .placeholder(R.drawable.ic_coffee_placeholder)
                            .error(R.drawable.ic_coffee_placeholder)
                            .into(binding.imgPreview);
                        
                        Toast.makeText(AddEditProductActivity.this, "Tải ảnh thành công!", Toast.LENGTH_SHORT).show();
                    }
                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        binding.progressBar.setVisibility(View.GONE);
                        Log.e(TAG, "Upload error: " + error.getDescription() + " (Code: " + error.getCode() + ")");
                        Toast.makeText(AddEditProductActivity.this, "Lỗi tải ảnh: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                    }
                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {
                        Log.d(TAG, "Upload rescheduled");
                    }
                }).dispatch();
    }

    private void saveProduct() {
        String name = binding.etProductName.getText().toString().trim();
        String priceStr = binding.etProductPrice.getText().toString().trim();
        String description = binding.etProductDescription.getText().toString().trim();
        Category selectedCategory = (Category) binding.spinnerCategory.getSelectedItem();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(priceStr)) {
            Toast.makeText(this, "Vui lòng nhập tên và giá sản phẩm", Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentImageUrl == null) {
            Toast.makeText(this, "Vui lòng chọn và đợi tải ảnh xong", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnSaveProduct.setEnabled(false);
        double price;
        try {
            price = Double.parseDouble(priceStr);
        } catch (NumberFormatException e) {
            Log.e(TAG, "Invalid price format: " + priceStr);
            Toast.makeText(this, "Giá không hợp lệ", Toast.LENGTH_SHORT).show();
            binding.progressBar.setVisibility(View.GONE);
            binding.btnSaveProduct.setEnabled(true);
            return;
        }

        // Nếu chưa có active ref (thêm mới), chọn node giống logic ở ManageProductsActivity
        if (activeProductsRef == null) {
            productsRefUpper.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    DatabaseReference chosen = (snapshot.exists() && snapshot.hasChildren()) ? productsRefUpper : productsRefLower;
                    if (chosen == null) chosen = productsRefUpper; // fallback cuối
                    performSave(chosen, name, price, description, selectedCategory);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    DatabaseReference chosen = productsRefLower != null ? productsRefLower : productsRefUpper;
                    performSave(chosen, name, price, description, selectedCategory);
                }
            });
        } else {
            performSave(activeProductsRef, name, price, description, selectedCategory);
        }
    }

    private void performSave(DatabaseReference baseRef, String name, double price, String description, Category selectedCategory) {
        if (baseRef == null) {
            Toast.makeText(this, "Không tìm thấy đường dẫn lưu sản phẩm", Toast.LENGTH_SHORT).show();
            binding.progressBar.setVisibility(View.GONE);
            binding.btnSaveProduct.setEnabled(true);
            return;
        }

        activeProductsRef = baseRef;
        String currentId = (productId == null) ? baseRef.push().getKey() : productId;

        Product product = new Product();
        product.setId(currentId);
        product.setName(name);
        product.setPrice(price);
        product.setDescription(description);
        product.setCategoryName(selectedCategory != null ? selectedCategory.getName() : "");
        // Lưu cả hai trường để tương thích khi đọc (imageUrl và productImageUrl)
        product.setImageUrl(currentImageUrl);
        product.setProductImageUrl(currentImageUrl);

        Log.d(TAG, "Saving product to Firebase (" + baseRef.getKey() + "): " + name);

        productId = currentId;

        baseRef.child(currentId).setValue(product).addOnCompleteListener(task -> {
            binding.progressBar.setVisibility(View.GONE);
            binding.btnSaveProduct.setEnabled(true);
            if (task.isSuccessful()) {
                Log.d(TAG, "Product saved successfully");

                // Ghi mirror sang node còn lại để danh sách luôn thấy dữ liệu
                DatabaseReference mirrorRef = (baseRef == productsRefUpper) ? productsRefLower : productsRefUpper;
                if (mirrorRef != null && mirrorRef != baseRef) {
                    mirrorRef.child(currentId).setValue(product);
                }

                Toast.makeText(this, "Lưu sản phẩm thành công!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Log.e(TAG, "Save product failed: " + task.getException().getMessage());
                Toast.makeText(this, "Lỗi: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
