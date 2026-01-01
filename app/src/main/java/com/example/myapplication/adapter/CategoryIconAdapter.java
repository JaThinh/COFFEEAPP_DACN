package com.example.myapplication.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.example.myapplication.R;

import java.util.Locale;
import java.util.List;

public class CategoryIconAdapter extends BaseAdapter {

    private Context context;
    private List<CategoryIcon> iconList;

    public CategoryIconAdapter(Context context, List<CategoryIcon> iconList) {
        this.context = context;
        this.iconList = iconList;
    }

    @Override
    public int getCount() {
        return iconList != null ? iconList.size() : 0;
    }

    @Override
    public Object getItem(int position) {
        return iconList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        return createView(position, convertView, parent);
    }

    @Override
    public View getDropDownView(int position, View convertView, ViewGroup parent) {
        return createView(position, convertView, parent);
    }

    private View createView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.spinner_item_icon, parent, false);
        }

        CategoryIcon currentIcon = iconList.get(position);

        ImageView imgIcon = convertView.findViewById(R.id.img_spinner_icon);
        TextView tvName = convertView.findViewById(R.id.tv_spinner_icon_name);

        if (currentIcon != null) {
            tvName.setText(currentIcon.getName());

            String imageValue = currentIcon.getImageUrl();
            if (imageValue != null) imageValue = imageValue.trim();

            if (isHttpUrl(imageValue)) {
                Glide.with(context)
                        .load(imageValue)
                        .placeholder(R.drawable.ic_coffee_placeholder)
                        .error(R.drawable.ic_coffee_placeholder)
                        .into(imgIcon);
            } else {
                int resId = 0;
                if (imageValue != null && !imageValue.isEmpty()) {
                    resId = context.getResources().getIdentifier(imageValue, "drawable", context.getPackageName());
                }
                imgIcon.setImageResource(resId != 0 ? resId : R.drawable.ic_coffee_placeholder);
            }
        }

        return convertView;
    }

    // Model Class - Đã sửa Constructor theo yêu cầu
    public static class CategoryIcon {
        private String name;
        private String imageUrl;

        public CategoryIcon(String name, String imageUrl) {
            this.name = name;
            this.imageUrl = imageUrl;
        }

        public String getName() { return name; }
        public String getImageUrl() { return imageUrl; }
        
        @Override
        public String toString() {
            return name;
        }
    }

    private boolean isHttpUrl(String value) {
        if (value == null) return false;
        String lower = value.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }
}
