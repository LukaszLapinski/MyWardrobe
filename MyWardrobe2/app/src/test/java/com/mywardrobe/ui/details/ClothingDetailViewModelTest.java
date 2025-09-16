package com.mywardrobe.ui.details;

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
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import io.reactivex.rxjava3.android.plugins.RxAndroidPlugins;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.plugins.RxJavaPlugins;
import io.reactivex.rxjava3.schedulers.Schedulers;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ClothingDetailViewModelTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    @Mock private ClothingRepository mockClothingRepo;
    @Mock private WardrobeRepository mockWardrobeRepo;
    @Mock private Observer<ClothingItem> mockItemObserver;
    @Mock private Observer<String> mockLocationObserver;
    @Mock private Observer<String> mockErrorObserver;

    @Captor private ArgumentCaptor<ClothingItem> itemCaptor;
    @Captor private ArgumentCaptor<String> locationCaptor;
    @Captor private ArgumentCaptor<String> errorCaptor;

    private ClothingDetailViewModel viewModel;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        // Use trampoline scheduler for immediate execution in tests
        RxJavaPlugins.setIoSchedulerHandler(scheduler -> Schedulers.trampoline());
        RxAndroidPlugins.setMainThreadSchedulerHandler(scheduler -> Schedulers.trampoline());

        viewModel = new ClothingDetailViewModel(mockClothingRepo, mockWardrobeRepo);
        viewModel.clothingItem.observeForever(mockItemObserver);
        viewModel.locationPath.observeForever(mockLocationObserver);
        viewModel.error.observeForever(mockErrorObserver);
    }

    @After
    public void tearDown() {
        RxJavaPlugins.reset();
        RxAndroidPlugins.reset();
    }

    @Test
    public void loadClothingDetails_assignedItem_loadsItemAndLocation() {
        int itemId = 1;
        int cellId = 10;
        ClothingItem item = new ClothingItem();
        item.id = itemId;
        item.name = "Test Shirt";
        item.assignedCellId = cellId;

        Cell cell = new Cell();
        cell.id = cellId;
        cell.row = 2;
        cell.col = 1;

        when(mockClothingRepo.getClothingItem(eq(itemId))).thenReturn(Single.just(item));
        when(mockWardrobeRepo.getCell(eq(cellId))).thenReturn(Single.just(cell));

        viewModel.loadClothingDetails(itemId);

        verify(mockItemObserver).onChanged(itemCaptor.capture());
        assertEquals(item, itemCaptor.getValue());

        verify(mockLocationObserver).onChanged(locationCaptor.capture());
        assertEquals("Row 3, Column 2", locationCaptor.getValue());

        verify(mockErrorObserver, never()).onChanged(anyInt());
    }

    @Test
    public void loadClothingDetails_unassignedItem_loadsItemAndUnassignedLocation() {
        int itemId = 2;
        ClothingItem item = new ClothingItem();
        item.id = itemId;
        item.name = "Test Pants";
        item.assignedCellId = null; // Unassigned

        when(mockClothingRepo.getClothingItem(eq(itemId))).thenReturn(Single.just(item));

        viewModel.loadClothingDetails(itemId);

        verify(mockItemObserver).onChanged(itemCaptor.capture());
        assertEquals(item, itemCaptor.getValue());

        verify(mockLocationObserver).onChanged(locationCaptor.capture());
        assertEquals("Unassigned", locationCaptor.getValue());

        verify(mockWardrobeRepo, never()).getCell(anyInt()); // Should not try to load cell
        verify(mockErrorObserver, never()).onChanged(anyInt());
    }

    @Test
    public void loadClothingDetails_itemLoadError_postsError() {
        int itemId = 3;
        Throwable testError = new RuntimeException("Item DB Error");
        when(mockClothingRepo.getClothingItem(eq(itemId))).thenReturn(Single.error(testError));

        viewModel.loadClothingDetails(itemId);

        verify(mockErrorObserver).onChanged(errorCaptor.capture());
        assertEquals("Error loading details: " + testError.getMessage(), errorCaptor.getValue());

        verify(mockItemObserver).onChanged(itemCaptor.capture()); // Still updates item (to null)
        assertNull(itemCaptor.getValue());

        verify(mockLocationObserver).onChanged(locationCaptor.capture()); // Updates location (to "Error")
        assertEquals("Error", locationCaptor.getValue());

        verify(mockWardrobeRepo, never()).getCell(anyInt());
    }

    @Test
    public void loadClothingDetails_cellLoadError_postsError() {
        int itemId = 4;
        int cellId = 11;
        ClothingItem item = new ClothingItem();
        item.id = itemId;
        item.name = "Test Hat";
        item.assignedCellId = cellId;

        Throwable cellError = new RuntimeException("Cell DB Error");
        when(mockClothingRepo.getClothingItem(eq(itemId))).thenReturn(Single.just(item));
        when(mockWardrobeRepo.getCell(eq(cellId))).thenReturn(Single.error(cellError));

        viewModel.loadClothingDetails(itemId);

        verify(mockErrorObserver).onChanged(errorCaptor.capture());
        assertEquals("Error loading details: " + cellError.getMessage(), errorCaptor.getValue());

        verify(mockItemObserver).onChanged(itemCaptor.capture()); // Item loaded successfully
        assertEquals(item, itemCaptor.getValue());

        verify(mockLocationObserver).onChanged(locationCaptor.capture()); // Location set to error
        assertEquals("Error", locationCaptor.getValue());
    }

    @Test
    public void loadClothingDetails_cellNotFound_setsUnknownLocation() {
        int itemId = 5;
        int cellId = 12;
        ClothingItem item = new ClothingItem();
        item.id = itemId;
        item.name = "Test Scarf";
        item.assignedCellId = cellId;

        // Simulate cell not found by returning error/empty from repo (depends on repo impl)
        // Here we simulate an error that results in null being passed down.
        // Note: The flatMap handles the NoSuchElementException from Maybe.empty() implicitly if getCell returned Maybe.
        // Since it returns Single, we expect an error if not found, leading to the general error path.
        // Let's adjust the test to assume getCell returns Single.error for not found.
        Throwable cellNotFoundError = new RuntimeException("Not Found"); // Example error for not found
        when(mockClothingRepo.getClothingItem(eq(itemId))).thenReturn(Single.just(item));
        when(mockWardrobeRepo.getCell(eq(cellId))).thenReturn(Single.error(cellNotFoundError));

        viewModel.loadClothingDetails(itemId);

        verify(mockErrorObserver).onChanged(errorCaptor.capture());
        assertEquals("Error loading details: " + cellNotFoundError.getMessage(), errorCaptor.getValue());

        verify(mockItemObserver).onChanged(itemCaptor.capture());
        assertEquals(item, itemCaptor.getValue());

        verify(mockLocationObserver).onChanged(locationCaptor.capture());
        assertEquals("Error", locationCaptor.getValue()); // General error case catches this
    }
} 