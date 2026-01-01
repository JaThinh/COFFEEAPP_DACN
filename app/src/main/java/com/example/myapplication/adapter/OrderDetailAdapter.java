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
import com.example.myapplication.model.CartItem;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class OrderDetailAdapter extends RecyclerView.Adapter<OrderDetailAdapter.OrderDetailViewHolder> {

    private final Context context;
    private final List<CartItem> orderItemList;

    public OrderDetailAdapter(Context context, List<CartItem> orderItemList) {
        this.context = context;
        this.orderItemList = orderItemList;
    }

    @NonNull
    @Override
    public OrderDetailViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_order_detail_product, parent, false);
        return new OrderDetailViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderDetailViewHolder holder, int position) {
        CartItem item = orderItemList.get(position);
        if (item == null) return;
        holder.bind(item, context);

        // URL-only: use provided URL or Cloudinary fallback
        String imageUrl = item.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty() && (imageUrl.startsWith("http") || imageUrl.contains("cloudinary.com"))) {
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_coffee_placeholder)
                    .error(R.drawable.ic_coffee_placeholder)
                    .into(holder.productImage);
        } else {
            String fallbackUrl = pickFallbackImageUrl(item.getProductName());
            Glide.with(context)
                    .load(fallbackUrl)
                    .placeholder(R.drawable.ic_coffee_placeholder)
                    .error(R.drawable.ic_coffee_placeholder)
                    .into(holder.productImage);
        }
    }

    @Override
    public int getItemCount() {
        return orderItemList != null ? orderItemList.size() : 0;
    }

    public static class OrderDetailViewHolder extends RecyclerView.ViewHolder {
        ImageView productImage;
        TextView productName, productPrice, quantity;

        public OrderDetailViewHolder(@NonNull View itemView) {
            super(itemView);
            productImage = itemView.findViewById(R.id.iv_product_image);
            productName = itemView.findViewById(R.id.tv_product_name);
            productPrice = itemView.findViewById(R.id.tv_product_price);
            quantity = itemView.findViewById(R.id.tv_quantity);
        }

        public void bind(CartItem item, Context context) {
            productName.setText(item.getProductName());

            NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            productPrice.setText(formatter.format(item.getProductPrice()));
            quantity.setText(context.getString(R.string.quantity_display, item.getQuantity()));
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
