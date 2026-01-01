package com.example.myapplication.UI.admin;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.adapter.AdminBannerAdapter;
import com.example.myapplication.model.Banner;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AdminBannerActivity extends AppCompatActivity {

    private RecyclerView rcvBanners;
    private AdminBannerAdapter adminBannerAdapter;
    private List<Banner> mListBanner;
    private FloatingActionButton fabAddBanner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_banner);

        initUi();
        initListener();
        getListBanners();
    }

    private void initUi() {
        android.view.View btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        rcvBanners = findViewById(R.id.rcv_banners);
        fabAddBanner = findViewById(R.id.fab_add_banner);

        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(this);
        rcvBanners.setLayoutManager(linearLayoutManager);

        mListBanner = new ArrayList<>();
        adminBannerAdapter = new AdminBannerAdapter(mListBanner, this::onClickDeleteBanner);
        rcvBanners.setAdapter(adminBannerAdapter);
    }

    private void initListener() {
        fabAddBanner.setOnClickListener(v -> showAddBannerDialog());
    }

    private void getListBanners() {
        FirebaseDatabase database = FirebaseDatabase.getInstance();
        DatabaseReference myRef = database.getReference("banners");

        myRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (mListBanner != null) {
                    mListBanner.clear();
                }
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Banner banner = dataSnapshot.getValue(Banner.class);
                    if (banner != null) {
                        mListBanner.add(banner);
                    }
                }
                adminBannerAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AdminBannerActivity.this, "Lỗi lấy dữ liệu", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showAddBannerDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Thêm Banner Mới");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("Nhập tên drawable hoặc URL ảnh");
        builder.setView(input);

        builder.setPositiveButton("Thêm", (dialog, which) -> {
            String imageUrl = input.getText().toString().trim();
            if (!imageUrl.isEmpty()) {
                addNewBanner(imageUrl);
            } else {
                Toast.makeText(AdminBannerActivity.this, "Vui lòng nhập đường dẫn ảnh", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Hủy", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void addNewBanner(String imageUrl) {
        FirebaseDatabase database = FirebaseDatabase.getInstance();
        DatabaseReference myRef = database.getReference("banners");

        String id = String.valueOf(System.currentTimeMillis());
        Banner banner = new Banner(id, imageUrl);

        myRef.child(id).setValue(banner, (error, ref) -> {
            if (error == null) {
                Toast.makeText(AdminBannerActivity.this, "Thêm banner thành công", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(AdminBannerActivity.this, "Thêm banner thất bại", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void onClickDeleteBanner(Banner banner) {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận xóa")
                .setMessage("Bạn có chắc chắn muốn xóa banner này không?")
                .setPositiveButton("Có", (dialog, which) -> deleteBanner(banner))
                .setNegativeButton("Không", null)
                .show();
    }

    private void deleteBanner(Banner banner) {
        FirebaseDatabase database = FirebaseDatabase.getInstance();
        DatabaseReference myRef = database.getReference("banners");

        myRef.child(banner.getId()).removeValue((error, ref) -> {
            if (error == null) {
                Toast.makeText(AdminBannerActivity.this, "Xóa banner thành công", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(AdminBannerActivity.this, "Xóa banner thất bại", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
