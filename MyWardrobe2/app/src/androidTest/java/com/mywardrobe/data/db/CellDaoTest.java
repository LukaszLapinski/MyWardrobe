package com.mywardrobe.data.db;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.mywardrobe.data.db.AppDatabase;
import com.mywardrobe.data.db.CellDao;
import com.mywardrobe.data.db.entity.Cell;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class CellDaoTest {

    private AppDatabase db;
    private CellDao cellDao;

    @Before
    public void createDb() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                 // Allow main thread queries for testing
                 .allowMainThreadQueries()
                 .build();
        cellDao = db.cellDao();
    }

    @After
    public void closeDb() throws IOException {
        db.close();
    }

    @Test
    public void insertAndGetCellsByWardrobeId() throws Exception {
        Cell cell1 = new Cell(1, 0, 0);
        Cell cell2 = new Cell(1, 0, 1);
        Cell cell3 = new Cell(2, 0, 0); // Different wardrobe

        cellDao.insertAll(Arrays.asList(cell1, cell2, cell3)).blockingAwait();

        List<Cell> wardrobe1Cells = cellDao.getCellsByWardrobeId(1).blockingGet();
        assert(wardrobe1Cells.size() == 2);
        assert(wardrobe1Cells.get(0).row == 0 && wardrobe1Cells.get(0).col == 0);
        assert(wardrobe1Cells.get(1).row == 0 && wardrobe1Cells.get(1).col == 1);

        List<Cell> wardrobe2Cells = cellDao.getCellsByWardrobeId(2).blockingGet();
        assert(wardrobe2Cells.size() == 1);
        assert(wardrobe2Cells.get(0).row == 0 && wardrobe2Cells.get(0).col == 0);

        List<Cell> wardrobe3Cells = cellDao.getCellsByWardrobeId(3).blockingGet();
        assert(wardrobe3Cells.isEmpty());
    }

    @Test
    public void updateCell() throws Exception {
        Cell cell = new Cell(1, 1, 1);
        cell.rowSpan = 2;
        cellDao.insert(cell).blockingAwait();

        // Retrieve the inserted cell (Room assigns an ID)
        Cell retrievedCell = cellDao.getCellsByWardrobeId(1).blockingGet().get(0);

        retrievedCell.rowSpan = 1;
        retrievedCell.colSpan = 2;
        cellDao.update(retrievedCell).blockingAwait();

        Cell updatedCell = cellDao.getCellsByWardrobeId(1).blockingGet().get(0);
        assert(updatedCell.id == retrievedCell.id);
        assert(updatedCell.rowSpan == 1);
        assert(updatedCell.colSpan == 2);
    }

    @Test
    public void deleteCell() throws Exception {
        Cell cell1 = new Cell(1, 0, 0);
        Cell cell2 = new Cell(1, 0, 1);
        cellDao.insertAll(Arrays.asList(cell1, cell2)).blockingAwait();

        List<Cell> initialCells = cellDao.getCellsByWardrobeId(1).blockingGet();
        assert(initialCells.size() == 2);

        // Delete cell1 (need its ID)
        Cell cellToDelete = initialCells.get(0);
        cellDao.delete(cellToDelete).blockingAwait();

        List<Cell> finalCells = cellDao.getCellsByWardrobeId(1).blockingGet();
        assert(finalCells.size() == 1);
        assert(finalCells.get(0).col == 1); // Only cell2 should remain
    }

    @Test
    public void clearGrid() throws Exception {
        Cell cell1 = new Cell(1, 0, 0);
        Cell cell2 = new Cell(1, 0, 1);
        Cell cell3 = new Cell(2, 0, 0);
        cellDao.insertAll(Arrays.asList(cell1, cell2, cell3)).blockingAwait();

        assert(cellDao.getCellsByWardrobeId(1).blockingGet().size() == 2);
        assert(cellDao.getCellsByWardrobeId(2).blockingGet().size() == 1);

        cellDao.clearGrid(1).blockingAwait();

        assert(cellDao.getCellsByWardrobeId(1).blockingGet().isEmpty());
        assert(cellDao.getCellsByWardrobeId(2).blockingGet().size() == 1); // Wardrobe 2 unaffected
    }

    @Test
    public void deleteAll() throws Exception {
        Cell cell1 = new Cell(1, 0, 0);
        Cell cell3 = new Cell(2, 0, 0);
        cellDao.insertAll(Arrays.asList(cell1, cell3)).blockingAwait();

        assert(!cellDao.getCellsByWardrobeId(1).blockingGet().isEmpty());
        assert(!cellDao.getCellsByWardrobeId(2).blockingGet().isEmpty());

        cellDao.deleteAll().blockingAwait();

        assert(cellDao.getCellsByWardrobeId(1).blockingGet().isEmpty());
        assert(cellDao.getCellsByWardrobeId(2).blockingGet().isEmpty());
    }

    // TODO: Add TestUtil class if needed for more complex assertions like assertEqualsCellListsIgnoringId
} 