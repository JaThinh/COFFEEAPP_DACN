package com.example.myapplication.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.myapplication.R;
import com.example.myapplication.model.Product;

import java.util.List;

public class TopSellingProductAdapter extends RecyclerView.Adapter<TopSellingProductAdapter.ViewHolder> {

    private final List<Product> productList;

    public TopSellingProductAdapter(List<Product> productList) {
        this.productList = productList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_top_selling, parent, false);
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = productList.get(position);
        holder.bind(product);
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvRank;
        private final TextView tvProductName;
        private final TextView tvCategory;
        private final TextView tvQuantitySold;
        private final ImageView ivProductImage;

        public ViewHolder(View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tvRank);
            tvProductName = itemView.findViewById(R.id.tvProductName);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvQuantitySold = itemView.findViewById(R.id.tvQuantitySold);
            ivProductImage = itemView.findViewById(R.id.ivProductImage);
        }

        public void bind(Product product) {
            int rank = getAdapterPosition() + 1;
            if (getAdapterPosition() == RecyclerView.NO_POSITION) {
                return;
            }
            tvRank.setText(String.valueOf(rank));
            tvProductName.setText(product.getName());
            tvCategory.setText(product.getCategoryName());
            tvQuantitySold.setText(String.format("%d đã bán", product.getSoldCount()));

            String imageUrl = product.getImageUrl();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(imageUrl)
                        .placeholder(R.drawable.bg_placeholder)
                        .error(R.drawable.bg_placeholder)
                        .into(ivProductImage);
            } else {
                ivProductImage.setImageResource(R.drawable.bg_placeholder);
            }
        }
    }
}
