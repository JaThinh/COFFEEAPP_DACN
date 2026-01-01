package com.example.myapplication.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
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
import com.example.myapplication.UI.admin.AdminMaintainActivity;
import com.example.myapplication.model.Product;
import com.example.myapplication.util.ImagePlaceholders;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private List<Product> productList;
    private final OnProductClickListener listener;

    public interface OnProductClickListener {
        void onProductClick(Product product, ImageView sharedImageView);
        void onAddToCartClick(Product product);
        default void onAddToCartClick(Product product, ImageView productImageView) {
            onAddToCartClick(product);
        }
        void onFavoriteClick(Product product, boolean isFavorite);
    }

    public ProductAdapter(List<Product> productList, OnProductClickListener listener) {
        this.productList = productList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_product_grid, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = productList.get(position);
        holder.bind(product, listener);
    }

    @Override
    public int getItemCount() {
        return productList != null ? productList.size() : 0;
    }

    public void updateList(List<Product> newProductList) {
        this.productList = newProductList;
        notifyDataSetChanged();
    }

    static class ProductViewHolder extends RecyclerView.ViewHolder {
        ImageView productImage;
        ImageView favoriteIcon;
        ImageButton addToCartButton;
        TextView productName, productDescription, productPrice, productRating;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            // Mapping UI components
            productImage = itemView.findViewById(R.id.product_image);
            productName = itemView.findViewById(R.id.product_name);
            productDescription = itemView.findViewById(R.id.product_description);
            productPrice = itemView.findViewById(R.id.product_price);
            productRating = itemView.findViewById(R.id.product_rating);
            favoriteIcon = itemView.findViewById(R.id.iv_favorite);
            addToCartButton = itemView.findViewById(R.id.add_to_cart_button);
        }

        void bind(final Product product, final OnProductClickListener listener) {
            if (product == null) return;

            // 1. Set text data
            productName.setText(product.getName());
            productPrice.setText(NumberFormat.getCurrencyInstance(new Locale("vi", "VN")).format(product.getPrice()));
            if (productDescription != null) productDescription.setText(product.getDescription());
            if (productRating != null) productRating.setText(String.valueOf(product.getRating()));

            // 2. IMAGE LOADING (Glide) - Fixed to use proper URL and placeholders
            String imageUrl = product.getProductImageUrl();

            Glide.with(itemView.getContext())
                    .load(imageUrl != null && !imageUrl.isEmpty() ? imageUrl : R.drawable.ic_coffee_placeholder)
                    .apply(new RequestOptions().transform(new CenterCrop(), new RoundedCorners(16)))
                    .placeholder(R.drawable.ic_coffee_placeholder) // Placeholder while loading
                    .error(R.drawable.ic_coffee_placeholder)       // Error image if link is broken
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .into(productImage);

            // 3. Click listeners
            itemView.setOnClickListener(v -> listener.onProductClick(product, productImage));
            addToCartButton.setOnClickListener(v -> listener.onAddToCartClick(product, productImage));
            
            if (favoriteIcon != null) {
                favoriteIcon.setImageResource(product.isFavorite() ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_border);
                favoriteIcon.setOnClickListener(v -> listener.onFavoriteClick(product, !product.isFavorite()));
            }
        }
    }
}
