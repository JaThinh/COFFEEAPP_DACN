package com.example.myapplication.UI.admin;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.adapter.AdminOrderAdapter;
import com.example.myapplication.model.CartItem;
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

public class AdminOrderActivity extends AppCompatActivity implements AdminOrderAdapter.OnOrderActionListener {

    private RecyclerView rcvOrders;
    private TabLayout tabLayout;
    private AdminOrderAdapter adapter;
    private List<Order> allOrders = new ArrayList<>();
    private List<Order> filteredOrders = new ArrayList<>();
    private DatabaseReference mDatabase;
    private ConstraintLayout headerContainer;
    private int lastVisibleItemPosition = 0;
    private int currentTabIndex = 0;
    private String currentQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_orders);

        ImageButton btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        headerContainer = findViewById(R.id.header_container);
        tabLayout = findViewById(R.id.tabLayout);
        // Thêm tab "Tất cả" + các tab trạng thái
        tabLayout.addTab(tabLayout.newTab().setText("Tất cả"));
        tabLayout.addTab(tabLayout.newTab().setText("Chờ"));
        tabLayout.addTab(tabLayout.newTab().setText("Đang"));
        tabLayout.addTab(tabLayout.newTab().setText("Hoàn"));
        tabLayout.addTab(tabLayout.newTab().setText("Hủy"));

        rcvOrders = findViewById(R.id.rcvOrders);
        rcvOrders.setLayoutManager(new LinearLayoutManager(this));

        adapter = new AdminOrderAdapter(this, filteredOrders, this);
        rcvOrders.setAdapter(adapter);

        mDatabase = FirebaseDatabase.getInstance().getReference("orders");
        loadOrders();

        // Add scroll listener to hide/show header on scroll
        rcvOrders.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                if (dy > 0) {
                    // Scrolling down - hide header and tabs
                    animateHeaderVisibility(false);
                } else if (dy < 0) {
                    // Scrolling up - show header and tabs
                    animateHeaderVisibility(true);
                }

                LinearLayoutManager layoutManager = (LinearLayoutManager) recyclerView.getLayoutManager();
                if (layoutManager != null) {
                    lastVisibleItemPosition = layoutManager.findFirstVisibleItemPosition();
                }
            }
        });

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTabIndex = tab.getPosition();
                filterOrders(currentTabIndex, currentQuery);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void loadOrders() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allOrders.clear();
                int totalOrders = 0;
                int successOrders = 0;

                for (DataSnapshot data : snapshot.getChildren()) {
                    if (!data.hasChildren()) continue;
                    totalOrders++;

                    Order order = tryParseOrder(data);
                    if (order != null) {
                        order.setOrderId(data.getKey());
                        allOrders.add(order);
                        successOrders++;
                    }
                }

                int failedOrders = totalOrders - successOrders;
                if (failedOrders > 0) {
                    Log.w("AdminOrders", String.format("Đã tải: %d/%d đơn hàng thành công (%d lỗi)",
                            successOrders, totalOrders, failedOrders));
                }

                Collections.reverse(allOrders);
                currentTabIndex = tabLayout.getSelectedTabPosition();
                filterOrders(currentTabIndex, currentQuery);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("AdminOrders", "Firebase error: " + error.getMessage());
                Toast.makeText(AdminOrderActivity.this,
                        "Lỗi tải dữ liệu: " + error.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private Order tryParseOrder(DataSnapshot snapshot) {
        try {
            Order order = parseOrderManual(snapshot);
            if (order != null) return order;
        } catch (Exception e) {
            // Silent fail
        }
        
        // Fallback parsing strategy
        try {
            Order order = new Order();
            order.setOrderId(snapshot.getKey());
            order.setUserId(safeGetString(snapshot, "userId"));
            order.setCustomerName(safeGetString(snapshot, "customerName"));
            order.setPhoneNumber(safeGetString(snapshot, "phoneNumber"));
            order.setShippingAddress(safeGetString(snapshot, "shippingAddress"));
            order.setPaymentMethod(safeGetString(snapshot, "paymentMethod"));
            order.setStatus(safeGetString(snapshot, "status"));
            order.setFormattedDate(safeGetString(snapshot, "formattedDate"));

            order.setTotalAmount(safeGetDouble(snapshot, "totalAmount", "totalPrice"));
            order.setTotalPrice(safeGetDouble(snapshot, "totalPrice", "totalAmount"));
            order.setShippingFee(safeGetDouble(snapshot, "shippingFee"));
            order.setOrderDate(safeGetLong(snapshot, "orderDate", "timestamp"));
            order.setTimestamp(safeGetLong(snapshot, "timestamp", "orderDate"));

            order.setCartItems(parseCartItems(snapshot));
            return order;
        } catch (Exception e) {
            return null;
        }
    }

    private Order parseOrderManual(DataSnapshot snapshot) {
        try {
            Order order = new Order();
            order.setOrderId(snapshot.getKey());
            order.setUserId(safeGetString(snapshot, "userId"));
            order.setCustomerName(safeGetString(snapshot, "customerName"));
            order.setPhoneNumber(safeGetString(snapshot, "phoneNumber"));
            order.setShippingAddress(safeGetString(snapshot, "shippingAddress"));
            order.setPaymentMethod(safeGetString(snapshot, "paymentMethod"));
            order.setStatus(safeGetString(snapshot, "status"));
            order.setFormattedDate(safeGetString(snapshot, "formattedDate"));

            order.setTotalAmount(safeGetDouble(snapshot, "totalAmount", "totalPrice"));
            order.setTotalPrice(safeGetDouble(snapshot, "totalPrice", "totalAmount"));
            order.setShippingFee(safeGetDouble(snapshot, "shippingFee"));
            order.setOrderDate(safeGetLong(snapshot, "orderDate", "timestamp"));
            order.setTimestamp(safeGetLong(snapshot, "timestamp", "orderDate"));

            order.setCartItems(parseCartItems(snapshot));
            return order;
        } catch (Exception e) {
            return null;
        }
    }

    // Các hàm safeGet... và parseCartItems giữ nguyên như cũ
    private String safeGetString(DataSnapshot snapshot, String... keys) {
        for (String key : keys) {
            if (!snapshot.hasChild(key)) continue;
            try {
                Object value = snapshot.child(key).getValue();
                if (value != null) return String.valueOf(value);
            } catch (Exception e) {}
        }
        return null;
    }

    private double safeGetDouble(DataSnapshot snapshot, String... keys) {
        for (String key : keys) {
            if (!snapshot.hasChild(key)) continue;
            try {
                Object value = snapshot.child(key).getValue();
                if (value instanceof Number) return ((Number) value).doubleValue();
                if (value != null) return Double.parseDouble(String.valueOf(value));
            } catch (Exception e) {}
        }
        return 0.0;
    }

    private long safeGetLong(DataSnapshot snapshot, String... keys) {
        for (String key : keys) {
            if (!snapshot.hasChild(key)) continue;
            try {
                Object value = snapshot.child(key).getValue();
                if (value instanceof Number) return ((Number) value).longValue();
                if (value != null) return Long.parseLong(String.valueOf(value));
            } catch (Exception e) {}
        }
        return 0L;
    }

    private List<CartItem> parseCartItems(DataSnapshot snapshot) {
        List<CartItem> items = new ArrayList<>();
        if (!snapshot.hasChild("cartItems")) return items;
        try {
            for (DataSnapshot itemSnapshot : snapshot.child("cartItems").getChildren()) {
                try {
                    CartItem item = parseCartItemSafe(itemSnapshot);
                    if (item != null) items.add(item);
                } catch (Exception e) {}
            }
        } catch (Exception e) {}
        return items;
    }

    private CartItem parseCartItemSafe(DataSnapshot snapshot) {
        try {
            CartItem item = new CartItem();
            item.setProductId(safeGetString(snapshot, "productId", "id"));
            item.setProductName(safeGetString(snapshot, "productName", "name"));
            item.setProductImage(safeGetString(snapshot, "productImage", "imageUrl", "productImageUrl"));
            item.setQuantity((int) safeGetLong(snapshot, "quantity"));
            item.setPrice(safeGetDouble(snapshot, "price", "productPrice", "unitPrice"));
            return item;
        } catch (Exception e) {
            return null;
        }
    }

    private void animateHeaderVisibility(boolean isVisible) {
        if (headerContainer == null || tabLayout == null) return;
        if (isVisible) {
            headerContainer.animate().translationY(0).alpha(1f).setDuration(300).start();
            tabLayout.animate().translationY(0).alpha(1f).setDuration(300).start();
        } else {
            headerContainer.animate().translationY(-headerContainer.getHeight()).alpha(0.3f).setDuration(300).start();
            tabLayout.animate().translationY(-tabLayout.getHeight()).alpha(0.3f).setDuration(300).start();
        }
    }

    // ================== CÁC PHẦN ĐÃ SỬA ==================

    /**
     * Đã sửa logic lọc để bao gồm tìm kiếm
     */
    private void filterOrders(int tabIndex, String query) {
        filteredOrders.clear();
        String targetStatus = null;
        switch (tabIndex) {
            case 0: targetStatus = null; break; // Tất cả
            case 1: targetStatus = "Pending"; break; // Chờ
            case 2: targetStatus = "Confirmed"; break; // Đang
            case 3: targetStatus = "Completed"; break; // Hoàn
            case 4: targetStatus = "Cancelled"; break; // Hủy
        }

        // Chuẩn hóa chuỗi tìm kiếm
        String lowerQuery = (query != null) ? query.toLowerCase().trim() : "";

        for (Order order : allOrders) {
            // 1. Kiểm tra trạng thái
            boolean statusOk = targetStatus == null || (order.getStatus() != null && order.getStatus().equalsIgnoreCase(targetStatus));
            
            // 2. Kiểm tra từ khóa tìm kiếm (Sửa mới)
            boolean queryOk = lowerQuery.isEmpty() ||
                    (order.getCustomerName() != null && order.getCustomerName().toLowerCase().contains(lowerQuery)) ||
                    (order.getOrderId() != null && order.getOrderId().toLowerCase().contains(lowerQuery)) ||
                    (order.getPhoneNumber() != null && order.getPhoneNumber().contains(lowerQuery));

            if (statusOk && queryOk) {
                filteredOrders.add(order);
            }
        }
        adapter.setOrderList(filteredOrders);
    }

    /**
     * Sửa: Click vào item -> Chuyển sang màn hình chi tiết
     */
    @Override
    public void onClick(Order order) {
        // Chuyển sang màn hình AdminOrderDetailActivity
        Intent intent = new Intent(this, AdminOrderDetailActivity.class);
        Bundle bundle = new Bundle();
        bundle.putSerializable("order", order); 
        bundle.putBoolean("isAdmin", true); // Bổ sung cờ isAdmin
        intent.putExtras(bundle);
        startActivity(intent);
    }

    /**
     * Giữ nguyên: Click vào nút cập nhật -> Hiện dialog nhanh
     */
    @Override
    public void onUpdateStatus(Order order) {
        showStatusDialog(order);
    }

    private void updateOrderStatus(Order order, String newStatus) {
        mDatabase.child(order.getOrderId()).child("status").setValue(newStatus)
            .addOnSuccessListener(aVoid -> {
                Toast.makeText(this, "Cập nhật trạng thái thành công!", Toast.LENGTH_SHORT).show();
                // Không cần setStatus thủ công vì Realtime Database sẽ trigger onDataChange
            })
            .addOnFailureListener(e -> {
                Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("AdminOrders", "Update status error: " + e.getMessage());
            });
    }

    private void showStatusDialog(Order order) {
        String currentStatus = order.getStatus();
        String[] statusOptions;
        
        if ("Pending".equals(currentStatus)) {
            statusOptions = new String[]{"Xác nhận đơn", "Hủy đơn"};
        } else if ("Confirmed".equals(currentStatus)) {
            statusOptions = new String[]{"Hoàn thành", "Hủy đơn"};
        } else if ("Completed".equals(currentStatus)) {
            Toast.makeText(this, "Đơn hàng đã hoàn thành!", Toast.LENGTH_SHORT).show();
            return;
        } else if ("Cancelled".equals(currentStatus)) {
            Toast.makeText(this, "Đơn hàng đã bị hủy!", Toast.LENGTH_SHORT).show();
            return;
        } else {
            statusOptions = new String[]{"Xem chi tiết"}; // Fallback
        }
        
        new AlertDialog.Builder(this)
            .setTitle("Cập nhật trạng thái")
            .setMessage("Trạng thái hiện tại: " + getStatusText(currentStatus))
            .setItems(statusOptions, (dialog, which) -> {
                String newStatus = null;
                if ("Pending".equals(currentStatus)) {
                    newStatus = which == 0 ? "Confirmed" : "Cancelled";
                } else if ("Confirmed".equals(currentStatus)) {
                    newStatus = which == 0 ? "Completed" : "Cancelled";
                }
                
                if (newStatus != null) {
                    updateOrderStatus(order, newStatus);
                } else {
                    // Trường hợp Fallback: mở chi tiết
                    onClick(order);
                }
            })
            .setNegativeButton("Đóng", null)
            .show();
    }

    private String getStatusText(String status) {
        if (status == null) return "Không xác định";
        switch (status) {
            case "Pending": return "Chờ xác nhận";
            case "Confirmed": return "Đang xử lý";
            case "Completed": return "Hoàn thành";
            case "Cancelled": return "Đã hủy";
            default: return status;
        }
    }
}