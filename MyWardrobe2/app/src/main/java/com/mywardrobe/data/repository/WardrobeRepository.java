package com.mywardrobe.data.repository;

import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.db.entity.Wardrobe;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;

/**
 * Repository interface for managing wardrobe structure (Cells and Wardrobes).
 */
public interface WardrobeRepository {

    // === Wardrobe Methods ===
    Flowable<List<Wardrobe>> getAllWardrobes();
    Maybe<Wardrobe> getWardrobeById(int wardrobeId);
    Single<Long> addWardrobe(Wardrobe wardrobe);
    // TODO: Add getWardrobeById if needed?

    // === Cell Methods (Grid Structure) ===
    Completable saveGridState(int wardrobeId, List<Cell> cells);

    Single<List<Cell>> loadGridState(int wardrobeId);

    Single<Cell> getCell(int cellId);

    Completable updateCell(Cell cell);

    Completable clearGrid(int wardrobeId);

    // Maybe add methods for finding max grid ID or generating new ones if needed later
} 