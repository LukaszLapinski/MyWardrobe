package com.mywardrobe.ui.details;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.model.ClothingItem;
import com.mywardrobe.data.repository.ClothingRepository;
import com.mywardrobe.data.repository.WardrobeRepository;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.reactivex.rxjava3.core.Single;

/**
 * ViewModel for the Clothing Detail screen (`ClothingDetailFragment`).
 * Handles loading the details of a specific clothing item, including its location.
 */
@HiltViewModel
public class ClothingDetailViewModel extends ViewModel {
    private static final String TAG = "ClothingDetailVM";

    private final ClothingRepository clothingRepository;
    private final WardrobeRepository wardrobeRepository;
    private final CompositeDisposable disposables = new CompositeDisposable();

    private final MutableLiveData<ClothingItem> _clothingItem = new MutableLiveData<>();
    /** LiveData holding the loaded {@link ClothingItem}. */
    public LiveData<ClothingItem> clothingItem = _clothingItem;

    private final MutableLiveData<String> _locationPath = new MutableLiveData<>();
    /** LiveData holding the formatted location string (e.g., "Row 3, Column 2" or "Unassigned"). */
    public LiveData<String> locationPath = _locationPath;

    private final MutableLiveData<String> _error = new MutableLiveData<>();
    /** LiveData for displaying error messages. */
    public LiveData<String> error = _error;

    @Inject
    public ClothingDetailViewModel(ClothingRepository clothingRepository, WardrobeRepository wardrobeRepository) {
        this.clothingRepository = clothingRepository;
        this.wardrobeRepository = wardrobeRepository;
    }

    /**
     * Loads the details for the specified clothing item ID.
     * Fetches the item from the {@link ClothingRepository}.
     * If the item is assigned to a cell, it fetches the corresponding {@link Cell}
     * from the {@link WardrobeRepository} to determine the location path.
     * Updates {@link #clothingItem} and {@link #locationPath} LiveData.
     *
     * @param clothingItemId The ID of the clothing item to load.
     */
    public void loadClothingDetails(int clothingItemId) {
        Log.d(TAG, "Loading details for item ID: " + clothingItemId);
        disposables.add(clothingRepository.getClothingItem(clothingItemId) // Returns Maybe<ClothingItem>
                .subscribeOn(Schedulers.io())
                // Switch to main thread early for _clothingItem update
                .observeOn(AndroidSchedulers.mainThread())
                .doOnSuccess(item -> _clothingItem.setValue(item)) // Update item LiveData if found
                .observeOn(Schedulers.io()) // Switch back for subsequent repo call
                .flatMapSingle(item -> { // Use flatMapSingle as nested calls return Single
                    if (item.assignedCellId != null) {
                        // Item is assigned, fetch cell and map to path string
                        return wardrobeRepository.getCell(item.assignedCellId) // Returns Single<Cell>
                                .map(this::formatLocationPath); // Map Cell to String, returns Single<String>
                    } else {
                        // Item is unassigned
                        return Single.just("Unassigned");
                    }
                })
                // If getClothingItem was empty (Maybe completed), provide a default path
                .switchIfEmpty(Single.fromCallable(() -> {
                    // Ensure UI updates happen on the main thread if Maybe was empty
                    AndroidSchedulers.mainThread().scheduleDirect(() -> {
                         _clothingItem.setValue(null); // No item found
                         Log.d(TAG, "Clothing item not found for ID: " + clothingItemId);
                    });
                    return "Not Found"; // Or some other default
                }))
                .observeOn(AndroidSchedulers.mainThread()) // Switch to main thread for final LiveData update
                .subscribe(
                        path -> {
                            Log.d(TAG, "Location path result: " + path);
                            if ("Not Found".equals(path)) {
                                // Handle case where item itself wasn't found
                                _locationPath.setValue("Item not found"); // Set specific message
                            } else {
                                _locationPath.setValue(path);
                            }
                        },
                        throwable -> {
                            Log.e(TAG, "Error loading clothing/location details for ID: " + clothingItemId, throwable);
                            _error.setValue("Error loading details: " + throwable.getMessage());
                            // Set error state
                            _clothingItem.setValue(null);
                            _locationPath.setValue("Error");
                        }
                )
        );
    }

    private String formatLocationPath(Cell cell) {
        if (cell == null) {
            return "Unknown Location";
        }
        // Example: "Row 3, Column 2" (adjust formatting as needed)
        return String.format("Row %d, Column %d", cell.row + 1, cell.col + 1);
    }

    /**
     * Clears RxJava disposables when the ViewModel is cleared.
     */
    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.clear();
    }
} 