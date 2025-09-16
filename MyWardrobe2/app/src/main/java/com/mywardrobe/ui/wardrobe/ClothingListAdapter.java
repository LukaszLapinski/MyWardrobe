package com.mywardrobe.ui.wardrobe;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;

import com.bumptech.glide.Glide;
import com.mywardrobe.data.model.ClothingItem;
import com.mywardrobe.databinding.ItemClothingListBinding;

public class ClothingListAdapter extends ListAdapter<ClothingItem, ClothingListAdapter.ClothingItemViewHolder> {
    
    private final OnClothingItemClickListener onClickListener;
    private final OnClothingItemLongClickListener onLongClickListener;

    public interface OnClothingItemClickListener {
        void onClothingItemClick(ClothingItem item);
    }

    public interface OnClothingItemLongClickListener {
        boolean onClothingItemLongClick(ClothingItem item);
    }

    public ClothingListAdapter(@NonNull DiffUtil.ItemCallback<ClothingItem> diffCallback,
                              OnClothingItemClickListener onClickListener,
                              OnClothingItemLongClickListener onLongClickListener) {
        super(diffCallback);
        this.onClickListener = onClickListener;
        this.onLongClickListener = onLongClickListener;
    }

    public ClothingListAdapter(OnClothingItemClickListener onClickListener,
                              OnClothingItemLongClickListener onLongClickListener) {
        super(new ClothingDiffCallback());
        this.onClickListener = onClickListener;
        this.onLongClickListener = onLongClickListener;
    }

    @NonNull
    @Override
    public ClothingItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemClothingListBinding binding = ItemClothingListBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ClothingItemViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ClothingItemViewHolder holder, int position) {
        ClothingItem currentItem = getItem(position);
        holder.bind(currentItem, onClickListener, onLongClickListener);
    }

    static class ClothingItemViewHolder extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
        private final ItemClothingListBinding binding;

        ClothingItemViewHolder(ItemClothingListBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ClothingItem item,
                 OnClothingItemClickListener clickListener,
                 OnClothingItemLongClickListener longClickListener) {
            binding.textClothingName.setText(item.name);
            
            // Load image with Glide if available
            if (item.imageUri != null && !item.imageUri.isEmpty()) {
                Glide.with(binding.getRoot().getContext())
                     .load(item.imageUri)
                     .centerCrop()
                     .into(binding.imageClothing);
            }
            
            // Set click listeners
            binding.getRoot().setOnClickListener(v -> clickListener.onClothingItemClick(item));
            binding.getRoot().setOnLongClickListener(v -> longClickListener.onClothingItemLongClick(item));
        }
    }

    private static class ClothingDiffCallback extends DiffUtil.ItemCallback<ClothingItem> {
        @Override
        public boolean areItemsTheSame(@NonNull ClothingItem oldItem, @NonNull ClothingItem newItem) {
            return oldItem.id == newItem.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull ClothingItem oldItem, @NonNull ClothingItem newItem) {
            return oldItem.equals(newItem);
        }
    }
} 