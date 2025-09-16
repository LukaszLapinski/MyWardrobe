package com.mywardrobe.data.db;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.mywardrobe.data.db.entity.Cell;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Single;

@Dao
public interface CellDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    Completable insertAll(List<Cell> cells);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    Completable insert(Cell cell);

    @Update
    Completable update(Cell cell);

    @Delete
    Completable delete(Cell cell);

    @Query("SELECT * FROM cells WHERE wardrobe_id = :wardrobeId ORDER BY row_index, col_index")
    Single<List<Cell>> getCellsByWardrobeId(int wardrobeId);

    @Query("SELECT * FROM cells WHERE id = :cellId")
    Single<Cell> getCellById(int cellId);

    @Query("DELETE FROM cells WHERE wardrobe_id = :wardrobeId")
    Completable clearGrid(int wardrobeId);

    @Query("DELETE FROM cells") // For testing primarily
    Completable deleteAll();
} 