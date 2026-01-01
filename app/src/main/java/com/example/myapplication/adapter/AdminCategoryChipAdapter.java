package com.example.myapplication.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.Category;

import java.util.List;

public class AdminCategoryChipAdapter extends RecyclerView.Adapter<AdminCategoryChipAdapter.ChipViewHolder> {

    private List<Category> categoryList;
    private Context context;
    private OnCategoryChipClickListener listener;
    private int selectedPosition = 0; // Default: "Tất cả" at index 0

    public interface OnCategoryChipClickListener {
        void onCategoryClick(Category category);
    }

    public AdminCategoryChipAdapter(Context context, List<Category> categoryList, OnCategoryChipClickListener listener) {
        this.context = context;
        this.categoryList = categoryList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ChipViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_category_chip, parent, false);
        return new ChipViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChipViewHolder holder, int position) {
        Category category = categoryList.get(position);
        holder.tvCategoryName.setText(category.getName());

        // No longer setting icon resource as the ImageView is removed from the layout
        
        // Handle selection state
        if (position == selectedPosition) {
             holder.tvCategoryName.setSelected(true);
             holder.tvCategoryName.setTextColor(ContextCompat.getColor(context, R.color.white)); // Text color for selected state
        } else {
             holder.tvCategoryName.setSelected(false);
             holder.tvCategoryName.setTextColor(ContextCompat.getColor(context, R.color.text_secondary)); // Text color for default state
        }

        // Set click listener on the TextView itself
        holder.tvCategoryName.setOnClickListener(v -> {
            int previousPosition = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(previousPosition);
            notifyItemChanged(selectedPosition);
            
            if (listener != null) {
                listener.onCategoryClick(category);
            }
        });
    }

    @Override
    public int getItemCount() {
        return categoryList != null ? categoryList.size() : 0;
    }

    public static class ChipViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategoryName;

        public ChipViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategoryName = itemView.findViewById(R.id.tv_category_name);
        }
    }
}
