package com.example.myapplication.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.myapplication.R;
import com.example.myapplication.model.CartItem;
import com.example.myapplication.model.Order;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class OrderHistoryAdapter extends RecyclerView.Adapter<OrderHistoryAdapter.OrderViewHolder> {

    private final Context context;
    private List<Order> orderList;
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Order order);
        void onCancelOrder(Order order);
        void onReorder(Order order);
        void onConfirmCompleted(Order order);
    }

    public OrderHistoryAdapter(Context context, List<Order> orderList, OnItemClickListener listener) {
        this.context = context;
        this.orderList = orderList;
        this.listener = listener;
    }

    public void updateList(List<Order> newList) {
        this.orderList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_order, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order order = orderList.get(position);
        holder.bind(order, listener, context);
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderId, tvOrderDate, tvOrderTotal, tvOrderStatus;
        ImageView ivProductThumbnail;
        Button btnCancel, btnReorder, btnConfirmCompleted;

        OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvOrderDate = itemView.findViewById(R.id.tvOrderDate);
            tvOrderTotal = itemView.findViewById(R.id.tvOrderTotal);
            tvOrderStatus = itemView.findViewById(R.id.tvOrderStatus);
            ivProductThumbnail = itemView.findViewById(R.id.ivProductThumbnail);
            btnCancel = itemView.findViewById(R.id.btnCancel);
            btnReorder = itemView.findViewById(R.id.btnReorder);
            btnConfirmCompleted = itemView.findViewById(R.id.btnConfirmCompleted);
        }

        public void bind(final Order order, final OnItemClickListener listener, final Context context) {
            if (order == null) return;

            // SỬA LỖI: Hiển thị mã đơn hàng với định dạng #1001
            tvOrderId.setText("Mã đơn: #" + order.getOrderId());

            tvOrderDate.setText(order.getFormattedDate());

            NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            tvOrderTotal.setText(formatter.format(order.getTotalAmount()));

            // ... (phần code xử lý status và ảnh giữ nguyên)

            itemView.setOnClickListener(v -> listener.onItemClick(order));
            btnCancel.setOnClickListener(v -> listener.onCancelOrder(order));
            btnReorder.setOnClickListener(v -> listener.onReorder(order));
            btnConfirmCompleted.setOnClickListener(v -> listener.onConfirmCompleted(order));
        }
    }
}
