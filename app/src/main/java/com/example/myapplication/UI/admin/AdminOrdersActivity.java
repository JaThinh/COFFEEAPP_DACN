package com.example.myapplication.UI.admin;

import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.example.myapplication.R;
import com.example.myapplication.adapter.AdminOrderAdapter;
import com.example.myapplication.model.Order;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class AdminOrdersActivity extends AppCompatActivity implements AdminOrderAdapter.OnOrderActionListener {

    private RecyclerView recyclerViewOrders;
    private AdminOrderAdapter orderAdapter;
    private List<Order> orderList;
    private List<Order> allOrderList; // Danh sách đầy đủ để lọc
    private DatabaseReference ordersRef;
    private ValueEventListener ordersValueEventListener;
    private boolean isFirstLoad = true;
    private View layoutEmptyState;
    private TabLayout tabLayout;
    private String currentStatusFilter = "all"; // all, pending, confirmed, completed, cancelled

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_orders);

        ImageButton btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // FIX: Cập nhật ID để khớp với activity_admin_orders.xml (rcvOrders)
        recyclerViewOrders = findViewById(R.id.rcvOrders);
        recyclerViewOrders.setLayoutManager(new LinearLayoutManager(this));
        // Performance optimizations
        recyclerViewOrders.setHasFixedSize(true);
        recyclerViewOrders.setItemViewCacheSize(20);
        recyclerViewOrders.setDrawingCacheEnabled(true);
        recyclerViewOrders.setDrawingCacheQuality(View.DRAWING_CACHE_QUALITY_HIGH);
        layoutEmptyState = findViewById(R.id.layout_empty); // Ánh xạ layout empty

        orderList = new ArrayList<>();
        allOrderList = new ArrayList<>();
        orderAdapter = new AdminOrderAdapter(this, orderList, this);
        recyclerViewOrders.setAdapter(orderAdapter);

        // Khởi tạo TabLayout
        tabLayout = findViewById(R.id.tabLayout);
        setupTabs();

        // Kết nối Firebase - đảm bảo tên nhánh là "orders" (chữ thường)
        ordersRef = FirebaseDatabase.getInstance().getReference("orders");
        
        // Bắt đầu lắng nghe Real-time
        startListeningForOrders();
    }

    private void startListeningForOrders() {
        ordersValueEventListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Order> newOrderList = new ArrayList<>();
                boolean hasNewPendingOrder = false;

                // Duyệt qua tất cả User ID
                for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                    if (userSnapshot.hasChildren()) {
                         // Trường hợp structure: orders -> userId -> orderId
                         String userIdKey = userSnapshot.getKey();
                         for (DataSnapshot orderSnapshot : userSnapshot.getChildren()) {
                            try {
                                parseAndAddOrder(orderSnapshot, userIdKey, newOrderList, hasNewPendingOrder);
                            } catch (Exception e) {
                                // Fallback nếu structure là orders -> orderId (phẳng)
                                try {
                                    parseAndAddOrder(userSnapshot, null, newOrderList, hasNewPendingOrder);
                                    break; 
                                } catch (Exception ex) {}
                            }
                         }
                    } else {
                         // Trường hợp structure phẳng: orders -> orderId
                         parseAndAddOrder(userSnapshot, null, newOrderList, hasNewPendingOrder);
                    }
                }

                // Sắp xếp đơn mới nhất lên đầu (fallback timestamp nếu orderDate chưa có)
                Collections.sort(newOrderList, (o1, o2) -> {
                    long t1 = o1.getOrderDate() > 0 ? o1.getOrderDate() : o1.getTimestamp();
                    long t2 = o2.getOrderDate() > 0 ? o2.getOrderDate() : o2.getTimestamp();
                    return Long.compare(t2, t1);
                });

                allOrderList.clear();
                allOrderList.addAll(newOrderList);
                
                // Áp dụng bộ lọc trạng thái
                filterOrdersByStatus();
                
                // Xử lý Empty State & Animation
                if (orderList.isEmpty()) {
                    layoutEmptyState.setVisibility(View.VISIBLE);
                    recyclerViewOrders.setVisibility(View.GONE);
                } else {
                    layoutEmptyState.setVisibility(View.GONE);
                    recyclerViewOrders.setVisibility(View.VISIBLE);
                    // Chỉ chạy animation lần đầu load (bỏ qua để tăng hiệu suất)
                }
                
                orderAdapter.notifyDataSetChanged();

                // Nếu có đơn mới (không phải lần load đầu tiên), phát âm thanh
                if (!isFirstLoad && hasNewPendingOrder) {
                    playNotificationSound();
                    Toast.makeText(AdminOrdersActivity.this, "Có đơn hàng mới!", Toast.LENGTH_LONG).show();
                }
                
                isFirstLoad = false;
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AdminOrdersActivity.this, "Lỗi tải đơn hàng: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };

        ordersRef.addValueEventListener(ordersValueEventListener);
    }
    
    private void parseAndAddOrder(DataSnapshot orderSnapshot, String userIdKey, List<Order> newOrderList, boolean hasNewPendingOrder) {
        try {
            if (orderSnapshot == null) return;

            // Skip leaf values (e.g., legacy strings/numbers stored directly under orders)
            Object raw = orderSnapshot.getValue();
            if (raw instanceof String || raw instanceof Number || raw instanceof Boolean) {
                return;
            }
            if (!orderSnapshot.hasChildren()) {
                return;
            }

            // Parse order using safe methods
            Order order = parseOrderSafe(orderSnapshot);
            if (order != null) {
                if (order.getUserId() == null || order.getUserId().isEmpty()) {
                    if (userIdKey != null) order.setUserId(userIdKey);
                }
                if (order.getOrderId() == null || order.getOrderId().isEmpty()) {
                    order.setOrderId(orderSnapshot.getKey());
                }

                // Track newly added pending orders (optional toast/sound handled elsewhere)
                if (!isFirstLoad && order.getStatus() != null && "Pending".equalsIgnoreCase(order.getStatus())) {
                    // hasNewPendingOrder flag available for future use
                }

                newOrderList.add(order);
            }
        } catch (Exception e) {
            // Silent fail - chỉ log summary
        }
    }
    
    private Order parseOrderSafe(DataSnapshot snapshot) {
        try {
            Order order = new Order();
            
            // Parse all fields using safe methods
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
            
            order.setCartItems(parseCartItemsSafe(snapshot));
            
            return order;
        } catch (Exception e) {
            return null;
        }
    }
    
    private String safeGetString(DataSnapshot snapshot, String... keys) {
        for (String key : keys) {
            if (!snapshot.hasChild(key)) continue;
            try {
                Object value = snapshot.child(key).getValue();
                if (value != null) {
                    return String.valueOf(value);
                }
            } catch (Exception e) {
                // Try next key
            }
        }
        return null;
    }
    
    private double safeGetDouble(DataSnapshot snapshot, String... keys) {
        for (String key : keys) {
            if (!snapshot.hasChild(key)) continue;
            try {
                Object value = snapshot.child(key).getValue();
                if (value instanceof Number) {
                    return ((Number) value).doubleValue();
                }
                if (value != null) {
                    return Double.parseDouble(String.valueOf(value));
                }
            } catch (Exception e) {
                // Try next key
            }
        }
        return 0.0;
    }
    
    private long safeGetLong(DataSnapshot snapshot, String... keys) {
        for (String key : keys) {
            if (!snapshot.hasChild(key)) continue;
            try {
                Object value = snapshot.child(key).getValue();
                if (value instanceof Number) {
                    return ((Number) value).longValue();
                }
                if (value != null) {
                    return Long.parseLong(String.valueOf(value));
                }
            } catch (Exception e) {
                // Try next key
            }
        }
        return 0L;
    }
    
    private List<com.example.myapplication.model.CartItem> parseCartItemsSafe(DataSnapshot snapshot) {
        List<com.example.myapplication.model.CartItem> items = new ArrayList<>();
        if (!snapshot.hasChild("cartItems")) return items;
        
        try {
            for (DataSnapshot itemSnapshot : snapshot.child("cartItems").getChildren()) {
                try {
                    com.example.myapplication.model.CartItem item = parseCartItemSafe(itemSnapshot);
                    if (item != null) {
                        items.add(item);
                    }
                } catch (Exception e) {
                    // Skip invalid item silently
                }
            }
        } catch (Exception e) {
            // Return empty list
        }
        return items;
    }
    
    private com.example.myapplication.model.CartItem parseCartItemSafe(DataSnapshot snapshot) {
        try {
            com.example.myapplication.model.CartItem item = new com.example.myapplication.model.CartItem();
            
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

    private void playNotificationSound() {
        try {
            Uri notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            Ringtone r = RingtoneManager.getRingtone(getApplicationContext(), notification);
            r.play();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Force refresh data khi quay lại màn hình
        if (ordersRef != null && ordersValueEventListener != null) {
            // Listener Firebase đang chạy sẽ tự động cập nhật
            Log.d("AdminOrdersActivity", "onResume - Firebase listener is active");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ordersRef != null && ordersValueEventListener != null) {
            ordersRef.removeEventListener(ordersValueEventListener);
        }
    }

    @Override
    public void onClick(Order order) {
        // Implement method to view order details
        Intent intent = new Intent(this, AdminOrderDetailActivity.class);
        intent.putExtra("ORDER_ID", order.getOrderId());
        intent.putExtra("USER_ID", order.getUserId());
        startActivity(intent);
    }

    @Override
    public void onUpdateStatus(Order order) {
        // Hiển thị dialog để chọn trạng thái
        Log.d("AdminOrdersActivity", "onUpdateStatus called for order: " + order.getOrderId() + ", status: " + order.getStatus());
        showStatusDialog(order);
    }
    
    private void showStatusDialog(Order order) {
        String currentStatus = order.getStatus();
        Log.d("AdminOrdersActivity", "showStatusDialog - currentStatus: " + currentStatus);
        
        // Xác định các tùy chọn dựa trên trạng thái hiện tại (hỗ trợ cả tiếng Việt và tiếng Anh)
        String[] statusOptions;
        String[] statusValues;
        
        if ("Pending".equalsIgnoreCase(currentStatus) ||
            "Processing".equalsIgnoreCase(currentStatus) ||
            "Chờ xác nhận".equals(currentStatus) ||
            "Đang xử lý".equals(currentStatus) ||
            "Confirmed".equalsIgnoreCase(currentStatus) ||
            "Đã xác nhận".equals(currentStatus) ||
            "Đang pha chế".equals(currentStatus)) {
            // Gộp tất cả các trạng thái đang xử lý vào một nhóm; chỉ cho phép Hoàn thành hoặc Hủy
            statusOptions = new String[]{"Hoàn thành đơn hàng", "Hủy đơn hàng"};
            statusValues = new String[]{"Completed", "Cancelled"};
        } else {
            Toast.makeText(this, "Không thể thay đổi trạng thái: " + currentStatus + " (Đơn đã hoàn thành hoặc đã hủy)", Toast.LENGTH_LONG).show();
            return;
        }
        
        // Tạo AlertDialog
        try {
            android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
            builder.setTitle("Cập nhật trạng thái đơn hàng")
                   .setItems(statusOptions, (dialog, which) -> {
                       String newStatus = statusValues[which];
                       Log.d("AdminOrdersActivity", "Selected status: " + newStatus);
                       updateOrderStatus(order, newStatus);
                   })
                   .setNegativeButton("Hủy", null)
                   .show();
            Log.d("AdminOrdersActivity", "Dialog shown successfully");
        } catch (Exception e) {
            Log.e("AdminOrdersActivity", "Error showing dialog: " + e.getMessage());
            Toast.makeText(this, "Lỗi hiển thị dialog: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    private String getStatusText(String status) {
        if (status == null) return "";
        switch (status) {
            case "Pending":
            case "Processing":
            case "Confirmed":
            case "Chờ xác nhận":
            case "Đã xác nhận":
                return "Đang xử lý";
            case "Completed":
                return "Hoàn thành";
            case "Cancelled":
                return "Đã hủy";
            default:
                return status;
        }
    }

    private void updateOrderStatus(Order order, String newStatus) {
        Log.d("AdminOrdersActivity", "updateOrderStatus called - orderId: " + order.getOrderId() + ", userId: " + order.getUserId() + ", newStatus: " + newStatus);
        
        if (order.getOrderId() == null) {
             Toast.makeText(this, "Lỗi dữ liệu đơn hàng (ID null), không thể cập nhật", Toast.LENGTH_SHORT).show();
             return;
        }
        
        DatabaseReference targetRef;
        if (order.getUserId() != null && !order.getUserId().isEmpty()) {
            targetRef = ordersRef.child(order.getUserId()).child(order.getOrderId()).child("status");
            Log.d("AdminOrdersActivity", "Updating path: orders/" + order.getUserId() + "/" + order.getOrderId() + "/status");
        } else {
            targetRef = ordersRef.child(order.getOrderId()).child("status");
            Log.d("AdminOrdersActivity", "Updating path: orders/" + order.getOrderId() + "/status");
        }
        
        targetRef.setValue(newStatus)
            .addOnSuccessListener(aVoid -> {
                Log.d("AdminOrdersActivity", "Status updated successfully");
                Toast.makeText(this, "Đã cập nhật trạng thái: " + getStatusText(newStatus), Toast.LENGTH_SHORT).show();
            })
            .addOnFailureListener(e -> {
                Log.e("AdminOrdersActivity", "Failed to update status: " + e.getMessage());
                Toast.makeText(this, "Lỗi cập nhật: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }

    private void setupTabs() {
        // Tab với icon và text chuyên nghiệp
        TabLayout.Tab tabAll = tabLayout.newTab().setText("📊 Tất cả");
        TabLayout.Tab tabPending = tabLayout.newTab().setText("⏳ Đang xử lý");
        TabLayout.Tab tabCompleted = tabLayout.newTab().setText("🎉 Hoàn thành");
        TabLayout.Tab tabCancelled = tabLayout.newTab().setText("❌ Đã hủy");

        tabLayout.addTab(tabAll);
        tabLayout.addTab(tabPending);
        tabLayout.addTab(tabCompleted);
        tabLayout.addTab(tabCancelled);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int position = tab.getPosition();
                switch (position) {
                    case 0:
                        currentStatusFilter = "all";
                        break;
                    case 1:
                        currentStatusFilter = "pending";
                        break;
                    case 2:
                        currentStatusFilter = "completed";
                        break;
                    case 3:
                        currentStatusFilter = "cancelled";
                        break;
                }
                filterOrdersByStatus();
                updateTabBadges(); // Cập nhật số lượng đơn hàng
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void filterOrdersByStatus() {
        orderList.clear();
        
        if (currentStatusFilter.equals("all")) {
            orderList.addAll(allOrderList);
        } else {
            for (Order order : allOrderList) {
                String status = order.getStatus();
                if (status == null) continue;
                
                boolean matches = false;
                switch (currentStatusFilter) {
                    case "pending":
                        String s = status.toLowerCase(new Locale("vi", "VN"));
                        matches = s.contains("pending") ||
                                 s.contains("processing") ||
                                 s.contains("chờ") ||
                                 s.contains("đang") ||
                                 s.contains("xử lý") ||
                                 s.contains("xác nhận");
                        break;
                    case "completed":
                        matches = status.equalsIgnoreCase("Completed") || 
                                 status.equals("Hoàn thành");
                        break;
                    case "cancelled":
                        matches = status.equalsIgnoreCase("Cancelled") || 
                                 status.equals("Đã hủy");
                        break;
                }
                
                if (matches) {
                    orderList.add(order);
                }
            }
        }
        
        orderAdapter.notifyDataSetChanged();
        updateTabBadges(); // Cập nhật số lượng sau khi filter
        
        // Cập nhật empty state
        if (orderList.isEmpty()) {
            layoutEmptyState.setVisibility(View.VISIBLE);
            recyclerViewOrders.setVisibility(View.GONE);
        } else {
            layoutEmptyState.setVisibility(View.GONE);
            recyclerViewOrders.setVisibility(View.VISIBLE);
        }
    }

    private void updateTabBadges() {
        if (allOrderList == null || tabLayout.getTabCount() == 0) return;

        int totalCount = allOrderList.size();
        int pendingCount = 0;
        // Đã loại bỏ trạng thái "Đã xác nhận"
        int completedCount = 0;
        int cancelledCount = 0;

        for (Order order : allOrderList) {
            String status = order.getStatus();
            if (status == null) continue;

            if (status.equalsIgnoreCase("Pending") || status.equals("Chờ xác nhận") || 
                status.equals("Đang xử lý") || status.equals("Chờ xử lý")) {
                pendingCount++;
            } else if (status.equalsIgnoreCase("Completed") || status.equals("Hoàn thành")) {
                completedCount++;
            } else if (status.equalsIgnoreCase("Cancelled") || status.equals("Đã hủy")) {
                cancelledCount++;
            }
        }

        // Cập nhật text cho từng tab với số lượng
        if (tabLayout.getTabAt(0) != null) {
            tabLayout.getTabAt(0).setText("📊 Tất cả (" + totalCount + ")");
        }
        if (tabLayout.getTabAt(1) != null) {
            tabLayout.getTabAt(1).setText("⏳ Đang xử lý (" + pendingCount + ")");
        }
        if (tabLayout.getTabAt(2) != null) {
            tabLayout.getTabAt(2).setText("🎉 Hoàn thành (" + completedCount + ")");
        }
        if (tabLayout.getTabAt(3) != null) {
            tabLayout.getTabAt(3).setText("❌ Đã hủy (" + cancelledCount + ")");
        }
    }

}
