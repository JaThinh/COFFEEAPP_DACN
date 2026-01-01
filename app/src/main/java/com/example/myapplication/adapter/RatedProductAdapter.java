package com.example.myapplication.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.myapplication.databinding.ItemRatedProductBinding;
import com.example.myapplication.model.Rating;
import com.example.myapplication.model.Product;
import java.util.List;

public class RatedProductAdapter extends RecyclerView.Adapter<RatedProductAdapter.RatedProductViewHolder> {
    private final List<RatedProduct> ratedProducts;
    private final Context context;

    public static class RatedProduct {
        public Product product;
        public Rating rating;
        public RatedProduct(Product product, Rating rating) {
            this.product = product;
            this.rating = rating;
        }
    }

    public RatedProductAdapter(Context context, List<RatedProduct> ratedProducts) {
        this.context = context;
        this.ratedProducts = ratedProducts;
    }

    @NonNull
    @Override
    public RatedProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRatedProductBinding binding = ItemRatedProductBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new RatedProductViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RatedProductViewHolder holder, int position) {
        RatedProduct rp = ratedProducts.get(position);
        holder.bind(rp.product, rp.rating);
    }

    @Override
    public int getItemCount() {
        return ratedProducts != null ? ratedProducts.size() : 0;
    }

    static class RatedProductViewHolder extends RecyclerView.ViewHolder {
        private final ItemRatedProductBinding binding;
        public RatedProductViewHolder(@NonNull ItemRatedProductBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
        void bind(Product product, Rating rating) {
            binding.tvProductName.setText(product != null ? product.getName() : "");
            binding.ratingBarProduct.setRating(rating != null ? rating.getStars() : 0);
            binding.tvProductComment.setText(rating != null ? rating.getComment() : "");
            if (product != null && product.getImageUrl() != null && !product.getImageUrl().isEmpty()) {
                Glide.with(binding.imgProduct.getContext())
                        .load(product.getImageUrl())
                        .placeholder(com.example.myapplication.R.drawable.ic_coffee)
                        .circleCrop()
                        .into(binding.imgProduct);
            } else {
                binding.imgProduct.setImageResource(com.example.myapplication.R.drawable.ic_coffee);
            }
        }
    }
}
