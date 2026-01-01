package com.example.myapplication.model;

import android.content.Context;
import java.io.Serializable; // [QUAN TRỌNG] Cần import thư viện này

// [QUAN TRỌNG] Thêm "implements Serializable" để truyền object giữa các màn hình
public class Category implements Serializable {
    
    private String id;
    private String name;
    private String imageUrl; // Chứa URL ảnh (Firebase) hoặc tên tài nguyên (Local)

    public Category() {
        // Constructor rỗng bắt buộc cho Firebase
    }

    public Category(String id, String name, String imageUrl) {
        this.id = id;
        this.name = name;
        this.imageUrl = imageUrl;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    // Hàm hỗ trợ lấy ID ảnh từ drawable (dùng cho dữ liệu mẫu offline)
    public int getResourceId(Context context) {
        if (imageUrl == null || imageUrl.isEmpty()) return 0;
        try {
            return context.getResources().getIdentifier(imageUrl, "drawable", context.getPackageName());
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public String toString() {
        return this.name; // Trả về tên để hiển thị trong Spinner
    }
}