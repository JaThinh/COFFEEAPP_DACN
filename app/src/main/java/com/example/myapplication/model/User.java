package com.example.myapplication.model;

import java.io.Serializable;

public class User implements Serializable {
    private String userId;
    private String name;
    private String email;
    private String phone;
    private String address;
    private String imageUrl;
    private String role;

    public User() {
    }

    public User(String userId, String name, String email, String phone, String address, String imageUrl, String role) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.imageUrl = imageUrl;
        this.role = role;
    }

    // Constructor with 6 parameters for Login/Register compatibility
    public User(String email, String password, String name, String phone, String imageUrl, String role) {
        this.email = email;
        this.name = name;
        this.phone = phone;
        this.imageUrl = imageUrl;
        this.role = role;
        // password is not stored in the User object typically, but we accept it if the constructor is called
    }

    // Getters and Setters
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}
