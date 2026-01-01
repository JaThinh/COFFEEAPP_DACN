# 🎨 Visual Design Guide - Order Card Component

## Overview

Thiết kế order card mới được tối ưu hóa cho **visual hierarchy**, **UX**, và **modern aesthetic**.

---

## 📱 Card Structure

```
╔════════════════════════════════════════════════════╗
║ ████ [Status Bar - 4dp]                           ║
╠════════════════════════════════════════════════════╣
║                                                    ║
║  Nguyễn Văn A              [Status Badge 11sp]    ║  17sp Bold
║  Mã: #OHV7FL1 • 27/12/25   [Padding: 12px 6px]  ║  12sp Regular
║                                                    ║
║  ─────────────────────────────────────────────    ║
║                                                    ║
║  💰 Tổng tiền: 70.000 ₫                          ║  19sp Bold
║  [Full-width yellow-amber background]            ║  Orange: #FF6F00
║                                                    ║
║  ─────────────────────────────────────────────    ║
║                                                    ║
║  ☎ 0901234567  │  📍 Quận 1...                  ║  12sp, 50% width each
║                                                    ║
║  ─────────────────────────────────────────────    ║
║                                                    ║
║  ☕ Sản phẩm [4]                 [Count badge]   ║
║  • 1x Cà phê sữa                                 ║
║  • 2x Bánh ngọt                                  ║
║  [Light gray background - 12dp padding]         ║
║                                                    ║
║  ─────────────────────────────────────────────    ║
║                                                    ║
║        [CẬP NHẬT TRẠNG THÁI]                     ║  Full-width button
║        OR [MUA LẠI] (if completed)               ║  Height: 44dp
║                                                    ║
╚════════════════════════════════════════════════════╝
```

---

## 🎯 Typography

### Hierarchy Levels:

**Level 1 - Main Title**
- Text: "Nguyễn Văn A" (Customer Name)
- Size: **17sp**
- Weight: **Bold**
- Color: **#1A1A1A** (Near black)
- Purpose: First thing user sees

**Level 2 - Secondary Info**
- Text: "Mã: #OHV7FL1 • 27/12/2025 21:08"
- Size: **12sp**
- Weight: Regular
- Color: **#666666 / #999999** (Grays)
- Purpose: Supporting details

**Level 3 - Price Label**
- Text: "💰 Tổng tiền:"
- Size: **13sp**
- Weight: Regular
- Color: **#666666**

**Level 3 - Price Value** (Emphasized)
- Text: "70.000 ₫"
- Size: **19sp** (Largest after title!)
- Weight: **Bold**
- Color: **#FF6F00** (Deep Orange)
- Purpose: Draw attention

**Level 4 - Body Text**
- Contact info, items, etc.
- Size: **12sp**
- Weight: Regular
- Color: **#1A1A1A / #666666**

---

## 🎨 Color Codes

### Primary Palette:
```
Header Color (Brown):        #5D4037
Dark Text:                   #1A1A1A
Medium Text:                 #666666
Light Text:                  #999999
Divider:                     #CCCCCC

Price/Accent (Orange):       #FF6F00
Price Background (Amber):    #FFF8E1
Section Background (Gray):   #F9F9F9

White:                       #FFFFFF
```

### Status Colors (Badges):
```
Pending (Chờ xác nhận):      #FF9800 (Orange)
  └─ Text: White, Bold
  └─ Example: "Chờ xác nhận"

Confirmed (Đang pha chế):    #2196F3 (Blue)
  └─ Text: White, Bold
  └─ Example: "Đang pha chế"

Processing (Đang giao):      #2196F3 (Blue)
  └─ Text: White, Bold
  └─ Example: "Đang giao"

Completed (Hoàn thành):      #4CAF50 (Green)
  └─ Text: White, Bold
  └─ Example: "Hoàn thành"

Cancelled (Đã hủy):          #F44336 (Red)
  └─ Text: White, Bold
  └─ Example: "Đã hủy"
```

### Button Colors:
```
Update Button (CẬP NHẬT):    #5D4037 (Brown)
  └─ Text: White, Bold
  └─ Height: 44dp
  └─ Full width

Reorder Button (MUA LẠI):    #4CAF50 (Green)
  └─ Text: White, Bold
  └─ Height: 44dp
  └─ Full width (shows only when completed)
```

