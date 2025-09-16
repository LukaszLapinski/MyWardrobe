package com.mywardrobe.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.room.Delete;
import com.mywardrobe.data.db.entity.ClothingItem;
import java.util.List;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

@Dao
public interface ClothingItemDao {

    @Insert
    Completable insert(ClothingItem clothingItem);

    @Update
    Completable update(ClothingItem clothingItem);

    @Query("SELECT * FROM clothing_items WHERE id = :id")
    Single<ClothingItem> getClothingItemById(int id);

    @Query("SELECT * FROM clothing_items")
    Flowable<List<ClothingItem>> getAllClothingItems();

    @Query("SELECT * FROM clothing_items WHERE assigned_cell_id IS NULL")
    Flowable<List<ClothingItem>> getUnassignedClothingItems();

    @Query("SELECT * FROM clothing_items WHERE assigned_cell_id = :cellId")
    Flowable<List<ClothingItem>> getClothingItemsByCellId(int cellId);

    @Query("UPDATE clothing_items SET assigned_cell_id = NULL WHERE id = :itemId")
    Completable unassignClothingItem(int itemId);

    @Query("UPDATE clothing_items SET assigned_cell_id = :cellId WHERE id = :itemId")
    Completable assignClothingItemToCell(int itemId, int cellId);

    @Delete
    Completable delete(ClothingItem clothingItem);

    @Query("UPDATE clothing_items SET assigned_cell_id = NULL WHERE assigned_cell_id = :cellId")
    Completable clearAssignmentsForCell(int cellId);

    @Query("DELETE FROM clothing_items")
    Completable deleteAllClothing();

    // Original search (all items)
    @Query("SELECT * FROM clothing_items WHERE name LIKE :searchQuery")
    Flowable<List<ClothingItem>> searchClothingByName(String searchQuery);

    // New: Get all items assigned to cells within a specific wardrobe
    @Query("SELECT ci.* FROM clothing_items ci " +
           "INNER JOIN cells c ON ci.assigned_cell_id = c.id " +
           "WHERE c.wardrobe_id = :wardrobeId")
    Flowable<List<ClothingItem>> getClothingItemsForWardrobe(int wardrobeId);

    // New: Search items by name within a specific wardrobe
    @Query("SELECT ci.* FROM clothing_items ci " +
           "INNER JOIN cells c ON ci.assigned_cell_id = c.id " +
           "WHERE c.wardrobe_id = :wardrobeId AND ci.name LIKE :searchQuery")
    Flowable<List<ClothingItem>> searchClothingByNameInWardrobe(int wardrobeId, String searchQuery);

    // New: Clear assignments for all items within a specific wardrobe
    // Uses a subquery to find relevant cell IDs
    @Query("UPDATE clothing_items SET assigned_cell_id = NULL " +
           "WHERE assigned_cell_id IN (SELECT id FROM cells WHERE wardrobe_id = :wardrobeId)")
    Completable clearAssignmentsForWardrobe(int wardrobeId);

    // You might need delete or other specific queries later
} 