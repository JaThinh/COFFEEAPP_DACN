package com.example.myapplication.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.myapplication.R;

public class SpecialOffersAdapter extends RecyclerView.Adapter<SpecialOffersAdapter.SpecialOfferViewHolder> {

    @NonNull
    @Override
    public SpecialOfferViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_special_offers, parent, false);
        return new SpecialOfferViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SpecialOfferViewHolder holder, int position) {
        // Assuming 'position' 0 means the special offer, if there were multiple offers, we'd use a list.
        // For now, it's a static display, so we can set some placeholder or fixed content.
        // In a real scenario, you would have a data model for SpecialOffer and bind it here.
        holder.tvProductName.setText("Ưu Đãi Đặc Biệt!");
        holder.tvProductDescription.setText("Giảm giá 15% cho tất cả món nước.");
        holder.tvProductPrice.setText("Xem chi tiết"); // Or an actual price if applicable
        holder.imgProduct.setImageResource(R.drawable.ic_coffee_placeholder); // Using existing placeholder drawable
    }

    @Override
    public int getItemViewType(int position) {
        return R.layout.item_product_home;
    }

    @Override
    public int getItemCount() {
        return 1; // This section currently displays one static special offer
    }

    static class SpecialOfferViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduct;
        TextView tvProductName;
        TextView tvProductDescription;
        TextView tvProductPrice;

        public SpecialOfferViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProduct = itemView.findViewById(R.id.img_product);
            tvProductName = itemView.findViewById(R.id.tv_product_name);
            tvProductDescription = itemView.findViewById(R.id.tv_product_description);
            tvProductPrice = itemView.findViewById(R.id.tv_product_price);
        }
    }
}
