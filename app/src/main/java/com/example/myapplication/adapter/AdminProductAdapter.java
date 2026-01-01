package com.example.myapplication.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.example.myapplication.R;
import com.example.myapplication.model.Product;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import com.example.myapplication.util.ImagePlaceholders;

public class AdminProductAdapter extends RecyclerView.Adapter<AdminProductAdapter.ProductViewHolder> {

    // Cloudinary fallbacks provided by the project (used when DB image is missing/invalid)
    private static final String PLACEHOLDER_DEFAULT_URL =
        "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145104/ic_placeholder5_fusgyj.png";
    private static final String PLACEHOLDER_COFFEE_URL =
        "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145075/ic_coffee_teyxac.png";
    private static final String PLACEHOLDER_MILKTEA_URL =
        "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145086/ic_milktea_noaaqo.png";
    private static final String PLACEHOLDER_TEA_URL =
        "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145097/ic_tea_image_1_vrela1.png";
    private static final String PLACEHOLDER_JUICE_URL =
        "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145097/ic_juice_u9ta8m.png";
    private static final String PLACEHOLDER_CAKE_URL =
        "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145062/ic_cake_1_wosmwi.png";

    private List<Product> productList;
    private OnProductListener listener;

    public interface OnProductListener {
        void onEditClick(Product product);
        void onDeleteClick(Product product);
        void onItemClick(Product product);
    }

    public AdminProductAdapter(List<Product> productList, OnProductListener listener) {
        this.productList = productList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Sử dụng layout item_admin_product.xml
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = productList.get(position);
        if (product == null) return;

        holder.tvProductName.setText(product.getName());

        // Hiển thị danh mục (fix: không để view tái sử dụng giữ text cũ, và override đúng "Trà Sữa")
        holder.tvProductCategory.setText(getDisplayCategory(product));

        holder.tvProductPrice.setText(formatPriceVn(product.getPrice()));

        bindProductImage(holder, product);

        // Gán sự kiện click
        holder.itemView.setOnClickListener(v -> listener.onItemClick(product));
        holder.btnEdit.setOnClickListener(v -> listener.onEditClick(product));
        holder.btnDelete.setOnClickListener(v -> listener.onDeleteClick(product));
    }

    @Override
    public int getItemCount() {
        return productList != null ? productList.size() : 0;
    }

    public static class ProductViewHolder extends RecyclerView.ViewHolder {
        ImageView ivProductImage;
        TextView tvProductName;
        TextView tvProductPrice;
        TextView tvProductCategory;
        ImageView btnEdit;
        ImageView btnDelete;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            // Ánh xạ View theo ID thực tế trong item_admin_product.xml
            ivProductImage = itemView.findViewById(R.id.img_product);
            tvProductName = itemView.findViewById(R.id.tv_product_name);
            tvProductPrice = itemView.findViewById(R.id.tv_product_price);
            tvProductCategory = itemView.findViewById(R.id.tv_product_category);
            
