package com.mywardrobe.ui.addclothing;

import android.net.Uri;
import android.text.TextUtils;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.mywardrobe.data.model.ClothingItem;
import com.mywardrobe.data.repository.ClothingRepository;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class AddClothingViewModel extends ViewModel {

    private static final String TAG = "AddClothingViewModel";

    private final ClothingRepository clothingRepository;
    private final CompositeDisposable disposables = new CompositeDisposable();

    // Event LiveData for signaling success/error
    private final MutableLiveData<AddClothingEvent> _event = new MutableLiveData<>();
    public LiveData<AddClothingEvent> event = _event;
    
    // LiveData to hold current clothing item data
    public final MutableLiveData<ClothingItem> _currentItem = new MutableLiveData<>();
    public LiveData<ClothingItem> currentItem = _currentItem;

    private int wardrobeId = -1;
    private int targetCellId = -1;
    
    // Method to set the wardrobe ID
    public void setWardrobeId(int wardrobeId) {
        this.wardrobeId = wardrobeId;
    }

    // Method to set the target cell ID for direct assignment
    public void setTargetCellId(int targetCellId) {
        this.targetCellId = targetCellId;
    }

    // Method to get target cell ID
    public int getTargetCellId() {
        return targetCellId;
    }

    // Method to get the current wardrobe ID (for logging)
    public int getWardrobeId() {
        return this.wardrobeId;
    }

    @Inject
    public AddClothingViewModel(ClothingRepository clothingRepository) {
        this.clothingRepository = clothingRepository;
    }

    // Method to prepare a clothing item but not save it yet
    public void prepareClothingItem(String name, Uri imageUri) {
        if (TextUtils.isEmpty(name)) {
            _event.setValue(new AddClothingEvent.Error("Clothing name cannot be empty."));
            return;
        }
        if (imageUri == null) {
            _event.setValue(new AddClothingEvent.Error("No image available to save."));
            return;
        }

        Log.d(TAG, "Preparing clothing item: " + name + ", URI: " + imageUri);

        ClothingItem newItem = new ClothingItem();
        newItem.name = name.trim();
        newItem.imageUri = imageUri.toString();
        newItem.assignedCellId = null; // Initially unassigned
        
        // Store the prepared item
        _currentItem.setValue(newItem);
        Log.d(TAG, "Item prepared and stored in ViewModel: " + newItem.name);
        
        // Signal success to move to next step (cell selection)
        _event.setValue(new AddClothingEvent.ReadyForCellSelection("Item ready for cell assignment"));
    }
    
    // Method to save clothing to a specific cell
    public void saveClothingToCell(int cellId) {
        ClothingItem item = _currentItem.getValue();
        if (item == null) {
            Log.e(TAG, "Error: No clothing item prepared in _currentItem");
            _event.setValue(new AddClothingEvent.Error("No clothing item prepared."));
            return;
        }
        
        // Set the cell ID
        item.assignedCellId = cellId;
        
        // Debug logs
        Log.d(TAG, "**** SAVING CLOTHING ITEM ****");
        Log.d(TAG, "About to save clothing item: " + item.name + " to cell ID: " + cellId);
        Log.d(TAG, "Item details - ID: " + item.id + ", URI: " + item.imageUri + ", assignedCellId: " + item.assignedCellId);
        
        // Create a copy of the item to avoid concurrency issues
        final ClothingItem itemToSave = new ClothingItem();
        itemToSave.id = item.id;
        itemToSave.name = item.name;
        itemToSave.imageUri = item.imageUri;
        itemToSave.assignedCellId = cellId;
        
        // Now perform the actual save operation
        disposables.add(clothingRepository.addClothingItem(itemToSave)
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .doOnSubscribe(d -> Log.d(TAG, "Starting database save operation"))
            .doFinally(() -> {
                // Clear the current item regardless of success/failure
                _currentItem.setValue(null);
                Log.d(TAG, "Database operation completed, item cleared from ViewModel");
            })
            .subscribe(
                () -> {
                    Log.d(TAG, "SUCCESS: Clothing item saved successfully to cell: " + cellId);
                    // Signal success after the save is complete
                    _event.setValue(new AddClothingEvent.SaveSuccess("Item saved successfully!"));
                },
                error -> {
                    Log.e(TAG, "ERROR saving clothing item to cell: " + cellId, error);
                    _event.setValue(new AddClothingEvent.Error("Error saving item: " + error.getMessage()));
                }
            )
        );
    }

    // Method to save directly when launched from bottom sheet
    public void saveClothingItemDirectly(com.mywardrobe.data.model.ClothingItem itemToSave) {
        Log.d(TAG, "**** SAVING CLOTHING ITEM DIRECTLY ****");
        Log.d(TAG, "About to save clothing item: " + itemToSave.name + " directly to cell ID: " + itemToSave.assignedCellId);
        if (itemToSave.assignedCellId == null) {
            Log.e(TAG, "Cannot save directly without a target cell ID!");
            _event.setValue(new AddClothingEvent.Error("Cannot save directly without a target cell ID."));
            return;
        }
        
        // No need to create entity, Repository likely takes the model directly
        // (Assuming ClothingRepository.addClothingItem takes the model object)
        
        Log.d(TAG, "Item details - ID: " + itemToSave.id + ", URI: " + itemToSave.imageUri + ", assignedCellId: " + itemToSave.assignedCellId);
        
        // Call repository to add the item
        disposables.add(clothingRepository.addClothingItem(itemToSave)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .doOnSubscribe(d -> Log.d(TAG, "Starting database save operation for direct save"))
                .doFinally(() -> {
                    Log.d(TAG, "Direct database operation completed");
                    // No need to clear _currentItem as it wasn't used for this path
                })
                .subscribe(
                    () -> {
                        Log.d(TAG, "SUCCESS: Clothing item saved directly to cell: " + itemToSave.assignedCellId);
                        // Event can signal success if needed, but fragment handles navigation
                         _event.setValue(new AddClothingEvent.SaveSuccess("Item added successfully!")); // Reuse SaveSuccess event
                    }, 
                    throwable -> {
                        Log.e(TAG, "Error saving clothing item directly", throwable);
                        _event.setValue(new AddClothingEvent.Error("Failed to save item: " + throwable.getMessage()));
                    }
                )
        );
    }

    // Legacy method to maintain compatibility
    public void saveClothing(String name, Uri imageUri) {
        if (TextUtils.isEmpty(name)) {
            _event.setValue(new AddClothingEvent.Error("Clothing name cannot be empty."));
            return;
        }
        if (imageUri == null) {
            _event.setValue(new AddClothingEvent.Error("No image available to save."));
            return;
        }

        Log.d(TAG, "Attempting to save clothing item: " + name + ", URI: " + imageUri);

        ClothingItem newItem = new ClothingItem();
        newItem.name = name.trim();
        newItem.imageUri = imageUri.toString();
        newItem.assignedCellId = null; // Initially unassigned

        disposables.add(clothingRepository.addClothingItem(newItem)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        () -> {
                            Log.d(TAG, "Clothing item saved successfully: " + name);
                            _event.setValue(new AddClothingEvent.SaveSuccess("Item saved successfully!"));
                        },
                        throwable -> {
                            Log.e(TAG, "Error saving clothing item: " + name, throwable);
                            _event.setValue(new AddClothingEvent.Error("Error saving item: " + throwable.getMessage()));
                        }
                )
        );
    }

    /**
     * Clears the current event to prevent re-triggering after navigation
     */
    public void resetEvent() {
        _event.setValue(null);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.clear();
    }

    // Sealed class / Interface for events
    public static abstract class AddClothingEvent {
        public static class SaveSuccess extends AddClothingEvent {
            public final String message;
            public SaveSuccess(String message) { this.message = message; }
        }
        public static class Error extends AddClothingEvent {
            public final String errorMessage;
            public Error(String errorMessage) { this.errorMessage = errorMessage; }
        }
        public static class ReadyForCellSelection extends AddClothingEvent {
            public final String message;
            public ReadyForCellSelection(String message) { this.message = message; }
        }
    }
} 