package com.example.myapplication.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.CartItem;
import com.example.myapplication.model.Order;
import com.example.myapplication.UI.admin.AdminOrderDetailActivity;
import com.google.android.material.button.MaterialButton;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminOrderAdapter extends RecyclerView.Adapter<AdminOrderAdapter.OrderViewHolder> {

    private Context context;
    private List<Order> orderList;
    private OnOrderActionListener listener;
    
    // Cache formatters to improve performance
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm", new Locale("vi", "VN"));
    private static final SimpleDateFormat DATE_TIME_FORMAT = new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("vi", "VN"));

    public interface OnOrderActionListener {
        void onClick(Order order);
        void onUpdateStatus(Order order);
    }

    public AdminOrderAdapter(Context context, List<Order> orderList, OnOrderActionListener listener) {
        this.context = context;
        this.orderList = orderList;
        this.listener = listener;
    }

    // Added method as requested (alias for updateList or replacing it)
    public void setOrderList(List<Order> list) {
        this.orderList = new ArrayList<>(list);
        notifyDataSetChanged();
    }
    
    // Kept updateList for compatibility if needed, or just use setOrderList
    public void updateList(List<Order> newList) {
        setOrderList(newList);
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_admin_order, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order order = orderList.get(position);
        if (order == null) return;

        // 1. Bind Customer Name (Main Title)
        holder.tvCustomerName.setText(order.getCustomerName() != null ? order.getCustomerName() : "Không rõ");

        // 2. Bind Order ID and Date (Secondary Info)
        String orderIdDisplay = order.getOrderId();
        if (orderIdDisplay != null && orderIdDisplay.length() > 8) {
            orderIdDisplay = orderIdDisplay.substring(0, 8).toUpperCase();
        }
        holder.tvOrderId.setText("#" + orderIdDisplay);

        long displayTime = order.getOrderDate() > 0 ? order.getOrderDate() : order.getTimestamp();
        holder.tvOrderDate.setText(getRelativeTimeOrDate(displayTime));

        // 3. Bind Price (Prominent)
        double displayTotal = order.getTotalAmount() > 0 ? order.getTotalAmount() : order.getTotalPrice();
        String priceText = CURRENCY_FORMAT.format(displayTotal).replace("₫", "₫").trim();
        holder.tvTotalPrice.setText(priceText);

        // 4. Bind Status Badge and Status Bar
        String status = order.getStatus();
        holder.tvStatus.setText(getStatusText(status));
        holder.tvStatus.setBackgroundResource(getStatusBackground(status));
        
        // Update status bar color to match badge
        if (holder.statusBar != null) {
            holder.statusBar.setBackgroundResource(getStatusBackground(status));
        }

        // 5. Bind Contact Info
        holder.tvCustomerPhone.setText(order.getPhoneNumber() != null ? order.getPhoneNumber() : "N/A");
        holder.tvCustomerAddress.setText(order.getShippingAddress() != null ? order.getShippingAddress() : "N/A");

        // 6. Bind Items (if available)
        if (holder.tvOrderItems != null) {
            String items = buildItemsDescription(order.getCartItems());
            holder.tvOrderItems.setText(items);
        }

        // 6.1 Bind item count
        if (holder.tvItemCount != null) {
            int count = order.getCartItems() != null ? order.getCartItems().size() : 0;
            holder.tvItemCount.setText(String.valueOf(count));
        }

        // 6.2 Skip thumbnails per request: hide image view
        if (holder.ivThumbnail != null) {
            holder.ivThumbnail.setVisibility(View.GONE);
        }

        // 7. Handle Button Visibility Based on Status
        if ("Completed".equals(status) || "Cancelled".equals(status) || "Đã hủy".equals(status) || "Hoàn thành".equals(status)) {
            // Show "XEM CHI TIẾT" button for completed/cancelled orders
            holder.btnConfirm.setVisibility(View.GONE);
            holder.btnReorder.setVisibility(View.VISIBLE);
            holder.btnReorder.setText("XEM CHI TIẾT");
            holder.btnReorder.setOnClickListener(v -> {
                Intent intent = new Intent(context, AdminOrderDetailActivity.class);
                intent.putExtra("order", order);
                intent.putExtra("isAdmin", true);
                context.startActivity(intent);
            });
        } else {
            // Show "CẬP NHẬT TRẠNG THÁI" button - open detail screen directly
            holder.btnConfirm.setVisibility(View.VISIBLE);
            holder.btnReorder.setVisibility(View.GONE);
            holder.btnConfirm.setOnClickListener(v -> {
                Intent intent = new Intent(context, AdminOrderDetailActivity.class);
                intent.putExtra("order", order);
                intent.putExtra("isAdmin", true);
                context.startActivity(intent);
            });
        }

        // 8. Make entire card clickable to view details
        holder.cardView.setOnClickListener(v -> {
            Intent intent = new Intent(context, AdminOrderDetailActivity.class);
            intent.putExtra("order", order);
            intent.putExtra("isAdmin", true);
            context.startActivity(intent);
        });
    }

    private String getStatusText(String status) {
        if (status == null) return "Không rõ";
        String s = status.trim();
        switch (s.toLowerCase(new Locale("vi", "VN"))) {
            case "pending":
            case "chờ xác nhận":
            case "chờ xử lý":
                return "Đang xử lý";
            case "confirmed":
            case "đã xác nhận":
            case "processing":
            case "đang xử lý":
                return "Đang xử lý";
            case "completed":
            case "hoàn thành":
                return "Hoàn thành";
            case "cancelled":
            case "đã hủy":
                return "Đã hủy";
            default:
                return s;
        }
    }

    private int getStatusBackground(String status) {
        if (status == null) return R.drawable.bg_status_pending;
        String s = status.trim().toLowerCase(new Locale("vi", "VN"));
        switch (s) {
            case "pending":
            case "chờ xác nhận":
            case "chờ xử lý":
            case "đang xử lý":
            case "confirmed":
            case "đã xác nhận":
            case "processing":
                // Gộp tất cả về nền "Đang xử lý"
                return R.drawable.bg_status_processing;
            case "completed":
            case "hoàn thành":
                return R.drawable.bg_status_completed;
            case "cancelled":
            case "đã hủy":
                return R.drawable.bg_status_cancelled;
            default:
                return R.drawable.bg_status_pending;
        }
    }

    private String getRelativeTimeOrDate(long timeMillis) {
        if (timeMillis <= 0) return "";
        long now = System.currentTimeMillis();
        long diff = now - timeMillis;

        long minute = 60_000L;
        long hour = 60 * minute;
        long day = 24 * hour;

        if (diff < minute) return "Vừa xong";
        if (diff < hour) {
            long m = diff / minute;
            return m + " phút trước";
        }
        if (diff < day) {
            long h = diff / hour;
            return h + " giờ trước";
        }
        if (diff < 2 * day) {
            return "Hôm qua " + TIME_FORMAT.format(new Date(timeMillis));
        }
        return DATE_TIME_FORMAT.format(new Date(timeMillis));
    }

    private String buildItemsDescription(List<CartItem> items) {
        if (items == null || items.isEmpty()) return "Chưa có thông tin";
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(items.size(), 3);
        for (int i = 0; i < limit; i++) {
            CartItem ci = items.get(i);
            String name = ci.getProductName();
            if (name == null || name.isEmpty()) name = ci.getName();
            int qty = ci.getQuantity();
            sb.append("• ").append(qty).append("x ").append(name);
            if (i < limit - 1) sb.append("\n");
        }
        if (items.size() > limit) sb.append("\n…");
        return sb.toString();
    }

    @Override
    public int getItemCount() {
        return orderList != null ? orderList.size() : 0;
    }

    public static class OrderViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        View statusBar;
        ImageView ivThumbnail;
        TextView tvCustomerName, tvOrderId, tvOrderDate, tvTotalPrice, tvStatus;
        TextView tvCustomerPhone, tvCustomerAddress, tvOrderItems, tvItemCount;
        MaterialButton btnConfirm, btnReorder;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.item_order_card);
            statusBar = itemView.findViewById(R.id.status_bar);
            ivThumbnail = itemView.findViewById(R.id.iv_thumbnail);
            tvCustomerName = itemView.findViewById(R.id.tv_customer_name);
            tvOrderId = itemView.findViewById(R.id.tv_order_id);
            tvOrderDate = itemView.findViewById(R.id.tv_order_date);
            tvTotalPrice = itemView.findViewById(R.id.tv_order_total);
            tvStatus = itemView.findViewById(R.id.tv_order_status);
            tvCustomerPhone = itemView.findViewById(R.id.tv_customer_phone);
            tvCustomerAddress = itemView.findViewById(R.id.tv_customer_address);
            tvOrderItems = itemView.findViewById(R.id.tv_order_items);
            tvItemCount = itemView.findViewById(R.id.item_count);
            btnConfirm = itemView.findViewById(R.id.btn_confirm);
            btnReorder = itemView.findViewById(R.id.btn_reorder);
        }
    }
}
