package com.mywardrobe.ui.wardrobe;

import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.model.ClothingItem;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Represents the combined UI state for the wardrobe screen, including both the
 * cell structure and the mapping of clothing items within those cells.
 * This class is immutable.
 */
public class WardrobeUiState {
    private final List<Cell> cells;
    // Map from Cell ID to list of clothing items in that cell
    private final Map<Integer, List<ClothingItem>> itemsInCells;

    public WardrobeUiState(List<Cell> cells, Map<Integer, List<ClothingItem>> itemsInCells) {
        this.cells = cells != null ? cells : Collections.emptyList();
        this.itemsInCells = itemsInCells != null ? itemsInCells : Collections.emptyMap();
    }

    /**
     * Gets the list of cells defining the wardrobe structure.
     * @return An immutable list of {@link Cell} objects.
     */
    public List<Cell> getCells() {
        return cells;
    }

    /**
     * Gets the map linking cell IDs to the list of clothing items contained within them.
     * @return An immutable map where keys are cell IDs and values are lists of {@link ClothingItem}.
     */
    public Map<Integer, List<ClothingItem>> getItemsInCells() {
        return itemsInCells;
    }

    /**
     * Gets the list of clothing items assigned to a specific cell.
     * @param cellId The ID of the cell.
     * @return A list of {@link ClothingItem} objects assigned to the cell, or an empty list if none.
     */
    public List<ClothingItem> getItemsForCell(int cellId) {
        return itemsInCells.getOrDefault(cellId, Collections.emptyList());
    }

    /**
     * Checks if the UI state represents an empty or uninitialized wardrobe (no cells defined).
     * @return true if the cell list is empty, false otherwise.
     */
    public boolean isEmpty() {
        return cells.isEmpty();
    }
} 