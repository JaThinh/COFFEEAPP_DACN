package com.example.myapplication.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.myapplication.R;
import com.example.myapplication.databinding.ItemOrderDetailProductBinding;
import com.example.myapplication.model.CartItem;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class UserOrderDetailAdapter extends RecyclerView.Adapter<UserOrderDetailAdapter.ViewHolder> {

    private final List<CartItem> items;

    public UserOrderDetailAdapter(List<CartItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemOrderDetailProductBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void updateItems(List<CartItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemOrderDetailProductBinding binding;

        ViewHolder(ItemOrderDetailProductBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(CartItem item) {
            String imageUrl = item.getImageUrl();
            boolean looksLikeUrl = imageUrl != null && !imageUrl.isEmpty() && (imageUrl.startsWith("http") || imageUrl.contains("cloudinary.com"));
            if (looksLikeUrl) {
                Glide.with(itemView.getContext())
                     .load(imageUrl)
                     .placeholder(R.drawable.ic_coffee_placeholder)
                     .error(R.drawable.ic_coffee_placeholder)
                     .centerCrop()
                     .transition(DrawableTransitionOptions.withCrossFade())
                     .into(binding.ivProductImage);
            } else {
                String fallbackUrl = pickFallbackImageUrl(item.getProductName());
                Glide.with(itemView.getContext())
                     .load(fallbackUrl)
                     .placeholder(R.drawable.ic_coffee_placeholder)
                     .error(R.drawable.ic_coffee_placeholder)
                     .centerCrop()
                     .transition(DrawableTransitionOptions.withCrossFade())
                     .into(binding.ivProductImage);
            }

            binding.tvProductName.setText(item.getProductName());
            binding.tvQuantity.setText("Số lượng: " + item.getQuantity());
            NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            binding.tvProductPrice.setText(formatter.format(item.getProductPrice()));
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
