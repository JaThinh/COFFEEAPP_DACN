package com.example.myapplication.model;

import android.os.Parcel;
import android.os.Parcelable;
import com.google.firebase.database.PropertyName;
import com.google.firebase.database.Exclude;
import com.google.firebase.database.IgnoreExtraProperties;
import java.io.Serializable;

@IgnoreExtraProperties
public class CartItem implements Parcelable, Serializable {
    private String id;
    private String name;
    private double price;
    private String productId;
    private String productName;
    private double productPrice;
    private int quantity;
    private String imageUrl;
    private String category;
    private String size;
    private String sugar;
    private String ice;
    private String toppings;
    // absorb extra DB fields to avoid ClassMapper warnings
    private String stability;

    public CartItem() {
    }

    // Constructor 10 tham số theo yêu cầu
    public CartItem(String id, String name, double price, int quantity, 
                    String size, String sugar, String ice, String toppings, 
                    String imageUrl, String category) {
        this.id = id;
        this.productId = id;
        this.name = name;
        this.productName = name;
        this.price = price;
        this.productPrice = price;
        this.quantity = quantity;
        this.size = size;
        this.sugar = sugar;
        this.ice = ice;
        this.toppings = toppings;
        this.imageUrl = imageUrl;
        this.category = category;
    }

    protected CartItem(Parcel in) {
        id = in.readString();
        name = in.readString();
        price = in.readDouble();
        productId = in.readString();
        productName = in.readString();
        productPrice = in.readDouble();
        quantity = in.readInt();
        imageUrl = in.readString();
        category = in.readString();
        size = in.readString();
        sugar = in.readString();
        ice = in.readString();
        toppings = in.readString();
    }

    public static final Creator<CartItem> CREATOR = new Creator<CartItem>() {
        @Override
        public CartItem createFromParcel(Parcel in) {
            return new CartItem(in);
        }

        @Override
        public CartItem[] newArray(int size) {
            return new CartItem[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(name);
        dest.writeDouble(price);
        dest.writeString(productId);
        dest.writeString(productName);
        dest.writeDouble(productPrice);
        dest.writeInt(quantity);
        dest.writeString(imageUrl);
        dest.writeString(category);
        dest.writeString(size);
        dest.writeString(sugar);
        dest.writeString(ice);
        dest.writeString(toppings);
    }

    // --- METHODS TO FIX COMPILATION ERRORS & COMPATIBILITY ---
    public String getProductImageUrl() { return getImageUrl(); }
    public void setProductImage(String url) { setImageUrl(url); }
    public double getProductPrice() { return getPrice(); }
    public void setProductPrice(double price) { setPrice(price); }
    public double getUnitPrice() { return getPrice(); }
    public void setUnitPrice(double price) { setPrice(price); }
    public void setProductId(String id) { this.id = id; this.productId = id; }
    public void setProductName(String name) { this.name = name; this.productName = name; }
    public void setImageResId(int id) { }
    public int getImageResId() { return 0; }

    // --- GETTERS & SETTERS ---
    public String getId() { return id != null ? id : productId; }
    public void setId(String id) { this.id = id; this.productId = id; }

    public String getName() { return name != null ? name : productName; }
    public void setName(String name) { this.name = name; this.productName = name; }

    public double getPrice() { return price > 0 ? price : productPrice; }
    public void setPrice(double price) { this.price = price; this.productPrice = price; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public String getProductId() { return getId(); }
    public String getProductName() { return getName(); }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }
    public String getSugar() { return sugar; }
    public void setSugar(String sugar) { this.sugar = sugar; }
    public String getIce() { return ice; }
    public void setIce(String ice) { this.ice = ice; }
    public String getToppings() { return toppings; }
    public void setToppings(String toppings) { this.toppings = toppings; }
    @Exclude
    public String getStability() { return stability; }
    @Exclude
    public void setStability(String stability) { this.stability = stability; }

    // --- Firebase alias mappings to match legacy keys ---
    @PropertyName("productSize")
    public String getProductSize() { return getSize(); }
    @PropertyName("productSize")
    public void setProductSize(String v) { setSize(v); }

    @PropertyName("productSugar")
    public String getProductSugar() { return getSugar(); }
    @PropertyName("productSugar")
    public void setProductSugar(String v) { setSugar(v); }

    @PropertyName("productIce")
    public String getProductIce() { return getIce(); }
    @PropertyName("productIce")
    public void setProductIce(String v) { setIce(v); }

    @PropertyName("totalPrice")
    public double getTotalPriceAlias() { return getPrice(); }
    @PropertyName("totalPrice")
    public void setTotalPriceAlias(double v) { setPrice(v); }
}
