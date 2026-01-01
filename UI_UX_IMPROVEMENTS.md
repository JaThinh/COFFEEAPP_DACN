# Cải Thiện UI/UX - Màn Hình Quản Lý Đơn Hàng

## 📋 Tổng Quan Thay Đổi

Màn hình "Quản lí đơn hàng" đã được thiết kế lại để trông chuyên nghiệp hơn, hiện đại (Modern UI) và tối ưu trải nghiệm người dùng (UX).

---

## 🎨 1. Visual Hierarchy (Phân cấp Thông Tin)

### Cấu Trúc Thông Tin Trên Card:

```
┌─────────────────────────────────────────┐
│ [████] Tên Khách Hàng (17sp, Bold)      │ ← Main Title
│ Mã: #OHV7FL1 • 27/12/2025 21:08         │ ← Secondary Info (12sp)
│         [Chờ xác nhận]                  │ ← Status Badge
├─────────────────────────────────────────┤
│ 💰 Tổng tiền: 70.000 ₫                  │ ← Highlighted Price
├─────────────────────────────────────────┤
│ ☎ 0901234567  │  📍 Quận 1...           │ ← Contact (Compact)
├─────────────────────────────────────────┤
│ ☕ Sản phẩm [4]                         │
│ • 1x Cà phê sữa                         │
│ • 2x Bánh ngọt                          │
├─────────────────────────────────────────┤
│        [CẬP NHẬT TRẠNG THÁI]             │ ← Full Width Button
│        (hoặc [MUA LẠI] nếu hoàn thành)  │
└─────────────────────────────────────────┘
```

### Chi Tiết:

#### 1️⃣ **Tên Khách Hàng** (Main Title)
- Size: **17sp**, Bold
- Color: **#1A1A1A** (Dark Gray)
- Vị trí: Top-left, chiếm ~70% chiều rộng
- Ý nghĩa: Người dùng cần biết ngay tên khách để xác định đơn hàng

#### 2️⃣ **Mã Đơn Hàng + Thời Gian** (Secondary Info)
- Size: **12sp** (nhỏ hơn)
- Color: **#666666 + #999999** (Light Gray)
- Format: `Mã: #XXXXXX • DD/MM/YYYY HH:MM`
- Layout: Nằm dưới tên khách hàng
- Ý nghĩa: Thông tin chi tiết, nhưng không phải tiêu điểm chính

#### 3️⃣ **Status Badge** (Trạng Thái)
- Style: Rounded pill button (`paddingHorizontal=12dp, paddingVertical=6dp`)
- Nền: Từ `bg_status_chip.xml` (Màu thay đổi theo status)
- Text: White, Bold, 11sp
- Vị trí: Top-right, cùng hàng với tên khách
- Color Options:
  - **Pending** (Chờ xác nhận): Nền **#FF9800** (Orange)
  - **Confirmed** (Đang xử lý): Nền **#2196F3** (Blue)
  - **Completed** (Hoàn thành): Nền **#4CAF50** (Green)
  - **Cancelled** (Đã hủy): Nền **#F44336** (Red)

#### 4️⃣ **Giá Tiền** (Prominent Price)
- Size: **19sp**, Bold
- Color: **#FF6F00** (Deep Orange)
- Format: `70.000 ₫` (Currency symbol at end)
- Background: **#FFF8E1** (Light amber) → Full-width highlight
- Icon: 💰 (Money bag emoji)
- Text: "💰 Tổng tiền:" (Label + Price)
- Padding: 12dp inside the highlighted section
- Margin: Negative horizontal margin (-16dp) để mở rộng full width

#### 5️⃣ **Contact Info** (Compact Row)
- Layout: 2 columns, mỗi cột 50% width
- Column 1: `☎ 0901234567` (Phone)
- Column 2: `📍 Quận 1...` (Address, ellipsized)
- Size: **12sp**
- Color: **#1A1A1A** (Dark)
- Icons: Emoji for visual quick scan

