package com.mywardrobe.ui.add_wardrobe;

import android.app.Application;
import android.content.Context;
import android.net.Uri;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.db.entity.Wardrobe;
import com.mywardrobe.data.repository.WardrobeRepository;
import com.mywardrobe.util.Event;
import com.mywardrobe.util.FileUtil; // Assuming FileUtil exists or will be created
import com.mywardrobe.R;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class AddWardrobeViewModel extends ViewModel {

    private static final String TAG = "AddWardrobeViewModel";
    private final WardrobeRepository wardrobeRepository;
    private final Application application; // Inject Application context
    private final CompositeDisposable compositeDisposable = new CompositeDisposable();

    private final MutableLiveData<String> _wardrobeName = new MutableLiveData<>("");
    // LiveData for name is mainly for potential two-way binding, not strictly needed here
    public LiveData<String> wardrobeName = _wardrobeName;

    // LiveData for background image URI (String path in internal storage)
    private final MutableLiveData<String> _backgroundImageUri = new MutableLiveData<>(null);
    public LiveData<String> backgroundImageUri = _backgroundImageUri;

    private final MutableLiveData<Boolean> _saveButtonEnabled = new MutableLiveData<>(false);
    public LiveData<Boolean> saveButtonEnabled = _saveButtonEnabled;

    private final MutableLiveData<Event<Boolean>> _navigateBackEvent = new MutableLiveData<>();
    public LiveData<Event<Boolean>> navigateBackEvent = _navigateBackEvent;

    private final MutableLiveData<Event<String>> _errorEvent = new MutableLiveData<>();
    public LiveData<Event<String>> errorEvent = _errorEvent;

    private final MutableLiveData<String> _selectedTemplate = new MutableLiveData<>();
    // public LiveData<String> selectedTemplate = _selectedTemplate; // Expose if needed

    @Inject
    public AddWardrobeViewModel(Application application, WardrobeRepository wardrobeRepository) {
        this.application = application;
        this.wardrobeRepository = wardrobeRepository;
    }

    public void setWardrobeName(String name) {
        _wardrobeName.setValue(name);
        checkSaveButtonState();
    }

    public void setSelectedTemplate(String template) {
        _selectedTemplate.setValue(template);
        checkSaveButtonState(); // Re-check save state if template selection is required
    }

    // Call this after image is selected/captured in Fragment
    public void saveImageUri(Uri sourceUri) {
        if (sourceUri == null) {
            _backgroundImageUri.setValue(null);
            checkSaveButtonState(); // Update save button state when image is cleared
            return;
        }
        try {
            // Generate unique filename
            String filename = "background_" + UUID.randomUUID().toString() + ".jpg";
            // Copy image to internal storage (assuming FileUtil.copyImageToInternalStorage handles this)
            Uri internalUri = FileUtil.copyImageToInternalStorage(application.getApplicationContext(), sourceUri, filename);
            if (internalUri != null) {
                _backgroundImageUri.setValue(internalUri.toString());
                Log.d(TAG, "Background image saved internally: " + internalUri.toString());
            } else {
                throw new IOException("Failed to copy image to internal storage.");
            }
        } catch (IOException e) {
            Log.e(TAG, "Error saving background image", e);
            _errorEvent.setValue(new Event<>("Error processing background image: " + e.getMessage()));
            _backgroundImageUri.setValue(null); // Clear URI on error
        }
        checkSaveButtonState(); // Re-check if image becomes mandatory
    }

    private void checkSaveButtonState() {
        boolean nameValid = _wardrobeName.getValue() != null && !_wardrobeName.getValue().trim().isEmpty();
        // Add check for template selection if it's mandatory
        boolean templateValid = _selectedTemplate.getValue() != null && !_selectedTemplate.getValue().equals(application.getString(R.string.template_select));
        // Add check for background image (now required)
        boolean imageValid = _backgroundImageUri.getValue() != null && !_backgroundImageUri.getValue().isEmpty();
        
        _saveButtonEnabled.setValue(nameValid && templateValid && imageValid); // Enable only if all are valid
    }

    public void saveWardrobe() {
        String name = _wardrobeName.getValue();
        String template = _selectedTemplate.getValue();
        String imageUri = _backgroundImageUri.getValue();

        if (name == null || name.trim().isEmpty()) {
            _errorEvent.setValue(new Event<>("Wardrobe name cannot be empty."));
            return;
        }
        if (template == null || template.equals(application.getString(R.string.template_select))) {
             _errorEvent.setValue(new Event<>("Please select a grid template."));
             return;
        }
        if (imageUri == null || imageUri.isEmpty()) {
            _errorEvent.setValue(new Event<>("Background image is required."));
            return;
        }

        Wardrobe newWardrobe = new Wardrobe(name.trim(), imageUri);

        compositeDisposable.add(
            wardrobeRepository.addWardrobe(newWardrobe) // Returns Single<Long>
                .flatMapCompletable(wardrobeId -> {
                    Log.d(TAG, "Wardrobe saved with ID: " + wardrobeId + ", generating cells...");
                    // Chain the cell generation and saving
                    return generateAndSaveCells(wardrobeId.intValue(), template);
                })
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread()) // Observe on main thread for UI events
                .subscribe(
                    () -> {
                        Log.d(TAG, "Wardrobe and initial cells saved successfully.");
                        _navigateBackEvent.setValue(new Event<>(true)); // Navigate back only after everything is saved
                    },
                    throwable -> {
                        Log.e(TAG, "Error saving wardrobe or cells", throwable);
                        _errorEvent.setValue(new Event<>("Error saving: " + throwable.getMessage()));
                    }
                )
        );
    }

    // Refactored to return Completable
    private Completable generateAndSaveCells(int wardrobeId, String template) {
        int rows, cols;
        String template2x2 = application.getString(R.string.template_2x2);
        String template3x3 = application.getString(R.string.template_3x3);
        String template4x4 = application.getString(R.string.template_4x4);

        if (template.equals(template2x2)) {
            rows = 2; cols = 2;
        } else if (template.equals(template3x3)) {
            rows = 3; cols = 3;
        } else if (template.equals(template4x4)) {
            rows = 4; cols = 4;
        } else {
            Log.w(TAG, "Invalid template selected: " + template + ". Defaulting to 3x3");
            rows = 3; cols = 3; // Default or return error Completable?
            // return Completable.error(new IllegalArgumentException("Invalid template selected"));
        }

        List<Cell> cells = generateGridCells(wardrobeId, rows, cols);
        Log.d(TAG, "Generated " + cells.size() + " cells for wardrobe ID: " + wardrobeId);
        return wardrobeRepository.saveGridState(wardrobeId, cells);
    }

    // Helper method to generate simple grid cells (same as before)
    private List<Cell> generateGridCells(int wardrobeId, int rows, int cols) {
        List<Cell> cells = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                // Create new Cell with wardrobeId
                cells.add(new Cell(wardrobeId, r, c));
            }
        }
        return cells;
    }

    public void doneNavigatingBack() {
        _navigateBackEvent.setValue(null); // Clear the event
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        compositeDisposable.clear(); // Clear disposables to prevent memory leaks
    }
} 