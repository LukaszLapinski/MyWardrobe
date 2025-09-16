package com.mywardrobe.data.repository;

import com.mywardrobe.data.db.CellDao;
import com.mywardrobe.data.model.Cell;
import com.mywardrobe.data.dao.WardrobeDao;
import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.db.entity.Wardrobe;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.observers.TestObserver;
import io.reactivex.rxjava3.plugins.RxJavaPlugins;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.reactivex.rxjava3.schedulers.TestScheduler;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.Assert.*;

// Rule to make RxJava synchronous for testing
import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

public class WardrobeRepositoryImplTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    // Rule to initialize mocks
    @Rule public MockitoRule mockitoRule = MockitoJUnit.rule();

    @Mock private CellDao mockCellDao;

    @Captor private ArgumentCaptor<List<Cell>> cellListCaptor;

    private WardrobeRepositoryImpl repository;
    private TestScheduler testScheduler;

    @Before
    public void setUp() {
        repository = new WardrobeRepositoryImpl(mockCellDao);
        testScheduler = new TestScheduler();
        // Use trampoline scheduler for immediate execution in tests
        RxJavaPlugins.setIoSchedulerHandler(scheduler -> Schedulers.trampoline());
    }

    @Test
    public void loadGridState_callsDaoAndReturnsData() {
        int testGridId = 1;
        List<Cell> expectedCells = Arrays.asList(new Cell(testGridId, 0, 0), new Cell(testGridId, 0, 1));

        // Mock DAO response
        when(mockCellDao.getCellsByGridId(testGridId)).thenReturn(Single.just(expectedCells));

        // Call repository method and test
        TestObserver<List<Cell>> testObserver = repository.loadGridState(testGridId).test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(expectedCells);

        // Verify DAO method was called
        verify(mockCellDao).getCellsByGridId(testGridId);
    }

    @Test
    public void loadGridState_handlesDaoError() {
        int testGridId = 1;
        Throwable expectedError = new RuntimeException("DB error");

        // Mock DAO error response
        when(mockCellDao.getCellsByGridId(testGridId)).thenReturn(Single.error(expectedError));

        // Call repository method and test
        TestObserver<List<Cell>> testObserver = repository.loadGridState(testGridId).test();

        testObserver.assertError(expectedError);
        testObserver.assertNotComplete();

        // Verify DAO method was called
        verify(mockCellDao).getCellsByGridId(testGridId);
    }

    @Test
    public void saveGridState_clearsAndInsertsCells() {
        int testGridId = 1;
        List<Cell> cellsToSave = new ArrayList<>();
        Cell cell1 = new Cell(0, 0, 0); // Grid ID will be set by repository
        Cell cell2 = new Cell(0, 0, 1);
        cellsToSave.add(cell1);
        cellsToSave.add(cell2);

        // Mock DAO responses (Completable.complete() means success)
        when(mockCellDao.clearGrid(testGridId)).thenReturn(Completable.complete());
        when(mockCellDao.insertAll(cellListCaptor.capture())).thenReturn(Completable.complete());

        // Call repository method and test
        TestObserver<Void> testObserver = repository.saveGridState(testGridId, cellsToSave).test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();

        // Verify DAO methods were called in order
        verify(mockCellDao).clearGrid(testGridId);
        verify(mockCellDao).insertAll(cellsToSave);

        // Verify the gridId was set correctly in the captured list
        List<Cell> capturedCells = cellListCaptor.getValue();
        assertEquals(2, capturedCells.size());
        assertEquals(testGridId, capturedCells.get(0).gridId);
        assertEquals(testGridId, capturedCells.get(1).gridId);
    }

     @Test
    public void saveGridState_handlesClearError() {
        int testGridId = 1;
        List<Cell> cellsToSave = Arrays.asList(new Cell());
        Throwable expectedError = new RuntimeException("Clear failed");

        // Mock DAO error response for clearGrid
        when(mockCellDao.clearGrid(testGridId)).thenReturn(Completable.error(expectedError));
        // insertAll should not be called if clear fails

        // Call repository method and test
        TestObserver<Void> testObserver = repository.saveGridState(testGridId, cellsToSave).test();

        testObserver.assertError(expectedError);
        testObserver.assertNotComplete();

        verify(mockCellDao).clearGrid(testGridId);
        verify(mockCellDao, org.mockito.Mockito.never()).insertAll(anyList());
    }

    @Test
    public void saveGridState_handlesInsertError() {
        int testGridId = 1;
        List<Cell> cellsToSave = Arrays.asList(new Cell());
        Throwable expectedError = new RuntimeException("Insert failed");

        // Mock DAO responses
        when(mockCellDao.clearGrid(testGridId)).thenReturn(Completable.complete());
        when(mockCellDao.insertAll(anyList())).thenReturn(Completable.error(expectedError));

        // Call repository method and test
        TestObserver<Void> testObserver = repository.saveGridState(testGridId, cellsToSave).test();

        testObserver.assertError(expectedError);
        testObserver.assertNotComplete();

        verify(mockCellDao).clearGrid(testGridId);
        verify(mockCellDao).insertAll(anyList());
    }

    @Test
    public void getCell_callsDaoGetCellById() {
        int cellId = 99;
        Cell expectedCell = new Cell(); expectedCell.id = cellId;
        when(mockCellDao.getCellById(eq(cellId))).thenReturn(Single.just(expectedCell));

        TestObserver<Cell> testObserver = repository.getCell(cellId).test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(expectedCell);
        verify(mockCellDao).getCellById(cellId);
    }

    @Test
    public void clearGrid_callsDaoClearGrid() {
        int gridId = 3;
        when(mockCellDao.clearGrid(eq(gridId))).thenReturn(Completable.complete());

        TestObserver<Void> testObserver = repository.clearGrid(gridId).test();

        testObserver.assertComplete();
        testObserver.assertNoErrors();
        verify(mockCellDao).clearGrid(gridId);
    }

    // Example error propagation test
    @Test
    public void loadGridState_daoError_propagatesError() {
        int gridId = 4;
        Throwable testError = new RuntimeException("DB query failed");
        when(mockCellDao.getCellsByGridId(eq(gridId))).thenReturn(Single.error(testError));

        TestObserver<List<Cell>> testObserver = repository.loadGridState(gridId).test();

        testObserver.assertError(testError);
        testObserver.assertNotComplete();
        verify(mockCellDao).getCellsByGridId(gridId);
    }
} 