package com.mywardrobe.data.dao;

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

    // Use REPLACE strategy: if a cell with the same ID exists, it will be replaced.
    // Useful for saving the state which might involve updates to existing cells.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    Completable insertAll(List<Cell> cells);

    // Note: A single insert might be useful too, Room generates the return type Long for the inserted rowId
    // @Insert(onConflict = OnConflictStrategy.REPLACE)
    // Single<Long> insert(Cell cell);

    @Update
    Completable update(Cell cell);

    @Delete
    Completable delete(Cell cell);

    // Get all cells belonging to a specific grid ID
    @Query("SELECT * FROM cells WHERE gridId = :gridId ORDER BY row ASC, col ASC")
    Single<List<Cell>> getCellsByGridId(int gridId);

    // Added to get a specific cell by its primary key
    @Query("SELECT * FROM cells WHERE id = :cellId")
    Single<Cell> getCellById(int cellId);

    // Delete all cells associated with a specific grid ID
    @Query("DELETE FROM cells WHERE gridId = :gridId")
    Completable clearGrid(int gridId);

    // Optional: Get the maximum gridId used (might be useful for generating new grid IDs)
    @Query("SELECT MAX(gridId) FROM cells")
    Single<Integer> getMaxGridId();

} 