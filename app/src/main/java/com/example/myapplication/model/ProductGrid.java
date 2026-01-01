package com.example.myapplication.model;

import java.io.Serializable;

public class ProductGrid implements Serializable {
    private String id;
    private String name;
    private String price;
    private String imageUrl; // Chuyển từ int sang String
    private String description;
    private String category;
    private String categoryId;
    private boolean isFavorite;

    public ProductGrid() {
    }

    public ProductGrid(String name, String description, double price, String imageUrl, String category) {
        this.name = name;
        this.description = description;
        this.price = String.valueOf((long) price);
        this.imageUrl = imageUrl;
        this.category = category;
        this.isFavorite = false;
    }

    // --- GETTERS & SETTERS ---
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPrice() { return price; }
    public void setPrice(String price) { this.price = price; }

    public double getPriceAsDouble() {
        try {
            return Double.parseDouble(price);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String categoryId) { this.categoryId = categoryId; }

    public boolean isFavorite() { return isFavorite; }
    public void setFavorite(boolean favorite) { this.isFavorite = favorite; }

    // Hàm giả lập để tránh lỗi code cũ gọi getImageResId()
    public int getImageResId() { return 0; }
}