#### 6️⃣ **Items Section**
- Background: **#F9F9F9** (Light gray box)
- Header: `☕ Sản phẩm [4]`
  - 4 = số lượng mục (displayed in orange badge **#FF6F00**)
- List: Bullet points, mỗi dòng cách 3dp
- Color: **#666666** (Medium gray)

---

## 🎯 2. Interaction (Tương Tác)

### ✅ Nút Hành Động (Action Buttons)

#### **Trường Hợp 1: Đơn Hàng Chưa Hoàn Thành**
```
┌─────────────────────────┐
│ [CẬP NHẬT TRẠNG THÁI]   │ ← Full-width button
│  (Color: header_color)  │    Material Button
└─────────────────────────┘
btn_confirm.setVisibility(View.VISIBLE)
btn_reorder.setVisibility(View.GONE)
```

#### **Trường Hợp 2: Đơn Hàng Đã Hoàn Thành**
```
┌─────────────────────────┐
│      [MUA LẠI]          │ ← Full-width button
│   (Color: #4CAF50)      │    Green = Positive action
└─────────────────────────┘
btn_confirm.setVisibility(View.GONE)
btn_reorder.setVisibility(View.VISIBLE)
```

#### **Logic (Java Code)**
```java
if ("Completed".equals(order.getStatus())) {
    btnConfirm.setVisibility(View.GONE);
    btnReorder.setVisibility(View.VISIBLE);
} else {
    btnConfirm.setVisibility(View.VISIBLE);
    btnReorder.setVisibility(View.GONE);
}
```

### ✅ Card Click Event
- **Toàn bộ card** có thể bấm → mở trang chi tiết đơn hàng
- Xóa nút "CHI TIẾT" riêng biệt (bất cần thiết)
- Thêm ripple effect khi bấm

```java
card.setOnClickListener(v -> {
    Intent intent = new Intent(context, AdminOrderDetailActivity.class);
    intent.putExtra("ORDER_ID", order.getOrderId());
    context.startActivity(intent);
});
```

### ❌ **Swipe to Action** (Tương lai)
- Vuốt sang trái: Hiện nút "Xóa" hoặc "Hủy đơn"
- Cần library: `ItemTouchHelper` từ `androidx.recyclerview.widget`
- Tạm thời: Chưa implement vì cần custom view phức tạp

---

## 📐 3. Layout & Spacing (Bố Cục)

### Margin & Padding:

| Component | Value | Purpose |
|-----------|-------|---------|
| Card Margin (Horizontal) | 10dp | Breathing room |
| Card Margin (Vertical) | 10dp | Separation between cards |
| Card Padding | 16dp | Inner space |
| Card Corner Radius | 14dp | Modern rounded style |
| Card Elevation | 2dp | Subtle shadow |
| Status Bar Height | 4dp | Top indicator |

### Full-Width Sections (Negative Margin Trick):
- Price section: `marginHorizontal="-16dp"` → extends to card edges
- Items section: `marginHorizontal="-16dp"` → extends to card edges
- Cách này tạo visual separation mà không cần divider

### Spacing Between Rows:
- Row 1 to Row 2: **12dp** (more space before price)
- Row 2 to Row 3: **14dp** (after price)
- Rows inside: **8dp** (compact)

---

## 🎨 4. Colors & Typography

### Color Palette:
```
Primary (Header): #5D4037 (Brown)
Secondary Text: #999999 (Light Gray)
Dark Text: #1A1A1A (Almost Black)
Price: #FF6F00 (Deep Orange)
Price Background: #FFF8E1 (Light Amber)
Section Background: #F9F9F9 (Pale Gray)

Status Colors:
- Pending: #FF9800 (Orange)
- Confirmed: #2196F3 (Blue)
- Completed: #4CAF50 (Green)
- Cancelled: #F44336 (Red)
```

### Typography:
```
Customer Name: 17sp Bold (#1A1A1A)
Order ID/Date: 12sp Regular (#666666 + #999999)
Price Label: 13sp Regular (#666666)
Price Value: 19sp Bold (#FF6F00)
Contact Info: 12sp Regular (#1A1A1A)
Items Header: 13sp Bold (#1A1A1A)
Items List: 12sp Regular (#666666)
Button: 13sp Bold (Material style)
```

---

## 🔄 5. Status Bar (Top Indicator)

Thêm thanh màu 4dp ở đầu card:
- **Mục đích**: Visual indicator của status mà không che giấu nội dung
- **Màu sắc**: Dùng `bg_status_chip.xml` (cùng màu status badge)
- **Height**: 4dp (nhỏ gọn)
- **Width**: match_parent (full card width)

---

## 📱 6. Responsive (Mobile-Friendly)

- **Min Width**: 280dp (để hiển thị trên thiết bị nhỏ)
- **Max Width**: match_parent (adaptive)
- **Padding**: 16dp (comfortable touch target)
- **Button Height**: 44dp (AAA accessibility - touch target min 44dp)
- **Font Size**: tương ứng (responsive text)

---

## 🚀 7. Tương Lai (Future Improvements)

1. **Swipe to Action**: `ItemTouchHelper` for delete/cancel
2. **Search Bar**: Thêm SearchView trên top
3. **Filter Tabs**: "Tất cả | Chờ xác nhận | Đang xử lý | Hoàn thành | Đã hủy"
4. **Animations**: Card entrance animation, button ripple
5. **Dark Mode**: Support dark theme
6. **Accessibility**: TalkBack support, color contrast compliance

---

## 🔧 Files Modified

1. **`item_admin_order.xml`**: Card layout (completed)
2. **`AdminOrderActivity.java`**: Logic để ẩn/hiện button (pending)
3. **`activity_admin_orders.xml`**: Thêm search & filter tabs (pending)
4. **`AdminOrderAdapter.java`**: Card click listener (pending)

---

**Status**: 🟢 50% Complete (Layout Done, Logic Pending)
