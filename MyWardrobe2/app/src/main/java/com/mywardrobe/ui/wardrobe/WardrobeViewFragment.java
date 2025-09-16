package com.mywardrobe.ui.wardrobe;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.card.MaterialCardView;
import com.mywardrobe.R;
import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.model.ClothingItem;
import com.mywardrobe.databinding.FragmentWardrobeViewBinding;
import com.mywardrobe.ui.addclothing.AddClothingViewModel;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.Objects;


import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class WardrobeViewFragment extends Fragment implements ClothingListAdapter.OnClothingItemClickListener {

    private static final String TAG = "WardrobeViewFragment";
    //private static final String ARG_WARDROBE_ID = "wardrobeId";
    
    private WardrobeViewModel viewModel;
    private FragmentWardrobeViewBinding binding;
    //private ClothingListAdapter clothingAdapter;
    private int wardrobeId = -1;
    private boolean cellSelectionMode = false;
    
    private final Map<Integer, MaterialCardView> cellViewMap = new HashMap<>();
    private final List<View> resizeHandles = new ArrayList<>();
    
    // Grid positioning variables
    private float gridTopPercent = 0.1f;    // Default top position at 10% from top
    private float gridLeftPercent = 0.1f;   // Default left position at 10% from left
    private float gridWidthPercent = 0.8f;  // Default width at 80% of screen
    private float gridHeightPercent = 0.6f; // Default height at 60% of screen
    
    private boolean isGridAdjustMode = false;
    private MaterialCardView gridContainer;
    private float lastTouchX, lastTouchY;
    
    // Constants for handling resize and drag operations
    private static final int MODE_NONE = 0;
    private static final int MODE_DRAG = 1;
    private static final int MODE_SCALE = 2;
    
    private static final float BORDER_TOUCH_THRESHOLD = 50f; // Reduced threshold
    
    private int mode = MODE_NONE;
    private float oldDist = 1f;
    private int pointerCount = 0;
    private float secondTouchX, secondTouchY;
    
    private ScaleGestureDetector scaleGestureDetector;
    private float initialSpan;
    private float initialGridWidth;
    private float initialGridHeight;
    
    private static final String PREFS_NAME = "WardrobeGridPrefs";
    private static final String KEY_GRID_LEFT = "gridLeftPercent_";
    private static final String KEY_GRID_TOP = "gridTopPercent_";
    private static final String KEY_GRID_WIDTH = "gridWidthPercent_";
    private static final String KEY_GRID_HEIGHT = "gridHeightPercent_";
    
    // Remove redundant corner/edge constants
    private float startX, startY;
    private float startGridLeft, startGridTop, startGridWidth, startGridHeight;
    
    private View protectiveOverlay;
    private MenuItem gridAdjustMenuItem;
    
    private int gridRows = 3; // Default grid size
    private int gridCols = 3;
    private int cellWidth;
    private int cellHeight;
    
    // Constants for drag handles - Using enum to avoid duplicate values with other constants
    private enum DragHandleType {
        NONE(0),
        TOP_LEFT(1),
        TOP_RIGHT(2),
        BOTTOM_LEFT(3),
        BOTTOM_RIGHT(4),
        TOP(5),
        BOTTOM(6),
        LEFT(7),
        RIGHT(8);
        
        private final int value;
        
        DragHandleType(int value) {
            this.value = value;
        }
        
        public int getValue() {
            return value;
        }
    }
    
    // Use the enum values instead of raw integers
    private static final int DRAG_NONE = 0;
    private static final int DRAG_TOP_LEFT = 1;
    private static final int DRAG_TOP_RIGHT = 2;
    private static final int DRAG_BOTTOM_LEFT = 3;
    private static final int DRAG_BOTTOM_RIGHT = 4;
    private static final int DRAG_TOP = 5;
    private static final int DRAG_BOTTOM = 6;
    private static final int DRAG_LEFT = 7;
    private static final int DRAG_RIGHT = 8;
    
    // Track which handle is being dragged
    private int activeDragHandle = DRAG_NONE;

    // Track the item ID being moved
    private int itemIdBeingMoved = -1;
    private boolean moveMode = false;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(WardrobeViewModel.class);
        
        // Get wardrobe ID from arguments
        if (getArguments() != null) {
            // Log.d(TAG, "Bundle arguments found: " + getArguments().toString()); // Removed
            
            // Use exact argument names as defined in nav_graph.xml
            wardrobeId = getArguments().getInt("wardrobeId", -1);
            cellSelectionMode = getArguments().getBoolean("cellSelectionMode", false);
            
            Log.d(TAG, "Initialized with wardrobeId=" + wardrobeId + ", cellSelectionMode=" + cellSelectionMode); // Keep init log
        } else {
            // Log.d(TAG, "No bundle arguments found"); // Removed
        }
        
        setHasOptionsMenu(true); // Enable options menu
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentWardrobeViewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null) return;
        
        // Load saved grid settings
        loadGridSettings();
        
        // Initialize scale gesture detector
        scaleGestureDetector = new ScaleGestureDetector(requireContext(), new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScaleBegin(ScaleGestureDetector detector) {
                initialSpan = detector.getCurrentSpan();
                initialGridWidth = gridWidthPercent;
                initialGridHeight = gridHeightPercent;
                return true;
            }
            
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                if (!isGridAdjustMode) return false;
                
                float spanDelta = detector.getCurrentSpan() - initialSpan;
                float spanDeltaFactor = spanDelta / ((float) getResources().getDisplayMetrics().widthPixels / 2);
                
                // Apply scale to both width and height
                float newWidth = initialGridWidth + spanDeltaFactor;
                float newHeight = initialGridHeight + spanDeltaFactor;
                
                // Allow free resizing with minimum constraints
                gridWidthPercent = Math.max(0.1f, newWidth);
                gridHeightPercent = Math.max(0.1f, newHeight);
                
                // Redraw grid with new size
                redrawGrid();
                return true;
            }
            
            @Override
            public void onScaleEnd(@NonNull ScaleGestureDetector detector) {
                // Save grid settings after scaling is complete
                if (isGridAdjustMode) {
                    saveGridSettings();
                }
            }
        });
        
        // Set up the action bar
        setupActionBar();
        
        setupRecyclerView();
        setupObservers();
        
        // Load wardrobe grid with the ID from arguments
        if (wardrobeId != -1) {
            Log.d(TAG, "Loading wardrobe ID: " + wardrobeId);
            viewModel.loadGrid(wardrobeId);
        } else {
            // Default fallback
            Log.w(TAG, "No wardrobe ID provided, loading default ID 1");
            viewModel.loadGrid(1);
        }
        
        // Setup FAB click handler
        binding.fabAddClothing.setOnClickListener(v -> {
            // Navigate to add clothing fragment
            Bundle args = new Bundle();
            args.putInt("wardrobeId", wardrobeId);
            NavHostFragment.findNavController(this)
                    .navigate(R.id.action_wardrobeViewFragment_to_addClothingFragment, args);
        });
        
        // Show message if in cell selection mode
        if (cellSelectionMode) {
            Toast.makeText(requireContext(), "Tap a cell to assign the clothing item", Toast.LENGTH_LONG).show();
            // Hide the FAB when in cell selection mode
            binding.fabAddClothing.setVisibility(View.GONE);
        }
        
        // Set up the result listener for the move functionality
        setupMoveResultListener();
    }
    
    private void redrawGrid() {
        if (isAdded() && getActivity() != null) {
            List<Cell> currentCells = Objects.requireNonNull(viewModel.uiState.getValue()).getCells();
            if (currentCells != null) {
                drawGrid(currentCells);
                // Don't save settings here - only save when user finishes a gesture
            }
        }
    }
    
    private void setupActionBar() {
        AppCompatActivity activity = (AppCompatActivity) requireActivity();
        activity.setSupportActionBar(binding.toolbar);
        if (activity.getSupportActionBar() != null) {
            activity.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            activity.getSupportActionBar().setDisplayShowTitleEnabled(true);
        }
    }
    
    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        inflater.inflate(R.menu.menu_wardrobe_view, menu);
        MenuItem adjustGridItem = menu.findItem(R.id.action_adjust_grid);
        if (adjustGridItem != null) {
            adjustGridItem.setTitle(isGridAdjustMode ? "Exit Grid Edit Mode" : "Toggle Grid Edit Mode");
        }
        super.onCreateOptionsMenu(menu, inflater);
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (moveMode) {
            // If in move mode, the only valid option is cancel
            Toast.makeText(requireContext(), R.string.move_item_cancelled, Toast.LENGTH_SHORT).show();
            resetMoveMode();
            return true;
        }
        
        if (item.getItemId() == R.id.action_reset_contents) {
            viewModel.resetGridContents(wardrobeId);
            return true;
        } else if (item.getItemId() == R.id.action_adjust_grid) {
            toggleGridAdjustMode();
            return true;
        } else if (item.getItemId() == R.id.action_refresh_items) {
            Log.d(TAG, "Refresh items action triggered via menu");
            viewModel.forceRefreshItems();
            return true;
        } else if (item.getItemId() == R.id.action_new_grid) {
            showTemplateDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    private void toggleGridAdjustMode() {
        isGridAdjustMode = !isGridAdjustMode;
        
        // Make sure we have our overlay view
        if (protectiveOverlay == null) {
            setupProtectiveOverlay();
        }
        
        if (isGridAdjustMode) {
            // Entering grid adjustment mode
            protectiveOverlay.setVisibility(View.VISIBLE);
            
            // Update the menu item
            requireActivity().invalidateOptionsMenu();
            
            // Make the grid border green and wider
            if (gridContainer != null) {
                gridContainer.setStrokeColor(Color.GREEN);
                gridContainer.setStrokeWidth(8);
            }
            
            // Show toast to guide the user
            Toast.makeText(getContext(), "Pinch to resize the grid. Drag with two fingers to move.", Toast.LENGTH_SHORT).show();
        } else {
            // Exiting grid adjustment mode
            protectiveOverlay.setVisibility(View.INVISIBLE);
            
            // Update the menu item
            requireActivity().invalidateOptionsMenu();
            
            // Make the grid border red and thinner
            if (gridContainer != null) {
                gridContainer.setStrokeColor(Color.RED);
                gridContainer.setStrokeWidth(2);
            }
            
            // Save the current grid settings
            saveGridSettings();
        }
        
        // Refresh the grid display with new border style
        redrawGrid();
    }
    
    private void setupRecyclerView() {
        // Log.d(TAG, "setupRecyclerView called"); // Removed
    }
    
    private void setupObservers() {
        viewModel.cells.observe(getViewLifecycleOwner(), cells -> {
            if (cells != null) {
                // Log.d(TAG, "Cells observer triggered redraw"); // Removed
                drawGrid(cells);
            }
        });
        viewModel.uiState.observe(getViewLifecycleOwner(), uiState -> {
            if (uiState != null && !uiState.isEmpty()) {
                Log.d(TAG, "UI state observer triggered redraw"); // Keep this one
                drawGrid(uiState.getCells());
            }
        });
        viewModel.backgroundImageUri.observe(getViewLifecycleOwner(), uri -> {
            if (uri != null && !uri.isEmpty()) {
                binding.imageViewWardrobeBackground.setImageURI(android.net.Uri.parse(uri));
            } else {
                binding.imageViewWardrobeBackground.setImageResource(R.drawable.ic_placeholder_image);
            }
        });
    }

    private void drawGrid(List<Cell> cells) {
        binding.gridContainer.removeAllViews();
        cellViewMap.clear();
        if (cells == null || cells.isEmpty()) {
            // Toast.makeText(...); // Keep toast
            return;
        }
        if (viewModel.uiState.getValue() != null) {
            // Keep the state debug block for now
            Map<Integer, List<ClothingItem>> itemsInCells = viewModel.uiState.getValue().getItemsInCells();
            // Log.d(TAG, "========== WARDROBE STATE DEBUG =========="); // Can comment this out later if needed
            // Log.d(TAG, "Items in cells map contains entries for " + itemsInCells.size() + " cells");
            // Log.d(TAG, "Total cells in grid: " + cells.size());
            // Log.d(TAG, "Cell IDs in grid:");
            // for (Cell cell : cells) { Log.d(TAG, "  Cell[" + cell.id + "]: row=" + cell.row + ", col=" + cell.col); }
            // Log.d(TAG, "Item assignments by cell:");
            // for (Map.Entry<Integer, List<ClothingItem>> entry : itemsInCells.entrySet()) {
            //     Log.d(TAG, "Cell ID " + entry.getKey() + " contains " + entry.getValue().size() + " items");
            //     for (ClothingItem item : entry.getValue()) { Log.d(TAG, "  - Item: " + item.id + " - " + item.name + " (image: " + item.imageUri + ")"); }
            // }
            // for (Cell cell : cells) { if (!itemsInCells.containsKey(cell.id) || itemsInCells.get(cell.id).isEmpty()) { Log.d(TAG, "Cell " + cell.id + " has no items assigned"); } }
            // Log.d(TAG, "==========================================");
        } else {
            Log.e(TAG, "UI state is null when drawing grid!");
        }
        
        // Find max row and column for sizing calculations
        int maxRow = 0;
        int maxCol = 0;
        for (Cell cell : cells) {
            maxRow = Math.max(maxRow, cell.row);
            maxCol = Math.max(maxCol, cell.col);
        }
        
        // Add 1 because indices are 0-based
        int totalRows = maxRow + 1;
        int totalCols = maxCol + 1;
        
        // Get container dimensions
        int containerWidth = binding.gridContainer.getWidth();
        int containerHeight = binding.gridContainer.getHeight();
        
        if (containerWidth == 0) {
            containerWidth = getResources().getDisplayMetrics().widthPixels;
        }
        
        if (containerHeight == 0) {
            containerHeight = getResources().getDisplayMetrics().heightPixels;
        }
        
        // Calculate grid dimensions based on percentages
        int gridLeft = (int)(containerWidth * gridLeftPercent);
        int gridTop = (int)(containerHeight * gridTopPercent);
        int gridWidth = (int)(containerWidth * gridWidthPercent);
        int gridHeight = (int)(containerHeight * gridHeightPercent);
        
        // Create a visual container for the grid to show its boundaries
        gridContainer = new MaterialCardView(requireContext());
        gridContainer.setCardBackgroundColor(Color.TRANSPARENT);
        gridContainer.setStrokeColor(isGridAdjustMode ? Color.GREEN : Color.RED);
        gridContainer.setStrokeWidth(isGridAdjustMode ? 8 : 2);
        
        ConstraintLayout.LayoutParams containerParams = new ConstraintLayout.LayoutParams(
                gridWidth, gridHeight);
        containerParams.setMargins(gridLeft, gridTop, 0, 0);
        containerParams.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        containerParams.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        
        gridContainer.setLayoutParams(containerParams);
        
        binding.gridContainer.addView(gridContainer);
        
        // Create a new ConstraintLayout inside the visual container to hold the cells
        ConstraintLayout cellsContainer = new ConstraintLayout(requireContext());
        cellsContainer.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT));
        gridContainer.addView(cellsContainer);
        
        // Calculate cell dimensions based on the grid size
        int cellWidth = gridWidth / totalCols;
        int cellHeight = gridHeight / totalRows;

        // Log dimensions for debugging
        Log.d(TAG, "Container dimensions: " + containerWidth + "x" + containerHeight);
        Log.d(TAG, "Grid position: left=" + gridLeft + ", top=" + gridTop + 
              ", width=" + gridWidth + ", height=" + gridHeight);
        Log.d(TAG, "Grid dimensions: " + totalRows + "x" + totalCols);
        Log.d(TAG, "Cell dimensions: " + cellWidth + "x" + cellHeight + "px");
        Log.d(TAG, "Grid adjust mode: " + isGridAdjustMode);
        
        // Log the cells and create views
        for (Cell cell : cells) {
            Log.d(TAG, "Drawing cell: " + cell.id + " at position (" + cell.row + "," + cell.col + ")");
            
            // Create the cell view
            MaterialCardView cellView = createCellView(requireContext(), cell);
            
            // Calculate cell position within the grid area - now relative to the cells container
            int leftMargin = cell.col * cellWidth;
            int topMargin = cell.row * cellHeight;
            
            // Set explicit width and height - using both dimensions now
            ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                    cellWidth * cell.colSpan, 
                    cellHeight * cell.rowSpan);
            
            params.setMargins(leftMargin, topMargin, 0, 0);
            
            // Make sure the cell is visible by positioning it properly
            params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
            params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
            
            cellView.setLayoutParams(params);
            
            // Add to the cells container instead of the main grid container
            cellsContainer.addView(cellView);
            
            // Store reference in map
            cellViewMap.put(cell.id, cellView);
            
            // Log cell position and dimensions for debugging
            Log.d(TAG, "Cell " + cell.id + " positioned at (" + leftMargin + "," + topMargin + ") with size " + 
                  (cellWidth * cell.colSpan) + "x" + (cellHeight * cell.rowSpan));
        }
        
        // Add a transparent overlay to prevent cell taps when in adjustment mode
        if (isGridAdjustMode) {
            setupProtectiveOverlay();
        }
        
        // No visible resize handles; resizing is done by grabbing the border/corner directly

        // Make sure the cells have proper clickability based on the current mode
        for (Integer cellId : cellViewMap.keySet()) {
            MaterialCardView view = cellViewMap.get(cellId);
            if (view != null) {
                updateCellViewClickability(view, !isGridAdjustMode);
                // Additional check to ensure clickability
                if (!isGridAdjustMode && (!view.isClickable() || !view.isFocusable())) {
                    Log.e(TAG, "Cell " + cellId + " should be clickable but isn't - fixing");
                    view.setClickable(true);
                    view.setFocusable(true);
                    view.setAlpha(1.0f);
                }
            }
        }
    }

    /**
     * Updates cell views to be clickable or not based on current selection mode
     */
    private void updateCellViewClickability(MaterialCardView cellView, boolean clickable) {
        if (cellView != null) {
            cellView.setClickable(clickable);
            cellView.setFocusable(clickable);
            if (clickable) {
                cellView.setAlpha(1.0f);
            } else {
                cellView.setAlpha(0.5f);
            }
        }
    }

    /**
     * Called when a cell is clicked in cell selection mode
     */
    private void assignClothingToCell(int cellId) {
        Log.d(TAG, "============ ASSIGNING CLOTHING TO CELL ============");
        Log.d(TAG, "Attempting to assign clothing to cell ID: " + cellId);
        
        try {
            // Get the AddClothingViewModel from the activity
            Log.d(TAG, "Getting AddClothingViewModel from activity");
            AddClothingViewModel addViewModel = new ViewModelProvider(requireActivity())
                    .get(AddClothingViewModel.class);
            
            // Save the clothing item to the cell
            Log.d(TAG, "About to call saveClothingToCell with cell ID: " + cellId);
            addViewModel.saveClothingToCell(cellId);
            Log.d(TAG, "saveClothingToCell call completed");
            
            // Exit cell selection mode immediately
            cellSelectionMode = false;
            Log.d(TAG, "Exited cell selection mode");
            
            // Show success message and show FAB again
            Toast.makeText(requireContext(), "Item assigned to cell", Toast.LENGTH_SHORT).show();
            binding.fabAddClothing.setVisibility(View.VISIBLE);
            
            // Force refresh on a delay to update UI
            binding.getRoot().postDelayed(() -> {
                Log.d(TAG, "Forced refresh after cell assignment");
                viewModel.forceRefreshItems();
            }, 300); // Restore delay
            
        } catch (Exception e) {
            Log.e(TAG, "Error assigning item to cell", e);
            Toast.makeText(requireContext(), "Error assigning item to cell", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onClothingItemClick(ClothingItem item) {
        Toast.makeText(requireContext(), "Clicked on: " + item.name, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        resetMoveMode();
        if (protectiveOverlay != null) {
            ((ViewGroup) protectiveOverlay.getParent()).removeView(protectiveOverlay);
            protectiveOverlay = null;
        }
        binding = null;
    }
    
    @Override
    public void onPause() {
        super.onPause();
        // Reset move mode when the fragment is paused
        if (moveMode) {
            resetMoveMode();
        }
    }

    private void saveGridSettings() {
        // Save the current grid settings to SharedPreferences
        SharedPreferences prefs = getActivity().getSharedPreferences("WardrobeSettings", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putFloat("gridLeftPercent", gridLeftPercent);
        editor.putFloat("gridTopPercent", gridTopPercent);
        editor.putFloat("gridWidthPercent", gridWidthPercent);
        editor.putFloat("gridHeightPercent", gridHeightPercent);
        editor.apply();
        
        Log.d(TAG, "Grid settings saved: left=" + gridLeftPercent + 
                ", top=" + gridTopPercent + 
                ", width=" + gridWidthPercent + 
                ", height=" + gridHeightPercent);
    }
    
    private void loadGridSettings() {
        // Load saved grid settings from SharedPreferences
        SharedPreferences prefs = getActivity().getSharedPreferences("WardrobeSettings", Context.MODE_PRIVATE);
        gridLeftPercent = prefs.getFloat("gridLeftPercent", 0.1f); // Default 10% from left
        gridTopPercent = prefs.getFloat("gridTopPercent", 0.1f);   // Default 10% from top
        gridWidthPercent = prefs.getFloat("gridWidthPercent", 0.8f); // Default 80% width
        gridHeightPercent = prefs.getFloat("gridHeightPercent", 0.7f); // Default 70% height
        
        Log.d(TAG, "Grid settings loaded: left=" + gridLeftPercent + 
                ", top=" + gridTopPercent + 
                ", width=" + gridWidthPercent + 
                ", height=" + gridHeightPercent);
    }

    private void drawResizeHandles(Canvas canvas) {
        // This method is now empty as we no longer use resize handles
        // but we keep it to avoid changing method references elsewhere
    }
    
    public boolean onTouchEvent(MotionEvent event) {
        // We'll handle all touch events in the overlay's onTouch listener
        return false;
    }
    
    @SuppressLint("ClickableViewAccessibility")
    private void setupProtectiveOverlay() {
        if (protectiveOverlay != null) {
            return; // Already set up
        }
        
        View parentView = getView();
        if (parentView == null) return;
        
        ViewGroup rootLayout = (ViewGroup) parentView;

        // Create a new overlay view that will capture touch events during grid adjustments
        protectiveOverlay = new View(getContext());
        protectiveOverlay.setBackgroundColor(Color.parseColor("#33000000")); // Semi-transparent black
        protectiveOverlay.setVisibility(View.INVISIBLE); // Initially invisible
        
        // Set layout parameters for full screen overlay
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
        
        rootLayout.addView(protectiveOverlay, params);
        
        // Set touch listener for the overlay to handle all grid adjustments
        protectiveOverlay.setOnTouchListener((v, event) -> {
            if (!isGridAdjustMode) return false;
            
            // Handle scaling gestures first
            boolean scaleHandled = scaleGestureDetector.onTouchEvent(event);
            if (scaleGestureDetector.isInProgress()) return true;
            
            // Get screen dimensions for calculation
            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            int screenHeight = getResources().getDisplayMetrics().heightPixels;
            
            // Get the raw touch coordinates 
            float x = event.getRawX();
            float y = event.getRawY();
            
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    // Store initial touch position
                    lastTouchX = x;
                    lastTouchY = y;
                    mode = MODE_NONE;
                    return true;
                    
                case MotionEvent.ACTION_POINTER_DOWN:
                    // Switch to drag mode with exactly 2 fingers
                    if (event.getPointerCount() == 2) {
                        mode = MODE_DRAG;
                        Log.d(TAG, "Two-finger drag enabled");
                    }
                    return true;
                    
                case MotionEvent.ACTION_MOVE:
                    if (mode == MODE_DRAG) {
                        // Move the grid with two fingers
                        float dx = x - lastTouchX;
                        float dy = y - lastTouchY;
                        
                        // Convert pixel movement to percentage of screen
                        float deltaXPercent = dx / screenWidth;
                        float deltaYPercent = dy / screenHeight;
                        
                        // Update grid position
                        gridLeftPercent += deltaXPercent;
                        gridTopPercent += deltaYPercent;
                        
                        // Update last touch position for next delta calculation
                        lastTouchX = x;
                        lastTouchY = y;
                        
                        // Apply the changes immediately
                        updateGridPosition();
                    }
                    return true;
                    
                case MotionEvent.ACTION_POINTER_UP:
                    // Only reset drag mode when we drop below 2 fingers
                    if (mode == MODE_DRAG && event.getPointerCount() <= 2) {
                        saveGridSettings();
                        
                        // Don't reset mode until all fingers are up
                        if (event.getPointerCount() == 1) {
                            mode = MODE_NONE;
                        }
                    }
                    return true;
                    
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (mode != MODE_NONE) {
                        saveGridSettings();
                        mode = MODE_NONE;
                    }
                    return true;
            }
            
            return true;
        });
        
        Log.d(TAG, "Protective overlay set up for pinch-zoom and drag");
    }

    // Helper method to detect if a touch is near a point
    private boolean isNearPoint(float touchX, float touchY, float pointX, float pointY, float threshold) {
        return Math.abs(touchX - pointX) < threshold && Math.abs(touchY - pointY) < threshold;
    }

    private void refreshWardrobeGrid() {
        if (getView() == null || binding == null) return;
        
        int parentWidth = ((View) binding.gridContainer.getParent()).getWidth();
        int parentHeight = ((View) binding.gridContainer.getParent()).getHeight();
        
        if (parentWidth > 0 && parentHeight > 0) {
            int gridLeft = (int) (parentWidth * gridLeftPercent);
            int gridTop = (int) (parentHeight * gridTopPercent);
            int gridWidth = (int) (parentWidth * gridWidthPercent);
            int gridHeight = (int) (parentHeight * gridHeightPercent);
            
            ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) binding.gridContainer.getLayoutParams();
            params.leftMargin = gridLeft;
            params.topMargin = gridTop;
            params.width = gridWidth;
            params.height = gridHeight;
            binding.gridContainer.setLayoutParams(params);
        }
    }

    // Update grid position directly without redrawing everything
    private void updateGridPosition() {
        // Apply minimal constraints to prevent invisible grid
        constrainGridDimensions();
        
        if (gridContainer != null && binding != null) {
            int containerWidth = getResources().getDisplayMetrics().widthPixels;
            int containerHeight = getResources().getDisplayMetrics().heightPixels;
            
            int gridLeft = (int)(containerWidth * gridLeftPercent);
            int gridTop = (int)(containerHeight * gridTopPercent);
            int gridWidth = (int)(containerWidth * gridWidthPercent);
            int gridHeight = (int)(containerHeight * gridHeightPercent);
            
            // Get and update the visual grid container
            ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) gridContainer.getLayoutParams();
            params.width = gridWidth;
            params.height = gridHeight;
            params.setMargins(gridLeft, gridTop, 0, 0);
            gridContainer.setLayoutParams(params);
            
            // Force redraw cells inside the grid to match new size
            if (viewModel.uiState.getValue() != null) {
                // Just update the views without full redraw for better performance
                ConstraintLayout cellsContainer = null;
                if (gridContainer.getChildCount() > 0 && gridContainer.getChildAt(0) instanceof ConstraintLayout) {
                    cellsContainer = (ConstraintLayout) gridContainer.getChildAt(0);
                    
                    // Get data to recalculate cell dimensions
                    List<Cell> cells = viewModel.uiState.getValue().getCells();
                    if (cells != null && !cells.isEmpty()) {
                        // Find max row and column for sizing
                        int maxRow = 0, maxCol = 0;
                        for (Cell cell : cells) {
                            maxRow = Math.max(maxRow, cell.row);
                            maxCol = Math.max(maxCol, cell.col);
                        }
                        
                        // Calculate new cell dimensions
                        int totalRows = maxRow + 1;
                        int totalCols = maxCol + 1;
                        int cellWidth = gridWidth / totalCols;
                        int cellHeight = gridHeight / totalRows;
                        
                        // Resize all cells
                        for (Cell cell : cells) {
                            if (cellViewMap.containsKey(cell.id)) {
                                MaterialCardView cellView = cellViewMap.get(cell.id);
                                
                                // Calculate new position and size
                                int leftMargin = cell.col * cellWidth;
                                int topMargin = cell.row * cellHeight;
                                
                                ConstraintLayout.LayoutParams cellParams = 
                                        (ConstraintLayout.LayoutParams) cellView.getLayoutParams();
                                cellParams.width = cellWidth * cell.colSpan;
                                cellParams.height = cellHeight * cell.rowSpan;
                                cellParams.setMargins(leftMargin, topMargin, 0, 0);
                                
                                cellView.setLayoutParams(cellParams);
                            }
                        }
                    }
                }
            }
            
            Log.d(TAG, "Grid updated: " + gridLeft + "," + gridTop + " size: " + gridWidth + "x" + gridHeight);
        }
    }

    private MaterialCardView createCellView(Context context, Cell cell) {
        Log.d(TAG, "====== CREATING CELL VIEW ======");
        Log.d(TAG, "Creating cell view for Cell ID: " + cell.id + " at Row: " + cell.row + ", Col: " + cell.col);
        
        MaterialCardView cardView = new MaterialCardView(context);
        // Make the background more opaque for better text visibility
        cardView.setCardBackgroundColor(Color.parseColor("#CCFFFFFF"));
        cardView.setRadius(8); // 8dp radius
        cardView.setCardElevation(4); // 4dp elevation
        cardView.setContentPadding(8, 8, 8, 8); // Reduce padding to maximize space
        
        // Add a visible border
        cardView.setStrokeWidth(2);
        cardView.setStrokeColor(Color.BLACK);
        
        // Create a vertical layout to hold multiple items if needed
        LinearLayout contentLayout = new LinearLayout(context);
        contentLayout.setOrientation(LinearLayout.VERTICAL);
        contentLayout.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT));
        contentLayout.setGravity(Gravity.CENTER);
        
        // Get clothing items assigned to this cell (safely handling null uiState)
        List<ClothingItem> cellItems = null;
        WardrobeUiState uiState = viewModel.uiState.getValue();
        if (uiState != null) {
            cellItems = uiState.getItemsForCell(cell.id);
            Log.d(TAG, "Cell " + cell.id + " belongs to wardrobe " + cell.wardrobeId);
            
            // IMPORTANT: Debug the itemsInCells map to find any inconsistencies
            Map<Integer, List<ClothingItem>> itemsMap = uiState.getItemsInCells();
            if (itemsMap != null) {
                Log.d(TAG, "Items map contains " + itemsMap.size() + " entries");
                if (itemsMap.containsKey(cell.id)) {
                    Log.d(TAG, "Items map contains an entry for cell " + cell.id + " with " + 
                          itemsMap.get(cell.id).size() + " items");
                } else {
                    Log.d(TAG, "Items map does NOT contain an entry for cell " + cell.id);
                }
            } else {
                Log.d(TAG, "Items map is null");
            }
            
            // Always ensure we have a valid list, even if empty
            if (cellItems == null) {
                Log.d(TAG, "Cell items list was null, creating empty list");
                cellItems = Collections.emptyList();
            }
            Log.d(TAG, "Cell " + cell.id + " has " + cellItems.size() + " items");
        } else {
            Log.d(TAG, "UI state is null, assuming empty cell");
            cellItems = Collections.emptyList();
        }
        
        // Add cell position label at the top (for debugging)
        TextView positionLabel = new TextView(context);
        if (cell.name != null && !cell.name.isEmpty()) {
            positionLabel.setText(cell.name);
        } else {
            positionLabel.setText("Cell: " + cell.id);
        }
        positionLabel.setTextColor(Color.DKGRAY);
        positionLabel.setTextSize(10); // Smaller text
        positionLabel.setGravity(Gravity.CENTER);
        contentLayout.addView(positionLabel);
        
        // Check if there are any clothing items assigned to this cell
        if (cellItems != null && !cellItems.isEmpty()) {
            Log.d(TAG, "Cell " + cell.id + " has " + cellItems.size() + " items assigned - displaying them");
            
            // Create a ScrollView to contain the item list if there are many items
            ScrollView scrollView = new ScrollView(context);
            scrollView.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0, 1.0f)); // Give weight of 1 to take available space
            
            // Create a LinearLayout to hold the list of items
            LinearLayout itemsList = new LinearLayout(context);
            itemsList.setOrientation(LinearLayout.VERTICAL);
            itemsList.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            
            // Add each item name as a TextView
            for (ClothingItem item : cellItems) {
                // Verify this item is actually assigned to this cell
                if (item.assignedCellId != null && item.assignedCellId == cell.id) {
                    TextView itemNameView = new TextView(context);
                    itemNameView.setText(item.name);
                    itemNameView.setTextColor(Color.DKGRAY);
                    itemNameView.setTextSize(14);
                    itemNameView.setPadding(4, 8, 4, 8);
                    itemNameView.setMaxLines(1);
                    itemNameView.setEllipsize(TextUtils.TruncateAt.END);
                    
                    // Add the item name to the list
                    itemsList.addView(itemNameView);
                    
                    // Add a bottom border except for the last item
                    if (cellItems.indexOf(item) < cellItems.size() - 1) {
                        View divider = new View(context);
                        divider.setBackgroundColor(Color.LTGRAY);
                        divider.setLayoutParams(new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, 1));
                        itemsList.addView(divider);
                    }
                } else {
                    Log.w(TAG, "Item " + item.id + " has assignedCellId " + item.assignedCellId + 
                          " but is in the list for cell " + cell.id + " - ignoring");
                }
            }
            
            scrollView.addView(itemsList);
            contentLayout.addView(scrollView);
        } else {
            Log.d(TAG, "Cell " + cell.id + " has no items assigned - showing empty state");
            
            // Add an empty state indicator if no items
            TextView emptyLabel = new TextView(context);
            emptyLabel.setText("Empty");
            emptyLabel.setTextColor(Color.DKGRAY);
            emptyLabel.setTextSize(14);
            emptyLabel.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0);
            params.weight = 1;
            emptyLabel.setLayoutParams(params);
            contentLayout.addView(emptyLabel);
        }

        // Determine clickability based on mode BEFORE setting listener
        boolean isClickableInCurrentMode = !isGridAdjustMode;
        cardView.setClickable(isClickableInCurrentMode);
        cardView.setFocusable(isClickableInCurrentMode);
        Log.d(TAG, "Setting cell view clickable: " + isClickableInCurrentMode + " (GridAdjustMode: " + isGridAdjustMode + ")");

        // Restore listener TO THE CARDVIEW
        cardView.setOnClickListener(v -> {
            Log.d(TAG, "Cell clicked - ID: " + cell.id + ", isGridAdjustMode: " + isGridAdjustMode + 
                  ", cellSelectionMode: " + cellSelectionMode + ", moveMode: " + moveMode);
            
            // Double-check mode just in case
            if (WardrobeViewFragment.this.isGridAdjustMode) {
                Log.d(TAG, "Ignoring cell click - currently in grid adjust mode (listener check)");
                return; // Explicitly return if in adjust mode
            }
            
            // Check if we're in move mode
            if (WardrobeViewFragment.this.moveMode && itemIdBeingMoved != -1) {
                // Move the item to the selected cell
                moveItemToCell(itemIdBeingMoved, cell.id);
                return;
            }
            
            // Explicitly check the fragment's current mode state when the listener executes
            boolean currentCellSelectionMode = WardrobeViewFragment.this.cellSelectionMode; 
            Log.d(TAG, "Listener Check: Current cellSelectionMode is " + currentCellSelectionMode);

            if (currentCellSelectionMode) {
                assignClothingToCell(cell.id);
            } else {
                // Normal mode - show bottom sheet
                Log.d(TAG, "Normal mode - showing bottom sheet for cell ID: " + cell.id);
                
                // Restore the original logic to show the bottom sheet
                ClothesInCellBottomSheet bottomSheet = ClothesInCellBottomSheet.newInstance(cell.id);
                bottomSheet.show(getChildFragmentManager(), ClothesInCellBottomSheet.TAG);
            }
        }); // End of cardView.setOnClickListener

        Log.d(TAG, "====== CELL VIEW CREATED ======");
        return cardView;
    }

    private void constrainGridDimensions() {
        // Absolutely minimal constraints to prevent collapse
        if (gridWidthPercent < 0.1f) gridWidthPercent = 0.1f;
        if (gridHeightPercent < 0.1f) gridHeightPercent = 0.1f;
        
        // Prevent the grid from becoming too large
        if (gridWidthPercent > 1.0f) gridWidthPercent = 1.0f;
        if (gridHeightPercent > 1.0f) gridHeightPercent = 1.0f;
        
        // Ensure the grid stays within screen bounds
        if (gridLeftPercent < 0) gridLeftPercent = 0;
        if (gridTopPercent < 0) gridTopPercent = 0;
        if (gridLeftPercent + gridWidthPercent > 1.0f) gridLeftPercent = 1.0f - gridWidthPercent;
        if (gridTopPercent + gridHeightPercent > 1.0f) gridTopPercent = 1.0f - gridHeightPercent;
    }

    private void setupMoveResultListener() {
        getChildFragmentManager().setFragmentResultListener(
            ClothesInCellBottomSheet.REQUEST_KEY_MOVE, 
            getViewLifecycleOwner(),
            (requestKey, result) -> {
                int itemId = result.getInt(ClothesInCellBottomSheet.RESULT_KEY_ITEM_ID_MOVE, -1);
                if (itemId != -1) {
                    // Store the item ID being moved
                    itemIdBeingMoved = itemId;
                    moveMode = true;
                    
                    // Show guidance to the user
                    Toast.makeText(requireContext(), R.string.move_item_instructions, Toast.LENGTH_LONG).show();
                    
                    // Hide the FAB during move mode
                    binding.fabAddClothing.setVisibility(View.GONE);
                    
                    // Make all cells clickable and highlight them to indicate they are valid targets
                    for (Map.Entry<Integer, MaterialCardView> entry : cellViewMap.entrySet()) {
                        MaterialCardView cellView = entry.getValue();
                        updateCellViewClickability(cellView, true);
                        
                        // Highlight the cell by changing its border color
                        cellView.setStrokeColor(Color.GREEN);
                        cellView.setStrokeWidth(4);
                    }
                }
            }
        );
    }

    // Method to handle moving an item to a cell
    private void moveItemToCell(int itemId, int cellId) {
        Log.d(TAG, "Moving item ID: " + itemId + " to cell ID: " + cellId);
        
        // Use the existing ViewModel method to move the item
        viewModel.moveClothingItem(itemId, cellId);
        
        // Show a confirmation message
        Toast.makeText(requireContext(), R.string.move_item_success, Toast.LENGTH_SHORT).show();
        
        // Reset move mode
        resetMoveMode();
    }
    
    private void resetMoveMode() {
        // Reset move state
        moveMode = false;
        itemIdBeingMoved = -1;
        
        // Show the FAB again
        binding.fabAddClothing.setVisibility(View.VISIBLE);
        
        // Remove highlights from all cells
        for (Map.Entry<Integer, MaterialCardView> entry : cellViewMap.entrySet()) {
            MaterialCardView cellView = entry.getValue();
            
            // Reset border to default
            cellView.setStrokeColor(Color.BLACK);
            cellView.setStrokeWidth(2);
        }
    }

    /**
     * Shows a dialog with template options for creating a new grid
     */
    private void showTemplateDialog() {
        if (moveMode) {
            Toast.makeText(requireContext(), R.string.move_item_cancelled, Toast.LENGTH_SHORT).show();
            resetMoveMode();
            return;
        }
        
        // Create template options
        final CharSequence[] options = {
            getString(R.string.template_2x2),
            getString(R.string.template_3x3),
            getString(R.string.template_4x4),
            getString(R.string.template_custom)
        };
        
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(requireContext());
        builder.setTitle(R.string.template_dialog_title);
        builder.setItems(options, (dialog, which) -> {
            switch (which) {
                case 0: // 2x2
                    createNewGridFromTemplate(2, 2);
                    break;
                case 1: // 3x3
                    createNewGridFromTemplate(3, 3);
                    break;
                case 2: // 4x4
                    createNewGridFromTemplate(4, 4);
                    break;
                case 3: // Custom
                    showCustomGridDialog();
                    break;
            }
        });
        builder.setNegativeButton(R.string.button_action_cancel, (dialog, which) -> dialog.dismiss());
        builder.show();
    }
    
    /**
     * Shows a dialog for entering custom grid dimensions
     */
    private void showCustomGridDialog() {
        // Create a dialog with two number inputs for rows and columns
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(requireContext());
        builder.setTitle(R.string.custom_grid_dialog_title);
        
        // Create layout for the inputs
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);
        
        // Add text label for rows
        TextView rowsLabel = new TextView(requireContext());
        rowsLabel.setText(R.string.rows_label);
        layout.addView(rowsLabel);
        
        // Add input for rows
        final android.widget.EditText rowsInput = new android.widget.EditText(requireContext());
        rowsInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        rowsInput.setText("3"); // Default value
        layout.addView(rowsInput);
        
        // Add spacing
        View spacer = new View(requireContext());
        spacer.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 20));
        layout.addView(spacer);
        
        // Add text label for columns
        TextView colsLabel = new TextView(requireContext());
        colsLabel.setText(R.string.cols_label);
        layout.addView(colsLabel);
        
        // Add input for columns
        final android.widget.EditText colsInput = new android.widget.EditText(requireContext());
        colsInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        colsInput.setText("3"); // Default value
        layout.addView(colsInput);
        
        builder.setView(layout);
        
        // Set up the buttons
        builder.setPositiveButton(R.string.button_save, (dialog, which) -> {
            try {
                int rows = Integer.parseInt(rowsInput.getText().toString().trim());
                int cols = Integer.parseInt(colsInput.getText().toString().trim());
                
                // Validate input
                if (rows < 1 || rows > 10 || cols < 1 || cols > 10) {
                    Toast.makeText(requireContext(), R.string.validation_error_range, Toast.LENGTH_SHORT).show();
                    return;
                }
                
                createNewGridFromTemplate(rows, cols);
            } catch (NumberFormatException e) {
                Toast.makeText(requireContext(), R.string.validation_error_number, Toast.LENGTH_SHORT).show();
            }
        });
        
        builder.setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.dismiss());
        
        builder.show();
    }
    
    /**
     * Creates a new grid with the specified dimensions
     */
    private void createNewGridFromTemplate(int rows, int cols) {
        // Show confirmation dialog before creating a new grid
        androidx.appcompat.app.AlertDialog.Builder confirmBuilder = new androidx.appcompat.app.AlertDialog.Builder(requireContext());
        confirmBuilder.setTitle(R.string.grid_confirm_title);
        confirmBuilder.setMessage(R.string.grid_confirm_message);
        confirmBuilder.setPositiveButton(R.string.button_yes, (dialog, which) -> {
            // Call the ViewModel to create the new grid
            viewModel.createNewGrid(wardrobeId, rows, cols);
            Toast.makeText(requireContext(), getString(R.string.new_grid_created, rows, cols), Toast.LENGTH_SHORT).show();
        });
        confirmBuilder.setNegativeButton(R.string.button_no, (dialog, which) -> dialog.dismiss());
        confirmBuilder.show();
    }
} 
