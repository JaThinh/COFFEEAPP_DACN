package com.example.myapplication.UI.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myapplication.adapter.AdminOrderDetailItemAdapter;
import com.example.myapplication.databinding.ActivityAdminOrderDetailBinding;
import com.example.myapplication.model.Order;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class AdminOrderDetailActivity extends AppCompatActivity {

    private ActivityAdminOrderDetailBinding binding;
    private Order order;
    private AdminOrderDetailItemAdapter itemAdapter;
    private DatabaseReference ordersRef;
    private boolean isAdmin = false;

    // Các hằng số trạng thái chuẩn để tránh sai sót chính tả
    private static final String STATUS_PROCESSING = "Đang xử lý";
    private static final String STATUS_COMPLETED = "Hoàn thành";
    private static final String STATUS_CANCELLED = "Đã hủy";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminOrderDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        order = (Order) getIntent().getSerializableExtra("order");
        isAdmin = getIntent().getBooleanExtra("isAdmin", false);

        if (order == null || order.getOrderId() == null) {
            Toast.makeText(this, "Không thể tải thông tin đơn hàng.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Đường dẫn orders/userId/orderId trong Firebase
        ordersRef = FirebaseDatabase.getInstance().getReference("orders").child(order.getUserId()).child(order.getOrderId());

        setupUI();
        populateOrderDetails();
        setupListeners();
        updateUiForRole();
    }

    private void updateUiForRole() {
        if (isAdmin) {
            binding.adminPanel.setVisibility(View.VISIBLE);
        } else {
            binding.adminPanel.setVisibility(View.GONE);
        }
    }

    private void setupUI() {
        // Chỉ giữ 3 trạng thái: Đang xử lý, Hoàn thành, Đã hủy
        List<String> statusOptions = new ArrayList<>(Arrays.asList(STATUS_PROCESSING, STATUS_COMPLETED, STATUS_CANCELLED));
        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, statusOptions);
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerStatus.setAdapter(statusAdapter);

        // Hiển thị trạng thái hiện tại trên Spinner
        String currentStatus = order.getStatus();
        int currentStatusPosition = statusAdapter.getPosition(currentStatus);
        if (currentStatusPosition >= 0) {
            binding.spinnerStatus.setSelection(currentStatusPosition);
        }

        // Nếu đơn hàng đã kết thúc (Hoàn thành/Hủy), vô hiệu hóa việc chỉnh sửa để tránh lỗi dữ liệu
        if (STATUS_COMPLETED.equals(currentStatus) || STATUS_CANCELLED.equals(currentStatus)) {
            binding.btnUpdateStatus.setEnabled(false);
            binding.btnUpdateStatus.setAlpha(0.5f);
            binding.spinnerStatus.setEnabled(false);
        }

        binding.rvOrderItems.setLayoutManager(new LinearLayoutManager(this));
        itemAdapter = new AdminOrderDetailItemAdapter(order.getCartItems() != null ? order.getCartItems() : new ArrayList<>());
        binding.rvOrderItems.setAdapter(itemAdapter);
    }

    private void populateOrderDetails() {
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));

        binding.tvOrderId.setText("#" + order.getOrderId().substring(0, Math.min(6, order.getOrderId().length())).toUpperCase());
        binding.tvOrderDate.setText(order.getFormattedDate());
        binding.etCustomerName.setText(order.getCustomerName());
        binding.etCustomerPhone.setText(order.getPhoneNumber());
        binding.etCustomerAddress.setText(order.getShippingAddress());
        binding.tvOrderTotal.setText(currencyFormat.format(order.getTotalAmount()));
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnUpdateStatus.setOnClickListener(v -> {
            String newStatus = binding.spinnerStatus.getSelectedItem().toString();
            
            // Kiểm tra nếu admin chọn trạng thái giống hệt hiện tại thì không cần update
            if (newStatus.equals(order.getStatus())) {
                Toast.makeText(this, "Trạng thái không thay đổi.", Toast.LENGTH_SHORT).show();
                return;
            }
            
            updateOrderStatus(newStatus);
        });
    }

    private void updateOrderStatus(String newStatus) {
        setLoading(true);
        ordersRef.child("status").setValue(newStatus)
                .addOnSuccessListener(aVoid -> {
                    setLoading(false);
                    Toast.makeText(AdminOrderDetailActivity.this, "Cập nhật thành công: " + newStatus, Toast.LENGTH_SHORT).show();
                    
                    // Sau khi lưu thành công, đóng màn hình chi tiết để quay về quản lý đơn hàng
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(AdminOrderDetailActivity.this, "Cập nhật thất bại: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void setLoading(boolean isLoading) {
        binding.progressBarDetail.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnUpdateStatus.setEnabled(!isLoading);
    }
}
