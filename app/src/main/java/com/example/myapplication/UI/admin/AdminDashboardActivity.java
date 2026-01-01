package com.example.myapplication.UI.admin;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.myapplication.UI.support.SupportActivity;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import com.example.myapplication.UI.support.SupportActivity;
import com.example.myapplication.R;
import com.example.myapplication.model.Order;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class AdminDashboardActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private TextView tvTotalRevenue, tvOrdersToday;
    private TextView tvCountProducts, tvCountCategories, tvCountOrders, tvCountCustomers;
    private TextView tvCountBanners, tvCountInvoices;
    private BarChart barChart;
    private View lastActivatedItem;

    private LinearLayout itemDashboard, itemProducts, itemCategories, itemOrders, itemCustomers;
    private LinearLayout itemBanners, itemRevenue, logoutContainer;
    
    // Cards Menu
    private CardView cardProducts, cardCategories, cardOrders, cardCustomers;
    private CardView cardBanners, cardInvoices;
    private CardView cardChart;
    private CardView cardRevenue;
    private CardView cardSupport; // Nút Hỗ trợ mới

    private DatabaseReference ordersRef;
    private final DecimalFormat decimalFormat = new DecimalFormat("###,###,### đ");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        initViews();
        setupToolbar();
        setupEvents();
        setupDrawerMenu();

        // Cấu hình Firebase
        ordersRef = FirebaseDatabase.getInstance().getReference("orders");

        loadRevenueAndOrders();
        loadCountsFromFirebase();
    }

    private void initViews() {
        drawerLayout = findViewById(R.id.drawerLayout);

        tvTotalRevenue = findViewById(R.id.tvTotalRevenue);
        tvOrdersToday = findViewById(R.id.tvOrdersToday);
        if (tvTotalRevenue != null) tvTotalRevenue.setText("0 đ");
        if (tvOrdersToday != null) tvOrdersToday.setText("0");
        barChart = findViewById(R.id.barChart);

        tvCountProducts = findViewById(R.id.tvCountProducts);
        tvCountCategories = findViewById(R.id.tvCountCategories);
        tvCountOrders = findViewById(R.id.tvCountOrders);
        tvCountCustomers = findViewById(R.id.tvCountCustomers);
        tvCountBanners = findViewById(R.id.tvCountBanners);
        tvCountInvoices = findViewById(R.id.tvCountInvoices);

        itemDashboard = findViewById(R.id.item_dashboard);
        itemProducts = findViewById(R.id.item_products);
        itemCategories = findViewById(R.id.item_categories);
        itemOrders = findViewById(R.id.item_orders);
        itemCustomers = findViewById(R.id.item_customers);
        itemBanners = findViewById(R.id.item_banners);
        itemRevenue = findViewById(R.id.item_revenue);

        logoutContainer = findViewById(R.id.logout_container);

        cardProducts = findViewById(R.id.cardProducts);
        cardCategories = findViewById(R.id.cardCategories);
        cardOrders = findViewById(R.id.cardOrders);
        cardCustomers = findViewById(R.id.cardCustomers);
        cardBanners = findViewById(R.id.cardBanners);
        cardInvoices = findViewById(R.id.cardInvoices);
        cardChart = findViewById(R.id.cardChart);
        cardRevenue = findViewById(R.id.cardRevenue);
        
        // Ánh xạ nút Hỗ trợ
        cardSupport = findViewById(R.id.cardSupport);

        ImageButton btnOpenDrawer = findViewById(R.id.btn_open_drawer);
        if (btnOpenDrawer != null) {
            btnOpenDrawer.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        }
    }

    private void setupEvents() {
        if (cardProducts != null) cardProducts.setOnClickListener(v -> startActivity(new Intent(this, AdminProductListActivity.class)));
        if (cardCategories != null) cardCategories.setOnClickListener(v -> startActivity(new Intent(this, AdminCategoryListActivity.class)));
        if (cardOrders != null) cardOrders.setOnClickListener(v -> startActivity(new Intent(this, AdminOrdersActivity.class)));
        if (cardCustomers != null) cardCustomers.setOnClickListener(v -> startActivity(new Intent(this, ManageUsersActivity.class)));
        if (cardBanners != null) cardBanners.setOnClickListener(v -> startActivity(new Intent(this, ManageBannersActivity.class)));
        if (cardInvoices != null) cardInvoices.setOnClickListener(v -> startActivity(new Intent(this, AdminOrdersActivity.class)));
        
        if (cardChart != null) {
            cardChart.setOnClickListener(v -> startActivity(new Intent(this, RevenueReportActivity.class)));
        }
        
        if (cardRevenue != null) {
            cardRevenue.setOnClickListener(v -> startActivity(new Intent(this, RevenueReportActivity.class)));
        }

        // Sự kiện click nút Hỗ trợ
        if (cardSupport != null) {
            cardSupport.setOnClickListener(v -> startActivity(new Intent(this, SupportActivity.class)));
        }

        if (logoutContainer != null) logoutContainer.setOnClickListener(v -> performLogout());
    }

    private void loadRevenueAndOrders() {
        ordersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                double totalRevenue = 0;
                int totalOrdersCount = 0;
                int completedOrdersCount = 0;
                double[] revenueLast7Days = new double[7];

                Calendar currentCal = Calendar.getInstance();

                for (DataSnapshot userNode : snapshot.getChildren()) {
                    for (DataSnapshot orderNode : userNode.getChildren()) {
                        Order order = tryParseOrderSafely(orderNode);
                        if (order != null) {
                            totalOrdersCount++;
                            String status = order.getStatus();
                            boolean isCompleted = status != null && ("Hoàn thành".equalsIgnoreCase(status) || "Completed".equalsIgnoreCase(status));
                            if (isCompleted) {
                                completedOrdersCount++;
                                double price = order.getTotalAmount() > 0 ? order.getTotalAmount() : order.getTotalPrice();
                                totalRevenue += price;
                                
                                long time = order.getOrderDate() > 0 ? order.getOrderDate() : order.getTimestamp();
                                if (time > 0) {
                                    long diff = System.currentTimeMillis() - time;
                                    int daysDiff = (int) (diff / (24 * 60 * 60 * 1000));
                                    if (daysDiff >= 0 && daysDiff < 7) {
                                        revenueLast7Days[6 - daysDiff] += price;
                                    }
                                }
                            }
                        }
                    }
                }

                if (tvTotalRevenue != null) tvTotalRevenue.setText(decimalFormat.format(totalRevenue));
                if (tvOrdersToday != null) tvOrdersToday.setText(String.valueOf(totalOrdersCount));
                if (tvCountOrders != null) tvCountOrders.setText(String.valueOf(totalOrdersCount));
                if (tvCountInvoices != null) tvCountInvoices.setText(String.valueOf(completedOrdersCount));
                setupBarChart(revenueLast7Days);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadCountsFromFirebase() {
        attachCountWithFallback("products", "Products", tvCountProducts);
        attachCountWithFallback("categories", "category", tvCountCategories);
        attachCountWithFallback("users", "Users", tvCountCustomers);
        FirebaseDatabase.getInstance().getReference("banners").addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot s) {
                if (tvCountBanners != null) tvCountBanners.setText(String.valueOf(s.getChildrenCount()));
            }
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });
    }

    private void attachCountWithFallback(String primaryNode, String fallbackNode, TextView target) {
        DatabaseReference primary = FirebaseDatabase.getInstance().getReference(primaryNode);
        DatabaseReference fallback = FirebaseDatabase.getInstance().getReference(fallbackNode);
        primary.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                DatabaseReference active = (snapshot.exists() && snapshot.hasChildren()) ? primary : fallback;
                active.addValueEventListener(new ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot s) {
                        if (target != null) target.setText(String.valueOf(s.getChildrenCount()));
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                fallback.addValueEventListener(new ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot s) {
                        if (target != null) target.setText(String.valueOf(s.getChildrenCount()));
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {}
                });
            }
        });
    }

    private void setupBarChart(double[] revenueData) {
        if (barChart == null) return;
        ArrayList<BarEntry> entries = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        for (int i = 6; i >= 0; i--) {
            Calendar temp = (Calendar) cal.clone();
            temp.add(Calendar.DAY_OF_YEAR, -i);
            labels.add(sdf.format(temp.getTime()));
            entries.add(new BarEntry(6 - i, (float) revenueData[6 - i]));
        }
        BarDataSet dataSet = new BarDataSet(entries, "Doanh thu");
        dataSet.setColor(Color.parseColor("#795548"));
        barChart.setData(new BarData(dataSet));
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        barChart.getDescription().setEnabled(false);
        barChart.invalidate();
    }

    private void setupToolbar() { if (itemDashboard != null) highlight(itemDashboard); }

    private void setupDrawerMenu() {
        setItemClick(itemDashboard, () -> {});
        setItemClick(itemProducts, () -> startActivity(new Intent(this, AdminProductListActivity.class)));
        setItemClick(itemCategories, () -> startActivity(new Intent(this, AdminCategoryListActivity.class)));
        setItemClick(itemOrders, () -> startActivity(new Intent(this, AdminOrdersActivity.class)));
        setItemClick(itemCustomers, () -> startActivity(new Intent(this, ManageUsersActivity.class)));
        setItemClick(itemBanners, () -> startActivity(new Intent(this, ManageBannersActivity.class)));
        setItemClick(itemRevenue, () -> startActivity(new Intent(this, RevenueReportActivity.class)));
    }

    private void setItemClick(View item, Runnable action) {
        if (item == null) return;
        item.setOnClickListener(v -> {
            highlight(item);
            drawerLayout.closeDrawer(GravityCompat.START);
            action.run();
        });
    }

    private void highlight(View item) {
        if (lastActivatedItem != null) lastActivatedItem.setActivated(false);
        item.setActivated(true);
        lastActivatedItem = item;
    }

    private void performLogout() {
        FirebaseAuth.getInstance().signOut();
        startActivity(new Intent(this, com.example.myapplication.UI.Login.LoginActivity.class));
        finish();
    }

    private Order tryParseOrderSafely(DataSnapshot snapshot) {
        try {
            if (!snapshot.hasChildren()) return null;
            try {
                Order order = snapshot.getValue(Order.class);
                if (order != null && order.getOrderId() != null) return order;
            } catch (Exception e) {}
            Order order = new Order();
            order.setOrderId(snapshot.getKey());
            if (snapshot.hasChild("status")) order.setStatus(snapshot.child("status").getValue(String.class));
            if (snapshot.hasChild("totalAmount")) {
                Object amount = snapshot.child("totalAmount").getValue();
                if (amount instanceof Number) order.setTotalAmount(((Number) amount).doubleValue());
            }
            if (snapshot.hasChild("totalPrice")) {
                Object price = snapshot.child("totalPrice").getValue();
                if (price instanceof Number) order.setTotalPrice(((Number) price).doubleValue());
            }
            if (snapshot.hasChild("orderDate")) {
                Object date = snapshot.child("orderDate").getValue();
                if (date instanceof Number) order.setOrderDate(((Number) date).longValue());
            }
            if (snapshot.hasChild("timestamp")) {
                Object ts = snapshot.child("timestamp").getValue();
                if (ts instanceof Number) order.setTimestamp(((Number) ts).longValue());
            }
            if (order.getStatus() != null) return order;
            return null;
        } catch (Exception e) { return null; }
    }
}