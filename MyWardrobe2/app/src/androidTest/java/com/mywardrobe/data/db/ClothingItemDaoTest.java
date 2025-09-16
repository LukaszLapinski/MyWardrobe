package com.mywardrobe.data.db;

import android.content.Context;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.mywardrobe.data.db.AppDatabase;
import com.mywardrobe.data.db.CellDao;
import com.mywardrobe.data.db.ClothingItemDao;
import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.db.entity.ClothingItem;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class ClothingItemDaoTest {

    private AppDatabase db;
    private CellDao cellDao;
    private ClothingItemDao clothingItemDao;

    // Need cells to exist for FK constraint
    private Cell cell1;
    private Cell cell2;

    @Before
    public void createDb() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                 .allowMainThreadQueries()
                 .build();
        cellDao = db.cellDao();
        clothingItemDao = db.clothingItemDao();

        // Insert prerequisite cells
        cell1 = new Cell(1, 0, 0);
        cell2 = new Cell(1, 0, 1);
        cellDao.insertAll(Arrays.asList(cell1, cell2)).blockingAwait();
        // Retrieve them to get their auto-generated IDs
        List<Cell> cells = cellDao.getCellsByWardrobeId(1).blockingGet();
        cell1 = cells.get(0);
        cell2 = cells.get(1);
    }

    @After
    public void closeDb() throws IOException {
        db.close();
    }

    @Test
    public void insertAndGetClothingItem() throws Exception {
        ClothingItem item = new ClothingItem();
        item.name = "Test Item";
        item.imageUri = "test_uri";
        clothingItemDao.insert(item).blockingAwait();

        List<ClothingItem> allItems = clothingItemDao.getAllClothingItems().blockingFirst();
        assert(allItems.size() == 1);
        int generatedId = allItems.get(0).id;

        ClothingItem retrievedItem = clothingItemDao.getClothingItemById(generatedId).blockingGet();
        assert(retrievedItem != null);
        assert(retrievedItem.name.equals("Test Item"));
        assert(retrievedItem.imageUri.equals("test_uri"));
    }

    @Test
    public void updateClothingItem() throws Exception {
        ClothingItem item = new ClothingItem();
        item.name = "Original Name";
        item.imageUri = "original_uri";
        clothingItemDao.insert(item).blockingAwait();

        int generatedId = clothingItemDao.getAllClothingItems().blockingFirst().get(0).id;
        item.id = generatedId;
        item.name = "Updated Name";
        item.imageUri = "updated_uri";
        clothingItemDao.update(item).blockingAwait();

        ClothingItem updatedItem = clothingItemDao.getClothingItemById(generatedId).blockingGet();
        assert(updatedItem.name.equals("Updated Name"));
        assert(updatedItem.imageUri.equals("updated_uri"));
    }

    @Test
    public void deleteClothingItem() throws Exception {
        ClothingItem item = new ClothingItem();
        item.name = "To Delete";
        item.imageUri = "delete_uri";
        clothingItemDao.insert(item).blockingAwait();

        int generatedId = clothingItemDao.getAllClothingItems().blockingFirst().get(0).id;
        assert(clothingItemDao.getClothingItemById(generatedId).blockingGet() != null);

        item.id = generatedId;
        clothingItemDao.delete(item).blockingAwait();
        assert(clothingItemDao.getClothingItemById(generatedId).blockingGet() == null); // Should not exist
    }

    @Test
    public void getClothingItemsByCellId() throws Exception {
        ClothingItem item1 = new ClothingItem();
        item1.name = "Item 1";
        item1.imageUri = "uri1";
        item1.assignedCellId = cell1.id;

        ClothingItem item2 = new ClothingItem();
        item2.name = "Item 2";
        item2.imageUri = "uri2";
        item2.assignedCellId = cell1.id;

        ClothingItem item3 = new ClothingItem();
        item3.name = "Item 3";
        item3.imageUri = "uri3";
        item3.assignedCellId = cell2.id;

        clothingItemDao.insert(item1).blockingAwait();
        clothingItemDao.insert(item2).blockingAwait();
        clothingItemDao.insert(item3).blockingAwait();

        List<ClothingItem> cell1Items = clothingItemDao.getClothingItemsByCellId(cell1.id).blockingFirst();
        assert(cell1Items.size() == 2);

        List<ClothingItem> cell2Items = clothingItemDao.getClothingItemsByCellId(cell2.id).blockingFirst();
        assert(cell2Items.size() == 1);
    }

    @Test
    public void getUnassignedClothingItems() throws Exception {
        ClothingItem item1 = new ClothingItem();
        item1.name = "Unassigned 1";
        item1.imageUri = "uri1";

        ClothingItem item2 = new ClothingItem();
        item2.name = "Unassigned 2";
        item2.imageUri = "uri2";

        clothingItemDao.insert(item1).blockingAwait();
        clothingItemDao.insert(item2).blockingAwait();

        List<ClothingItem> unassigned = clothingItemDao.getUnassignedClothingItems().blockingFirst();
        assert(unassigned.size() == 2);
    }

    @Test
    public void assignClothingItemToCell() throws Exception {
        ClothingItem item = new ClothingItem();
        item.name = "Test Item";
        item.imageUri = "test_uri";
        clothingItemDao.insert(item).blockingAwait();

        int generatedId = clothingItemDao.getAllClothingItems().blockingFirst().get(0).id;

        // Assign to cell1
        clothingItemDao.assignClothingItemToCell(generatedId, cell1.id).blockingAwait();
        ClothingItem retrieved1 = clothingItemDao.getClothingItemById(generatedId).blockingGet();
        assert(retrieved1.assignedCellId == cell1.id);

        // Assign to cell2
        clothingItemDao.assignClothingItemToCell(generatedId, cell2.id).blockingAwait();
        ClothingItem retrieved2 = clothingItemDao.getClothingItemById(generatedId).blockingGet();
        assert(retrieved2.assignedCellId == cell2.id);

        // Unassign
        clothingItemDao.unassignClothingItem(generatedId).blockingAwait();
        ClothingItem retrieved3 = clothingItemDao.getClothingItemById(generatedId).blockingGet();
        assert(retrieved3.assignedCellId == null);
    }

    @Test
    public void clearAssignmentsForCell() throws Exception {
        ClothingItem item1 = new ClothingItem();
        item1.name = "Item 1";
        item1.imageUri = "uri1";
        item1.assignedCellId = cell1.id;

        ClothingItem item2 = new ClothingItem();
        item2.name = "Item 2";
        item2.imageUri = "uri2";
        item2.assignedCellId = cell1.id;

        ClothingItem item3 = new ClothingItem();
        item3.name = "Item 3";
        item3.imageUri = "uri3";
        item3.assignedCellId = cell2.id;

        clothingItemDao.insert(item1).blockingAwait();
        clothingItemDao.insert(item2).blockingAwait();
        clothingItemDao.insert(item3).blockingAwait();

        assert(clothingItemDao.getClothingItemsByCellId(cell1.id).blockingFirst().size() == 2);
        assert(clothingItemDao.getClothingItemsByCellId(cell2.id).blockingFirst().size() == 1);

        clothingItemDao.clearAssignmentsForCell(cell1.id).blockingAwait();

        assert(clothingItemDao.getClothingItemsByCellId(cell1.id).blockingFirst().isEmpty());
        assert(clothingItemDao.getClothingItemsByCellId(cell2.id).blockingFirst().size() == 1); // cell 2 item unaffected
        assert(clothingItemDao.getUnassignedClothingItems().blockingFirst().size() == 2); // item1 and item2 are now unassigned
    }

    @Test
    public void deleteAllClothing() throws Exception {
        ClothingItem item1 = new ClothingItem();
        item1.name = "Item 1";
        item1.imageUri = "uri1";

        ClothingItem item2 = new ClothingItem();
        item2.name = "Item 2";
        item2.imageUri = "uri2";

        clothingItemDao.insert(item1).blockingAwait();
        clothingItemDao.insert(item2).blockingAwait();

        assert(clothingItemDao.getAllClothingItems().blockingFirst().size() == 2);

        clothingItemDao.deleteAllClothing().blockingAwait();

        assert(clothingItemDao.getAllClothingItems().blockingFirst().isEmpty());
    }
} 