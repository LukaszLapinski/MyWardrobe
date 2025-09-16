package com.mywardrobe.ui.wardrobe;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.Observer;

import com.mywardrobe.data.model.Cell;
import com.mywardrobe.data.model.ClothingItem;
import com.mywardrobe.data.repository.ClothingRepository;
import com.mywardrobe.data.repository.WardrobeRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;

import io.reactivex.rxjava3.android.plugins.RxAndroidPlugins;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.plugins.RxJavaPlugins;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.reactivex.rxjava3.core.Completable;

import static org.mockito.Mockito.*;
import static org.junit.Assert.*; // Import assert methods

public class WardrobeViewModelTest {

    // Rule to execute LiveData tasks synchronously
    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    @Mock
    private WardrobeRepository mockWardrobeRepository;

    @Mock
    private ClothingRepository mockClothingRepository;

    @Mock
    private Observer<WardrobeUiState> mockUiStateObserver;

    @Mock
    private Observer<List<ClothingItem>> mockUnassignedObserver;

    @Mock
    private Observer<String> mockErrorObserver;

    @Mock
    private Observer<String> mockMessageObserver;

    @Mock
    private Observer<Set<Integer>> mockSelectionObserver; // Observer for selection

    @Mock
    private Observer<Event<Integer>> mockAssignSheetObserver;

    @Captor
    private ArgumentCaptor<WardrobeUiState> uiStateCaptor;

    @Captor
    private ArgumentCaptor<List<ClothingItem>> unassignedCaptor;

    @Captor
    private ArgumentCaptor<Set<Integer>> selectionCaptor;

    @Captor
    private ArgumentCaptor<Event<Integer>> assignSheetCaptor;

    private WardrobeViewModel viewModel;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Override RxJava schedulers for synchronous execution in tests
        RxJavaPlugins.setIoSchedulerHandler(scheduler -> Schedulers.trampoline());
        RxAndroidPlugins.setMainThreadSchedulerHandler(scheduler -> Schedulers.trampoline());

