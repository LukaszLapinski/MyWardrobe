package com.mywardrobe.data.repository;

import com.mywardrobe.data.db.ClothingItemDao;
import com.mywardrobe.data.model.ClothingItem;

import java.util.List;
import java.util.ArrayList;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.reactivex.rxjava3.core.Flowable;
import android.util.Log;

@Singleton
public class ClothingRepositoryImpl implements ClothingRepository {

    private final ClothingItemDao clothingItemDao;

    @Inject
    public ClothingRepositoryImpl(ClothingItemDao clothingItemDao) {
        this.clothingItemDao = clothingItemDao;
    }

    @Override
    public Completable addClothingItem(ClothingItem item) {
        Log.d("ClothingRepo", "=============================================");
        Log.d("ClothingRepo", "ADDING CLOTHING ITEM");
        Log.d("ClothingRepo", "Item name: " + item.name);
        Log.d("ClothingRepo", "Item image URI: " + item.imageUri);
        Log.d("ClothingRepo", "Item assigned cell ID: " + item.assignedCellId);
        Log.d("ClothingRepo", "=============================================");
        
        return clothingItemDao.insert(item)
                .subscribeOn(Schedulers.io())
                .doOnSubscribe(d -> Log.d("ClothingRepo", "Starting DB insert for item: " + item.name))
                .doOnComplete(() -> {
                    Log.d("ClothingRepo", "Successfully added clothing item to database");
                    // Force sync with database to ensure completion
                    clothingItemDao.getAllClothingItems()
                        .firstElement()
                        .subscribe(
                            items -> {
                                Log.d("ClothingRepo", "Verification query successful, found " + items.size() + " total items");
                                // Safely log the items without type conversion issues
                                for (int i = 0; i < items.size(); i++) {
                                    com.mywardrobe.data.db.entity.ClothingItem entity = items.get(i);
                                    // Verify if this is the item we just added by name and URI
                                    if (entity.name.equals(item.name) && entity.imageUri.equals(item.imageUri)) {
                                        Log.d("ClothingRepo", "Found newly added item in DB: ID=" + entity.id + 
                                              ", cell=" + entity.assignedCellId);
                                    }
                                }
                            },
                            error -> Log.e("ClothingRepo", "Verification query failed: " + error.getMessage())
                        );
                })
                .doOnError(e -> Log.e("ClothingRepo", "Error adding clothing item: " + e.getMessage(), e));
    }

    @Override
    public Completable updateClothingItem(ClothingItem item) {
        return clothingItemDao.update(item).subscribeOn(Schedulers.io());
    }

    @Override
    public Completable deleteClothingItem(ClothingItem item) {
        return clothingItemDao.delete(item).subscribeOn(Schedulers.io());
    }

    @Override
    public Maybe<ClothingItem> getClothingItem(int id) {
        return clothingItemDao.getClothingItemById(id)
                .subscribeOn(Schedulers.io())
                .map(entity -> ClothingItem.fromEntity(entity))
                .toMaybe();
    }

    @Override
    public Single<List<ClothingItem>> getAllClothingItems() {
        return clothingItemDao.getAllClothingItems()
                .subscribeOn(Schedulers.io())
                .map(entities -> ClothingItem.fromEntityList(entities))
                .firstOrError();
    }

    @Override
    public Single<List<ClothingItem>> getClothingItemsInCell(int cellId) {
        Log.d("ClothingRepo", "Fetching items for cell ID: " + cellId);
        return clothingItemDao.getClothingItemsByCellId(cellId)
                .subscribeOn(Schedulers.io())
                .map(entities -> {
                    Log.d("ClothingRepo", "Raw query returned " + entities.size() + " items for cell ID: " + cellId);
                    // Extra validation to ensure all items actually have the correct cell ID
                    List<com.mywardrobe.data.db.entity.ClothingItem> validEntities = new ArrayList<>();
                    for (com.mywardrobe.data.db.entity.ClothingItem entity : entities) {
                        if (entity.assignedCellId != null && entity.assignedCellId == cellId) {
                            validEntities.add(entity);
                            Log.d("ClothingRepo", "VALID item: " + entity.id + " with assignedCellId: " + entity.assignedCellId);
                        } else {
                            Log.w("ClothingRepo", "INVALID item: " + entity.id + " with assignedCellId: " + entity.assignedCellId + " - skipping");
                        }
                    }
                    Log.d("ClothingRepo", "After validation: " + validEntities.size() + " items confirmed for cell ID: " + cellId);
                    return ClothingItem.fromEntityList(validEntities);
                })
                .firstOrError();
    }

