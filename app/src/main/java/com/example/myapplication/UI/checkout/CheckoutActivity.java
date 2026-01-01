package com.example.myapplication.UI.checkout;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.myapplication.R;
import com.example.myapplication.UI.order.OrderHistoryActivity;
import com.example.myapplication.UI.profile.EditProfileActivity;
import com.example.myapplication.adapter.CheckoutSummaryAdapter;
import com.example.myapplication.manager.CartManager;
import com.example.myapplication.model.CartItem;
import com.example.myapplication.model.Order;
import com.example.myapplication.model.User;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CheckoutActivity extends AppCompatActivity {

    public static final String EXTRA_CART_ITEMS = "extra_cart_items";
    public static final String EXTRA_TOTAL_AMOUNT = "extra_total_amount";

    private RecyclerView orderSummaryRecyclerView;
    private CheckoutSummaryAdapter adapter;
    private TextView totalAmountTextView, userAddressTextView, subtotalTextView, btnChangeAddress, tvUserName, tvUserPhone;
    private RadioGroup paymentMethodRadioGroup;
    private MaterialButton confirmOrderButton;
    private List<CartItem> cartItems;
    private double totalAmount;
    private double subtotal;
    private ProgressBar progressBar;

    // --- Cloudinary URLs cho mã QR ---
    private final String URL_QR_MOMO = "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766149482/qr_momo_yruwjs.jpg"; 
    private final String URL_QR_BANK = "https://res.cloudinary.com/dqdexwjxg/image/upload/v1766149496/qr_code_n5xb54.png";

    private final ActivityResultLauncher<Intent> editProfileLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadUserInfo();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        if (getIntent().getExtras() != null) {
            cartItems = getIntent().getParcelableArrayListExtra(EXTRA_CART_ITEMS);
            totalAmount = getIntent().getDoubleExtra(EXTRA_TOTAL_AMOUNT, 0.0);
        } else {
            cartItems = new ArrayList<>();
            totalAmount = 0.0;
        }

        initViews();
        loadUserInfo();
        calculatePrices();
        setupRecyclerView();
        displayOrderSummary();
        setupClickListeners();
    }

    private void placeOrder() {
        if (isDeliveryInfoIncomplete()) {
            Toast.makeText(this, "Vui lòng cập nhật đầy đủ thông tin giao hàng.", Toast.LENGTH_LONG).show();
            openEditProfile();
            return;
        }

        int selectedPaymentId = paymentMethodRadioGroup.getCheckedRadioButtonId();
        if (selectedPaymentId == -1) {
            Toast.makeText(this, "Vui lòng chọn phương thức thanh toán", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedPaymentId == R.id.rb_momo) {
            showQrDialog(URL_QR_MOMO);
        } else if (selectedPaymentId == R.id.rb_vcb) {
            showQrDialog(URL_QR_BANK);
        } else {
            generateNewOrderIdAndPlaceOrder();
        }
    }

    private void showQrDialog(String qrUrl) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_qr_code);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));

        ImageView ivQr = dialog.findViewById(R.id.iv_qr_code);
        // Sửa lỗi ID btn_done_scanning -> btn_close_qr
        MaterialButton btnDone = dialog.findViewById(R.id.btn_close_qr);

        // Load QR từ Cloudinary
        Glide.with(this)
                .load(qrUrl)
                .placeholder(R.drawable.ic_coffee_placeholder)
                .into(ivQr);

        btnDone.setOnClickListener(v -> {
            dialog.dismiss();
            generateNewOrderIdAndPlaceOrder();
        });

        dialog.show();
    }

    private void generateNewOrderIdAndPlaceOrder() {
        showLoading(true);
        DatabaseReference maxOrderIdRef = FirebaseDatabase.getInstance().getReference("config").child("maxOrderId");

        maxOrderIdRef.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData mutableData) {
                Long currentMaxId = mutableData.getValue(Long.class);
                if (currentMaxId == null) currentMaxId = 1000L;
                long newOrderId = currentMaxId + 1;
                mutableData.setValue(newOrderId);
                return Transaction.success(mutableData);
            }

            @Override
            public void onComplete(DatabaseError databaseError, boolean committed, DataSnapshot dataSnapshot) {
                if (committed) {
                    saveOrderToDatabase(String.valueOf(dataSnapshot.getValue(Long.class)));
                } else {
                    showLoading(false);
                    Toast.makeText(CheckoutActivity.this, "Lỗi tạo đơn hàng.", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void saveOrderToDatabase(String newOrderId) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        String userId = currentUser.getUid();
        Order order = new Order(newOrderId, userId, cartItems, totalAmount, System.currentTimeMillis(), 
                                tvUserName.getText().toString(), tvUserPhone.getText().toString(), 
                                userAddressTextView.getText().toString(), 
                                getPaymentMethodString(paymentMethodRadioGroup.getCheckedRadioButtonId()), "Pending");

        FirebaseDatabase.getInstance().getReference("all_orders").child(newOrderId).setValue(order).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                FirebaseDatabase.getInstance().getReference("orders").child(userId).child(newOrderId).setValue(order);
                CartManager.getInstance().clearCart();
                Intent intent = new Intent(CheckoutActivity.this, OrderHistoryActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish();
            } else {
                showLoading(false);
                Toast.makeText(CheckoutActivity.this, "Đặt hàng thất bại.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void initViews() {
        orderSummaryRecyclerView = findViewById(R.id.rv_order_summary);
        totalAmountTextView = findViewById(R.id.tv_total_amount);
        subtotalTextView = findViewById(R.id.tv_subtotal);
        userAddressTextView = findViewById(R.id.tv_user_address);
        btnChangeAddress = findViewById(R.id.btn_change_address);
        tvUserName = findViewById(R.id.tv_user_name);
        tvUserPhone = findViewById(R.id.tv_user_phone);
        paymentMethodRadioGroup = findViewById(R.id.rg_payment_method);
        confirmOrderButton = findViewById(R.id.btn_confirm_order);
        progressBar = findViewById(R.id.progress_bar_checkout);
    }

    private void showLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        confirmOrderButton.setEnabled(!isLoading);
        confirmOrderButton.setText(isLoading ? "Đang xử lý..." : "Xác nhận đơn hàng");
    }

    private void setupClickListeners() {
        btnChangeAddress.setOnClickListener(v -> openEditProfile());
        confirmOrderButton.setOnClickListener(v -> placeOrder());
    }

    private void calculatePrices() {
        subtotal = 0;
        if (cartItems != null) {
            for (CartItem item : cartItems) subtotal += item.getProductPrice() * item.getQuantity();
        }
    }

    private void setupRecyclerView() {
        adapter = new CheckoutSummaryAdapter(cartItems);
        orderSummaryRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        orderSummaryRecyclerView.setAdapter(adapter);
    }

    private void displayOrderSummary() {
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
        subtotalTextView.setText(currencyFormat.format(subtotal));
        totalAmountTextView.setText(currencyFormat.format(totalAmount));
    }

    private void loadUserInfo() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            FirebaseDatabase.getInstance().getReference("Users").child(user.getUid())
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            User u = snapshot.getValue(User.class);
                            if (u != null) {
                                tvUserName.setText(u.getName());
                                tvUserPhone.setText(u.getPhone());
                                userAddressTextView.setText(u.getAddress());
                            }
                        }
                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {}
                    });
        }
    }

    private void openEditProfile() {
        Intent intent = new Intent(this, EditProfileActivity.class);
        editProfileLauncher.launch(intent);
    }

    private boolean isDeliveryInfoIncomplete() {
        return TextUtils.isEmpty(tvUserName.getText()) || TextUtils.isEmpty(userAddressTextView.getText());
    }

    private String getPaymentMethodString(int selectedId) {
        if (selectedId == R.id.rb_cash_on_delivery) return "Tiền mặt";
        if (selectedId == R.id.rb_momo) return "Ví MoMo";
        if (selectedId == R.id.rb_vcb) return "Chuyển khoản VCB";
        return "Khác";
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
