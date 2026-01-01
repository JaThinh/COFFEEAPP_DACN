package com.example.myapplication.UI.admin;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myapplication.R;
import com.example.myapplication.adapter.AdminProductAdapter;
import com.example.myapplication.databinding.ActivityManageProductsBinding;
import com.example.myapplication.model.Product;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class ManageProductsActivity extends AppCompatActivity implements AdminProductAdapter.OnProductListener {

    private ActivityManageProductsBinding binding;
    private AdminProductAdapter adapter;
    private List<Product> productList;
    private DatabaseReference productsRefUpper;
    private DatabaseReference productsRefLower;
    private DatabaseReference activeProductsRef;
    private ValueEventListener productsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManageProductsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle("Quản Lý Sản Phẩm");
            }
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
            if (toolbar.getNavigationIcon() != null) {
                toolbar.getNavigationIcon().setTint(ContextCompat.getColor(this, android.R.color.white));
            }
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        // Hỗ trợ cả hai đường dẫn: "Products" (cũ) và "products" (mới)
        productsRefUpper = FirebaseDatabase.getInstance().getReference("Products");
        productsRefLower = FirebaseDatabase.getInstance().getReference("products");

        setupRecyclerView();
        setupRefresh();
        loadProducts();

        binding.fabAddProduct.setOnClickListener(v -> {
            Intent intent = new Intent(ManageProductsActivity.this, AddEditProductActivity.class);
            startActivity(intent);
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void setupRecyclerView() {
        productList = new ArrayList<>();
        // Truyền 'this' làm listener
        adapter = new AdminProductAdapter(productList, this);
        binding.rvProducts.setLayoutManager(new LinearLayoutManager(this));
        binding.rvProducts.setAdapter(adapter);
    }

    private void setupRefresh() {
        binding.swipeRefresh.setOnRefreshListener(this::reloadProducts);
    }

    private void loadProducts() {
        binding.swipeRefresh.setRefreshing(true);

        // Ưu tiên node "Products" nếu có dữ liệu, nếu trống thì fallback "products"
        productsRefUpper.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists() && snapshot.hasChildren()) {
                    attachListener(productsRefUpper);
                } else {
                    attachListener(productsRefLower);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                attachListener(productsRefLower);
            }
        });
    }

    private void reloadProducts() {
        // Gỡ listener cũ trước khi tải lại
        detachCurrentListener();
        productList.clear();
        if (adapter != null) adapter.notifyDataSetChanged();
        loadProducts();
    }

    private void attachListener(DatabaseReference ref) {
        detachCurrentListener();

        // Ghi nhớ ref đang dùng để xóa/sửa
        activeProductsRef = ref;

        productsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                productList.clear();
                for (DataSnapshot productSnapshot : snapshot.getChildren()) {
                    Product product = productSnapshot.getValue(Product.class);
                    if (product != null) {
                        if (product.getId() == null) {
                            product.setId(productSnapshot.getKey());
                        }

                        // Bổ sung bắt ảnh từ nhiều key cũ nếu object thiếu
                        if (product.getProductImageUrl() == null || product.getProductImageUrl().isEmpty()) {
                            String url = safeString(productSnapshot.child("productImageUrl").getValue(String.class));
                            if (url.isEmpty()) url = safeString(productSnapshot.child("productImgUrl").getValue(String.class));
                            if (url.isEmpty()) url = safeString(productSnapshot.child("productImage").getValue(String.class));
                            if (url.isEmpty()) url = safeString(productSnapshot.child("imageUrl").getValue(String.class));
                            if (url.isEmpty()) url = safeString(productSnapshot.child("imageURL").getValue(String.class));
                            if (url.isEmpty()) url = safeString(productSnapshot.child("image").getValue(String.class));
                            if (url.isEmpty()) url = safeString(productSnapshot.child("imgUrl").getValue(String.class));
                            if (url.isEmpty()) url = safeString(productSnapshot.child("img").getValue(String.class));
                            if (url.isEmpty()) url = safeString(productSnapshot.child("url").getValue(String.class));
                            if (!url.isEmpty()) product.setProductImageUrl(url);
                        }

                        productList.add(product);
                    }
                }
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }

                binding.swipeRefresh.setRefreshing(false);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ManageProductsActivity.this, "Lỗi tải sản phẩm", Toast.LENGTH_SHORT).show();
                binding.swipeRefresh.setRefreshing(false);
            }
        };

        ref.addValueEventListener(productsListener);
    }

    private void detachCurrentListener() {
        if (productsListener != null && activeProductsRef != null) {
            activeProductsRef.removeEventListener(productsListener);
        }
        productsListener = null;
    }

    @Override
    public void onEditClick(Product product) {
        Intent intent = new Intent(this, AddEditProductActivity.class);
        intent.putExtra("PRODUCT_ID", product.getId());
        startActivity(intent);
    }

    @Override
    public void onDeleteClick(Product product) {
        new AlertDialog.Builder(this)
                .setTitle("Xóa sản phẩm")
                .setMessage("Bạn có chắc chắn muốn xóa '" + product.getName() + "'?")
                .setPositiveButton("Xóa", (dialog, which) -> deleteProductFromFirebase(product))
                .setNegativeButton("Hủy", null)
                .show();
    }

    @Override
    public void onItemClick(Product product) {
        // Hiển thị dialog xem ảnh sản phẩm
        showProductImageDialog(product);
    }

    private void showProductImageDialog(final Product product) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        android.view.View dialogView = getLayoutInflater().inflate(com.example.myapplication.R.layout.dialog_product_image, null);
        builder.setView(dialogView);
        
        AlertDialog dialog = builder.create();
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        
        // Ánh xạ views
        android.widget.ImageView ivProductImage = dialogView.findViewById(com.example.myapplication.R.id.iv_dialog_product_image);
        android.widget.TextView tvProductName = dialogView.findViewById(com.example.myapplication.R.id.tv_dialog_product_name);
        android.widget.TextView tvProductCategory = dialogView.findViewById(com.example.myapplication.R.id.tv_dialog_product_category);
        android.widget.TextView tvProductPrice = dialogView.findViewById(com.example.myapplication.R.id.tv_dialog_product_price);
        android.widget.Button btnClose = dialogView.findViewById(com.example.myapplication.R.id.btn_dialog_close);
        
        // Hiển thị thông tin sản phẩm
        tvProductName.setText(product.getName());
        tvProductCategory.setText("Danh mục: " + (product.getCategoryName() != null ? product.getCategoryName() : "Chưa phân loại"));
        
        java.text.NumberFormat nf = java.text.NumberFormat.getNumberInstance(new java.util.Locale("vi", "VN"));
        nf.setGroupingUsed(true);
        nf.setMaximumFractionDigits(0);
        String priceText = nf.format(Math.round(product.getPrice())) + " đ";
        tvProductPrice.setText(priceText);
        
        // Load ảnh sử dụng Glide
        String imageUrl = safeString(product.getProductImageUrl());
        if (imageUrl.isEmpty()) imageUrl = safeString(product.getImageUrl());
        if (imageUrl.isEmpty()) imageUrl = safeString(product.getImage());
        
        if (!imageUrl.isEmpty() && (imageUrl.startsWith("http://") || imageUrl.startsWith("https://"))) {
            com.bumptech.glide.Glide.with(this)
                .load(imageUrl)
                .placeholder(com.example.myapplication.R.drawable.ic_coffee_placeholder)
                .error(com.example.myapplication.R.drawable.ic_coffee_placeholder)
                .into(ivProductImage);
        } else if (!imageUrl.isEmpty() && imageUrl.startsWith("gs://")) {
            try {
                com.google.firebase.storage.StorageReference ref = com.google.firebase.storage.FirebaseStorage.getInstance().getReferenceFromUrl(imageUrl);
                ref.getDownloadUrl().addOnSuccessListener(uri -> {
                    com.bumptech.glide.Glide.with(this)
                        .load(uri)
                        .placeholder(com.example.myapplication.R.drawable.ic_coffee_placeholder)
                        .error(com.example.myapplication.R.drawable.ic_coffee_placeholder)
                        .into(ivProductImage);
                }).addOnFailureListener(e -> {
                    ivProductImage.setImageResource(com.example.myapplication.R.drawable.ic_coffee_placeholder);
                });
            } catch (Exception e) {
                ivProductImage.setImageResource(com.example.myapplication.R.drawable.ic_coffee_placeholder);
            }
        } else {
            ivProductImage.setImageResource(com.example.myapplication.R.drawable.ic_coffee_placeholder);
        }
        
        btnClose.setOnClickListener(v -> dialog.dismiss());
        
        dialog.show();
    }

    private void deleteProductFromFirebase(Product product) {
        if (product.getId() == null) {
            Toast.makeText(this, "Không tìm thấy ID sản phẩm", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference ref = activeProductsRef != null ? activeProductsRef : productsRefLower;
        ref.child(product.getId()).removeValue()
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Đã xóa sản phẩm", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Lỗi xóa: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private String safeString(String value) {
        return value == null ? "" : value.trim();
    }
}