    @Override
    public Single<List<ClothingItem>> getUnassignedClothingItems() {
        return clothingItemDao.getUnassignedClothingItems()
                .subscribeOn(Schedulers.io())
                .map(entities -> ClothingItem.fromEntityList(entities))
                .firstOrError();
    }

    @Override
    public Completable updateCellAssignment(int clothingItemId, Integer cellId) {
        Log.d("ClothingRepo", "===== UPDATING CELL ASSIGNMENT =====");
        Log.d("ClothingRepo", "updateCellAssignment - ItemID: " + clothingItemId + ", CellID: " + cellId);
        
        if (cellId == null) {
            Log.d("ClothingRepo", "Unassigning item " + clothingItemId + " (setting cell to NULL)");
            return clothingItemDao.unassignClothingItem(clothingItemId)
                    .subscribeOn(Schedulers.io())
                    .doOnSubscribe(d -> Log.d("ClothingRepo", "Starting unassign operation for item " + clothingItemId))
                    .doOnComplete(() -> Log.d("ClothingRepo", "Successfully unassigned item " + clothingItemId + " - DB updated"))
                    .doOnError(e -> Log.e("ClothingRepo", "Error unassigning item " + clothingItemId + ": " + e.getMessage(), e));
        } else {
            Log.d("ClothingRepo", "Assigning item " + clothingItemId + " to cell " + cellId);
            return clothingItemDao.assignClothingItemToCell(clothingItemId, cellId)
                    .subscribeOn(Schedulers.io())
                    .doOnSubscribe(d -> Log.d("ClothingRepo", "Starting assign operation for item " + clothingItemId + " to cell " + cellId))
                    .doOnComplete(() -> {
                        Log.d("ClothingRepo", "Successfully assigned item " + clothingItemId + " to cell " + cellId + " - DB updated");
                        // Verify the assignment worked by querying the DB (for debugging)
                        clothingItemDao.getClothingItemById(clothingItemId)
                            .subscribeOn(Schedulers.io())
                            .subscribe(
                                item -> Log.d("ClothingRepo", "Verification: Item " + item.id + " now has assignedCellId: " + item.assignedCellId),
                                error -> Log.e("ClothingRepo", "Verification query failed: " + error.getMessage())
                            );
                    })
                    .doOnError(e -> Log.e("ClothingRepo", "Error assigning item " + clothingItemId + " to cell " + cellId + ": " + e.getMessage(), e));
        }
    }

    // Temporarily comment out for debugging
    /*
    @Override
    public Completable clearAssignmentsForCell(int cellId) {
        return clothingItemDao.clearAssignmentForCell(cellId).subscribeOn(Schedulers.io());
    }
    */

    @Override
    public Completable deleteAllClothing() {
        return clothingItemDao.deleteAllClothing().subscribeOn(Schedulers.io());
    }

    // Search across all items
    @Override
    public Flowable<List<ClothingItem>> searchClothingByName(String query) {
        // The DAO query uses LIKE, so we need to add wildcards
        String formattedQuery = "%" + query + "%";
        return clothingItemDao.searchClothingByName(formattedQuery)
                .subscribeOn(Schedulers.io())
                .map(entities -> ClothingItem.fromEntityList(entities));
    }

    // New: Get items belonging to a specific wardrobe
    @Override
    public Flowable<List<ClothingItem>> getClothingItemsForWardrobe(int wardrobeId) {
        return clothingItemDao.getClothingItemsForWardrobe(wardrobeId)
                .subscribeOn(Schedulers.io())
                .map(entities -> ClothingItem.fromEntityList(entities));
    }

    // New: Search items within a specific wardrobe
    @Override
    public Flowable<List<ClothingItem>> searchClothingByNameInWardrobe(int wardrobeId, String query) {
        String formattedQuery = "%" + query + "%";
        return clothingItemDao.searchClothingByNameInWardrobe(wardrobeId, formattedQuery)
                .subscribeOn(Schedulers.io())
                .map(entities -> ClothingItem.fromEntityList(entities));
    }
    
    // Implement the missing method
    @Override
    public Completable clearAssignmentsForWardrobe(int wardrobeId) {
        return clothingItemDao.clearAssignmentsForWardrobe(wardrobeId)
                .subscribeOn(Schedulers.io());
    }
} 