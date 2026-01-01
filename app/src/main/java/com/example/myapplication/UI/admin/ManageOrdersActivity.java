package com.example.myapplication.UI.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myapplication.R;
import com.example.myapplication.adapter.AdminOrderAdapter;
import com.example.myapplication.databinding.ActivityManageOrdersBinding;
import com.example.myapplication.model.Order;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ManageOrdersActivity extends AppCompatActivity implements AdminOrderAdapter.OnOrderActionListener {

    private ActivityManageOrdersBinding binding;
    private AdminOrderAdapter adapter;
    private List<Order> allOrders; // Danh sách gốc
    private List<Order> filteredOrders; // Danh sách hiển thị sau khi lọc
    private DatabaseReference ordersRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManageOrdersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Setup Toolbar (consistent)
        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setTitle("Quản Lý Đơn Hàng");
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        // Setup Firebase
        ordersRef = FirebaseDatabase.getInstance().getReference("orders");
        allOrders = new ArrayList<>();
        filteredOrders = new ArrayList<>();

        // Setup RecyclerView
        adapter = new AdminOrderAdapter(this, filteredOrders, this);
        binding.rvOrders.setLayoutManager(new LinearLayoutManager(this));
        binding.rvOrders.setAdapter(adapter);

        // Setup Tabs
        setupTabs();

        // Load Data
        loadOrders();
    }

    private void setupTabs() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Chờ xác nhận"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Đang pha chế"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Lịch sử"));

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                filterOrders(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                filterOrders(tab.getPosition());
            }
        });
    }

    private void loadOrders() {
        binding.progressBar.setVisibility(View.VISIBLE);
        
        ordersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allOrders.clear();
                
                // Cấu trúc Firebase: orders -> userId -> orderId -> OrderObject
                for (DataSnapshot userOrdersSnapshot : snapshot.getChildren()) {
                    for (DataSnapshot orderSnapshot : userOrdersSnapshot.getChildren()) {
                        try {
                            if (orderSnapshot == null) continue;
                            Object raw = orderSnapshot.getValue();
                            if (raw instanceof String || raw instanceof Number || raw instanceof Boolean) {
                                continue;
                            }
                            if (!orderSnapshot.hasChildren()) {
                                continue;
                            }

                            Order order = orderSnapshot.getValue(Order.class);
                            if (order != null) {
                                if (order.getOrderId() == null || order.getOrderId().isEmpty()) {
                                    order.setOrderId(orderSnapshot.getKey());
                                }
                                allOrders.add(order);
                            }
                        } catch (Exception e) {
                            // Ignore error
                        }
                    }
                }
                
                // Sort by date (newest first) with timestamp fallback
                Collections.sort(allOrders, (o1, o2) -> {
                    long t1 = o1.getOrderDate() > 0 ? o1.getOrderDate() : o1.getTimestamp();
                    long t2 = o2.getOrderDate() > 0 ? o2.getOrderDate() : o2.getTimestamp();
                    return Long.compare(t2, t1);
                });
                
                // Filter based on current selected tab
                filterOrders(binding.tabLayout.getSelectedTabPosition());
                
                binding.progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(ManageOrdersActivity.this, "Lỗi: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void filterOrders(int tabPosition) {
        filteredOrders.clear();
        
        for (Order order : allOrders) {
            String status = order.getStatus();
            if (status == null) continue;

            if (tabPosition == 0) { // Chờ xác nhận
                if (status.equals("Pending")) {
                    filteredOrders.add(order);
                }
            } else if (tabPosition == 1) { // Đang pha chế (Confirmed)
                // Có thể bao gồm cả "Processing" nếu flow của bạn có
                if (status.equals("Confirmed") || status.equals("Processing")) {
                    filteredOrders.add(order);
                }
            } else if (tabPosition == 2) { // Lịch sử (Completed/Cancelled)
                if (status.equals("Completed") || status.equals("Cancelled")) {
                    filteredOrders.add(order);
                }
            }
        }

        adapter.updateList(filteredOrders);
        
        if (filteredOrders.isEmpty()) {
            binding.tvEmpty.setVisibility(View.VISIBLE);
            binding.rvOrders.setVisibility(View.GONE);
        } else {
            binding.tvEmpty.setVisibility(View.GONE);
            binding.rvOrders.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onClick(Order order) {
        // Mở màn hình chi tiết (giả sử có AdminOrderDetailActivity)
        Intent intent = new Intent(this, AdminOrderDetailActivity.class);
        intent.putExtra("ORDER_ID", order.getOrderId());
        intent.putExtra("USER_ID", order.getUserId());
        startActivity(intent);
    }

    @Override
    public void onUpdateStatus(Order order) {
        // Logic cập nhật trạng thái
        // Đơn giản hóa: Chuyển sang trạng thái tiếp theo
        String nextStatus = "";
        String currentStatus = order.getStatus();
        
        if ("Pending".equals(currentStatus)) {
            nextStatus = "Confirmed";
        } else if ("Confirmed".equals(currentStatus)) {
            nextStatus = "Completed"; // Hoặc Processing -> Completed
        } else {
            Toast.makeText(this, "Không thể cập nhật đơn hàng này", Toast.LENGTH_SHORT).show();
            return;
        }
        
        updateOrderStatus(order, nextStatus);
    }
    
    private void updateOrderStatus(Order order, String newStatus) {
        if (order.getUserId() == null || order.getOrderId() == null) return;

        ordersRef.child(order.getUserId())
                .child(order.getOrderId())
                .child("status")
                .setValue(newStatus)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Đã cập nhật trạng thái: " + newStatus, Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Lỗi cập nhật", Toast.LENGTH_SHORT).show());
    }
}