            // Đã sửa lại ID nút sửa/xóa cho khớp với XML
            btnEdit = itemView.findViewById(R.id.btn_edit_product);
            btnDelete = itemView.findViewById(R.id.btn_delete_product);
        }
    }

    private String getDisplayCategory(Product product) {
        String name = safeString(product != null ? product.getName() : null);
        if (!name.isEmpty()) {
            String normalized = normalizeForSearch(name);
            String alnum = normalized.replaceAll("[^a-z0-9]+", "");

            // Be tolerant to NBSP, multiple spaces, missing spaces, punctuation, etc.
            if (normalized.contains("tra sua") || alnum.contains("trasua")) {
                return "Trà Sữa";
            }
        }

        String categoryName = safeString(product != null ? product.getCategoryName() : null);
        return categoryName.isEmpty() ? "Cà phê" : categoryName;
    }

    private void bindProductImage(@NonNull ProductViewHolder holder, @NonNull Product product) {
        // Defensive: lấy URL ảnh từ nhiều field khác nhau (tùy Firebase schema)
        String imageValue = safeString(product.getProductImageUrl());
        if (imageValue.isEmpty()) imageValue = safeString(product.getImageUrl());
        if (imageValue.isEmpty()) imageValue = safeString(product.getImage());
        
        android.util.Log.d("AdminProductAdapter", "Product: " + product.getName() + ", ImageURL: " + imageValue);

        // PRIORITY 1: HTTP/HTTPS URLs (Cloudinary hoặc Firebase Storage public URL)
        if (isHttpUrl(imageValue)) {
            loadImageWithGlide(holder, imageValue);
            return;
        }

        // PRIORITY 1.5: Drawable name stored as string in DB (e.g., "ic_coffee_placeholder")
        // Resolve to R.drawable id if available
        if (!imageValue.isEmpty() && isDrawableLikeName(imageValue)) {
            try {
                android.content.Context ctx = holder.itemView.getContext();
                int resId = ctx.getResources().getIdentifier(imageValue, "drawable", ctx.getPackageName());
                if (resId != 0) {
                    loadImageWithGlide(holder, resId);
                    return;
                }
            } catch (Exception ignore) {
                // fall through to other strategies
            }
        }

        // PRIORITY 2: Firebase Storage paths (gs:// hoặc path như "products/abc.jpg")
        if (!imageValue.isEmpty() && (imageValue.startsWith("gs://") || imageValue.contains("/"))) {
            try {
                StorageReference storageRef = imageValue.startsWith("gs://")
                        ? FirebaseStorage.getInstance().getReferenceFromUrl(imageValue)
                        : FirebaseStorage.getInstance().getReference(imageValue);
                loadImageWithGlide(holder, storageRef);
                return;
            } catch (Exception e) {
                android.util.Log.e("AdminProductAdapter", "Firebase Storage parse error: " + e.getMessage());
            }
        }

        // PRIORITY 3: Drawable resource ID (nếu có)
        if (product.getImageResId() != 0) {
            loadImageWithGlide(holder, product.getImageResId());
            return;
        }

        // FALLBACK: Hiển thị placeholder theo category
        int fallbackRes = ImagePlaceholders.categoryFallback(
            product.getName(), 
            product.getCategoryName(), 
            product.getCategoryId()
        );
        android.util.Log.d("AdminProductAdapter", "Using category fallback: " + fallbackRes);
        loadImageWithGlide(holder, fallbackRes);
    }

    /**
     * Load ảnh vào ImageView sử dụng Glide library với placeholder và error handling
     * @param holder ViewHolder chứa ImageView
     * @param model URL string, StorageReference, hoặc drawable resource ID
     */
    private void loadImageWithGlide(@NonNull ProductViewHolder holder, Object model) {
        if (model == null || holder.ivProductImage == null) {
            android.util.Log.w("AdminProductAdapter", "Null model or ImageView, skipping Glide load");
            holder.ivProductImage.setImageResource(R.drawable.ic_category_default);
            return;
        }

        // Nếu là drawable resource, hiển thị trực tiếp (không cần Glide)
        if (model instanceof Integer) {
            holder.ivProductImage.setImageResource((Integer) model);
            return;
        }

        // Nếu là Firebase StorageReference, resolve sang download URL rồi mới load
        if (model instanceof StorageReference) {
            try {
                StorageReference ref = (StorageReference) model;
                // Set placeholder ngay khi chờ lấy URL
                holder.ivProductImage.setImageResource(R.drawable.ic_category_default);
                ref.getDownloadUrl()
                        .addOnSuccessListener(uri -> {
                            RequestOptions options = new RequestOptions()
                                    .transform(new CenterCrop(), new RoundedCorners(24))
                                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                                    .placeholder(R.drawable.ic_category_default)
                                    .error(R.drawable.ic_category_default)
                                    .fallback(R.drawable.ic_category_default);

                            Glide.with(holder.itemView.getContext().getApplicationContext())
                                    .load(uri)
                                    .apply(options)
                                    .into(holder.ivProductImage);
                        })
                        .addOnFailureListener(e -> {
                            android.util.Log.e("AdminProductAdapter", "Storage getDownloadUrl() failed: " + e.getMessage());
                            holder.ivProductImage.setImageResource(R.drawable.ic_category_default);
                        });
            } catch (Exception e) {
                android.util.Log.e("AdminProductAdapter", "StorageReference handling error: " + e.getMessage());
                holder.ivProductImage.setImageResource(R.drawable.ic_category_default);
            }
            return;
        }

        // Glide configuration cho network/Firebase Storage images
        RequestOptions options = new RequestOptions()
            .transform(new CenterCrop(), new RoundedCorners(24)) // Bo tròn góc 24dp
            .diskCacheStrategy(DiskCacheStrategy.ALL) // Cache cả ảnh gốc và đã transform
            .placeholder(R.drawable.ic_category_default) // Hiển thị khi đang load
            .error(R.drawable.ic_category_default) // Hiển thị khi load lỗi
            .fallback(R.drawable.ic_category_default); // Hiển thị khi model null

        try {
            // QUAN TRỌNG: Dùng applicationContext để tránh memory leak khi RecyclerView scroll nhanh
            Glide.with(holder.itemView.getContext().getApplicationContext())
                .load(model)
                .apply(options)
                .listener(new com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable>() {
                    @Override
                    public boolean onLoadFailed(@androidx.annotation.Nullable com.bumptech.glide.load.engine.GlideException e, 
                                              Object model, 
                                              com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, 
                                              boolean isFirstResource) {
                        android.util.Log.e("AdminProductAdapter", "Glide load failed for: " + model + ", Error: " + e);
                        return false; // false = để Glide hiển thị error drawable
                    }

                    @Override
                    public boolean onResourceReady(android.graphics.drawable.Drawable resource, 
                                                 Object model, 
                                                 com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, 
                                                 com.bumptech.glide.load.DataSource dataSource, 
                                                 boolean isFirstResource) {
                        android.util.Log.d("AdminProductAdapter", "Glide loaded successfully from: " + dataSource);
                        return false; // false = để Glide tự hiển thị ảnh
                    }
                })
                .into(holder.ivProductImage);
        } catch (Exception e) {
            android.util.Log.e("AdminProductAdapter", "Glide exception: " + e.getMessage());
            holder.ivProductImage.setImageResource(R.drawable.ic_category_default);
        }
    }

    private boolean isHttpUrl(String value) {
        if (value == null) return false;
        String lower = value.toLowerCase(Locale.ROOT).trim();
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    private boolean isDrawableLikeName(String value) {
        // Accept simple a-z0-9_ drawable names
        if (value == null) return false;
        String v = value.trim();
        return v.matches("[a-z0-9_]+");
    }

    private String formatPriceVn(double price) {
        // Hiển thị theo ảnh mẫu: "35.000 đ" (không dùng ký hiệu ₫)
        NumberFormat nf = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        nf.setGroupingUsed(true);
        nf.setMaximumFractionDigits(0);
        String base = nf.format(Math.round(price));
        return base + " đ";
    }

    private String normalizeForSearch(String input) {
        String lower = safeString(input).toLowerCase(Locale.ROOT);
        String normalized = Normalizer.normalize(lower, Normalizer.Form.NFD);

        // Note: some data sources may include NBSP; normalize it to a regular space.
        return normalized
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('\u00A0', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String safeString(String value) {
        if (value == null) return "";
        String v = value.trim();
        return v.equalsIgnoreCase("null") ? "" : v;
    }
}
