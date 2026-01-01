package com.example.myapplication.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.databinding.ItemRatingBinding;
import com.example.myapplication.model.Rating;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class AdminRatingAdapter extends RecyclerView.Adapter<AdminRatingAdapter.RatingViewHolder> {
    private final List<Rating> ratingList;
    private final Context context;
    private final OnDeleteRatingListener deleteListener;

    public interface OnDeleteRatingListener {
        void onDelete(Rating rating, int position);
    }

    public AdminRatingAdapter(Context context, List<Rating> ratingList, OnDeleteRatingListener deleteListener) {
        this.context = context;
        this.ratingList = ratingList;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public RatingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRatingBinding binding = ItemRatingBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new RatingViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RatingViewHolder holder, int position) {
        Rating rating = ratingList.get(position);
        holder.bind(rating);
        holder.binding.btnDeleteRating.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDelete(rating, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return ratingList != null ? ratingList.size() : 0;
    }

    static class RatingViewHolder extends RecyclerView.ViewHolder {
        private final ItemRatingBinding binding;

        public RatingViewHolder(@NonNull ItemRatingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Rating rating) {
            if (rating == null) return;

            binding.tvUserName.setText(rating.getUserName());
            binding.ratingBarItem.setRating(rating.getStars());
            binding.tvComment.setText(rating.getComment());
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            binding.tvRatingDate.setText(sdf.format(new Date(rating.getTimestamp())));
        }
    }
}
