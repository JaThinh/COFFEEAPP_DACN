package com.example.myapplication.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.example.myapplication.R;
import com.example.myapplication.model.Category;
import com.example.myapplication.util.ImagePlaceholders; // Nếu chưa có file này, hãy comment dòng này lại
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.List;
import java.util.Locale;

public class AdminCategoryAdapter extends RecyclerView.Adapter<AdminCategoryAdapter.AdminCategoryViewHolder> {

    private Context context;
    private List<Category> categoryList;
    private OnCategoryActionListener listener;

    public interface OnCategoryActionListener {
        void onEdit(Category category);
        void onDelete(Category category);
    }

    public AdminCategoryAdapter(Context context, List<Category> categoryList, OnCategoryActionListener listener) {
        this.context = context;
        this.categoryList = categoryList;
        this.listener = listener;
    }

    public void setCategoryList(List<Category> list) {
        this.categoryList = list;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AdminCategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Đảm bảo bạn có file res/layout/item_category.xml
        View view = LayoutInflater.from(context).inflate(R.layout.item_category, parent, false);
        return new AdminCategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AdminCategoryViewHolder holder, int position) {
        Category category = categoryList.get(position);
        if (category == null) return;

        holder.tvCategoryName.setText(category.getName());
        bindCategoryIcon(holder, category);

        holder.btnEdit.setOnClickListener(v -> {
            if(listener != null) listener.onEdit(category);
        });
        holder.btnDelete.setOnClickListener(v -> {
            if(listener != null) listener.onDelete(category);
        });
    }

    @Override
    public int getItemCount() {
        return categoryList != null ? categoryList.size() : 0;
    }

    public static class AdminCategoryViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCategoryImage;
        TextView tvCategoryName;
        ImageButton btnEdit, btnDelete;

        public AdminCategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            // Các ID này phải khớp với file item_category.xml
            ivCategoryImage = itemView.findViewById(R.id.iv_category_image);
            tvCategoryName = itemView.findViewById(R.id.tv_category_name);
            btnEdit = itemView.findViewById(R.id.btn_edit);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }

    private void bindCategoryIcon(@NonNull AdminCategoryViewHolder holder, Category category) {
        int fallbackRes = R.drawable.ic_coffee_placeholder; // Đảm bảo có ảnh này
        
        String imageValue = (category != null) ? category.getImageUrl() : "";
        if (imageValue == null) imageValue = "";

        if (imageValue.startsWith("http")) {
            loadWithGlide(holder, imageValue, fallbackRes);
        } else if (!imageValue.isEmpty()) {
             // Logic xử lý ảnh Storage hoặc Resource
             try {
                 StorageReference ref = FirebaseStorage.getInstance().getReference(imageValue);
                 loadWithGlide(holder, ref, fallbackRes);
             } catch (Exception e) {
                 holder.ivCategoryImage.setImageResource(fallbackRes);
             }
        } else {
            holder.ivCategoryImage.setImageResource(fallbackRes);
        }
    }

    private void loadWithGlide(@NonNull AdminCategoryViewHolder holder, Object model, int fallbackRes) {
        RequestOptions options = new RequestOptions()
                .transform(new CenterCrop(), new RoundedCorners(12))
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(fallbackRes)
                .error(fallbackRes);

        Glide.with(context).load(model).apply(options).into(holder.ivCategoryImage);
    }
}