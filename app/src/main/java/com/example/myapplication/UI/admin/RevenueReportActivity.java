package com.example.myapplication.UI.admin;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.github.mikephil.charting.charts.HorizontalBarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class RevenueReportActivity extends AppCompatActivity {

    private TextView tvRevenue, tvOrders, tvAvgValue, tvCustomers;
    private Spinner spinnerFilter;
    private LineChart lineChart;
    private PieChart pieChart;
    private HorizontalBarChart barChartTop;
    private DatabaseReference ordersRef;
    private final DecimalFormat currencyFormat = new DecimalFormat("###,###,### đ");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_revenue_report);

        initViews();
        setupSpinner();
        
        ordersRef = FirebaseDatabase.getInstance().getReference("orders");
        loadDataFromFirebase();
    }

    private void initViews() {
        ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        tvRevenue = findViewById(R.id.tvRevenue);
        tvOrders = findViewById(R.id.tvOrders);
        tvAvgValue = findViewById(R.id.tvAvgValue);
        tvCustomers = findViewById(R.id.tvCustomers);
        spinnerFilter = findViewById(R.id.spinnerFilter);
        
        lineChart = findViewById(R.id.lineChart);
        pieChart = findViewById(R.id.pieChart);
        barChartTop = findViewById(R.id.barChartTop);
    }

    private void setupSpinner() {
        String[] filters = {"Tất cả", "7 ngày qua", "Tháng này"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, filters);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilter.setAdapter(adapter);
    }

    private void loadDataFromFirebase() {
        ordersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                processData(snapshot);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(RevenueReportActivity.this, "Lỗi tải dữ liệu", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void processData(DataSnapshot snapshot) {
        double totalRevenue = 0;
        int totalOrders = 0;
        int completedOrders = 0;
        Set<String> uniqueCustomers = new HashSet<>();
        
        // Map for LineChart (Date -> Revenue)
        Map<String, Double> revenueByDate = new HashMap<>();
        
        // Map for PieChart (Status -> Count)
        Map<String, Integer> statusCount = new HashMap<>();
        
        // Map for BarChart (Product -> Quantity)
        Map<String, Integer> productCount = new HashMap<>();

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM", Locale.getDefault());

        for (DataSnapshot userNode : snapshot.getChildren()) { 
            // Handle both structure types: orders/userId/orderId OR orders/orderId
            Iterable<DataSnapshot> orders = userNode.hasChild("orderId") ? 
                    Collections.singletonList(userNode) : userNode.getChildren();

            for (DataSnapshot orderNode : orders) {
                // Parse Order
                String status = orderNode.child("status").getValue(String.class);
                if (status == null) continue;

                totalOrders++;
                
                // 1. Pie Chart Data (Sử dụng nhãn chuẩn hóa để tránh trùng lặp)
                String displayStatus = getStatusLabel(status);
                statusCount.put(displayStatus, statusCount.getOrDefault(displayStatus, 0) + 1);

                // 2. Revenue & Customer Data (Only for Completed orders)
                if ("Completed".equalsIgnoreCase(status) || "Hoàn thành".equalsIgnoreCase(status)) {
                    completedOrders++;
                    
                    double amount = 0;
                    if (orderNode.child("totalAmount").getValue() instanceof Number) {
                        amount = ((Number) orderNode.child("totalAmount").getValue()).doubleValue();
                    } else if (orderNode.child("totalPrice").getValue() instanceof Number) {
                        amount = ((Number) orderNode.child("totalPrice").getValue()).doubleValue();
                    }
                    totalRevenue += amount;
                    
                    // Unique Customer
                    String userId = orderNode.child("userId").getValue(String.class);
                    if (userId != null) uniqueCustomers.add(userId);

                    // 3. Line Chart Data
                    long timestamp = 0;
                    if (orderNode.child("orderDate").getValue() instanceof Number) {
                        timestamp = ((Number) orderNode.child("orderDate").getValue()).longValue();
                    } else if (orderNode.child("timestamp").getValue() instanceof Number) {
                        timestamp = ((Number) orderNode.child("timestamp").getValue()).longValue();
                    }
                    
                    if (timestamp > 0) {
                        String dateKey = sdf.format(timestamp);
                        revenueByDate.put(dateKey, revenueByDate.getOrDefault(dateKey, 0.0) + amount);
                    }

                    // 4. Top Products Data
                    for (DataSnapshot item : orderNode.child("cartItems").getChildren()) {
                        String pName = item.child("productName").getValue(String.class);
                        if (pName == null) pName = item.child("name").getValue(String.class); // Fallback
                        
                        int qty = 0;
                        if (item.child("quantity").getValue() instanceof Number) {
                            qty = ((Number) item.child("quantity").getValue()).intValue();
                        }
                        if (pName != null) {
                            productCount.put(pName, productCount.getOrDefault(pName, 0) + qty);
                        }
                    }
                }
            }
        }

        // --- UPDATE UI ---
        tvRevenue.setText(currencyFormat.format(totalRevenue));
        tvOrders.setText(String.valueOf(completedOrders));
        tvCustomers.setText(String.valueOf(uniqueCustomers.size()));
        
        double avgValue = completedOrders > 0 ? totalRevenue / completedOrders : 0;
        tvAvgValue.setText(currencyFormat.format(avgValue));

        // --- DRAW CHARTS ---
        setupLineChart(revenueByDate);
        setupPieChart(statusCount);
        setupBarChart(productCount);
    }

    private void setupLineChart(Map<String, Double> data) {
        List<Entry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>(data.keySet());
        Collections.sort(labels); // Sort dates

        for (int i = 0; i < labels.size(); i++) {
            entries.add(new Entry(i, data.get(labels.get(i)).floatValue()));
        }

        LineDataSet dataSet = new LineDataSet(entries, "Doanh thu");
        dataSet.setColor(Color.parseColor("#5D4037"));
        dataSet.setCircleColor(Color.parseColor("#5D4037"));
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawValues(false);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        LineData lineData = new LineData(dataSet);
        lineChart.setData(lineData);
        
        // Formatter cho trục Y: Rút gọn số (ví dụ 3.0M, 500K)
        lineChart.getAxisLeft().setValueFormatter(new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, com.github.mikephil.charting.components.AxisBase axis) {
                if (value >= 1000000) return String.format(Locale.US, "%.1fM", value / 1000000);
                if (value >= 1000) return String.format(Locale.US, "%.0fK", value / 1000);
                return String.valueOf((int) value);
            }
        });
        
        lineChart.getAxisRight().setEnabled(false); // Tắt trục phải
        lineChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        lineChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        lineChart.getXAxis().setGranularity(1f);
        
        lineChart.getDescription().setEnabled(false);
        lineChart.animateY(1000);
        lineChart.invalidate();
    }

    private void setupPieChart(Map<String, Integer> data) {
        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : data.entrySet()) {
            entries.add(new PieEntry(entry.getValue(), entry.getKey()));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        // Bộ màu sắc hài hòa hơn
        dataSet.setColors(new int[]{
                Color.parseColor("#66BB6A"), // Xanh lá
                Color.parseColor("#EF5350"), // Đỏ
                Color.parseColor("#FFA726"), // Cam
                Color.parseColor("#42A5F5"), // Xanh dương
                Color.parseColor("#7E57C2")  // Tím
        });
        
        // Đưa chữ ra ngoài biểu đồ để không bị đè
        dataSet.setValueLinePart1OffsetPercentage(80.f);
        dataSet.setValueLinePart1Length(0.4f);
        dataSet.setValueLinePart2Length(0.4f);
        dataSet.setYValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
        dataSet.setXValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(11f);

        PieData pieData = new PieData(dataSet);
        // Định dạng số lượng là số nguyên (bỏ .0)
        pieData.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.valueOf((int) value);
            }
        });

        pieChart.setData(pieData);
        pieChart.getDescription().setEnabled(false);
        pieChart.setCenterText("Trạng thái");
        pieChart.setCenterTextSize(10f);
        pieChart.setHoleRadius(45f);
        pieChart.setTransparentCircleRadius(50f);
        
        // Tăng lề để chữ không bị cắt
        pieChart.setExtraOffsets(20, 0, 20, 0); 
        pieChart.getLegend().setEnabled(false); // Ẩn chú thích bên dưới cho gọn
        
        pieChart.animateY(1000);
        pieChart.invalidate();
    }
    
    private String getStatusLabel(String status) {
        if (status == null) return "Khác";
        if ("Pending".equalsIgnoreCase(status)) return "Chờ";
        if ("Confirmed".equalsIgnoreCase(status) || "Processing".equalsIgnoreCase(status)) return "Đang xử lý";
        if ("Completed".equalsIgnoreCase(status) || "Hoàn thành".equalsIgnoreCase(status)) return "Hoàn thành";
        if ("Cancelled".equalsIgnoreCase(status) || "Đã hủy".equalsIgnoreCase(status)) return "Đã hủy";
        return status;
    }

    private void setupBarChart(Map<String, Integer> data) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        
        // Sắp xếp top 5 sản phẩm bán chạy nhất
        List<Map.Entry<String, Integer>> list = new ArrayList<>(data.entrySet());
        list.sort((o1, o2) -> o2.getValue().compareTo(o1.getValue()));
        
        int count = 0;
        for (Map.Entry<String, Integer> entry : list) {
            if (count >= 5) break;
            entries.add(new BarEntry(count, entry.getValue()));
            labels.add(entry.getKey());
            count++;
        }

        BarDataSet dataSet = new BarDataSet(entries, "Sản phẩm");
        dataSet.setColor(Color.parseColor("#8D6E63")); // Màu nâu cà phê
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(10f);
        dataSet.setDrawValues(true); // Hiện số lượng trên thanh

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f); // Thanh mảnh hơn

        barChartTop.setData(barData);
        barChartTop.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChartTop.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        barChartTop.getXAxis().setDrawGridLines(false); // Bỏ lưới dọc cho thoáng
        barChartTop.getXAxis().setGranularity(1f);
        
        // Tăng lề trái để tên sản phẩm dài không bị cắt
        barChartTop.setExtraLeftOffset(40f); 
        
        barChartTop.getDescription().setEnabled(false);
        barChartTop.getLegend().setEnabled(false);
        barChartTop.setFitBars(true);
        barChartTop.animateY(1000);
        barChartTop.invalidate();
    }
}