# MyWardrobe App Issue Analysis

## Current App Architecture and Functionality

### Data Model
- The app organizes clothing items in cells within wardrobes
- **Wardrobe**: A container for a grid of cells (has id, name, backgroundImageUri)
- **Cell**: A position in a grid (has id, wardrobeId, row, col, rowSpan, colSpan)
- **ClothingItem**: An item of clothing (has id, name, imageUri, assignedCellId)

### Entity Relationships
- **Wardrobe** contains many **Cells** (one-to-many, linked by wardrobeId)
- **Cell** can contain many **ClothingItems** (one-to-many, linked by assignedCellId)
- **ClothingItems** belong to a specific **Cell** through the assignedCellId field
- **ClothingItems** indirectly belong to a **Wardrobe** through the Cell they're assigned to

### UI Flow
1. User opens app and selects a wardrobe from the start screen
2. User sees a grid of cells for the selected wardrobe
3. User can tap on a cell to see clothing items assigned to that cell
4. User can add clothing items directly to a cell or move them between cells

### Key Components
- **WardrobeViewModel**: Manages the UI state, loading cells and clothing items
- **WardrobeViewFragment**: Displays the grid of cells, renders cell contents
- **ClothesInCellBottomSheet**: Shows items in a cell when tapped
- **ClothingRepository/Impl**: Manages database operations for clothing items
- **WardrobeRepository/Impl**: Manages database operations for wardrobes and cells

### Data Loading Process
1. `WardrobeViewModel.loadGrid(wardrobeId)` loads cells for the selected wardrobe
2. `WardrobeViewModel.loadItemsForCells()` loads clothing items for those cells
3. `mapItemsToCells()` organizes clothing items by their assignedCellId
4. The UI state (WardrobeUiState) is updated with cells and mapped items
5. When a cell is tapped, `ClothesInCellBottomSheet` fetches items for that specific cell

## Current Issue

### Problem Description
Clothing items are appearing in cells they are not assigned to, creating confusion and incorrect display of items.

### Symptoms
1. A cell shows clothing items that should belong to a different cell
2. When tapping on a cell with incorrectly shown items, the bottom sheet may not show those items
3. After adding a new clothing item to a cell, it may appear in multiple cells

### Technical Details of the Issue

#### Problem at the Data Mapping Level
1. We recently changed the UI from showing clothing item images to showing just text names
2. The issue started after this UI change, but the problem is not in the UI rendering itself

#### Current Cell View Creation
```java
// In WardrobeViewFragment.createCellView():
List<ClothingItem> cellItems = uiState.getItemsForCell(cell.id);
// ...later in the UI rendering code:
for (ClothingItem item : cellItems) {
    // Display item name
}
```

#### Current Cell Item Retrieval
```java
// In WardrobeUiState:
public List<ClothingItem> getItemsForCell(int cellId) {
    return itemsInCells.getOrDefault(cellId, Collections.emptyList());
}
```

#### Current Items-to-Cells Mapping
```java
// In WardrobeViewModel:
private Map<Integer, List<ClothingItem>> mapItemsToCells(List<ClothingItem> allItems) {
    Map<Integer, List<ClothingItem>> map = new HashMap<>();
    if (allItems != null) {
        for (ClothingItem item : allItems) {
            if (item.assignedCellId != null) {
                map.computeIfAbsent(item.assignedCellId, k -> new ArrayList<>()).add(item);
            }
        }
    }
    return map;
}
```

### Core Observations
1. **Item Assignments**: ClothingItems have an assignedCellId field that should link them to a single cell
2. **Data Integrity**: Even with our validation checks, items still appear in the wrong cells
3. **Wardrobe Separation**: We've updated code to use wardrobe-specific queries, but issues persist
4. **Consistent Mismatch**: The same items consistently appear in the wrong places, suggesting this isn't random

### Hypothetical Root Causes
1. **Cell ID Collisions**: Different wardrobes might have cells with the same IDs, causing confusion
2. **Stale UI State**: The UI may not be properly refreshing after item assignment changes
3. **Database Schema**: The relationship between ClothingItems and Cells might have issues
4. **Query Issues**: Database queries may not correctly filter by both cell ID and wardrobe ID
5. **Object References**: Shared objects or references might cause state bleeding between cells

### Attempted Fixes
1. Updated `loadItemsForCells()` to use `getClothingItemsForWardrobe()` instead of `getAllClothingItems()`
2. Added validation in `createCellView()` to ensure items shown have the correct assignedCellId
3. Added validation in `ClothesInCellBottomSheet.fetchAndDisplayItems()` to verify item cell assignment
4. Enhanced the `getClothingItemsInCell()` method to perform additional validation
5. Modified `resetGridContents()` to use the more specific `clearAssignmentsForWardrobe()` method

### Current Debugging Focus
We need to determine if:
1. The data is correct in the database but incorrectly mapped to UI
2. The data is incorrect in the database (assignedCellId values wrong)
3. The UI state is not properly reflecting changes in the data
4. There's a deeper architectural issue with how items relate to cells

## Next Steps for Investigation

1. **Database Inspection**: Directly examine the database to verify cell assignments
2. **Comprehensive Logging**: Add extensive logging throughout the item assignment process 
3. **UI Refresh Logic**: Review how and when the UI state is updated
4. **Cell ID Generation**: Investigate how cell IDs are generated and if uniqueness is maintained across wardrobes
5. **Item Assignment Process**: Trace through the exact sequence when assigning an item to a cell
6. **Alternative UI Approach**: Consider alternative ways to display items that might bypass the issue