---

## 📐 Spacing & Dimensions

### Card:
```
Margin Horizontal:    10dp
Margin Vertical:      10dp
Padding:              16dp
Corner Radius:        14dp
Elevation:            2dp
Status Bar Height:    4dp
```

### Rows:
```
Row 1 → Row 2:   12dp (bigger gap before price)
Row 2 → Row 3:   14dp (after price highlight)
Row 3 → Row 4:   12dp
Row 4 → Row 5:   16dp (before button)

Internal rows:   8dp
```

### Contact Row:
```
Left Column:  50% width (Phone)
Right Column: 50% width (Address)
Gap:          0dp (adjacent)
Emoji:        14sp each
```

### Buttons:
```
Height:       44dp (accessibility - min touch target)
Width:        match_parent (full card width minus padding)
Text Size:    13sp
Font Weight:  Bold
Corner Rad:   4dp (Material style)
Elevation:    2dp
```

---

## 🔄 State Changes

### Button Visibility Logic:

```
PENDING / CONFIRMED / PROCESSING
├─ btnConfirm.setVisibility(VISIBLE)
├─ btnConfirm.setText("CẬP NHẬT TRẠNG THÁI")
├─ btnConfirm.setBackgroundColor(#5D4037)
└─ btnReorder.setVisibility(GONE)

COMPLETED / CANCELLED
├─ btnConfirm.setVisibility(GONE)
└─ btnReorder.setVisibility(VISIBLE)
   ├─ btnReorder.setText("MUA LẠI")
   ├─ btnReorder.setBackgroundColor(#4CAF50)
```

### Status Badge Update:

```java
switch(order.getStatus()) {
    case "Pending":    badge.setColor(#FF9800); break;
    case "Confirmed":  badge.setColor(#2196F3); break;
    case "Completed":  badge.setColor(#4CAF50); break;
    case "Cancelled":  badge.setColor(#F44336); break;
}
```

---

## 🎯 Key Design Decisions

### 1. Why Customer Name as Title?
- Users identify orders by customer name first
- More human-centric design
- Easier to scan for specific customer

### 2. Why Full-Width Price Highlight?
- Price is critical information
- Amber background draws attention naturally
- Full width makes it memorable

### 3. Why 2-Column Contact?
- Saves vertical space
- Phone is most-used info
- Address is secondary but needed

### 4. Why 4dp Status Bar?
- Subtle indicator (not intrusive)
- Color-coded at a glance
- Doesn't block content like badges

### 5. Why 44dp Button Height?
- WCAG accessibility standard
- Comfortable touch target
- Easy to tap without mistakes

---

## 📱 Responsive Behavior

### Small Screens (< 360dp):
- Status badge wraps to new line if needed
- Contact info stacks vertically (if space tight)
- Everything still readable

### Medium Screens (360-480dp):
- Perfect fit
- Optimal spacing

### Large Screens (> 480dp):
- Card width still matches_parent
- Padding/margin preserved
- Consistent spacing

---

## ♿ Accessibility

### Color Contrast:
- Dark text on light background: ✅ PASS (AAA)
- Status badges: ✅ PASS (White text on colored bg)
- Price (Orange on Amber): ⚠️ CHECK (might need darker orange)

### Touch Targets:
- Buttons: 44dp ✅
- Status badge: ~32dp (clickable) ✅
- Card: Full 44dp+ height ✅

### Text Size:
- Minimum: 11sp (status) ✅
- Main: 17sp ✅
- Readable by most users ✅

---

## 🎬 Future Animations

### Planned:
1. **Card Entrance**: Slide-in from bottom (300ms)
2. **Button Press**: Ripple effect (Material default)
3. **Scroll Hide**: Header fades out when scrolling down
4. **Status Change**: Color transition (500ms)

---

## 📋 Implementation Checklist

- [x] Card layout structure
- [x] Typography hierarchy
- [x] Color scheme
- [x] Spacing/padding
- [x] Button logic
- [x] Status colors
- [x] Contact layout
- [x] Price highlight
- [ ] Animations (future)
- [ ] Dark mode (future)
- [ ] Swipe actions (future)

---

**Version**: 1.0  
**Last Updated**: 27/12/2025
