package com.example.myapplication.util;

import android.text.TextUtils;

import com.example.myapplication.R;

import java.text.Normalizer;
import java.util.Locale;

public final class ImagePlaceholders {
    private ImagePlaceholders() {}

    public static int categoryFallback(String productName, String categoryName, String categoryId) {
        String name = normalize(productName);
        String cat = normalize(categoryName);
        String id = safe(categoryId);

        // Prefer explicit categoryId mapping when known
        if (!id.isEmpty()) {
            switch (id) {
                case "1": // Cà phê
                case "coffee":
                    return R.drawable.ic_coffee;
                case "2": // Trà
                case "tea":
                    return R.drawable.ic_tea;
                case "3": // Sinh tố
                case "smoothie":
                    return R.drawable.ic_smoothie;
                case "4": // Bánh ngọt
                case "cake":
                    return R.drawable.ic_cake;
                default:
                    break;
            }
        }

        // Text-based mapping as robust fallback
        if (containsAny(name, cat, "tra sua")) return R.drawable.ic_milktea;
        if (containsAny(name, cat, "tra")) return R.drawable.ic_tea;
        if (containsAny(name, cat, "da xay", "matcha")) return R.drawable.ic_matcha;
        if (containsAny(name, cat, "sinh to", "sinh tố")) return R.drawable.ic_smoothie;
        if (containsAny(name, cat, "nuoc", "ep", "juice")) return R.drawable.ic_juice;
        if (containsAny(name, cat, "banh", "cake")) return R.drawable.ic_cake;
        if (containsAny(name, cat, "ca phe", "coffee")) return R.drawable.ic_coffee;

        return R.drawable.ic_category_default;
    }

    public static String normalize(String input) {
        if (input == null) return "";
        String lower = input.trim().toLowerCase(Locale.ROOT);
        String normalized = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    private static boolean containsAny(String a, String b, String... keys) {
        for (String k : keys) {
            if (!TextUtils.isEmpty(k)) {
                String key = normalize(k);
                if (a.contains(key) || b.contains(key)) return true;
            }
        }
        return false;
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
