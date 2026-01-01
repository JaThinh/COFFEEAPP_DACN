package com.example.myapplication.model;

import com.google.firebase.database.PropertyName; // [QUAN TRỌNG] Thêm dòng này
import java.io.Serializable;

public class Message implements Serializable {
    private String senderId;
    private String receiverId;
    private String content;
    private long timestamp;
    
    // Đổi tên biến nội bộ một chút để tránh nhầm lẫn (tùy chọn), 
    // nhưng quan trọng là annotation ở dưới.
    private boolean isProduct; 
    private Product product; 

    public Message() {}

    public Message(String senderId, String receiverId, String content, long timestamp) {
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.content = content;
        this.timestamp = timestamp;
        this.isProduct = false;
    }

    // Constructor cho tin nhắn text
    public Message(String content, boolean isFromUser) {
        this.content = content;
        this.senderId = isFromUser ? "local_user" : "gemini_bot";
        this.receiverId = isFromUser ? "gemini_bot" : "local_user";
        this.timestamp = System.currentTimeMillis();
        this.isProduct = false;
    }

    // Constructor cho tin nhắn sản phẩm
    public Message(Product product) {
        this.content = ""; 
        this.senderId = "gemini_bot"; 
        this.receiverId = "local_user";
        this.timestamp = System.currentTimeMillis();
        this.isProduct = true;
        this.product = product;
    }

    public String getSenderId() { return senderId; }
    public String getReceiverId() { return receiverId; }
    public String getContent() { return content; }
    public long getTimestamp() { return timestamp; }

    // [QUAN TRỌNG] Thêm @PropertyName để sửa lỗi xung đột getter
    // Firebase sẽ lưu trường này tên là "isProduct" thay vì "product"
    @PropertyName("isProduct")
    public boolean isProduct() { return isProduct; }

    @PropertyName("isProduct")
    public void setProduct(boolean isProduct) {
        this.isProduct = isProduct;
    }

    // Getter này vẫn giữ nguyên, Firebase sẽ lưu là "product"
    public Product getProduct() { return product; }

    public void setContent(String content) {
        this.content = content;
    }
    
    public void setProduct(Product product) {
        this.product = product;
        this.isProduct = true;
    }

    public boolean isUser(String currentUserId) {
        return this.senderId != null && this.senderId.equals(currentUserId);
    }
}