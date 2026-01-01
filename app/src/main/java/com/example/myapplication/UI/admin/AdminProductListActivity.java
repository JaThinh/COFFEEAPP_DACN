package com.example.myapplication.UI.admin;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.appcompat.widget.Toolbar;

import com.example.myapplication.R;
import com.example.myapplication.adapter.AdminCategoryChipAdapter;
import com.example.myapplication.adapter.AdminProductAdapter;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Product;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AdminProductListActivity extends AppCompatActivity {

    private RecyclerView rcvProducts;
    private AdminProductAdapter productAdapter;
    private List<Product> productList;
    private List<Product> filteredList;
    
    private RecyclerView rcvCategoryChips;
    private AdminCategoryChipAdapter chipAdapter;
    private List<Category> categoryList;
    private Category currentCategory = null;

    private DatabaseReference productsRefUpper;
    private DatabaseReference productsRefLower;
    private DatabaseReference activeProductsRef;
    private ValueEventListener productsListener;
    private DatabaseReference categoriesRefPrimary;
    private DatabaseReference categoriesRefFallback;
    
    private ProgressBar progressBar;
    private View emptyStateLayout;
    private EditText edtSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_product_list);

        android.view.View btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        initViews();
        setupFirebase();
        loadCategories();
        loadProducts();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void initViews() {
        rcvProducts = findViewById(R.id.rcv_product);
        rcvCategoryChips = findViewById(R.id.rcv_category_chips);
        progressBar = findViewById(R.id.progressBar);
        emptyStateLayout = findViewById(R.id.layout_empty);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add_product);
        edtSearch = findViewById(R.id.edt_search);

        rcvProducts.setLayoutManager(new LinearLayoutManager(this));
        productList = new ArrayList<>();
        filteredList = new ArrayList<>();
        
        productAdapter = new AdminProductAdapter(filteredList, new AdminProductAdapter.OnProductListener() {
            @Override
            public void onEditClick(Product product) {
                Intent intent = new Intent(AdminProductListActivity.this, AddEditProductActivity.class);
                intent.putExtra("PRODUCT_ID", product.getId());
                startActivity(intent);
            }

            @Override
            public void onDeleteClick(Product product) {
                showDeleteConfirmDialog(product);
            }

            @Override
            public void onItemClick(Product product) {
                showProductImageDialog(product);
            }
        });
        
        rcvProducts.setAdapter(productAdapter);
        categoryList = new ArrayList<>();
        
        fabAdd.setOnClickListener(v -> {
            startActivity(new Intent(AdminProductListActivity.this, AddEditProductActivity.class));
        });

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });
    }
    
    private void setupFirebase() {
        productsRefUpper = FirebaseDatabase.getInstance().getReference("Products");
        productsRefLower = FirebaseDatabase.getInstance().getReference("products");
        categoriesRefPrimary = FirebaseDatabase.getInstance().getReference("categories");
        categoriesRefFallback = FirebaseDatabase.getInstance().getReference("category");
    }

    private void loadCategories() {
        categoriesRefPrimary.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists() && snapshot.hasChildren()) {
                    bindCategoriesFromSnapshot(snapshot);
                } else {
                    loadCategoriesFallback();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                loadCategoriesFallback();
            }
        });
    }

    private void loadCategoriesFallback() {
        categoriesRefFallback.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                bindCategoriesFromSnapshot(snapshot);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AdminProductListActivity.this, "Lỗi tải danh mục", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindCategoriesFromSnapshot(@NonNull DataSnapshot snapshot) {
        categoryList.clear();
        Category allCategory = new Category();
        allCategory.setId("ALL");
        allCategory.setName("Tất cả");
        categoryList.add(allCategory);

        for (DataSnapshot data : snapshot.getChildren()) {
            Category category = data.getValue(Category.class);
            if (category != null) {
                category.setId(data.getKey());
                categoryList.add(category);
            }
        }
        setupChipAdapter();
    }

    private void setupChipAdapter() {
        chipAdapter = new AdminCategoryChipAdapter(this, categoryList, category -> {
            currentCategory = "ALL".equals(category.getId()) ? null : category;
            applyFilters();
        });
        rcvCategoryChips.setAdapter(chipAdapter);
    }

    private void loadProducts() {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        emptyStateLayout.setVisibility(View.GONE);
        rcvProducts.setVisibility(View.GONE);

        productsRefUpper.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                attachProductsListener(snapshot.exists() && snapshot.hasChildren() ? productsRefUpper : productsRefLower);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                attachProductsListener(productsRefLower);
            }
        });
    }

    private void attachProductsListener(DatabaseReference ref) {
        detachProductsListener();
        activeProductsRef = ref;
        productsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                productList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Product product = data.getValue(Product.class);
                    if (product != null) {
                        product.setId(data.getKey());
                        fixProductCategoryData(product, data);
                        fixProductImageUrl(product, data); // Cập nhật ảnh với link Cloudinary mới
                        productList.add(product);
                    }
                }
                applyFilters();
                if (progressBar != null) progressBar.setVisibility(View.GONE);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                Toast.makeText(AdminProductListActivity.this, "Lỗi: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };
        ref.addValueEventListener(productsListener);
    }
    
    private void fixProductImageUrl(Product product, DataSnapshot data) {
        String url = normalizeUrl(product.getImageUrl());
        if (url.isEmpty()) url = normalizeUrl(data.child("imageUrl").getValue(String.class));
        if (url.isEmpty()) url = normalizeUrl(data.child("productImageUrl").getValue(String.class));
        if (url.isEmpty()) url = normalizeUrl(data.child("image").getValue(String.class));

        // Nếu vẫn không có ảnh từ Firebase, sử dụng bộ sưu tập Cloudinary mới cung cấp
        if (url.isEmpty()) {
            url = getFallbackUrlByCategory(product.getCategoryName());
        }

        product.setProductImageUrl(url);
    }
    
    private String getFallbackUrlByCategory(String categoryName) {
        if (categoryName == null || categoryName.isEmpty()) 
            return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145104/ic_placeholder5_fusgyj.png";
        
        String name = normalizeForSearch(categoryName);
        if (name.contains("phe") || name.contains("coffee")) 
            return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145075/ic_coffee_teyxac.png";
        if (name.contains("tra") || name.contains("tea")) 
            return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1762570366/ic_tea_b5c9sg.png";
        if (name.contains("banh") || name.contains("cake")) 
            return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145062/ic_cake_ig75ne.png";
        if (name.contains("sua") || name.contains("milk")) 
            return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145086/ic_milktea_noaaqo.png";
        if (name.contains("nuoc") || name.contains("juice") || name.contains("sinh to")) 
            return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145097/ic_juice_u9ta8m.png";
            
        return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145104/ic_placeholder5_fusgyj.png";
    }

    private void fixProductCategoryData(Product product, DataSnapshot data) {
        String catId = safeString(data.child("categoryId").getValue(String.class));
        if (catId.isEmpty()) catId = safeString(data.child("category").getValue(String.class));
        if (!catId.isEmpty()) product.setCategoryId(catId);
        
        String catName = safeString(data.child("categoryName").getValue(String.class));
        if (catName.isEmpty()) catName = safeString(data.child("categoryTitle").getValue(String.class));
        if (!catName.isEmpty()) product.setCategoryName(catName);
    }

    private void detachProductsListener() {
        if (productsListener != null && activeProductsRef != null) {
            activeProductsRef.removeEventListener(productsListener);
        }
        productsListener = null;
    }

    private void applyFilters() {
        String searchQuery = edtSearch.getText().toString().trim();
        String normalizedSearchQuery = normalizeForSearch(searchQuery);
        filteredList.clear();

        for (Product product : productList) {
            boolean matchSearch = true;
            boolean matchCategory = true;

            if (!normalizedSearchQuery.isEmpty()) {
                String name = normalizeForSearch(product.getName());
                matchSearch = name.contains(normalizedSearchQuery);
            }

            if (currentCategory != null) {
                String pCatId = safeString(product.getCategoryId());
                String sCatId = safeString(currentCategory.getId());
                matchCategory = pCatId.equals(sCatId) || 
                                normalizeForSearch(product.getCategoryName()).equals(normalizeForSearch(currentCategory.getName()));
            }

            if (matchSearch && matchCategory) filteredList.add(product);
        }
        
        productAdapter.notifyDataSetChanged();
        emptyStateLayout.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
        rcvProducts.setVisibility(filteredList.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void showDeleteConfirmDialog(final Product product) {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận xóa")
                .setMessage("Bạn có chắc muốn xóa sản phẩm \"" + product.getName() + "\"?")
                .setPositiveButton("Xóa", (dialog, which) -> {
                    DatabaseReference ref = activeProductsRef != null ? activeProductsRef : productsRefLower;
                    ref.child(product.getId()).removeValue().addOnSuccessListener(aVoid -> 
                        Toast.makeText(this, "✓ Đã xóa sản phẩm", Toast.LENGTH_SHORT).show()
                    );
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showProductImageDialog(final Product product) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_product_image, null);
        builder.setView(dialogView);
        
        AlertDialog dialog = builder.create();
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        
        // Ánh xạ views
        android.widget.ImageView ivProductImage = dialogView.findViewById(R.id.iv_dialog_product_image);
        android.widget.TextView tvProductName = dialogView.findViewById(R.id.tv_dialog_product_name);
        android.widget.TextView tvProductCategory = dialogView.findViewById(R.id.tv_dialog_product_category);
        android.widget.TextView tvProductPrice = dialogView.findViewById(R.id.tv_dialog_product_price);
        android.widget.Button btnClose = dialogView.findViewById(R.id.btn_dialog_close);
        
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
                .placeholder(R.drawable.ic_coffee_placeholder)
                .error(R.drawable.ic_coffee_placeholder)
                .into(ivProductImage);
        } else if (!imageUrl.isEmpty() && imageUrl.startsWith("gs://")) {
            try {
                com.google.firebase.storage.StorageReference ref = com.google.firebase.storage.FirebaseStorage.getInstance().getReferenceFromUrl(imageUrl);
                ref.getDownloadUrl().addOnSuccessListener(uri -> {
                    com.bumptech.glide.Glide.with(this)
                        .load(uri)
                        .placeholder(R.drawable.ic_coffee_placeholder)
                        .error(R.drawable.ic_coffee_placeholder)
                        .into(ivProductImage);
                }).addOnFailureListener(e -> {
                    ivProductImage.setImageResource(R.drawable.ic_coffee_placeholder);
                });
            } catch (Exception e) {
                ivProductImage.setImageResource(R.drawable.ic_coffee_placeholder);
            }
        } else {
            // Sử dụng fallback theo category
            String fallbackUrl = getFallbackUrlByCategory(product.getCategoryName());
            com.bumptech.glide.Glide.with(this)
                .load(fallbackUrl)
                .placeholder(R.drawable.ic_coffee_placeholder)
                .error(R.drawable.ic_coffee_placeholder)
                .into(ivProductImage);
        }
        
        btnClose.setOnClickListener(v -> dialog.dismiss());
        
        dialog.show();
    }

    private String safeString(String value) { return value == null ? "" : value.trim(); }

    private String normalizeForSearch(String input) {
        if (input == null) return "";
        String normalized = java.text.Normalizer.normalize(input.toLowerCase().trim(), java.text.Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").replace('\u00A0', ' ').replaceAll("\\s+", " ").trim();
    }

    private String normalizeUrl(String value) {
        if (value == null || value.trim().equalsIgnoreCase("null")) return "";
        return value.trim();
    }
}
