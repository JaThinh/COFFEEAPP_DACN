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

import java.text.DecimalFormat;
import java.util.List;

public class BillDetailAdapter extends RecyclerView.Adapter<BillDetailAdapter.BillViewHolder> {

    private Context context;
    private List<CartItem> cartItems;
    private DecimalFormat decimalFormat = new DecimalFormat("###,###,### đ");

    public BillDetailAdapter(Context context, List<CartItem> cartItems) {
        this.context = context;
        this.cartItems = cartItems;
    }

    @NonNull
    @Override
    public BillViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_bill_detail, parent, false);
        return new BillViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BillViewHolder holder, int position) {
        CartItem item = cartItems.get(position);

        // Hiển thị tên món
        String productName = item.getProductName();
        if (productName == null) productName = item.getName();
        holder.tvProductName.setText(productName);

        // Hiển thị số lượng
        holder.tvQuantity.setText("x" + item.getQuantity());

        // Tính thành tiền = Đơn giá * Số lượng
        double price = item.getUnitPrice() > 0 ? item.getUnitPrice() : item.getProductPrice();
        double totalPrice = price * item.getQuantity();
        holder.tvTotalPrice.setText(decimalFormat.format(totalPrice));

        // Load image from Cloudinary URL (preferred). Glide will show placeholder/error if URL is null/invalid.
        String imgUrl = item.getImageUrl();
        Glide.with(context)
                .load(imgUrl)
                .placeholder(R.drawable.ic_coffee)
                .error(R.drawable.ic_coffee)
                .into(holder.imgThumb);
    }

    @Override
    public int getItemCount() {
        return cartItems == null ? 0 : cartItems.size();
    }

    public static class BillViewHolder extends RecyclerView.ViewHolder {
        ImageView imgThumb;
        TextView tvProductName, tvQuantity, tvTotalPrice;

        public BillViewHolder(@NonNull View itemView) {
            super(itemView);
            // Ánh xạ View
            imgThumb = itemView.findViewById(R.id.imgProduct);
            tvProductName = itemView.findViewById(R.id.tvProductName);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
            tvTotalPrice = itemView.findViewById(R.id.tvTotalPrice);
        }
    }
}
