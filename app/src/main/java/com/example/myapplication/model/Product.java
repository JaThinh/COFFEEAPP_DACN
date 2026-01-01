package com.example.myapplication.model;

import java.io.Serializable;

public class Product implements Serializable {
    private String id;
    private String name;
    private String description;
    private double price;
    private String imageUrl; // URL từ Cloudinary (mới)
    private String image;    // Tên trường cũ trong Firebase (tương thích)
    private String productImageUrl; // Alternative field name used in Firebase
    private String categoryId;
    private String categoryName;
    private boolean isFavorite;
    private double rating;
    private long ratingCount;
    private int soldCount;
    private int soldQuantity;
    private int imageResId; // Resource ID for local images (optional)

    public Product() {
    }

    public Product(String name, String description, double price, String imageUrl, String categoryId) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.imageUrl = imageUrl;
        this.categoryId = categoryId;
    }

    // --- GETTERS & SETTERS ---

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    // Legacy "image" key support (for older Firebase records)
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

    // Direct getter/setter for productImageUrl field (used by Firebase)
    public String getProductImageUrlField() { return productImageUrl; }
    public void setProductImageUrlField(String productImageUrl) { this.productImageUrl = productImageUrl; }

    // Support alternative Firebase field name
    public String getProductImageUrl() { 
        if (imageUrl != null && !imageUrl.isEmpty()) return imageUrl;
        if (productImageUrl != null && !productImageUrl.isEmpty()) return productImageUrl;
        if (image != null && !image.isEmpty()) return image;
        return "";
    }
    public void setProductImageUrl(String url) { 
        this.imageUrl = url;
        this.productImageUrl = url;
        this.image = url;
    }

    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public boolean isFavorite() { return isFavorite; }
    public void setFavorite(boolean favorite) { isFavorite = favorite; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public long getRatingCount() { return ratingCount; }
    public void setRatingCount(long ratingCount) { this.ratingCount = ratingCount; }

    public int getSoldCount() { return soldCount; }
    public void setSoldCount(int soldCount) { this.soldCount = soldCount; }

    public int getSoldQuantity() { return soldQuantity; }
    public void setSoldQuantity(int soldQuantity) { this.soldQuantity = soldQuantity; }

    public int getImageResId() {
        return imageResId;
    }

    public void setImageResId(int imageResId) {
        this.imageResId = imageResId;
    }
}
