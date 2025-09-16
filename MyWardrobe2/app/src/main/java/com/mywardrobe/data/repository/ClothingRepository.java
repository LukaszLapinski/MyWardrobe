package com.mywardrobe.data.repository;

import com.mywardrobe.data.model.ClothingItem;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.core.Flowable;

/**
 * Repository interface for managing clothing items.
 */
public interface ClothingRepository {

    Completable addClothingItem(ClothingItem item);

    Completable updateClothingItem(ClothingItem item);

    Completable deleteClothingItem(ClothingItem item);

    Maybe<ClothingItem> getClothingItem(int id);

    Single<List<ClothingItem>> getAllClothingItems();

    Single<List<ClothingItem>> getClothingItemsInCell(int cellId);

    Single<List<ClothingItem>> getUnassignedClothingItems();

    Completable updateCellAssignment(int clothingItemId, Integer cellId);

    // Temporarily comment out for debugging
    // Completable clearAssignmentsForCell(int cellId);

    Completable deleteAllClothing(); // Primarily for testing/reset

    // Added for search
    Flowable<List<ClothingItem>> searchClothingByName(String query);

    // New: Get items belonging to a specific wardrobe
    Flowable<List<ClothingItem>> getClothingItemsForWardrobe(int wardrobeId);

    // New: Search items within a specific wardrobe
    Flowable<List<ClothingItem>> searchClothingByNameInWardrobe(int wardrobeId, String query);

    // New: Clear assignments for all items within a specific wardrobe
    Completable clearAssignmentsForWardrobe(int wardrobeId);
} 