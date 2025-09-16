package com.mywardrobe.ui.wardrobe;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.mywardrobe.R;
import com.mywardrobe.data.model.ClothingItem;

import java.io.File;

public class UnassignedClothesAdapter extends ListAdapter<ClothingItem, UnassignedClothesAdapter.ViewHolder> {

    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(ClothingItem item);
    }

    protected UnassignedClothesAdapter(OnItemClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_unassigned_clothing, parent, false);
        return new ViewHolder(view, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ClothingItem currentItem = getItem(position);
        holder.bind(currentItem);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView itemThumbnail;
        private final TextView itemName;
        private ClothingItem currentItem;

        ViewHolder(@NonNull View itemView, OnItemClickListener listener) {
            super(itemView);
            itemThumbnail = itemView.findViewById(R.id.image_view_item_thumbnail);
            itemName = itemView.findViewById(R.id.text_view_item_name);

            itemView.setOnClickListener(v -> {
                if (currentItem != null && listener != null) {
                    listener.onItemClick(currentItem);
                }
            });
        }

        void bind(ClothingItem item) {
            this.currentItem = item;
            itemName.setText(item.name);
            // Load image using Glide
            File imageFile = new File(item.imageUri);
            Glide.with(itemView.getContext())
                    .load(imageFile)
                    .placeholder(R.drawable.ic_placeholder_image)
                    .error(R.drawable.ic_error_image)
                    .centerCrop()
                    .into(itemThumbnail);
        }
    }

    private static final DiffUtil.ItemCallback<ClothingItem> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<ClothingItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull ClothingItem oldItem, @NonNull ClothingItem newItem) {
                    return oldItem.id == newItem.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull ClothingItem oldItem, @NonNull ClothingItem newItem) {
                    // Check relevant fields for changes
                    return oldItem.name.equals(newItem.name) &&
                           oldItem.imageUri.equals(newItem.imageUri);
                }
            };
} 