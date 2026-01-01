package com.example.myapplication.UI.Home;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivityProductDetailBinding;
import com.example.myapplication.manager.CartManager;
import com.example.myapplication.model.CartItem;
import com.example.myapplication.model.Product;
import com.example.myapplication.model.ProductGrid;

import java.text.NumberFormat;
import java.util.Locale;

public class ProductDetailActivity extends AppCompatActivity {

    private ActivityProductDetailBinding binding;
    private Product product;
    private ProductGrid productGrid; // Hỗ trợ cả model ProductGrid nếu cần
    private int quantity = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProductDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Nhận dữ liệu từ Intent
        if (getIntent().hasExtra("product")) {
            Object obj = getIntent().getSerializableExtra("product");
            if (obj instanceof Product) {
                product = (Product) obj;

                // Use Cloudinary URL for image loading
                if (product.getImageUrl() != null && !product.getImageUrl().isEmpty()) {
                    Glide.with(this)
                        .load(product.getImageUrl())
                        .placeholder(R.drawable.ic_coffee_placeholder)
                        .into(binding.ivProductImage);
                } else {
                    binding.ivProductImage.setImageResource(R.drawable.ic_coffee_placeholder);
                }
            } else if (obj instanceof ProductGrid) {
                productGrid = (ProductGrid) obj;
                // Convert ProductGrid to Product for unified handling
                product = new Product();
                product.setId("temp_" + System.currentTimeMillis()); // Temp ID if not available
                product.setName(productGrid.getName());
                
                // --- SỬA LỖI: Convert String price sang double an toàn ---
                try {
                    // Loại bỏ mọi ký tự không phải số (ví dụ dấu chấm, chữ đ)
                    String cleanPrice = productGrid.getPrice().replaceAll("[^0-9]", "");
                    product.setPrice(Double.parseDouble(cleanPrice));
                } catch (Exception e) {
                    product.setPrice(0); // Nếu lỗi set về 0
                }
                // --------------------------------------------------------

                product.setDescription(productGrid.getDescription());
                product.setCategoryName(productGrid.getCategory());
                // Image handling slightly different, handled below
            }
        }

        if (product == null && productGrid == null) {
            Toast.makeText(this, "Không tìm thấy thông tin sản phẩm", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setupToolbar();
        displayProductInfo();
        setupListeners();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(""); // Để trống title để hiện ảnh đẹp hơn
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void displayProductInfo() {
        binding.tvProductName.setText(product.getName());
        
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
        binding.tvProductPrice.setText(currencyFormat.format(product.getPrice()));
        
        binding.tvProductDescription.setText(product.getDescription());

        // Xử lý hiển thị ảnh: URL-only
        String imageUrl = product.getProductImageUrl();
        if (imageUrl != null) imageUrl = imageUrl.trim();
        boolean looksLikeUrl = imageUrl != null && !imageUrl.isEmpty() && (imageUrl.startsWith("http") || imageUrl.contains("cloudinary.com"));
        if (looksLikeUrl) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_coffee_placeholder)
                    .error(R.drawable.ic_coffee_placeholder)
                    .into(binding.ivProductImage);
        } else {
            String fallbackUrl = pickFallbackImageUrl(product);
            Glide.with(this)
                    .load(fallbackUrl)
                    .placeholder(R.drawable.ic_coffee_placeholder)
                    .error(R.drawable.ic_coffee_placeholder)
                    .into(binding.ivProductImage);
        }
    }

    private void setupListeners() {
        binding.btnIncrease.setOnClickListener(v -> {
            quantity++;
            updateQuantityUI();
        });

        binding.btnDecrease.setOnClickListener(v -> {
            if (quantity > 1) {
                quantity--;
                updateQuantityUI();
            }
        });

        binding.btnAddToCart.setOnClickListener(v -> addToCart());
    }

    private void updateQuantityUI() {
        binding.tvQuantity.setText(String.valueOf(quantity));
    }

    private void addToCart() {
        // Tạo CartItem
        CartItem item = new CartItem();
        item.setProductId(product.getId() != null ? product.getId() : "temp_" + System.currentTimeMillis());
        item.setProductName(product.getName());
        item.setProductPrice(product.getPrice());
        item.setProductImage(product.getProductImageUrl()); // Lưu URL ảnh
        item.setQuantity(quantity);
        item.setCategory(product.getCategoryName());
        
        // Các option mặc định (có thể mở rộng UI để chọn sau)
        item.setSize("M");
        item.setSugar("100%");
        item.setIce("100%");
        
        CartManager.getInstance().addToCart(item);
        
        Toast.makeText(this, "Đã thêm " + quantity + " sản phẩm vào giỏ hàng", Toast.LENGTH_SHORT).show();
        // Có thể finish() để quay lại hoặc giữ nguyên
        // finish();
    }

    private String pickFallbackImageUrl(Product product) {
        String name = normalizeForSearch(product.getName());
        String category = normalizeForSearch(product.getCategoryName());
        if (name.contains("tra sua") || category.contains("tra sua")) return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145086/ic_milktea_noaaqo.png";
        if (name.contains("tra") || category.contains("tra")) return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145097/ic_tea_image_1_vrela1.png";
        if (name.contains("nuoc") || name.contains("ep") || name.contains("juice") || category.contains("nuoc")) return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145097/ic_juice_u9ta8m.png";
        if (name.contains("banh") || name.contains("cake") || category.contains("banh")) return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145062/ic_cake_1_wosmwi.png";
        if (name.contains("ca phe") || category.contains("ca phe")) return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145075/ic_coffee_teyxac.png";
        return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145104/ic_placeholder5_fusgyj.png";
    }

    private String normalizeForSearch(String input) {
        if (input == null) return "";
        String lower = input.trim().toLowerCase(Locale.ROOT);
        String normalized = java.text.Normalizer.normalize(lower, java.text.Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
}
