package com.example.myapplication.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.bumptech.glide.Glide;
import com.example.myapplication.model.CartItem;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {

    private List<CartItem> cartItems;
    private CartItemListener listener;

    public interface CartItemListener {
        void onIncrease(CartItem item);
        void onDecrease(CartItem item);
        void onRemove(CartItem item);
    }

    public CartAdapter(List<CartItem> cartItems, CartItemListener listener) {
        this.cartItems = cartItems;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart_product, parent, false);
        return new CartViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
        CartItem cartItem = cartItems.get(position);
        if (cartItem == null) return;
        holder.bind(cartItem, listener);
    }

    @Override
    public int getItemCount() {
        return cartItems.size();
    }

    public void updateCartItems(List<CartItem> newItems) {
        this.cartItems = newItems;
        notifyDataSetChanged();
    }

    static class CartViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduct;
        TextView tvProductName;
        TextView tvPrice;
        TextView tvQuantity;
        Button btnMinus;
        Button btnPlus;
        Button btnRemove;

        public CartViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProduct = itemView.findViewById(R.id.imgProduct);
            tvProductName = itemView.findViewById(R.id.tvProductName);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
            btnMinus = itemView.findViewById(R.id.btnMinus);
            btnPlus = itemView.findViewById(R.id.btnPlus);
            btnRemove = itemView.findViewById(R.id.btnRemove);
        }

        public void bind(final CartItem cartItem, final CartItemListener listener) {
            if (cartItem == null) return;

            tvProductName.setText(cartItem.getProductName());
            tvQuantity.setText(String.valueOf(cartItem.getQuantity()));

            String imgUrl = cartItem.getProductImageUrl();
            if (imgUrl != null) imgUrl = imgUrl.trim();
            boolean looksLikeUrl = imgUrl != null && !imgUrl.isEmpty() && (imgUrl.startsWith("http") || imgUrl.contains("cloudinary.com"));
            if (looksLikeUrl) {
                Glide.with(itemView.getContext())
                        .load(imgUrl)
                        .placeholder(R.drawable.ic_coffee_placeholder)
                        .error(R.drawable.ic_coffee_placeholder)
                        .into(imgProduct);
            } else {
                String fallbackUrl = pickFallbackImageUrl(cartItem.getProductName());
                Glide.with(itemView.getContext())
                        .load(fallbackUrl)
                        .placeholder(R.drawable.ic_coffee_placeholder)
                        .error(R.drawable.ic_coffee_placeholder)
                        .into(imgProduct);
            }

            NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            tvPrice.setText(formatter.format(cartItem.getProductPrice()));

            if (listener != null) {
                btnPlus.setOnClickListener(v -> listener.onIncrease(cartItem));
                btnMinus.setOnClickListener(v -> listener.onDecrease(cartItem));
                btnRemove.setOnClickListener(v -> listener.onRemove(cartItem));
            }
        }
    }

    private static String pickFallbackImageUrl(String nameRaw) {
        String name = normalizeForSearch(nameRaw);
        if (name.contains("tra sua")) return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145086/ic_milktea_noaaqo.png";
        if (name.contains("tra")) return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145097/ic_tea_image_1_vrela1.png";
        if (name.contains("nuoc") || name.contains("ep") || name.contains("juice")) return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145097/ic_juice_u9ta8m.png";
        if (name.contains("banh") || name.contains("cake")) return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145062/ic_cake_1_wosmwi.png";
        if (name.contains("ca phe")) return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145075/ic_coffee_teyxac.png";
        return "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145104/ic_placeholder5_fusgyj.png";
    }

    private static String normalizeForSearch(String input) {
        if (input == null) return "";
        String lower = input.trim().toLowerCase(Locale.ROOT);
        String normalized = java.text.Normalizer.normalize(lower, java.text.Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
}
