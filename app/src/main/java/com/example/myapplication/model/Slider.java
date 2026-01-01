package com.example.myapplication.model;

public class Slider {
    private String imageUrl; // Chuyển từ int sang String
    private String title;
    private String description;

    public Slider() {
    }

    public Slider(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Slider(String imageUrl, String title) {
        this.imageUrl = imageUrl;
        this.title = title;
        this.description = title;
    }

    public Slider(String imageUrl, String title, String description) {
        this.imageUrl = imageUrl;
        this.title = title;
        this.description = description;
    }

    // --- GETTERS & SETTERS ---
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    // Hàm giả lập để tránh lỗi code cũ
    public int getImageResId() { return 0; }
}
