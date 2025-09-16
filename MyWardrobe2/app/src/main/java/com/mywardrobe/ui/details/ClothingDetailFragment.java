package com.mywardrobe.ui.details;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.mywardrobe.R;
import com.mywardrobe.data.model.ClothingItem;

import java.io.File;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ClothingDetailFragment extends Fragment {

    private static final String TAG = "ClothingDetailFrag";

    private ClothingDetailViewModel viewModel;
    private ImageView detailImageView;
    private TextView nameTextView;
    private TextView locationTextView;
    private TextView locationLabelTextView;

    // NAV ARGS: Declare without Kotlin delegate
    private ClothingDetailFragmentArgs navArgs;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ClothingDetailViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_clothing_detail, container, false);
        detailImageView = view.findViewById(R.id.image_view_clothing_detail);
        nameTextView = view.findViewById(R.id.text_view_clothing_name);
        locationTextView = view.findViewById(R.id.text_view_clothing_location);
        locationLabelTextView = view.findViewById(R.id.text_view_clothing_location_label);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // NAV ARGS: Initialize
        navArgs = ClothingDetailFragmentArgs.fromBundle(getArguments());

        setupObservers();

        int clothingItemId = navArgs.getClothingItemId();
        Log.d(TAG, "Received clothingItemId: " + clothingItemId);

        if (clothingItemId == -1) {
             Log.e(TAG, "Invalid clothingItemId received!");
             Toast.makeText(getContext(), "Error: Clothing ID missing.", Toast.LENGTH_SHORT).show();
             return;
        }

        if (viewModel.clothingItem.getValue() == null) {
            viewModel.loadClothingDetails(clothingItemId);
        }
    }

    private void setupObservers() {
        viewModel.clothingItem.observe(getViewLifecycleOwner(), item -> {
            if (item != null) {
                updateUiWithItem(item);
            } else {
                nameTextView.setText("Error loading item");
                detailImageView.setImageResource(R.drawable.ic_error_image);
            }
        });

        viewModel.locationPath.observe(getViewLifecycleOwner(), path -> {
            if (path != null) {
                updateLocationUi(path);
            } else {
                locationTextView.setText("");
                locationLabelTextView.setVisibility(View.GONE);
            }
        });

        viewModel.error.observe(getViewLifecycleOwner(), errorMsg -> {
            Toast.makeText(getContext(), errorMsg, Toast.LENGTH_LONG).show();
        });
    }

    private void updateUiWithItem(ClothingItem item) {
        nameTextView.setText(item.name);
        File imageFile = new File(item.imageUri);
        Glide.with(this)
                .load(imageFile)
                .error(R.drawable.ic_error_image)
                .placeholder(R.drawable.ic_placeholder_image)
                .into(detailImageView);
    }

    private void updateLocationUi(String path) {
        if (path.equals("Unassigned") || path.equals("Error") || path.isEmpty()) {
            locationTextView.setText(getString(R.string.location_unassigned));
            locationLabelTextView.setVisibility(View.VISIBLE);
        } else if (path.equals("Unknown Location")){
             locationTextView.setText(path);
             locationLabelTextView.setVisibility(View.VISIBLE);
        } else {
            locationTextView.setText(path);
            locationLabelTextView.setVisibility(View.VISIBLE);
        }
    }
}
