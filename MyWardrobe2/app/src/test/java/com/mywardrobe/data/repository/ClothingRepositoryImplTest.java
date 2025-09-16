package com.mywardrobe.data.repository;

import com.mywardrobe.data.dao.ClothingItemDao;
import com.mywardrobe.data.model.ClothingItem;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.observers.TestObserver;
import io.reactivex.rxjava3.plugins.RxJavaPlugins;
import io.reactivex.rxjava3.schedulers.Schedulers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Rule to make RxJava synchronous for testing
import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

public class ClothingRepositoryImplTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    @Mock
    private ClothingItemDao mockDao;

    private ClothingRepositoryImpl repository;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        repository = new ClothingRepositoryImpl(mockDao);
        // Use trampoline scheduler for immediate execution in tests
        RxJavaPlugins.setIoSchedulerHandler(scheduler -> Schedulers.trampoline());
    }

    @Test
    public void addClothingItem_callsDaoInsert() {
        ClothingItem item = new ClothingItem();
        item.id = 1;
        item.name = "Test Shirt";
        when(mockDao.insert(any(ClothingItem.class))).thenReturn(Completable.complete());

        TestObserver<Void> testObserver = repository.addClothingItem(item).test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        verify(mockDao).insert(item);
    }

    @Test
    public void updateClothingItem_callsDaoUpdate() {
        ClothingItem item = new ClothingItem();
        item.id = 1;
        item.name = "Updated Shirt";
        when(mockDao.update(any(ClothingItem.class))).thenReturn(Completable.complete());

        TestObserver<Void> testObserver = repository.updateClothingItem(item).test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        verify(mockDao).update(item);
    }

    @Test
    public void deleteClothingItem_callsDaoDelete() {
        ClothingItem item = new ClothingItem();
        item.id = 1;
        when(mockDao.delete(any(ClothingItem.class))).thenReturn(Completable.complete());

        TestObserver<Void> testObserver = repository.deleteClothingItem(item).test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        verify(mockDao).delete(item);
    }

    @Test
    public void getClothingItem_callsDaoGetById_returnsItem() {
        ClothingItem item = new ClothingItem();
        item.id = 5;
        item.name = "Specific Item";
        when(mockDao.getClothingItem(eq(5))).thenReturn(Single.just(item));

        TestObserver<ClothingItem> testObserver = repository.getClothingItem(5).test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(item);
        verify(mockDao).getClothingItem(5);
    }

    @Test
    public void getAllClothingItems_callsDaoGetAll_returnsList() {
        ClothingItem item1 = new ClothingItem(); item1.id = 1;
        ClothingItem item2 = new ClothingItem(); item2.id = 2;
        List<ClothingItem> items = Arrays.asList(item1, item2);
        when(mockDao.getAllClothing()).thenReturn(Single.just(items));

        TestObserver<List<ClothingItem>> testObserver = repository.getAllClothingItems().test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(items);
        verify(mockDao).getAllClothing();
    }

    @Test
    public void getClothingItemsInCell_callsDaoGetByCellId_returnsList() {
        ClothingItem item1 = new ClothingItem(); item1.id = 1; item1.assignedCellId = 10;
        ClothingItem item2 = new ClothingItem(); item2.id = 3; item2.assignedCellId = 10;
        List<ClothingItem> items = Arrays.asList(item1, item2);
        when(mockDao.getClothingInCell(eq(10))).thenReturn(Single.just(items));

        TestObserver<List<ClothingItem>> testObserver = repository.getClothingItemsInCell(10).test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(items);
        verify(mockDao).getClothingInCell(10);
    }

    @Test
    public void getUnassignedClothingItems_callsDaoGetUnassigned_returnsList() {
        ClothingItem item1 = new ClothingItem(); item1.id = 2; item1.assignedCellId = null;
        ClothingItem item2 = new ClothingItem(); item2.id = 4; item2.assignedCellId = null;
        List<ClothingItem> items = Arrays.asList(item1, item2);
        when(mockDao.getUnassignedClothing()).thenReturn(Single.just(items));

        TestObserver<List<ClothingItem>> testObserver = repository.getUnassignedClothingItems().test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(items);
        verify(mockDao).getUnassignedClothing();
    }

    @Test
    public void updateCellAssignment_callsDaoUpdateAssignment_withCellId() {
        int clothingId = 5;
        Integer cellId = 15;
        when(mockDao.updateCellAssignment(eq(clothingId), eq(cellId))).thenReturn(Completable.complete());

        TestObserver<Void> testObserver = repository.updateCellAssignment(clothingId, cellId).test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        verify(mockDao).updateCellAssignment(clothingId, cellId);
    }

    @Test
    public void updateCellAssignment_callsDaoUpdateAssignment_withNullCellId() {
        int clothingId = 6;
        Integer cellId = null;
        when(mockDao.updateCellAssignment(eq(clothingId), eq(cellId))).thenReturn(Completable.complete());

        TestObserver<Void> testObserver = repository.updateCellAssignment(clothingId, cellId).test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        verify(mockDao).updateCellAssignment(clothingId, cellId);
    }

    // Test for error propagation (example for getClothingItem)
    @Test
    public void getClothingItem_daoError_propagatesError() {
        Throwable testError = new RuntimeException("DB error");
        when(mockDao.getClothingItem(anyInt())).thenReturn(Single.error(testError));

        TestObserver<ClothingItem> testObserver = repository.getClothingItem(99).test();

        testObserver.assertError(testError);
        testObserver.assertNotComplete();
        verify(mockDao).getClothingItem(99);
    }
} 