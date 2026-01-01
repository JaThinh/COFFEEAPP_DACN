package com.example.myapplication.adapter;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color; // Import thêm Color
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.myapplication.R;
import com.example.myapplication.UI.Cart.CartActivity;
import com.example.myapplication.manager.CartManager;
import com.example.myapplication.model.CartItem;
import com.example.myapplication.model.Message;
import com.example.myapplication.model.Product;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_TEXT = 0;
    private static final int TYPE_PRODUCT = 1;

    private List<Message> messageList;
    private String localUserId;
    private Context context;

    public MessageAdapter(List<Message> messageList, String localUserId) {
        this.messageList = messageList;
        this.localUserId = localUserId;
    }
    
    public MessageAdapter(List<Message> messageList) {
        this.messageList = messageList;
        this.localUserId = "local_user";
    }

    @Override
    public int getItemViewType(int position) {
        Message message = messageList.get(position);
        if (message.isProduct()) {
            return TYPE_PRODUCT;
        }
        return TYPE_TEXT;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        this.context = parent.getContext();
        if (viewType == TYPE_PRODUCT) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_message_product, parent, false);
            return new ProductMessageViewHolder(view);
        } else {
            View view = LayoutInflater.from(context).inflate(R.layout.item_message, parent, false);
            return new MessageViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message message = messageList.get(position);

        if (holder instanceof ProductMessageViewHolder) {
            // --- XỬ LÝ TIN NHẮN SẢN PHẨM ---
            ProductMessageViewHolder productHolder = (ProductMessageViewHolder) holder;
            Product product = message.getProduct();
            
            if (product != null) {
                productHolder.tvProductName.setText(product.getName());
                productHolder.tvProductPrice.setText(String.format("%,.0f VND", product.getPrice()));
                
                String imageUrl = product.getProductImageUrl();
                if (imageUrl != null) imageUrl = imageUrl.trim();
                boolean looksLikeUrl = imageUrl != null && !imageUrl.isEmpty() && (imageUrl.startsWith("http") || imageUrl.contains("cloudinary.com"));
                
                if (looksLikeUrl) {
                    Glide.with(context)
                            .load(imageUrl)
                            .placeholder(R.drawable.ic_coffee_placeholder)
                            .error(R.drawable.ic_coffee_placeholder)
                            .into(productHolder.ivProductImage);
                } else {
                    String fallbackUrl = pickFallbackImageUrl(product);
                    Glide.with(context)
                            .load(fallbackUrl)
                            .placeholder(R.drawable.ic_coffee_placeholder)
                            .error(R.drawable.ic_coffee_placeholder)
                            .into(productHolder.ivProductImage);
                }
                        
                productHolder.btnAddToCart.setOnClickListener(v -> {
                    addToCart(product);
                });
            }

        } else if (holder instanceof MessageViewHolder) {
            // --- XỬ LÝ TIN NHẮN VĂN BẢN ---
            MessageViewHolder textHolder = (MessageViewHolder) holder;
            textHolder.messageTextView.setText(message.getContent());

            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) textHolder.messageTextView.getLayoutParams();
            
            // Kiểm tra người gửi để chỉnh Layout và Màu sắc
            if (message.getSenderId() != null && message.getSenderId().equals(localUserId)) {
                // Tin nhắn của USER (Bên phải)
                params.gravity = Gravity.END;
                textHolder.messageTextView.setBackgroundResource(R.drawable.bubble_user);
                textHolder.messageTextView.setTextColor(Color.WHITE); // Chữ trắng trên nền nâu
            } else {
                // Tin nhắn của BOT (Bên trái)
                params.gravity = Gravity.START;
                textHolder.messageTextView.setBackgroundResource(R.drawable.bubble_bot);
                textHolder.messageTextView.setTextColor(Color.BLACK); // Chữ đen trên nền sáng
            }
            textHolder.messageTextView.setLayoutParams(params);
        }
    }
    
    private void addToCart(Product product) {
        String productId = (product.getId() != null && !product.getId().isEmpty()) ? product.getId() : product.getName();

        String category = "";
        if (product.getCategoryName() != null) {
            category = product.getCategoryName();
        } else if (product.getCategoryId() != null) {
            category = product.getCategoryId();
        }

        // Tạo CartItem
        CartItem cartItem = new CartItem(
            productId,
            product.getName(),
            product.getPrice(),
            1,
            "M",        // Size mặc định
            "100%",     // Sugar mặc định
            "100%",     // Ice mặc định
            "",         // Toppings trống
            product.getProductImageUrl(),
            category
        );

        CartManager.getInstance().addToCart(cartItem);
        Toast.makeText(context, "Đã thêm " + product.getName() + " vào giỏ hàng!", Toast.LENGTH_SHORT).show();
        
        Intent intent = new Intent(context, CartActivity.class);
        context.startActivity(intent);
    }

    @Override
    public int getItemCount() {
        return messageList.size();
    }

    private String pickFallbackImageUrl(@NonNull Product product) {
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
        String lower = input.trim().toLowerCase(java.util.Locale.ROOT);
        String normalized = java.text.Normalizer.normalize(lower, java.text.Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    public static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageTextView;
        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageTextView = itemView.findViewById(R.id.messageTextView);
        }
    }
    
    public static class ProductMessageViewHolder extends RecyclerView.ViewHolder {
        ImageView ivProductImage;
        TextView tvProductName;
        TextView tvProductPrice;
        MaterialButton btnAddToCart;

        public ProductMessageViewHolder(@NonNull View itemView) {
            super(itemView);
            ivProductImage = itemView.findViewById(R.id.iv_chat_product_image);
            tvProductName = itemView.findViewById(R.id.tv_chat_product_name);
            tvProductPrice = itemView.findViewById(R.id.tv_chat_product_price);
            btnAddToCart = itemView.findViewById(R.id.btn_chat_add_to_cart);
        }
    }
}