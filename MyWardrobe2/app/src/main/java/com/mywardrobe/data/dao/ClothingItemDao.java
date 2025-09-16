package com.mywardrobe.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.mywardrobe.data.model.ClothingItem;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Single;

@Dao
public interface ClothingItemDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    Completable insert(ClothingItem item);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    Completable insertAll(List<ClothingItem> items);

    @Update
    Completable update(ClothingItem item);

    @Delete
    Completable delete(ClothingItem item);

    @Query("SELECT * FROM clothing_items WHERE id = :id")
    Single<ClothingItem> getClothingItem(int id);

    @Query("SELECT * FROM clothing_items ORDER BY id DESC")
    Single<List<ClothingItem>> getAllClothing();

    @Query("SELECT * FROM clothing_items WHERE assigned_cell_id = :cellId ORDER BY id DESC")
    Single<List<ClothingItem>> getClothingInCell(int cellId);

    @Query("SELECT * FROM clothing_items WHERE assigned_cell_id IS NULL ORDER BY id DESC")
    Single<List<ClothingItem>> getUnassignedClothing();

    @Query("UPDATE clothing_items SET assigned_cell_id = :cellId WHERE id = :clothingId")
    Completable updateCellAssignment(int clothingId, Integer cellId);
} 