package com.mywardrobe.ui.wardrobe;

import android.net.Uri;
import android.util.Log;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.model.ClothingItem;
import com.mywardrobe.data.repository.ClothingRepository;
import com.mywardrobe.data.repository.WardrobeRepository;
import com.mywardrobe.util.Event;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * ViewModel for the Wardrobe screen (`WardrobeFragment`).
 * Handles loading grid structure, clothing items, managing selection state,
 * and processing user actions like merge, split, reset, assign, and move items.
 */
@HiltViewModel
public class WardrobeViewModel extends ViewModel {

    private static final String TAG = "WardrobeViewModel";

    private final WardrobeRepository wardrobeRepository;
    private final ClothingRepository clothingRepository;
    private final CompositeDisposable disposables = new CompositeDisposable();

    // Backing property for the combined grid and clothing state
    private final MutableLiveData<WardrobeUiState> _uiState = new MutableLiveData<>(new WardrobeUiState(null, null));
    /** LiveData representing the complete state of the wardrobe UI (cells and items). */
    public LiveData<WardrobeUiState> uiState = _uiState;
    
    // Added cell LiveData for WardrobeViewFragment
    private final MutableLiveData<List<Cell>> _cells = new MutableLiveData<>();
    public LiveData<List<Cell>> cells = _cells;

    // Backing property for errors
    private final MutableLiveData<String> _error = new MutableLiveData<>();
    /** LiveData for displaying error messages to the user. */
    public LiveData<String> error = _error;

    // Backing property for general messages/events (e.g., grid saved)
    private final MutableLiveData<String> _message = new MutableLiveData<>();
    /** LiveData for displaying informational messages to the user. */
    public LiveData<String> message = _message;

    // --- Selection State ---
    private final MutableLiveData<Set<Integer>> _selectedCellIds = new MutableLiveData<>(new HashSet<>());
    /** LiveData holding the set of currently selected cell IDs. */
    public LiveData<Set<Integer>> selectedCellIds = _selectedCellIds;
    // ----------------------

    // Backing property for unassigned clothing items
    private final MutableLiveData<List<ClothingItem>> _unassignedItems = new MutableLiveData<>();
    /** LiveData holding the list of clothing items currently not assigned to any cell. */
    public LiveData<List<ClothingItem>> unassignedItems = _unassignedItems;

    // Backing property for single events like showing the assignment sheet
    // Using SingleLiveEvent or similar pattern recommended for navigation/one-off events
    private final MutableLiveData<Event<Integer>> _showAssignSheetEvent = new MutableLiveData<>();
    /** Single-fire event LiveData to trigger showing the assignment sheet for a specific cell ID. */
    public LiveData<Event<Integer>> showAssignSheetEvent = _showAssignSheetEvent;

    // --- Background Image ---
    private final MutableLiveData<String> _backgroundImageUri = new MutableLiveData<>();
    /** LiveData holding the URI to the wardrobe background image. */
    public LiveData<String> backgroundImageUri = _backgroundImageUri;
    // ----------------------

    @Inject
    public WardrobeViewModel(WardrobeRepository wardrobeRepository, ClothingRepository clothingRepository) {
        this.wardrobeRepository = wardrobeRepository;
        this.clothingRepository = clothingRepository;
    }

