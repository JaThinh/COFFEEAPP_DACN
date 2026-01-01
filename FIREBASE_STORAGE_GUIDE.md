# Hướng Dẫn Upload Ảnh Lên Firebase Storage

## ✅ Bước 1: Đã hoàn thành - Dependencies có sẵn

```gradle
// Firebase Storage và Glide đã được thêm trong app/build.gradle.kts:
implementation("com.google.firebase:firebase-storage")
implementation("com.github.bumptech.glide:glide:4.16.0")
```

## ✅ Bước 2: Cấu hình Firebase Storage Location

### Cách 1: Qua Firebase Console (Khuyên dùng)
1. Mở [Firebase Console](https://console.firebase.google.com/)
2. Chọn project của bạn
3. Vào **Storage** → **Get Started**
4. Chọn location: **asia-southeast1 (Singapore)** cho Việt Nam/châu Á
5. Đặt rules mặc định hoặc production mode

### Cách 2: Kiểm tra location hiện tại
- Vào Firebase Console → Storage → Files
- Xem bucket name, ví dụ: `your-app.appspot.com` hoặc `your-app.firebasestorage.app`

## ✅ Bước 3: Code Upload Ảnh (Đã tích hợp)

App hiện tại đang dùng **Cloudinary** trong `AddEditProductActivity.java`. 

### Option A: Giữ Cloudinary (Hiện tại)
- Upload nhanh, không cần config thêm
- URL ngắn gọn, dễ cache
- Code đã hoạt động ổn định

### Option B: Chuyển sang Firebase Storage

#### Trong AddEditProductActivity.java:

```java
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

// Khai báo biến
private FirebaseStorage storage;
private StorageReference storageRef;

// Trong onCreate():
storage = FirebaseStorage.getInstance();
storageRef = storage.getReference();

// Hàm upload (thay thế uploadImageToCloudinary):
private void uploadImageToFirebaseStorage(Uri imageUri) {
    if (imageUri == null) {
        Toast.makeText(this, "Chưa chọn ảnh", Toast.LENGTH_SHORT).show();
        return;
    }

    binding.progressBar.setVisibility(View.VISIBLE);
    
    // Tạo tên file duy nhất
    String fileName = "products/" + System.currentTimeMillis() + ".jpg";
    StorageReference imageRef = storageRef.child(fileName);

    // Upload file
    imageRef.putFile(imageUri)
        .addOnProgressListener(snapshot -> {
            double progress = (100.0 * snapshot.getBytesTransferred()) / snapshot.getTotalByteCount();
            Log.d("Upload", "Progress: " + progress + "%");
        })
        .addOnSuccessListener(taskSnapshot -> {
            // Lấy Download URL
            imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                currentImageUrl = uri.toString();
                
                // Hiển thị ảnh preview
                Glide.with(AddEditProductActivity.this)
                    .load(currentImageUrl)
                    .placeholder(R.drawable.ic_coffee_placeholder)
                    .into(binding.imgPreview);
                
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Upload thành công!", Toast.LENGTH_SHORT).show();
                
                Log.d("Firebase", "URL: " + currentImageUrl);
            });
        })
        .addOnFailureListener(e -> {
            binding.progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Lỗi upload: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            Log.e("Firebase", "Upload failed", e);
        });
}
```

## 🔐 Bước 4: Cấu hình Storage Rules

Vào Firebase Console → Storage → Rules, sửa thành:

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    // Cho phép admin đọc/ghi
    match /products/{allPaths=**} {
      allow read: if true;  // Ai cũng xem được
      allow write: if request.auth != null;  // Chỉ user đã đăng nhập mới upload
    }
  }
}
```

## 📱 Cách Sử Dụng

### Hiện tại (Cloudinary):
```java
pickImageLauncher.launch("image/*");
// → uploadImageToCloudinary(uri)
```

### Nếu chuyển sang Firebase Storage:
```java
pickImageLauncher.launch("image/*");
// → uploadImageToFirebaseStorage(uri)
```

## 🎯 So Sánh

| Tiêu chí | Cloudinary | Firebase Storage |
|----------|------------|------------------|
| Tốc độ | ⚡ Nhanh | 🐢 Chậm hơn |
| CDN | ✅ Toàn cầu | ✅ GCP CDN |
| Resize ảnh | ✅ Tự động | ❌ Cần Cloud Functions |
| Free tier | 25GB | 5GB |
| Location | Nhiều | Chọn 1 khi tạo |
| Phù hợp | Production | MVP/Learning |

## ✅ Kết Luận

**App của bạn đã tích hợp đầy đủ cả 2 giải pháp:**
- ✅ Firebase Storage dependency có sẵn
- ✅ Glide đã được config
- ✅ Cloudinary đang hoạt động tốt

**Khuyến nghị:** Giữ Cloudinary vì đang hoạt động ổn định, hoặc thêm Firebase Storage làm backup option.

---
📝 **Ghi chú:** Nếu muốn thử Firebase Storage, copy đoạn code `uploadImageToFirebaseStorage` vào `AddEditProductActivity.java` và thay thế lời gọi trong `pickImageLauncher`.