        viewModel = new WardrobeViewModel(mockWardrobeRepository, mockClothingRepository);
        viewModel.uiState.observeForever(mockUiStateObserver);
        viewModel.unassignedItems.observeForever(mockUnassignedObserver);
        viewModel.error.observeForever(mockErrorObserver);
        viewModel.message.observeForever(mockMessageObserver);
        viewModel.selectedCellIds.observeForever(mockSelectionObserver);
        viewModel.showAssignSheetEvent.observeForever(mockAssignSheetObserver);
    }

    @After
    public void tearDown() {
        // Reset RxJava schedulers after test
        RxJavaPlugins.reset();
        RxAndroidPlugins.reset();
    }

    @Test
    public void loadGrid_success_updatesUiStateAndUnassignedItems() {
        int gridId = 1;
        Cell cell1 = new Cell(gridId, 0, 0); cell1.id = 10;
        List<Cell> cells = Collections.singletonList(cell1);
        ClothingItem item1 = new ClothingItem(); item1.id = 1; item1.assignedCellId = 10;
        ClothingItem item2 = new ClothingItem(); item2.id = 2; item2.assignedCellId = null;
        List<ClothingItem> allItems = Arrays.asList(item1, item2);
        List<ClothingItem> unassignedItems = Collections.singletonList(item2);

        when(mockWardrobeRepository.loadGridState(eq(gridId))).thenReturn(Single.just(cells));
        when(mockClothingRepository.getAllClothingItems()).thenReturn(Single.just(allItems));
        when(mockClothingRepository.getUnassignedClothingItems()).thenReturn(Single.just(unassignedItems));

        viewModel.loadGrid(gridId);

        verify(mockUiStateObserver).onChanged(uiStateCaptor.capture());
        WardrobeUiState capturedState = uiStateCaptor.getValue();
        assertEquals(1, capturedState.getCells().size());
        assertEquals(10, capturedState.getCells().get(0).id);
        assertEquals(1, capturedState.getItemsForCell(10).size());
        assertEquals(1, capturedState.getItemsForCell(10).get(0).id);

        verify(mockUnassignedObserver).onChanged(unassignedCaptor.capture());
        List<ClothingItem> capturedUnassigned = unassignedCaptor.getValue();
        assertEquals(1, capturedUnassigned.size());
        assertEquals(2, capturedUnassigned.get(0).id);

        verify(mockErrorObserver, never()).onChanged(any());
    }

    @Test
    public void loadGrid_repoError_updatesErrorAndSetsEmptyState() {
        int gridId = 1;
        Throwable testError = new RuntimeException("Load failed");
        when(mockWardrobeRepository.loadGridState(eq(gridId))).thenReturn(Single.error(testError));
        // Assume other repos would also fail or not be called, test one failure path
        when(mockClothingRepository.getAllClothingItems()).thenReturn(Single.just(Collections.emptyList()));
        when(mockClothingRepository.getUnassignedClothingItems()).thenReturn(Single.just(Collections.emptyList()));

        viewModel.loadGrid(gridId);

        verify(mockErrorObserver).onChanged(eq("Error loading wardrobe: " + testError.getMessage()));

        verify(mockUiStateObserver).onChanged(uiStateCaptor.capture());
        assertTrue(uiStateCaptor.getValue().isEmpty());

        verify(mockUnassignedObserver).onChanged(unassignedCaptor.capture());
        assertTrue(unassignedCaptor.getValue().isEmpty());
    }

    @Test
    public void createNewGrid_success_savesAndUpdatesState() {
        int gridId = 1, rows = 2, cols = 2;
        // Mock generation and saving
        when(mockWardrobeRepository.saveGridState(eq(gridId), any(List.class))).thenReturn(Completable.complete());
        // Mock reloading data after save
        when(mockClothingRepository.getAllClothingItems()).thenReturn(Single.just(Collections.emptyList()));
        when(mockClothingRepository.getUnassignedClothingItems()).thenReturn(Single.just(Collections.emptyList()));

        viewModel.createNewGrid(gridId, rows, cols);

        // Verify save was called
        verify(mockWardrobeRepository).saveGridState(eq(gridId), any(List.class));
        // Verify state was updated (new cells, empty items)
        verify(mockUiStateObserver, times(2)).onChanged(uiStateCaptor.capture()); // Initial + Update
        WardrobeUiState finalState = uiStateCaptor.getAllValues().get(1);
        assertEquals(4, finalState.getCells().size()); // 2x2 grid
        assertTrue(finalState.getItemsInCells().isEmpty());
        verify(mockUnassignedObserver, times(2)).onChanged(Collections.emptyList()); // Initial + Update
        verify(mockMessageObserver).onChanged("Grid created successfully.");
        verify(mockErrorObserver, never()).onChanged(any());
    }

    @Test
    public void createNewGrid_saveFailure_updatesErrorLiveData() {
        int gridId = 1;
        int rows = 2;
        int cols = 2;
        String errorMessage = "Save failed";
        Throwable expectedError = new RuntimeException(errorMessage);
        when(mockWardrobeRepository.saveGridState(eq(gridId), anyList()))
                .thenReturn(Completable.error(expectedError));
        viewModel.createNewGrid(gridId, rows, cols);
        verify(mockWardrobeRepository).saveGridState(eq(gridId), anyList());
        verify(mockErrorObserver).onChanged("Error saving grid: " + errorMessage);
        verify(mockMessageObserver, never()).onChanged(anyString());
        verify(mockUiStateObserver, never()).onChanged(any(WardrobeUiState.class));
        verify(mockUnassignedObserver, never()).onChanged(any());
    }

    // --- Selection Tests ---
    @Test
    public void toggleCellSelection_addsAndRemoves() {
        viewModel.toggleCellSelection(10); // Select 10
        verify(mockSelectionObserver).onChanged(selectionCaptor.capture());
        assertEquals(Set.of(10), selectionCaptor.getValue());

        viewModel.toggleCellSelection(20); // Select 20
        verify(mockSelectionObserver, times(2)).onChanged(selectionCaptor.capture());
        assertEquals(Set.of(10, 20), selectionCaptor.getValue());

        viewModel.toggleCellSelection(10); // Deselect 10
        verify(mockSelectionObserver, times(3)).onChanged(selectionCaptor.capture());
        assertEquals(Set.of(20), selectionCaptor.getValue());

        viewModel.toggleCellSelection(20); // Deselect 20
        verify(mockSelectionObserver, times(4)).onChanged(selectionCaptor.capture());
        assertTrue(selectionCaptor.getValue().isEmpty());
    }

    @Test
    public void clearSelection_clearsLiveData() {
        viewModel.toggleCellSelection(15); // Select something
        verify(mockSelectionObserver).onChanged(selectionCaptor.capture());
        assertFalse(selectionCaptor.getValue().isEmpty());

        viewModel.clearSelection(); // Clear
        verify(mockSelectionObserver, times(2)).onChanged(selectionCaptor.capture());
        assertTrue(selectionCaptor.getValue().isEmpty());
    }
    // ----------------------

    // --- Merge Tests ---
    @Test
    public void mergeSelectedCells_notEnoughSelected_postsError() {
        viewModel.mergeSelectedCells(1);
        verify(mockErrorObserver).onChanged("Select at least two cells to merge.");
        verify(mockWardrobeRepository, never()).saveGridState(anyInt(), anyList());
    }

    @Test
    public void mergeSelectedCells_invalidSelection_postsError() {
        // Simulate grid state
        List<Cell> currentGrid = Arrays.asList(
            createCell(1, 0, 0, 1, 1), createCell(2, 0, 1, 1, 1),
            createCell(3, 1, 0, 1, 1), createCell(4, 1, 2, 1, 1) // Cell 4 is not adjacent
        );
        viewModel.uiState.setValue(new WardrobeUiState(currentGrid, Collections.emptyMap()));

        // Select non-rectangular cells (1 and 4)
        viewModel.toggleCellSelection(1);
        viewModel.toggleCellSelection(4);

        viewModel.mergeSelectedCells(1);
        verify(mockErrorObserver).onChanged("Selected cells cannot be merged (must form a rectangle).");
        verify(mockWardrobeRepository, never()).saveGridState(anyInt(), anyList());
    }

    @Test
    public void mergeSelectedCells_validSelection_savesAndReloadsState() {
        int gridId = 1;
        Cell cell1 = new Cell(gridId, 0, 0); cell1.id = 10;
        Cell cell2 = new Cell(gridId, 0, 1); cell2.id = 11;
        WardrobeUiState initialState = new WardrobeUiState(Arrays.asList(cell1, cell2), Collections.emptyMap());
        viewModel.uiState.setValue(initialState); // Set initial state
        viewModel.selectedCellIds.setValue(new HashSet<>(Arrays.asList(10, 11))); // Set selection

        when(mockWardrobeRepository.saveGridState(eq(gridId), any(List.class))).thenReturn(Completable.complete());
        when(mockClothingRepository.getAllClothingItems()).thenReturn(Single.just(Collections.emptyList()));
        when(mockClothingRepository.getUnassignedClothingItems()).thenReturn(Single.just(Collections.emptyList()));

        viewModel.mergeSelectedCells(gridId);

        verify(mockWardrobeRepository).saveGridState(eq(gridId), any(List.class));
        // Verify reload happened (getAllClothingItems called again)
        verify(mockClothingRepository, times(1)).getAllClothingItems(); // Called during reload
        verify(mockUiStateObserver, times(2)).onChanged(any(WardrobeUiState.class)); // Initial + Reload
        verify(mockUnassignedObserver, times(2)).onChanged(any()); // Initial + Reload
        verify(mockMessageObserver).onChanged("Cells merged successfully.");
    }

    @Test
    public void mergeSelectedCells_saveFailure_postsError() {
        int gridId = 1;
        Cell cell1 = createCell(1, 0, 0, 1, 1);
        Cell cell2 = createCell(2, 0, 1, 1, 1);
        List<Cell> currentGrid = new ArrayList<>(Arrays.asList(cell1, cell2));

        viewModel.uiState.setValue(new WardrobeUiState(currentGrid, Collections.emptyMap()));
        viewModel.selectedCellIds.setValue(new HashSet<>(Arrays.asList(1, 2)));

        // Mock save failure
        String errorMessage = "Save failed during merge";
        Throwable expectedError = new RuntimeException(errorMessage);
        when(mockWardrobeRepository.saveGridState(eq(gridId), anyList()))
                .thenReturn(Completable.error(expectedError));

        // Call merge
        viewModel.mergeSelectedCells(gridId);

        // Verify save was called
        verify(mockWardrobeRepository).saveGridState(eq(gridId), anyList());

        // Verify error message
        verify(mockErrorObserver).onChanged("Error merging cells: " + errorMessage);
        verify(mockMessageObserver, never()).onChanged(anyString());
        verify(mockUiStateObserver, never()).onChanged(any(WardrobeUiState.class));
        verify(mockUnassignedObserver, never()).onChanged(any());

        // Verify selection cleared (attempted merge still clears selection)
        verify(mockSelectionObserver, times(3)).onChanged(selectionCaptor.capture());
        assertTrue(selectionCaptor.getValue().isEmpty());
    }
    // -------------------

    // --- Split Tests ---
    @Test
    public void splitCell_noSelection_postsError() {
        viewModel.splitCell(1, WardrobeViewModel.SplitOrientation.VERTICAL);
        verify(mockErrorObserver).onChanged("Select exactly one cell to split.");
        verify(mockWardrobeRepository, never()).saveGridState(anyInt(), anyList());
    }

    @Test
    public void splitCell_multipleSelection_postsError() {
        viewModel.toggleCellSelection(1);
        viewModel.toggleCellSelection(2);
        viewModel.splitCell(1, WardrobeViewModel.SplitOrientation.VERTICAL);
        verify(mockErrorObserver).onChanged("Select exactly one cell to split.");
        verify(mockwardrobeRepository, never()).saveGridState(anyInt(), anyList());
    }

    @Test
    public void splitCell_cannotSplitVertically_postsError() {
        Cell cell = createCell(1, 0, 0, 1, 1); // Width 1
        viewModel.uiState.setValue(new WardrobeUiState(Collections.singletonList(cell), Collections.emptyMap()));
        viewModel.toggleCellSelection(1);

        viewModel.splitCell(1, WardrobeViewModel.SplitOrientation.VERTICAL);
        verify(mockErrorObserver).onChanged("Cannot split vertically (width is 1).");
        verify(mockwardrobeRepository, never()).saveGridState(anyInt(), anyList());
    }

    @Test
    public void splitCell_cannotSplitHorizontally_postsError() {
        Cell cell = createCell(1, 0, 0, 1, 1); // Height 1
        viewModel.uiState.setValue(new WardrobeUiState(Collections.singletonList(cell), Collections.emptyMap()));
        viewModel.toggleCellSelection(1);

        viewModel.splitCell(1, WardrobeViewModel.SplitOrientation.HORIZONTAL);
        verify(mockErrorObserver).onChanged("Cannot split horizontally (height is 1).");
        verify(mockwardrobeRepository, never()).saveGridState(anyInt(), anyList());
    }

    @Test
    public void splitCell_verticalSplit_savesCorrectState() {
        int gridId = 1;
        Cell cellToSplit = createCell(1, 0, 0, 1, 2); // 1x2 cell
        Cell otherCell = createCell(2, 1, 0, 1, 2);
        List<Cell> currentGrid = new ArrayList<>(Arrays.asList(cellToSplit, otherCell));

        viewModel.uiState.setValue(new WardrobeUiState(currentGrid, Collections.emptyMap()));
        viewModel.toggleCellSelection(1);

        // Mock save success
        when(mockWardrobeRepository.saveGridState(eq(gridId), any(List.class)))
                .thenReturn(Completable.complete());

        viewModel.splitCell(gridId, WardrobeViewModel.SplitOrientation.VERTICAL);

        // Verify save call and new state
        verify(mockwardrobeRepository).saveGridState(eq(gridId), any(List.class));
        List<Cell> savedState = uiStateCaptor.getValue().getCells();
        assertEquals(3, savedState.size()); // Removed 1, added 2
        assertFalse(savedState.contains(cellToSplit));
        assertTrue(savedState.contains(otherCell));

        Cell cellLeft = null, cellRight = null;
        for(Cell c : savedState) {
            if(c.row == 0 && c.col == 0) cellLeft = c;
            if(c.row == 0 && c.col == 1) cellRight = c;
        }
        assertNotNull(cellLeft);
        assertNotNull(cellRight);
        assertEquals(1, cellLeft.rowSpan);
        assertEquals(1, cellLeft.colSpan);
        assertEquals(1, cellRight.rowSpan);
        assertEquals(1, cellRight.colSpan); // 2 - 1 = 1

        // Verify success message and state update
        verify(mockMessageObserver).onChanged("Cell split successfully.");
        verify(mockUiStateObserver).onChanged(uiStateCaptor.capture());
        verify(mockErrorObserver, never()).onChanged(anyString());

        // Verify selection cleared
        verify(mockSelectionObserver, times(2)).onChanged(selectionCaptor.capture()); // Select 1, clear on split
        assertTrue(selectionCaptor.getValue().isEmpty());
    }

    @Test
    public void splitCell_horizontalSplit_savesCorrectState() {
         int gridId = 1;
        Cell cellToSplit = createCell(1, 0, 0, 2, 1); // 2x1 cell
        Cell otherCell = createCell(2, 0, 1, 2, 1);
        List<Cell> currentGrid = new ArrayList<>(Arrays.asList(cellToSplit, otherCell));

        viewModel.uiState.setValue(new WardrobeUiState(currentGrid, Collections.emptyMap()));
        viewModel.toggleCellSelection(1);

        // Mock save success
        when(mockwardrobeRepository.saveGridState(eq(gridId), any(List.class)))
                .thenReturn(Completable.complete());

        viewModel.splitCell(gridId, WardrobeViewModel.SplitOrientation.HORIZONTAL);

        // Verify save call and new state
        verify(mockwardrobeRepository).saveGridState(eq(gridId), any(List.class));
        List<Cell> savedState = uiStateCaptor.getValue().getCells();
        assertEquals(3, savedState.size());
        assertFalse(savedState.contains(cellToSplit));
        assertTrue(savedState.contains(otherCell));

        Cell cellTop = null, cellBottom = null;
        for(Cell c : savedState) {
            if(c.row == 0 && c.col == 0) cellTop = c;
            if(c.row == 1 && c.col == 0) cellBottom = c;
        }
        assertNotNull(cellTop);
        assertNotNull(cellBottom);
        assertEquals(1, cellTop.rowSpan);
        assertEquals(1, cellTop.colSpan);
        assertEquals(1, cellBottom.rowSpan); // 2 - 1 = 1
        assertEquals(1, cellBottom.colSpan);

        verify(mockMessageObserver).onChanged("Cell split successfully.");
        verify(mockUiStateObserver).onChanged(uiStateCaptor.capture());
        verify(mockErrorObserver, never()).onChanged(anyString());
        verify(mockSelectionObserver, times(2)).onChanged(selectionCaptor.capture());
        assertTrue(selectionCaptor.getValue().isEmpty());
    }

    @Test
    public void splitCell_saveFailure_postsError() {
        int gridId = 1;
        Cell cellToSplit = createCell(1, 0, 0, 1, 2);
        viewModel.uiState.setValue(new WardrobeUiState(Collections.singletonList(cellToSplit), Collections.emptyMap()));
        viewModel.toggleCellSelection(1);

        String errorMessage = "Save failed during split";
        Throwable expectedError = new RuntimeException(errorMessage);
        when(mockwardrobeRepository.saveGridState(eq(gridId), any(List.class)))
                .thenReturn(Completable.error(expectedError));

        viewModel.splitCell(gridId, WardrobeViewModel.SplitOrientation.VERTICAL);

        verify(mockwardrobeRepository).saveGridState(eq(gridId), any(List.class));
        verify(mockErrorObserver).onChanged("Error splitting cell: " + errorMessage);
        verify(mockMessageObserver, never()).onChanged(anyString());
        verify(mockUiStateObserver, never()).onChanged(any(WardrobeUiState.class));
        verify(mockSelectionObserver, times(2)).onChanged(selectionCaptor.capture());
        assertTrue(selectionCaptor.getValue().isEmpty()); // Selection still cleared
    }
    // -------------------

    // --- Reset Contents Tests ---
    @Test
    public void resetGridContents_itemsInGrid_unassignsItemsAndReloads() {
        int gridId = 1;
        Cell cell1 = new Cell(gridId, 0, 0); cell1.id = 10;
        Cell cell2 = new Cell(gridId, 0, 1); cell2.id = 11;
        ClothingItem item1 = new ClothingItem(); item1.id = 1; item1.assignedCellId = 10;
        ClothingItem item2 = new ClothingItem(); item2.id = 2; item2.assignedCellId = 11;
        ClothingItem item3 = new ClothingItem(); item3.id = 3; item3.assignedCellId = 99; // Different cell/grid
        ClothingItem item4 = new ClothingItem(); item4.id = 4; item4.assignedCellId = null; // Unassigned
        List<ClothingItem> allItems = Arrays.asList(item1, item2, item3, item4);
        List<Cell> initialCells = Arrays.asList(cell1, cell2);
        WardrobeUiState initialState = new WardrobeUiState(initialCells, Map.of(10, List.of(item1), 11, List.of(item2)));

        viewModel.uiState.setValue(initialState);

        when(mockClothingRepository.getAllClothingItems()).thenReturn(Single.just(allItems));
        when(mockClothingRepository.updateCellAssignment(eq(1), eq(null))).thenReturn(Completable.complete());
        when(mockClothingRepository.updateCellAssignment(eq(2), eq(null))).thenReturn(Completable.complete());
        // Mocks for reload after reset
        when(mockwardrobeRepository.loadGridState(eq(gridId))).thenReturn(Single.just(initialCells)); // Assume cells don't change
        when(mockClothingRepository.getUnassignedClothingItems()).thenReturn(Single.just(Arrays.asList(item1, item2, item4))); // item1, item2 now unassigned

        viewModel.resetGridContents(gridId);

        verify(mockClothingRepository).updateCellAssignment(1, null);
        verify(mockClothingRepository).updateCellAssignment(2, null);
        verify(mockClothingRepository, never()).updateCellAssignment(eq(3), any()); // item3 not in grid
        verify(mockClothingRepository, never()).updateCellAssignment(eq(4), any()); // item4 already unassigned

        verify(mockMessageObserver).onChanged("Grid contents reset successfully.");
        // Verify reload was triggered by checking repo calls again
        verify(mockwardrobeRepository, times(1)).loadGridState(gridId);
        verify(mockClothingRepository, times(2)).getAllClothingItems(); // Initial fetch + fetch in reset
    }

    // --- Assignment Tests ---
    @Test
    public void assignClothingItemToCell_callsRepoAndUpdateState() {
        int itemId = 5;
        int cellId = 15;
        int gridId = 1; // Assume current grid is 1
        // Mock initial state setup for getCurrentGridId
        Cell cell = new Cell(gridId, 0, 0); cell.id = cellId;
        viewModel.uiState.setValue(new WardrobeUiState(Collections.singletonList(cell), Collections.emptyMap()));

        when(mockClothingRepository.updateCellAssignment(eq(itemId), eq(cellId))).thenReturn(Completable.complete());
        // Mock reload
        when(mockwardrobeRepository.loadGridState(eq(gridId))).thenReturn(Single.just(Collections.singletonList(cell)));
        when(mockClothingRepository.getAllClothingItems()).thenReturn(Single.just(Collections.emptyList()));
        when(mockClothingRepository.getUnassignedClothingItems()).thenReturn(Single.just(Collections.emptyList()));

        viewModel.assignClothingItemToCell(itemId, cellId);

        verify(mockClothingRepository).updateCellAssignment(itemId, cellId);
        verify(mockMessageObserver).onChanged("Item assigned.");
        verify(mockwardrobeRepository, times(1)).loadGridState(gridId); // Verify reload triggered
    }

    @Test
    public void unassignClothingItem_callsRepoAndUpdateState() {
        int itemId = 6;
        int gridId = 1; // Assume current grid is 1
        Cell cell = new Cell(gridId, 0, 0); cell.id = 20;
        viewModel.uiState.setValue(new WardrobeUiState(Collections.singletonList(cell), Collections.emptyMap()));

        when(mockClothingRepository.updateCellAssignment(eq(itemId), eq(null))).thenReturn(Completable.complete());
        // Mock reload
        when(mockwardrobeRepository.loadGridState(eq(gridId))).thenReturn(Single.just(Collections.singletonList(cell)));
        when(mockClothingRepository.getAllClothingItems()).thenReturn(Single.just(Collections.emptyList()));
        when(mockClothingRepository.getUnassignedClothingItems()).thenReturn(Single.just(Collections.emptyList()));

        viewModel.unassignClothingItem(itemId);

        verify(mockClothingRepository).updateCellAssignment(itemId, null);
        verify(mockMessageObserver).onChanged("Item unassigned.");
        verify(mockwardrobeRepository, times(1)).loadGridState(gridId); // Verify reload triggered
    }

    @Test
    public void requestAssignSheet_emptyCell_postsEvent() {
        int cellId = 10;
        // Set state where cell 10 is empty
        viewModel.uiState.setValue(new WardrobeUiState(Collections.singletonList(new Cell(1,0,0){{id=cellId;}}), Collections.emptyMap()));

        viewModel.requestAssignSheet(cellId);

        verify(mockAssignSheetObserver).onChanged(assignSheetCaptor.capture());
        Event<Integer> event = assignSheetCaptor.getValue();
        assertNotNull(event);
        assertEquals(Integer.valueOf(cellId), event.peekContent());
        assertFalse(event.hasBeenHandled()); // Check it hasn't been handled yet
    }

    @Test
    public void requestAssignSheet_nonEmptyCell_postsMessage() {
        int cellId = 11;
        ClothingItem item = new ClothingItem(); item.id = 1;
        // Set state where cell 11 has an item
        viewModel.uiState.setValue(new WardrobeUiState(
                Collections.singletonList(new Cell(1,0,0){{id=cellId;}}),
                Map.of(cellId, List.of(item))
        ));

        viewModel.requestAssignSheet(cellId);

        verify(mockAssignSheetObserver, never()).onChanged(any());
        verify(mockMessageObserver).onChanged("Cell already contains items.");
    }

    @Test
    public void moveClothingItem_callsRepoUpdateAssignmentAndReloads() {
        int itemId = 7;
        Integer targetCellId = 25;
        int gridId = 1;
        Cell cell = new Cell(gridId, 0, 0); cell.id = 20; // Mock cell for getting gridId
        viewModel.uiState.setValue(new WardrobeUiState(Collections.singletonList(cell), Collections.emptyMap()));

        when(mockClothingRepository.updateCellAssignment(eq(itemId), eq(targetCellId))).thenReturn(Completable.complete());
        // Mock reload
        when(mockwardrobeRepository.loadGridState(eq(gridId))).thenReturn(Single.just(Collections.singletonList(cell)));
        when(mockClothingRepository.getAllClothingItems()).thenReturn(Single.just(Collections.emptyList()));
        when(mockClothingRepository.getUnassignedClothingItems()).thenReturn(Single.just(Collections.emptyList()));

        viewModel.moveClothingItem(itemId, targetCellId);

        verify(mockClothingRepository).updateCellAssignment(itemId, targetCellId);
        verify(mockMessageObserver).onChanged("Item moved.");
        verify(mockwardrobeRepository, times(1)).loadGridState(gridId); // Verify reload triggered
    }

    @Test
    public void moveClothingItem_toNullCellId_unassignsAndReloads() {
        int itemId = 8;
        Integer targetCellId = null; // Dropped outside grid
        int gridId = 1;
        Cell cell = new Cell(gridId, 0, 0); cell.id = 20;
        viewModel.uiState.setValue(new WardrobeUiState(Collections.singletonList(cell), Collections.emptyMap()));

        when(mockClothingRepository.updateCellAssignment(eq(itemId), eq(targetCellId))).thenReturn(Completable.complete());
        // Mock reload
        when(mockwardrobeRepository.loadGridState(eq(gridId))).thenReturn(Single.just(Collections.singletonList(cell)));
        when(mockClothingRepository.getAllClothingItems()).thenReturn(Single.just(Collections.emptyList()));
        when(mockClothingRepository.getUnassignedClothingItems()).thenReturn(Single.just(Collections.emptyList()));

        viewModel.moveClothingItem(itemId, targetCellId);

        verify(mockClothingRepository).updateCellAssignment(itemId, targetCellId);
        verify(mockMessageObserver).onChanged("Item unassigned.");
        verify(mockwardrobeRepository, times(1)).loadGridState(gridId); // Verify reload triggered
    }

    // Helper to create cells with IDs for testing
    private Cell createCell(int id, int r, int c, int rSpan, int cSpan) {
        Cell cell = new Cell(1, r, c);
        cell.id = id;
        cell.rowSpan = rSpan;
        cell.colSpan = cSpan;
        return cell;
    }
} 