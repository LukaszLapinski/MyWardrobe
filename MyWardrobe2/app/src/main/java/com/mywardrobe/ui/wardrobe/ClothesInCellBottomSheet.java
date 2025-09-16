package com.mywardrobe.ui.wardrobe;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDirections;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.mywardrobe.data.model.ClothingItem;
import com.mywardrobe.data.repository.ClothingRepository;
import com.mywardrobe.databinding.FragmentClothesInCellBinding;
import com.mywardrobe.R;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;

import java.util.ArrayList;
import java.util.List;

@AndroidEntryPoint
public class ClothesInCellBottomSheet extends BottomSheetDialogFragment
        implements ClothingListAdapter.OnClothingItemClickListener,
                   ClothingListAdapter.OnClothingItemLongClickListener {

    public static final String TAG = "ClothesInCellSheet";
    private static final String ARG_CELL_ID = "cellId";
    public static final String REQUEST_KEY_MOVE = "ClothesInCellMoveRequest";
    public static final String RESULT_KEY_ITEM_ID_MOVE = "selectedItemIdMove";

    private FragmentClothesInCellBinding binding;
    private ClothingListAdapter adapter;
    private ClothingRepository clothingRepository;
    private WardrobeViewModel parentViewModel;
    private int cellId;

    @Inject
    ClothingRepository injectedClothingRepository;

    public static ClothesInCellBottomSheet newInstance(int cellId) {
        ClothesInCellBottomSheet fragment = new ClothesInCellBottomSheet();
        Bundle args = new Bundle();
        args.putInt(ARG_CELL_ID, cellId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            cellId = getArguments().getInt(ARG_CELL_ID);
        }
        clothingRepository = injectedClothingRepository;
        parentViewModel = new ViewModelProvider(requireParentFragment()).get(WardrobeViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentClothesInCellBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupRecyclerView();
        setupAddButton();
        setupEditButton();
        loadCellName();
        fetchAndDisplayItems();
    }

    private void setupRecyclerView() {
        adapter = new ClothingListAdapter(this, this);
        binding.recyclerViewClothesInCell.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewClothesInCell.setAdapter(adapter);
    }

    private void setupAddButton() {
        binding.buttonAddItem.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putInt("wardrobeId", parentViewModel.getCurrentWardrobeId());
            args.putInt("targetCellId", cellId);
            
            try {
                NavController navController = NavHostFragment.findNavController(requireParentFragment());
                navController.navigate(R.id.action_wardrobeViewFragment_to_addClothingFragment, args);
                dismiss();
            } catch (Exception e) {
                Log.e(TAG, "Error navigating to add clothing", e);
                Toast.makeText(getContext(), "Error navigating to add clothing", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadCellName() {
        // Get the cell using ViewModel to show its custom name if available
        parentViewModel.getCell(cellId)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(cell -> {
                if (cell != null && cell.name != null && !cell.name.isEmpty()) {
                    // Update the title if there's a custom name
                    binding.textViewBottomSheetTitle.setText(cell.name);
                } else {
                    // Use default title if no custom name
                    binding.textViewBottomSheetTitle.setText(R.string.title_clothes_in_cell);
                }
            }, error -> {
                // Fallback to default title on error
                binding.textViewBottomSheetTitle.setText(R.string.title_clothes_in_cell);
                Log.e(TAG, "Error loading cell name", error);
            });
    }

    private void setupEditButton() {
        binding.buttonEditCellName.setOnClickListener(v -> {
            // Show dialog to edit the cell name
            showEditCellNameDialog();
        });
    }

    private void showEditCellNameDialog() {
        // Create a dialog with an EditText for the user to input a new name
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle(R.string.edit_cell_name_dialog_title);
        
        // Create an EditText for the input
        final android.widget.EditText input = new android.widget.EditText(requireContext());
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        
        // Pre-fill with current name if available
        String currentTitle = binding.textViewBottomSheetTitle.getText().toString();
        if (!currentTitle.equals(getString(R.string.title_clothes_in_cell))) {
            input.setText(currentTitle);
        }
        
        builder.setView(input);
        
        // Set up the buttons
        builder.setPositiveButton(R.string.button_save, (dialog, which) -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty()) {
                // Update the title immediately
                binding.textViewBottomSheetTitle.setText(newName);
                
                // Save to database via ViewModel
                parentViewModel.updateCellName(cellId, newName);
            }
        });
        
        builder.setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel());
        
        builder.show();
    }

    private void fetchAndDisplayItems() {
        Log.d(TAG, "========== FETCH ITEMS FOR BOTTOM SHEET ==========");
        Log.d(TAG, "Fetching items for cell ID: " + cellId);
        
        clothingRepository.getClothingItemsInCell(cellId)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(items -> {
                    Log.d(TAG, "Received " + items.size() + " items for cell ID: " + cellId);
                    
                    // Extra verification to ensure all items actually belong to this cell
                    List<ClothingItem> verifiedItems = new ArrayList<>();
                    for (ClothingItem item : items) {
                        if (item.assignedCellId != null && item.assignedCellId == cellId) {
                            verifiedItems.add(item);
                            Log.d(TAG, "  Verified Item - ID: " + item.id + ", Name: " + item.name + 
                                  ", Image: " + item.imageUri + ", Assigned to cell: " + item.assignedCellId);
                        } else {
                            Log.w(TAG, "  SKIPPING Item - ID: " + item.id + ", Name: " + item.name + 
                                  ", has incorrect assignedCellId: " + item.assignedCellId);
                        }
                    }
                    
                    if (verifiedItems.isEmpty()) {
                        Log.d(TAG, "No verified items found for cell ID: " + cellId);
                        binding.textViewNoClothesInCell.setVisibility(View.VISIBLE);
                        binding.recyclerViewClothesInCell.setVisibility(View.GONE);
                    } else {
                        binding.textViewNoClothesInCell.setVisibility(View.GONE);
                        binding.recyclerViewClothesInCell.setVisibility(View.VISIBLE);
                        
                        Log.d(TAG, "Displaying " + verifiedItems.size() + " verified items in cell " + cellId);
                    }
                    
                    adapter.submitList(verifiedItems);
                }, throwable -> {
                    Log.e(TAG, "Error fetching items for cell: " + cellId, throwable);
                    Toast.makeText(getContext(), "Error loading items", Toast.LENGTH_SHORT).show();
                    binding.textViewNoClothesInCell.setVisibility(View.VISIBLE);
                    binding.recyclerViewClothesInCell.setVisibility(View.GONE);
                });
        
        Log.d(TAG, "========== FETCH REQUEST COMPLETE ==========");
    }

    @Override
    public void onClothingItemClick(ClothingItem item) {
        try {
             NavController navController = NavHostFragment.findNavController(requireParentFragment());
             NavDirections action = WardrobeViewFragmentDirections
                    .actionWardrobeViewFragmentToClothingDetailFragment()
                    .setClothingItemId(item.id);
             navController.navigate(action);
             dismiss();
        } catch (IllegalStateException e) {
            Log.e(TAG, "Could not find NavController for parent fragment", e);
            Toast.makeText(getContext(), "Navigation error", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onClothingItemLongClick(ClothingItem item) {
        Log.d(TAG, "Long clicked item ID: " + item.id);
        showItemActionDialog(item);
        return true;
    }

    private void showItemActionDialog(ClothingItem item) {
        CharSequence[] options = {
            getString(R.string.item_action_move),
            getString(R.string.item_action_delete)
        };

        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.item_action_dialog_title, item.name))
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        Log.d(TAG, "Move selected for item ID: " + item.id);
                        sendMoveResult(item);
                    } else if (which == 1) {
                        Log.d(TAG, "Delete selected for item ID: " + item.id);
                        showDeleteConfirmationDialog(item);
                    }
                })
                .setNegativeButton(R.string.button_action_cancel, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void showDeleteConfirmationDialog(ClothingItem item) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.confirm_delete_title)
                .setMessage(getString(R.string.confirm_delete_message, item.name))
                .setPositiveButton(R.string.button_delete, (dialog, which) -> {
                    Log.d(TAG, "Deletion confirmed for item ID: " + item.id);
                    parentViewModel.deleteClothingItem(item);
                    dismiss();
                })
                .setNegativeButton(R.string.button_action_cancel, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void sendMoveResult(ClothingItem item) {
        Bundle result = new Bundle();
        result.putInt(RESULT_KEY_ITEM_ID_MOVE, item.id);
        getParentFragmentManager().setFragmentResult(REQUEST_KEY_MOVE, result);
        dismiss();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
} 