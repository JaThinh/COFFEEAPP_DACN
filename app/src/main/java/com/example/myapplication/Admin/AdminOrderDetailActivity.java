package com.example.myapplication.Admin;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myapplication.R;
import com.example.myapplication.adapter.AdminOrderDetailItemAdapter;
import com.example.myapplication.databinding.ActivityAdminOrderDetailBinding;
import com.example.myapplication.model.Order;
import com.example.myapplication.model.CartItem;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

public class AdminOrderDetailActivity extends AppCompatActivity {

    private ActivityAdminOrderDetailBinding binding;
    private Order order;
    private AdminOrderDetailItemAdapter itemAdapter;
    private DatabaseReference ordersRef;
    private boolean isAdmin = false;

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
        // Chỉ giữ 3 trạng thái chuẩn
        List<String> statusOptions = new ArrayList<>(Arrays.asList("Đang xử lý", "Hoàn thành", "Đã hủy"));
        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, statusOptions);
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerStatus.setAdapter(statusAdapter);

        // Chuẩn hóa trạng thái từ backend - Xóa hoàn toàn "Đang giao"
        String normalizedStatus = order.getStatus();
        if (normalizedStatus != null) {
            if (normalizedStatus.equalsIgnoreCase("Processing") || 
                normalizedStatus.equalsIgnoreCase("Đang giao") ||
                normalizedStatus.equals("Đang giao")) {
                normalizedStatus = "Đang xử lý";
            } else if (normalizedStatus.equalsIgnoreCase("Confirmed")) {
                // Gộp "Đã xác nhận" vào "Đang xử lý"
                normalizedStatus = "Đang xử lý";
            } else if (normalizedStatus.equalsIgnoreCase("Completed") || 
                       normalizedStatus.equalsIgnoreCase("Hoàn thành")) {
                normalizedStatus = "Hoàn thành";
            } else if (normalizedStatus.equalsIgnoreCase("Cancelled") || 
                       normalizedStatus.equalsIgnoreCase("Đã hủy")) {
                normalizedStatus = "Đã hủy";
            }
            order.setStatus(normalizedStatus);
        }

        int currentStatusPosition = statusAdapter.getPosition(normalizedStatus);
        if (currentStatusPosition >= 0) {
            binding.spinnerStatus.setSelection(currentStatusPosition);
        }

        binding.rvOrderItems.setLayoutManager(new LinearLayoutManager(this));
        itemAdapter = new AdminOrderDetailItemAdapter(order.getCartItems() != null ? order.getCartItems() : new ArrayList<>());
        binding.rvOrderItems.setAdapter(itemAdapter);
    }

    private void populateOrderDetails() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM, HH:mm", new Locale("vi", "VN"));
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
            updateOrderStatus(newStatus);
        });
    }

    private void updateOrderStatus(String newStatus) {
        // Lấy thông tin khách hàng từ EditText
        String customerName = binding.etCustomerName.getText().toString().trim();
        String customerPhone = binding.etCustomerPhone.getText().toString().trim();
        String customerAddress = binding.etCustomerAddress.getText().toString().trim();

        // Validate
        if (customerName.isEmpty()) {
            binding.etCustomerName.setError("Vui lòng nhập tên khách hàng");
            binding.etCustomerName.requestFocus();
            return;
        }
        if (customerPhone.isEmpty()) {
            binding.etCustomerPhone.setError("Vui lòng nhập số điện thoại");
            binding.etCustomerPhone.requestFocus();
            return;
        }
        if (customerAddress.isEmpty()) {
            binding.etCustomerAddress.setError("Vui lòng nhập địa chỉ");
            binding.etCustomerAddress.requestFocus();
            return;
        }

        setLoading(true);

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("customerName", customerName);
        updates.put("phoneNumber", customerPhone);
        updates.put("shippingAddress", customerAddress);

        ordersRef.updateChildren(updates)
                .addOnCompleteListener(task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(AdminOrderDetailActivity.this, "✅ Đã lưu thay đổi thành công!", Toast.LENGTH_SHORT).show();

                        // Cập nhật object order
                        order.setStatus(newStatus);
                        order.setCustomerName(customerName);
                        order.setPhoneNumber(customerPhone);
                        order.setShippingAddress(customerAddress);

                        finish();
                    } else {
                        Toast.makeText(AdminOrderDetailActivity.this, "❌ Cập nhật thất bại: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setLoading(boolean isLoading) {
        binding.progressBarDetail.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnUpdateStatus.setEnabled(!isLoading);
    }
}
