package com.mywardrobe.ui.wardrobe;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentResultListener;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.mywardrobe.R;
import com.mywardrobe.data.model.ClothingItem;

import java.util.List;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class UnassignedClothesFragment extends BottomSheetDialogFragment {

    private static final String ARG_TARGET_CELL_ID = "targetCellId";
    public static final String REQUEST_KEY = "UnassignedClothesRequest";
    public static final String RESULT_KEY_ITEM_ID = "selectedItemId";
    public static final String RESULT_KEY_CELL_ID = "targetCellId";

    private WardrobeViewModel viewModel;
    private RecyclerView recyclerView;
    private UnassignedClothesAdapter adapter;
    private TextView emptyTextView;
    private int targetCellId;

    // Factory method to create fragment with arguments
    public static UnassignedClothesFragment newInstance(int targetCellId) {
        UnassignedClothesFragment fragment = new UnassignedClothesFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TARGET_CELL_ID, targetCellId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Get target cell ID from arguments
        if (getArguments() != null) {
            targetCellId = getArguments().getInt(ARG_TARGET_CELL_ID);
        }
        // Use the Activity's ViewModel scope to share with WardrobeFragment
        viewModel = new ViewModelProvider(requireActivity()).get(WardrobeViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.bottom_sheet_unassigned_clothes, container, false);
        recyclerView = view.findViewById(R.id.recycler_view_unassigned_items);
        emptyTextView = view.findViewById(R.id.text_view_no_unassigned_items);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupRecyclerView();
        setupObservers();
    }

    private void setupRecyclerView() {
        adapter = new UnassignedClothesAdapter(item -> {
            // Item clicked, pass result back to WardrobeFragment
            Bundle result = new Bundle();
            result.putInt(RESULT_KEY_ITEM_ID, item.id);
            result.putInt(RESULT_KEY_CELL_ID, targetCellId);
            getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
            dismiss(); // Close the bottom sheet
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);
    }

    private void setupObservers() {
        viewModel.unassignedItems.observe(getViewLifecycleOwner(), items -> {
            updateList(items);
        });
    }

    private void updateList(List<ClothingItem> items) {
        adapter.submitList(items);
        if (items == null || items.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyTextView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyTextView.setVisibility(View.GONE);
        }
    }
} 