    /**
     * Loads the wardrobe grid structure and associated clothing items for the given wardrobe ID.
     * Updates the `uiState` and `unassignedItems` LiveData.
     *
     * @param wardrobeId The ID of the wardrobe to load.
     */
    public void loadGrid(int wardrobeId) {
        clearSelection();
        Log.d(TAG, "Loading grid and items for wardrobeId: " + wardrobeId);

        // Load the wardrobe details (background image, etc.)
        loadWardrobeDetails(wardrobeId);

        // First ensure we get fresh cell data
        wardrobeRepository.loadGridState(wardrobeId)
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                cells -> {
                    Log.d(TAG, "Received " + cells.size() + " cells from database");
                    _cells.setValue(cells);
                    
                    // After cells are loaded, fetch all items
                    loadItemsForCells(cells, wardrobeId);
                },
                error -> {
                    Log.e(TAG, "Error loading cells", error);
                    _error.setValue("Error loading cells: " + error.getMessage());
                }
            );
    }

    private void loadItemsForCells(List<Cell> cells, int wardrobeId) {
        Log.d(TAG, "Loading items for " + cells.size() + " cells in wardrobe " + wardrobeId);
        
        // Combine fetching wardrobe-specific items and unassigned items
        disposables.add(Single.zip(
            clothingRepository.getClothingItemsForWardrobe(wardrobeId)
                .firstOrError()
                .doOnSuccess(items -> Log.d(TAG, "Loaded " + items.size() + " total clothing items for wardrobe " + wardrobeId))
                .subscribeOn(Schedulers.io()),
            clothingRepository.getUnassignedClothingItems()
                .doOnSuccess(items -> Log.d(TAG, "Loaded " + items.size() + " unassigned items"))
                .subscribeOn(Schedulers.io()),
            (wardrobeItems, unassigned) -> {
                Log.d(TAG, "Processing items to map to cells for wardrobe " + wardrobeId);
                
                // Map items to cells
                Map<Integer, List<ClothingItem>> itemsInCellsMap = mapItemsToCells(wardrobeItems);
                
                // Return the update object
                return new WardrobeStateUpdate(
                    new WardrobeUiState(cells, itemsInCellsMap), 
                    unassigned, 
                    cells
                );
            }
        )
        .observeOn(AndroidSchedulers.mainThread())
        .subscribe(
            update -> {
                Log.d(TAG, "Successfully loaded WardrobeUiState and unassigned items.");
                _uiState.setValue(update.uiState);
                _unassignedItems.setValue(update.unassignedItems);
            },
            throwable -> {
                Log.e(TAG, "Error loading items for cells", throwable);
                _error.setValue("Error loading items: " + throwable.getMessage());
                // Set empty state on error
                _uiState.setValue(new WardrobeUiState(cells, Collections.emptyMap()));
                _unassignedItems.setValue(Collections.emptyList());
            }
        ));
    }

    // Helper class to return multiple results from zip
    private static class WardrobeStateUpdate {
        final WardrobeUiState uiState;
        final List<ClothingItem> unassignedItems;
        final List<Cell> cells;

        WardrobeStateUpdate(WardrobeUiState uiState, List<ClothingItem> unassignedItems, List<Cell> cells) {
            this.uiState = uiState;
            this.unassignedItems = unassignedItems;
            this.cells = cells;
        }
    }

    private Map<Integer, List<ClothingItem>> mapItemsToCells(List<ClothingItem> allItems) {
        Map<Integer, List<ClothingItem>> map = new HashMap<>();
        if (allItems != null) {
            Log.d(TAG, "=============== MAPPING ITEMS TO CELLS ===============");
            Log.d(TAG, "Mapping " + allItems.size() + " clothing items to cells");
            
            // Log all items and their assigned cell IDs for debugging
            int itemsWithCellId = 0;
            int itemsWithoutCellId = 0;
            
            for (ClothingItem item : allItems) {
                Log.d(TAG, "Item " + item.id + " '" + item.name + "' has assignedCellId: " + 
                      (item.assignedCellId != null ? item.assignedCellId : "null"));
                
                if (item.assignedCellId != null) {
                    // Add debugging to check if the assignedCellId is a valid Integer
                    int currentAssignedCellId = item.assignedCellId; // Capture the value
                    Log.d(TAG, "  - Item " + item.id + " ('" + item.name + "') has captured assignedCellId: " + currentAssignedCellId);
                    Log.d(TAG, "  - Adding item " + item.id + " to map under key: " + currentAssignedCellId);
                    try {
                        map.computeIfAbsent(currentAssignedCellId, k -> {
                            Log.d(TAG, "    - Creating new list for key: " + currentAssignedCellId);
                            return new ArrayList<>();
                        }).add(item);
                        // Log the state of the list immediately after adding
                        List<ClothingItem> listForKey = map.get(currentAssignedCellId);
                        Log.d(TAG, "    - List for key " + currentAssignedCellId + " now contains " + listForKey.size() + " items.");
                        // Optional: Log item IDs in the list
                        // String itemIdsInList = listForKey.stream().map(i -> String.valueOf(i.id)).collect(Collectors.joining(", "));
                        // Log.d(TAG, "      - Item IDs in list: [" + itemIdsInList + "]");
                        
                        Log.d(TAG, "  - Added to cell " + currentAssignedCellId); // Updated log to use captured value
                        itemsWithCellId++;
                    } catch (Exception e) {
                        Log.e(TAG, "  - ERROR adding item " + item.id + " to cell map for key " + currentAssignedCellId + ": " + e.getMessage(), e);
                    }
                } else {
                    Log.d(TAG, "  - Not assigned to any cell");
                    itemsWithoutCellId++;
                }
            }
            
            Log.d(TAG, "Items with cell assignments: " + itemsWithCellId);
            Log.d(TAG, "Items without cell assignments: " + itemsWithoutCellId);
        } else {
            Log.w(TAG, "mapItemsToCells received null item list");
        }
        
        Log.d(TAG, "Created mapping with " + map.size() + " cell entries");
        // Log each cell and the number of items assigned to it
        for (Map.Entry<Integer, List<ClothingItem>> entry : map.entrySet()) {
            Log.d(TAG, "Cell " + entry.getKey() + " has " + entry.getValue().size() + " items");
            for (ClothingItem item : entry.getValue()) {
                Log.d(TAG, "  - Item: " + item.id + " '" + item.name + "'");
            }
        }
        Log.d(TAG, "====================================================");
        
        return map;
    }

    /**
     * Creates a new grid with the specified dimensions, saves it, and reloads the UI state.
     *
     * @param wardrobeId The ID to assign to the new grid.
     * @param rows   The number of rows.
     * @param cols   The number of columns.
     */
    public void createNewGrid(int wardrobeId, int rows, int cols) {
        clearSelection();
        List<Cell> newCells = generateGridCells(wardrobeId, rows, cols);
        Log.d(TAG, "Creating new grid with " + rows + "x" + cols + " cells.");
        disposables.add(wardrobeRepository.saveGridState(wardrobeId, newCells)
                .subscribeOn(Schedulers.io())
                // After saving, reload the combined state
                .andThen(Single.defer(() -> // Defer ensures this runs after completion
                        Single.zip(
                            Single.just(newCells), // Use the newly generated cells
                            clothingRepository.getClothingItemsForWardrobe(wardrobeId)
                                .firstOrError() // Get only wardrobe-specific items
                                .subscribeOn(Schedulers.io()), 
                            clothingRepository.getUnassignedClothingItems().subscribeOn(Schedulers.io()), // Refetch unassigned
                             (cells, wardrobeItems, unassigned) -> new WardrobeStateUpdate(new WardrobeUiState(cells, mapItemsToCells(wardrobeItems)), unassigned, cells)
                        )
                ))
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        update -> {
                            Log.d(TAG, "New grid created and state updated.");
                            _message.setValue("Grid created successfully.");
                            _uiState.setValue(update.uiState);
                            _unassignedItems.setValue(update.unassignedItems);
                            _cells.setValue(update.cells);
                        },
                        throwable -> {
                            Log.e(TAG, "Error creating new grid", throwable);
                             _error.setValue("Error saving grid: " + throwable.getMessage());
                        }
                )
        );
    }

    // --- Selection Methods ---
    /**
     * Toggles the selection state for a given cell ID.
     * If the cell is selected, it becomes unselected, and vice-versa.
     *
     * @param cellId The ID of the cell to toggle.
     */
    public void toggleCellSelection(int cellId) {
        Set<Integer> currentSelection = _selectedCellIds.getValue();
        if (currentSelection == null) {
            currentSelection = new HashSet<>();
        }

        if (currentSelection.contains(cellId)) {
            currentSelection.remove(cellId);
        } else {
            currentSelection.add(cellId);
        }
        // PostValue if called from background thread, setValue if on main
        _selectedCellIds.setValue(new HashSet<>(currentSelection)); // Post a new set to trigger observer
    }

    /**
     * Clears the current cell selection.
     */
    public void clearSelection() {
        _selectedCellIds.setValue(new HashSet<>());
    }

    /**
     * Gets the list of {@link Cell} objects currently selected based on `selectedCellIds`.
     * @return A list of selected Cell objects.
     */
    public List<Cell> getSelectedCells() {
        List<Cell> selected = new ArrayList<>();
        WardrobeUiState currentState = _uiState.getValue();
        Set<Integer> selectedIds = _selectedCellIds.getValue();

        if (currentState != null && !currentState.isEmpty() && selectedIds != null && !selectedIds.isEmpty()) {
            for (Cell cell : currentState.getCells()) {
                if (selectedIds.contains(cell.id)) {
                    selected.add(cell);
                }
            }
        }
        return selected;
    }
    // ------------------------

    // --- Merge Logic ---
    /**
     * Merges the currently selected cells into a single larger cell.
     * Posts an error if the selection is invalid (less than 2 cells or not rectangular).
     * Saves the updated grid state and reloads the UI.
     *
     * @param wardrobeId The ID of the wardrobe being edited.
     */
    public void mergeSelectedCells(int wardrobeId) {
        List<Cell> selectedCells = getSelectedCells();
        WardrobeUiState currentState = _uiState.getValue();

        if (currentState == null || currentState.isEmpty() || selectedCells.size() < 2) {
            _error.setValue("Select at least two cells to merge.");
            return;
        }

        // Validate selection for merging
        if (!canMerge(selectedCells)) {
            _error.setValue("Selected cells cannot be merged (must form a rectangle).");
            return;
        }

        // Calculate new cell properties
        int minRow = Integer.MAX_VALUE, minCol = Integer.MAX_VALUE;
        int maxRow = Integer.MIN_VALUE, maxCol = Integer.MIN_VALUE;
        for (Cell cell : selectedCells) {
            minRow = Math.min(minRow, cell.row);
            minCol = Math.min(minCol, cell.col);
            maxRow = Math.max(maxRow, cell.row + cell.rowSpan - 1);
            maxCol = Math.max(maxCol, cell.col + cell.colSpan - 1);
        }

        Cell mergedCell = new Cell();
        mergedCell.wardrobeId = wardrobeId;
        mergedCell.row = minRow;
        mergedCell.col = minCol;
        mergedCell.rowSpan = maxRow - minRow + 1;
        mergedCell.colSpan = maxCol - minCol + 1;

        // Create new grid list
        List<Cell> currentGrid = currentState.getCells();
        List<Cell> newGridState = new ArrayList<>(currentGrid);
        newGridState.removeAll(selectedCells); // Remove old cells
        newGridState.add(mergedCell); // Add the new merged cell

        // Save the new state and reload combined state
        clearSelection();
        Log.d(TAG, "Merging cells.");
        disposables.add(wardrobeRepository.saveGridState(wardrobeId, newGridState)
                .subscribeOn(Schedulers.io())
                .andThen(Single.defer(() ->
                        Single.zip(
                             Single.just(newGridState), // Use the updated cell list
                            clothingRepository.getAllClothingItems().subscribeOn(Schedulers.io()),
                            clothingRepository.getUnassignedClothingItems().subscribeOn(Schedulers.io()),
                             (cells, allItems, unassigned) -> new WardrobeStateUpdate(new WardrobeUiState(cells, mapItemsToCells(allItems)), unassigned, cells)
                        )
                ))
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        update -> {
                            Log.d(TAG, "Cells merged and state updated.");
                            _message.setValue("Cells merged successfully.");
                            _uiState.setValue(update.uiState); // Update combined state
                            _unassignedItems.setValue(update.unassignedItems);
                            _cells.setValue(update.cells);
                        },
                        throwable -> {
                            Log.e(TAG, "Error merging cells", throwable);
                             _error.setValue("Error merging cells: " + throwable.getMessage());
                        }
                )
        );
    }

    /**
     * Checks if the provided list of selected cells can be merged (form a contiguous rectangle).
     *
     * @param selectedCells The list of cells to check.
     * @return true if the cells can be merged, false otherwise.
     */
    public boolean canMerge(List<Cell> selectedCells) {
        if (selectedCells == null || selectedCells.size() < 2) {
            return false;
        }
        // Find bounds
        int minRow = Integer.MAX_VALUE, minCol = Integer.MAX_VALUE;
        int maxRow = Integer.MIN_VALUE, maxCol = Integer.MIN_VALUE;
        int totalArea = 0;
        for (Cell cell : selectedCells) {
            minRow = Math.min(minRow, cell.row);
            minCol = Math.min(minCol, cell.col);
            maxRow = Math.max(maxRow, cell.row + cell.rowSpan - 1);
            maxCol = Math.max(maxCol, cell.col + cell.colSpan - 1);
            totalArea += cell.rowSpan * cell.colSpan;
        }
        // Check if total area matches the bounding box area
        int boundingBoxWidth = maxCol - minCol + 1;
        int boundingBoxHeight = maxRow - minRow + 1;
        return totalArea == (boundingBoxWidth * boundingBoxHeight);
    }
    // -------------------

    // --- Split Logic ---
    public enum SplitOrientation { VERTICAL, HORIZONTAL }

    /**
     * Splits the currently selected single cell either vertically or horizontally.
     * Posts an error if the selection is invalid (not exactly one cell) or the cell cannot be split further.
     * Saves the updated grid state and reloads the UI.
     *
     * @param wardrobeId   The ID of the wardrobe being edited.
     * @param orientation The {@link SplitOrientation} (VERTICAL or HORIZONTAL).
     */
    public void splitCell(int wardrobeId, SplitOrientation orientation) {
        List<Cell> selectedCells = getSelectedCells();
        WardrobeUiState currentState = _uiState.getValue();

        if (currentState == null || currentState.isEmpty() || selectedCells.size() != 1) {
            _error.setValue("Select exactly one cell to split.");
            return;
        }

        Cell cellToSplit = selectedCells.get(0);

        // Validate if the cell can be split in the desired orientation
        if ((orientation == SplitOrientation.VERTICAL && cellToSplit.colSpan <= 1) ||
            (orientation == SplitOrientation.HORIZONTAL && cellToSplit.rowSpan <= 1)) {
            _error.setValue("Cell cannot be split further in this orientation.");
            return;
        }

        // Calculate properties of the new cells
        List<Cell> newSplitCells = new ArrayList<>();
        if (orientation == SplitOrientation.VERTICAL) {
            int newColSpan = cellToSplit.colSpan / 2;
            Cell cell1 = new Cell();
            cell1.wardrobeId = wardrobeId;
            cell1.row = cellToSplit.row;
            cell1.col = cellToSplit.col;
            cell1.rowSpan = cellToSplit.rowSpan;
            cell1.colSpan = newColSpan;
            newSplitCells.add(cell1);

            Cell cell2 = new Cell();
            cell2.wardrobeId = wardrobeId;
            cell2.row = cellToSplit.row;
            cell2.col = cellToSplit.col + newColSpan;
            cell2.rowSpan = cellToSplit.rowSpan;
            cell2.colSpan = cellToSplit.colSpan - newColSpan; // Remainder
            newSplitCells.add(cell2);
        } else { // HORIZONTAL
            int newRowSpan = cellToSplit.rowSpan / 2;
            Cell cell1 = new Cell();
            cell1.wardrobeId = wardrobeId;
            cell1.row = cellToSplit.row;
            cell1.col = cellToSplit.col;
            cell1.rowSpan = newRowSpan;
            cell1.colSpan = cellToSplit.colSpan;
            newSplitCells.add(cell1);

            Cell cell2 = new Cell();
            cell2.wardrobeId = wardrobeId;
            cell2.row = cellToSplit.row + newRowSpan;
            cell2.col = cellToSplit.col;
            cell2.rowSpan = cellToSplit.rowSpan - newRowSpan; // Remainder
            cell2.colSpan = cellToSplit.colSpan;
            newSplitCells.add(cell2);
        }

        // Create new grid list
        List<Cell> currentGrid = currentState.getCells();
        List<Cell> newGridState = new ArrayList<>(currentGrid);
        newGridState.remove(cellToSplit); // Remove old cell
        newGridState.addAll(newSplitCells); // Add the new split cells

        // Save the new state and reload combined state
        clearSelection();
        Log.d(TAG, "Splitting cell.");
         disposables.add(wardrobeRepository.saveGridState(wardrobeId, newGridState)
                .subscribeOn(Schedulers.io())
                 .andThen(Single.defer(() ->
                         Single.zip(
                             Single.just(newGridState), // Use the updated cell list
                             clothingRepository.getAllClothingItems().subscribeOn(Schedulers.io()),
                            clothingRepository.getUnassignedClothingItems().subscribeOn(Schedulers.io()),
                             (cells, allItems, unassigned) -> new WardrobeStateUpdate(new WardrobeUiState(cells, mapItemsToCells(allItems)), unassigned, cells)
                         )
                 ))
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        update -> {
                            Log.d(TAG, "Cell split and state updated.");
                            _message.setValue("Cell split successfully.");
                             _uiState.setValue(update.uiState); // Update combined state
                             _unassignedItems.setValue(update.unassignedItems);
                             _cells.setValue(update.cells);
                        },
                        throwable -> {
                            Log.e(TAG, "Error splitting cell", throwable);
                            _error.setValue("Error splitting cell: " + throwable.getMessage());
                        }
                )
        );
    }

    /**
     * Checks if the currently selected single cell can be split in the given orientation.
     *
     * @param orientation The desired split orientation.
     * @return true if the cell can be split, false otherwise.
     */
    public boolean canSplit(SplitOrientation orientation) {
        List<Cell> selectedCells = getSelectedCells();
        if (selectedCells == null || selectedCells.size() != 1) {
            return false;
        }
        Cell cell = selectedCells.get(0);
        return (orientation == SplitOrientation.VERTICAL && cell.colSpan > 1) ||
               (orientation == SplitOrientation.HORIZONTAL && cell.rowSpan > 1);
    }
    // -----------------

    // --- Reset Grid Contents ---
    /**
     * Resets the grid contents by unassigning all clothing items
     * currently assigned to cells within that wardrobe. The grid structure itself remains unchanged.
     * Reloads the UI state after completion.
     *
     * @param wardrobeId The ID of the wardrobe whose contents should be reset.
     */
    public void resetGridContents(int wardrobeId) {
        Log.d(TAG, "Resetting grid contents for wardrobeId: " + wardrobeId);
        // Get current cells
        WardrobeUiState current = _uiState.getValue();
        if (current == null || current.getCells().isEmpty()) {
            _message.setValue("Grid is empty, nothing to reset.");
            return;
        }

        // Use the wardrobe-specific clear method
        disposables.add(clothingRepository.clearAssignmentsForWardrobe(wardrobeId)
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread()) // Switch back for UI updates
            .doFinally(() -> loadGrid(wardrobeId)) // Reload the grid state regardless of success/failure
            .subscribe(
                () -> {
                    Log.d(TAG, "Successfully unassigned all items for wardrobe: " + wardrobeId);
                    _message.setValue("Grid contents reset successfully.");
                },
                throwable -> {
                    Log.e(TAG, "Error resetting grid contents", throwable);
                    _error.setValue("Error resetting contents: " + throwable.getMessage());
                }
            )
        );
    }
    // -------------------------

    // --- Assignment Logic ---
    /**
     * Assigns a specific clothing item to a specific cell.
     * Updates the database and reloads the UI state.
     *
     * @param clothingItemId The ID of the {@link ClothingItem} to assign.
     * @param cellId         The ID of the target {@link Cell}.
     */
    public void assignClothingItemToCell(int clothingItemId, int cellId) {
        Log.d(TAG, "Assigning item " + clothingItemId + " to cell " + cellId);
        disposables.add(clothingRepository.updateCellAssignment(clothingItemId, cellId)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .doFinally(() -> loadGrid(getCurrentWardrobeId())) // Reload state after update
                .subscribe(
                        () -> _message.setValue("Item assigned."),
                        throwable -> {
                            Log.e(TAG, "Error assigning item", throwable);
                            _error.setValue("Failed to assign item: " + throwable.getMessage());
                        }
                )
        );
    }

    // Called from ClothesInCellBottomSheet when "Unassign" is chosen
    public void unassignClothingItem(int itemId) {
        Log.d(TAG, "Unassigning item ID: " + itemId);
        disposables.add(clothingRepository.updateCellAssignment(itemId, null)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread()) // Observe on main thread for potential UI feedback
                .subscribe(
                        () -> {
                            Log.d(TAG, "Successfully unassigned item ID: " + itemId);
                            // Optional: Show a message
                            // _message.setValue("Item unassigned.");
                            // Data should update automatically via observers
                        },
                        throwable -> {
                            Log.e(TAG, "Error unassigning clothing item", throwable);
                            _error.setValue("Error unassigning item: " + throwable.getMessage());
                        }
                )
        );
    }

    // Called from ClothesInCellBottomSheet after delete confirmation
    public void deleteClothingItem(ClothingItem item) {
        Log.d(TAG, "Deleting item ID: " + item.id + " Name: " + item.name);

        // Store URI before deleting item from DB
        String imageUriString = item.imageUri;

        disposables.add(clothingRepository.deleteClothingItem(item)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        () -> {
                            Log.d(TAG, "Successfully deleted item ID: " + item.id + " from DB.");
                            // Attempt to delete associated image file
                            deleteImageFile(imageUriString);
                            // Optional: Show message
                            // _message.setValue("Item '/" + item.name + "/' deleted.");
                        },
                        throwable -> {
                            Log.e(TAG, "Error deleting clothing item from DB", throwable);
                            _error.setValue("Error deleting item: " + throwable.getMessage());
                        }
                )
        );
    }

    private void deleteImageFile(String uriString) {
        if (uriString == null || uriString.isEmpty()) {
            Log.w(TAG, "Image URI is null or empty, cannot delete file.");
            return;
        }

        try {
            Uri imageUri = Uri.parse(uriString);
            // Ensure it's a file URI (content URIs won't work here)
            if ("file".equalsIgnoreCase(imageUri.getScheme())) {
                String path = imageUri.getPath();
                if (path != null) {
                    File imageFile = new File(path);
                    if (imageFile.exists()) {
                        if (imageFile.delete()) {
                            Log.d(TAG, "Successfully deleted image file: " + path);
                        } else {
                            Log.w(TAG, "Failed to delete image file: " + path);
                        }
                    } else {
                        Log.w(TAG, "Image file not found, cannot delete: " + path);
                    }
                } else {
                     Log.w(TAG, "Could not get path from file URI: " + uriString);
                }
            } else {
                Log.w(TAG, "URI scheme is not 'file', cannot delete directly: " + uriString);
                // Handle other schemes if necessary (e.g., ContentResolver delete for content URIs)
            }
        } catch (Exception e) {
            // Catch potential parsing errors or other exceptions
            Log.e(TAG, "Error parsing or deleting image file for URI: " + uriString, e);
        }
    }

    // Refactored to explicitly unassign then assign
    public void moveClothingItem(int itemId, int targetCellId) {
        Log.d(TAG, "Moving item ID: " + itemId + " to cell ID: " + targetCellId);

        // Explicitly unassign from any previous cell first, then assign to the new one
        disposables.add(clothingRepository.updateCellAssignment(itemId, null) // Unassign first
                .subscribeOn(Schedulers.io())
                .andThen(clothingRepository.updateCellAssignment(itemId, targetCellId)) // Then assign to new cell
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        () -> {
                            Log.d(TAG, "Successfully moved item ID: " + itemId + " to cell ID: " + targetCellId);
                            // Optionally trigger a message or rely on Flowable to update UI
                            // _message.setValue("Item moved.");
                            // Data should reload automatically via observers
                        },
                        throwable -> {
                            Log.e(TAG, "Error moving clothing item", throwable);
                            _error.setValue("Error moving item: " + throwable.getMessage());
                        }
                )
        );
    }

    /**
     * Posts an event to {@link #showAssignSheetEvent} to request showing the
     * bottom sheet for assigning an item to the specified cell, but only if the cell is empty.
     *
     * @param cellId The ID of the cell to potentially assign an item to.
     */
    public void requestAssignSheet(int cellId) {
        // Check if the cell is actually empty before showing?
        WardrobeUiState current = _uiState.getValue();
        boolean isEmpty = true;
        if (current != null) {
            isEmpty = current.getItemsForCell(cellId).isEmpty();
        }

        if (isEmpty) {
            _showAssignSheetEvent.setValue(new Event<>(cellId));
        } else {
            _message.setValue("Cell already contains items."); // Or handle differently
        }
    }

    // Helper to get current wardrobe ID (assuming only one wardrobe is loaded)
    public int getCurrentWardrobeId() {
        WardrobeUiState current = _uiState.getValue();
        if (current != null && !current.isEmpty()) {
            // Assuming all cells in the loaded state belong to the same wardrobe
            return current.getCells().get(0).wardrobeId;
        }
        return 1; // Default or throw error
    }
    // ----------------------

    private List<Cell> generateGridCells(int wardrobeId, int rows, int cols) {
        List<Cell> cells = new ArrayList<>(rows * cols);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Cell cell = new Cell(); // Use default constructor
                cell.wardrobeId = wardrobeId; // Will be overridden by repo, but good practice
                cell.row = r;
                cell.col = c;
                cell.rowSpan = 1;
                cell.colSpan = 1;
                cells.add(cell);
            }
        }
        // Note: Since Room auto-generates IDs on insert, these initial cells won't have IDs
        // until after they are saved and reloaded.
        return cells;
    }

    private void loadWardrobeDetails(int wardrobeId) {
        disposables.add(
            wardrobeRepository.getWardrobeById(wardrobeId)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                    wardrobe -> {
                        Log.d(TAG, "Loaded wardrobe details: " + wardrobe.name);
                        _backgroundImageUri.setValue(wardrobe.backgroundImageUri);
                    },
                    throwable -> {
                        Log.e(TAG, "Error loading wardrobe details", throwable);
                        _error.setValue("Error loading wardrobe: " + throwable.getMessage());
                    }
                )
        );
    }

    /**
     * Forces a refresh of the clothing items without reloading the grid layout
     */
    public void forceRefreshItems() {
        Log.d(TAG, "Forcing refresh of clothing items");
        List<Cell> currentCells = _cells.getValue();
        if (currentCells != null && !currentCells.isEmpty()) {
            int wardrobeId = currentCells.get(0).wardrobeId;
            
            Log.d(TAG, "Refreshing items for wardrobe ID: " + wardrobeId);
            
            // Use a more targeted approach to maintain stability
            disposables.add(
                clothingRepository.getClothingItemsForWardrobe(wardrobeId)
                    .firstOrError()
                    .subscribeOn(Schedulers.io())
                    .map(wardrobeItems -> {
                        // Map items to their cells
                        Map<Integer, List<ClothingItem>> itemsMap = mapItemsToCells(wardrobeItems);
                        Log.d(TAG, "Mapped " + wardrobeItems.size() + " clothing items to cells for wardrobe " + wardrobeId);
                        return new WardrobeUiState(currentCells, itemsMap);
                    })
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(
                        newState -> {
                            Log.d(TAG, "Successfully refreshed clothing items state");
                            _uiState.setValue(newState);
                        },
                        error -> {
                            Log.e(TAG, "Error refreshing clothing items", error);
                            _error.setValue("Error refreshing items: " + error.getMessage());
                        }
                    )
            );
        } else {
            Log.e(TAG, "Cannot refresh items: No cells loaded");
        }
    }

    /**
     * Updates a cell's custom name.
     * 
     * @param cellId The ID of the cell to update
     * @param name The new name for the cell
     */
    public void updateCellName(int cellId, String name) {
        Log.d(TAG, "Updating name for cell ID: " + cellId + " to: '" + name + "'");
        
        disposables.add(
            wardrobeRepository.getCell(cellId)
                .subscribeOn(Schedulers.io())
                .flatMapCompletable(cell -> {
                    cell.name = name;
                    return wardrobeRepository.updateCell(cell);
                })
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                    () -> {
                        Log.d(TAG, "Successfully updated cell name");
                        // Refresh to show the updated name
                        if (_uiState.getValue() != null && _uiState.getValue().getCells() != null) {
                            // Update the cell name in our current state
                            List<Cell> currentCells = new ArrayList<>(_uiState.getValue().getCells());
                            for (Cell cell : currentCells) {
                                if (cell.id == cellId) {
                                    cell.name = name;
                                    break;
                                }
                            }
                            // Update the UI state
                            _cells.setValue(currentCells);
                            // Update the full state including items
                            _uiState.setValue(new WardrobeUiState(
                                currentCells, 
                                _uiState.getValue().getItemsInCells()
                            ));
                        }
                    },
                    throwable -> {
                        Log.e(TAG, "Error updating cell name", throwable);
                        _error.setValue("Failed to update cell name: " + throwable.getMessage());
                    }
                )
        );
    }

    /**
     * Gets a cell by its ID.
     * 
     * @param cellId The ID of the cell to retrieve
     * @return A Single that emits the Cell
     */
    public Single<Cell> getCell(int cellId) {
        return wardrobeRepository.getCell(cellId);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.clear(); // Clear subscriptions when ViewModel is destroyed
    }
} 