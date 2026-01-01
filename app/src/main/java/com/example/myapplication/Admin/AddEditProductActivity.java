package com.example.myapplication.Admin;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.example.myapplication.R;
import com.example.myapplication.UI.Login.LoginActivity;
import com.example.myapplication.databinding.ActivityAddEditProductBinding;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Product;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AddEditProductActivity extends AppCompatActivity {

    private ActivityAddEditProductBinding binding;
    private DatabaseReference productsRef, categoriesRef;
    private FirebaseAuth mAuth;

    private boolean isEditMode = false;
    private String productIdToEdit;
    private Product mEditingProduct = null;

    private List<Category> categoryList = new ArrayList<>();
    private ArrayAdapter<Category> categoryAdapter;

    private String currentImageUrl = null; // URL ảnh (Cloudinary hoặc drawable name)

    // Chọn ảnh và upload Cloudinary
    private final androidx.activity.result.ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new androidx.activity.result.contract.ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    uploadImageToCloudinary(uri);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddEditProductBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Intent intent = new Intent(AddEditProductActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        productsRef = FirebaseDatabase.getInstance().getReference("products");
        categoriesRef = FirebaseDatabase.getInstance().getReference("categories");

        setupToolbar();
        loadCategories();

        if (getIntent().hasExtra("product_id")) {
            isEditMode = true;
            productIdToEdit = getIntent().getStringExtra("product_id");
            binding.btnSaveProduct.setText("Cập nhật sản phẩm");
            if (getSupportActionBar() != null) getSupportActionBar().setTitle("Cập nhật sản phẩm");
            loadProductData(productIdToEdit);
        } else {
            isEditMode = false;
            binding.btnSaveProduct.setText("Thêm sản phẩm");
            if (getSupportActionBar() != null) getSupportActionBar().setTitle("Thêm sản phẩm");
        }

        // Chọn ảnh: click ảnh hoặc nút
        binding.imgPreview.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        binding.btnSaveProduct.setOnClickListener(v -> saveProduct());
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadCategories() {
        categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categoryList);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerCategory.setAdapter(categoryAdapter);

        categoriesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                categoryList.clear();
                for (DataSnapshot categorySnapshot : snapshot.getChildren()) {
                    Category category = categorySnapshot.getValue(Category.class);
                    if (category != null) {
                        categoryList.add(category);
                    }
                }
                categoryAdapter.notifyDataSetChanged();
                
                // Nếu đang edit và đã load xong danh mục -> set selection
                if (mEditingProduct != null) {
                    setCategorySpinnerSelection(mEditingProduct.getCategoryId());
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AddEditProductActivity.this, "Lỗi tải danh mục", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadProductData(String productId) {
        productsRef.child(productId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Product product = snapshot.getValue(Product.class);
                if (product != null) {
                    mEditingProduct = product;
                    populateFields(product);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AddEditProductActivity.this, "Lỗi tải dữ liệu sản phẩm", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void populateFields(Product product) {
        binding.etProductName.setText(product.getName());
        binding.etProductPrice.setText(String.valueOf(product.getPrice()));
        binding.etProductDescription.setText(product.getDescription());

        // Hiển thị ảnh sản phẩm (Cloudinary URL hoặc placeholder)
        currentImageUrl = product.getImageUrl();
        if (!TextUtils.isEmpty(currentImageUrl)) {
            Glide.with(this)
                    .load(currentImageUrl)
                    .placeholder(R.drawable.ic_coffee_placeholder)
                    .error(R.drawable.ic_coffee_placeholder)
                    .into(binding.imgPreview);
        } else {
            binding.imgPreview.setImageResource(R.drawable.ic_coffee_placeholder);
        }

        // Set chọn danh mục
        if (!categoryList.isEmpty()) {
            setCategorySpinnerSelection(product.getCategoryId());
        }
    }

    private void setCategorySpinnerSelection(String categoryId) {
        if (categoryId == null) return;
        for (int i = 0; i < categoryList.size(); i++) {
            if (categoryId.equals(categoryList.get(i).getId())) {
                binding.spinnerCategory.setSelection(i);
                return;
            }
        }
    }

    // Upload ảnh lên Cloudinary (unsigned preset đã cấu hình ở MyApplication)
    private void uploadImageToCloudinary(Uri uri) {
        binding.progressBar.setVisibility(View.VISIBLE);
        Toast.makeText(this, "Đang tải ảnh...", Toast.LENGTH_SHORT).show();

        MediaManager.get().upload(uri)
                .unsigned("unsigned_upload")
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) { }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) { }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        binding.progressBar.setVisibility(View.GONE);
                        Object url = resultData.get("secure_url");
                        if (url != null) {
                            currentImageUrl = url.toString();
                            Glide.with(AddEditProductActivity.this)
                                    .load(currentImageUrl)
                                    .placeholder(R.drawable.ic_coffee_placeholder)
                                    .error(R.drawable.ic_coffee_placeholder)
                                    .into(binding.imgPreview);
                        }
                        Toast.makeText(AddEditProductActivity.this, "Tải ảnh thành công", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(AddEditProductActivity.this, "Lỗi tải ảnh: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                })
                .dispatch();
    }

    private void saveProduct() {
        String name = binding.etProductName.getText().toString().trim();
        String priceStr = binding.etProductPrice.getText().toString().trim();
        String desc = binding.etProductDescription.getText().toString().trim();

        if (binding.spinnerCategory.getSelectedItem() == null) {
            Toast.makeText(this, "Vui lòng chờ tải danh mục hoặc thêm danh mục mới", Toast.LENGTH_SHORT).show();
            return;
        }
        Category selectedCategory = (Category) binding.spinnerCategory.getSelectedItem();
        String categoryId = selectedCategory.getId();
        String categoryName = selectedCategory.getName();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(priceStr)) {
            Toast.makeText(this, "Vui lòng điền tên và giá sản phẩm", Toast.LENGTH_SHORT).show();
            return;
        }

        double price = 0;
        try {
            price = Double.parseDouble(priceStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Giá không hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }

        String id = isEditMode ? productIdToEdit : productsRef.push().getKey();
        
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setPrice(price);
        product.setDescription(desc);
        product.setImageUrl(currentImageUrl != null ? currentImageUrl : "ic_coffee_placeholder");
        product.setCategoryId(categoryId);
        product.setCategoryName(categoryName);
        
        // Giữ lại các thông tin cũ nếu đang edit
        if (isEditMode && mEditingProduct != null) {
            product.setSoldCount(mEditingProduct.getSoldCount());
            product.setRating(mEditingProduct.getRating());
            product.setRatingCount(mEditingProduct.getRatingCount());
            product.setFavorite(mEditingProduct.isFavorite());
        }

        if (id != null) {
            binding.btnSaveProduct.setEnabled(false);
            binding.progressBar.setVisibility(View.VISIBLE);
            
            productsRef.child(id).setValue(product)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(AddEditProductActivity.this, isEditMode ? "Cập nhật thành công" : "Thêm sản phẩm thành công", Toast.LENGTH_SHORT).show();
                        binding.btnSaveProduct.setEnabled(true);
                        binding.progressBar.setVisibility(View.GONE);
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(AddEditProductActivity.this, "Thất bại: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        binding.btnSaveProduct.setEnabled(true);
                        binding.progressBar.setVisibility(View.GONE);
                    });
        }
    }
}
