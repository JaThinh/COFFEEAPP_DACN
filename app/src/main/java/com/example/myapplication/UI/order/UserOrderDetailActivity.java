package com.example.myapplication.UI.order;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager; // Cần thiết nếu dùng RecyclerView
import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivityUserOrderDetailBinding; // Cần import binding class
import com.example.myapplication.model.Order;
import com.example.myapplication.model.CartItem; // Import CartItem
import com.example.myapplication.adapter.OrderDetailAdapter; // Import OrderDetailAdapter của bạn

import java.text.SimpleDateFormat;
import java.util.Date; // Cần thiết cho Date
import java.util.Locale;
import java.util.List; // Cần thiết nếu dùng List<CartItem>

public class UserOrderDetailActivity extends AppCompatActivity {
    private ActivityUserOrderDetailBinding binding; // Khai báo binding
    private Order order;
    private OrderDetailAdapter adapter; // Giả định OrderDetailAdapter của bạn

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUserOrderDetailBinding.inflate(getLayoutInflater()); // Khởi tạo binding
        setContentView(binding.getRoot());

        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle("Chi tiết đơn hàng");
            }
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        // Khởi tạo RecyclerView (nếu có)
        binding.rvOrderItems.setLayoutManager(new LinearLayoutManager(this));

        // Giả định order được truyền qua Intent
        if (getIntent().hasExtra("order")) {
            order = (Order) getIntent().getSerializableExtra("order"); // Hoặc dùng Parcelable
            displayOrderDetails();
        }
    }

    // Phương thức formatDate để định dạng Date
    private String formatDate(Date date) {
        if (date == null) return "N/A";
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        return sdf.format(date);
    }

    private void displayOrderDetails() {
        if (order != null) {
            // Hiển thị mã đơn hàng
            binding.tvOrderId.setText("#" + order.getOrderId());
            
            // Hiển thị ngày đặt
            if (order.getTimestamp() != 0) {
                binding.tvOrderDate.setText(formatDate(new Date(order.getTimestamp())));
            } else if (order.getOrderDate() != 0) {
                binding.tvOrderDate.setText(formatDate(new Date(order.getOrderDate())));
            }

            // Hiển thị thông tin khách hàng
            if (order.getCustomerName() != null && !order.getCustomerName().isEmpty()) {
                binding.tvCustomerName.setText(order.getCustomerName());
            }
            
            if (order.getPhoneNumber() != null && !order.getPhoneNumber().isEmpty()) {
                binding.tvCustomerPhone.setText(order.getPhoneNumber());
            }
            
            if (order.getShippingAddress() != null && !order.getShippingAddress().isEmpty()) {
                binding.tvCustomerAddress.setText(order.getShippingAddress());
            }

            // Hiển thị tổng tiền
            binding.tvTotalAmount.setText(String.format(Locale.getDefault(), "%,.0f đ", order.getTotalPrice()));
            binding.tvSubtotal.setText(String.format(Locale.getDefault(), "%,.0f đ", order.getTotalPrice()));
            binding.tvShippingFee.setText("0 đ");

            // Hiển thị danh sách sản phẩm
            if (order.getCartItems() != null && !order.getCartItems().isEmpty()) {
                adapter = new OrderDetailAdapter(this, order.getCartItems());
                binding.rvOrderItems.setAdapter(adapter);
            }
        }
    }
}
