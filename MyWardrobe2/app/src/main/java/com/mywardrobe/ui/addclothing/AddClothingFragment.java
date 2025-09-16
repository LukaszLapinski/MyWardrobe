package com.mywardrobe.ui.addclothing;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.bumptech.glide.Glide;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.Segmentation;
import com.google.mlkit.vision.segmentation.Segmenter;
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions;
import com.mywardrobe.R;
import com.mywardrobe.util.ImageProcessingUtil;
import com.mywardrobe.data.db.entity.ClothingItem;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AddClothingFragment extends Fragment {

    private static final String TAG = "AddClothingFragment";
    private static final String FILENAME_FORMAT = "yyyy-MM-dd-HH-mm-ss-SSS";

    private PreviewView previewView;
    private ImageView processedPreviewImageView;
    private Button buttonTakePhoto;
    private Button buttonSelectGallery;
    private Button buttonSave;
    private EditText editTextName;

    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    private ImageCapture imageCapture;
    private ExecutorService cameraExecutor;

    private Uri currentPhotoUri = null;

    private AddClothingViewModel viewModel;

    // NAV ARGS: Declare without Kotlin delegate
    private AddClothingFragmentArgs navArgs;

    // Permission Launcher
    private final ActivityResultLauncher<String> requestPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) {
                    Log.d(TAG, "Camera permission granted.");
                    startCamera();
                } else {
                    Log.e(TAG, "Camera permission denied.");
                    Toast.makeText(getContext(), "Camera permission is required to take photos.", Toast.LENGTH_LONG).show();
                    // Optionally disable camera features or close the fragment/activity
                }
            });

    // Gallery Launcher
    private final ActivityResultLauncher<String> selectImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    Log.d(TAG, "Gallery image selected: " + uri);
                    // Copy the selected image to app-specific storage for consistent handling
                    copyImageToAppStorage(uri);
                } else {
                    Log.d(TAG, "No image selected from gallery.");
                }
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AddClothingViewModel.class);
        cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext());
        cameraExecutor = Executors.newSingleThreadExecutor(); // Executor for camera operations
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_clothing, container, false);
        previewView = view.findViewById(R.id.camera_preview_view);
        processedPreviewImageView = view.findViewById(R.id.image_view_processed_preview);
        buttonTakePhoto = view.findViewById(R.id.button_take_photo);
        buttonSelectGallery = view.findViewById(R.id.button_select_gallery);
        buttonSave = view.findViewById(R.id.button_save);
        editTextName = view.findViewById(R.id.edit_text_clothing_name);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AddClothingViewModel.class);

        // Setup action bar
        setupActionBar();

        // NAV ARGS: Initialize
        navArgs = AddClothingFragmentArgs.fromBundle(getArguments());
        int wardrobeId = navArgs.getWardrobeId(); // Can use wardrobeId now
        Log.d(TAG, "Operating within wardrobeId: " + wardrobeId);
        
        // Check if we have a target cell ID (from bottom sheet)
        int targetCellId = getArguments().getInt("targetCellId", -1);
        if (targetCellId != -1) {
            Log.d(TAG, "Target cell ID provided: " + targetCellId);
        }

        // Pass wardrobeId to ViewModel
        viewModel.setWardrobeId(wardrobeId);

        // If we have a target cell ID, pass that too
        if (targetCellId != -1) {
            viewModel.setTargetCellId(targetCellId);
        }

        setupViews(view);
        setupObservers();
        setupTextChangedListener();
        checkSaveButtonState();
        if (checkCameraPermission()) {
            startCamera();
        } else {
            requestCameraPermission();
        }
    }

    private void setupObservers() {
        viewModel.event.observe(getViewLifecycleOwner(), event -> {
            if (event instanceof AddClothingViewModel.AddClothingEvent.SaveSuccess) {
                Toast.makeText(getContext(), ((AddClothingViewModel.AddClothingEvent.SaveSuccess) event).message, Toast.LENGTH_SHORT).show();
                
                // Navigate back to wardrobe view
                NavHostFragment.findNavController(this).popBackStack();
                viewModel.resetEvent(); // Add this method to ViewModel to clear the event
            } else if (event instanceof AddClothingViewModel.AddClothingEvent.Error) {
                Toast.makeText(getContext(), ((AddClothingViewModel.AddClothingEvent.Error) event).errorMessage, Toast.LENGTH_LONG).show();
            } else if (event instanceof AddClothingViewModel.AddClothingEvent.ReadyForCellSelection) {
                // Ready to navigate to wardrobe view for cell selection
                Log.d(TAG, "Received ReadyForCellSelection event, preparing to navigate");
                navigateToWardrobeForCellSelection();
                viewModel.resetEvent();
            }
        });
    }

    private void setupTextChangedListener() {
        editTextName.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}    
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                checkSaveButtonState();
            }
        });
    }

    private void checkSaveButtonState() {
        boolean enabled = currentPhotoUri != null && 
                          editTextName.getText() != null && 
                          !editTextName.getText().toString().trim().isEmpty();
        buttonSave.setEnabled(enabled);
        Log.d(TAG, "Save button enabled: " + enabled);
    }

    private void setupViews(View view) {
        buttonTakePhoto.setOnClickListener(v -> takePhoto());
        buttonSelectGallery.setOnClickListener(v -> selectImageFromGallery());
        buttonSave.setOnClickListener(v -> {
            String name = editTextName.getText().toString().trim();
            
            if (name.isEmpty()) {
                Toast.makeText(getContext(), "Please enter a name for the clothing item", Toast.LENGTH_SHORT).show();
                return;
            }
            
            if (currentPhotoUri == null) {
                Toast.makeText(getContext(), "Please take or select a photo", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Create clothing item base
            ClothingItem entityItem = new ClothingItem();
            entityItem.name = name;
            entityItem.imageUri = currentPhotoUri.toString();
            entityItem.assignedCellId = null; // Will be set by ViewModel or during selection
            
            // Convert to model ClothingItem for the ViewModel
            com.mywardrobe.data.model.ClothingItem modelItem = new com.mywardrobe.data.model.ClothingItem();
            modelItem.id = entityItem.id; // ID will be 0 initially
            modelItem.name = entityItem.name;
            modelItem.imageUri = entityItem.imageUri;
            modelItem.assignedCellId = entityItem.assignedCellId;

            // Check if we have a target cell ID from arguments
            int targetCellId = getArguments() != null ? getArguments().getInt("targetCellId", -1) : -1;

            if (targetCellId != -1) {
                // Launched from bottom sheet - save directly to the target cell
                Log.d(TAG, "Saving directly to target cell ID: " + targetCellId);
                modelItem.assignedCellId = targetCellId; // Set the target cell ID
                viewModel.saveClothingItemDirectly(modelItem); // Call the direct save method
                
                // Navigate back to Wardrobe View after direct save
                Log.d(TAG, "Navigating back to WardrobeViewFragment with wardrobeId=" + viewModel.getWardrobeId());
                NavHostFragment.findNavController(this).popBackStack();
            } else {
                // Launched from main FAB - store item and navigate for cell selection
                Log.d(TAG, "Storing item in ViewModel and navigating for cell selection");
                viewModel._currentItem.setValue(modelItem); 
                navigateToWardrobeForCellSelection(); // Use the existing method for cell selection flow
            }
        });
    }

    private boolean checkCameraPermission() {
        return ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCameraPermission() {
        Log.d(TAG, "Requesting camera permission.");
        requestPermissionLauncher.launch(Manifest.permission.CAMERA);
    }

    private void startCamera() {
        Log.d(TAG, "Starting camera setup.");
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindCameraUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                 Log.e(TAG, "Error starting camera: " + e.getMessage(), e);
                 Toast.makeText(getContext(), "Error starting camera", Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    private void bindCameraUseCases(@NonNull ProcessCameraProvider cameraProvider) {
        cameraProvider.unbindAll();

        Preview preview = new Preview.Builder().build();
        imageCapture = new ImageCapture.Builder()
                // Optimize for quality over latency
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .build();

        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                .build();

        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        try {
            // Bind use cases to camera
            cameraProvider.bindToLifecycle((LifecycleOwner)this, cameraSelector, preview, imageCapture);
            Log.d(TAG, "Camera use cases bound successfully.");
        } catch (Exception exc) {
            Log.e(TAG, "Use case binding failed", exc);
            Toast.makeText(getContext(), "Failed to bind camera use cases", Toast.LENGTH_SHORT).show();
        }
    }

    private void takePhoto() {
        if (imageCapture == null) {
            Log.e(TAG, "ImageCapture use case is null. Cannot take photo.");
            Toast.makeText(getContext(), "Camera not ready.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Create time-stamped output file option
        File photoFile = new File(
                requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES), // App-specific storage
                new SimpleDateFormat(FILENAME_FORMAT, Locale.US).format(System.currentTimeMillis()) + ".jpg"
        );

        ImageCapture.OutputFileOptions outputOptions = new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        Log.d(TAG, "Attempting to take picture, saving to: " + photoFile.getAbsolutePath());

        imageCapture.takePicture(
                outputOptions,
                cameraExecutor, // Execute on background thread
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                        Uri savedUri = outputFileResults.getSavedUri();
                        if (savedUri == null) {
                            // Sometimes getSavedUri() can be null, fallback to FileProvider URI
                             savedUri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".provider", photoFile);
                        }
                        currentPhotoUri = savedUri;
                        String msg = "Photo capture succeeded: " + savedUri;
                        Log.d(TAG, msg);
                        // Run UI updates on the main thread
                        requireActivity().runOnUiThread(() -> {
                             Toast.makeText(getContext(), "Photo saved.", Toast.LENGTH_SHORT).show();
                            // Update the preview with the original photo (no processing)
                            updatePreviewImageView(currentPhotoUri);
                            checkSaveButtonState();
                        });
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        Log.e(TAG, "Photo capture failed: " + exception.getMessage(), exception);
                         requireActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "Photo capture failed: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                         });
                    }
                }
        );
    }

    private void selectImageFromGallery() {
        Log.d(TAG, "Launching gallery picker.");
        selectImageLauncher.launch("image/*");
    }

    private void copyImageToAppStorage(Uri sourceUri) {
        // Create a destination file in app-specific storage
        File destinationFile = new File(
                requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "GALLERY_" + new SimpleDateFormat(FILENAME_FORMAT, Locale.US).format(System.currentTimeMillis()) + ".jpg"
        );

        Log.d(TAG, "Copying gallery image to: " + destinationFile.getAbsolutePath());

        try (InputStream inputStream = requireContext().getContentResolver().openInputStream(sourceUri);
             OutputStream outputStream = new FileOutputStream(destinationFile)) {

            if (inputStream == null) {
                throw new IOException("Unable to open input stream from URI: " + sourceUri);
            }

            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }
            outputStream.flush();

            // Get the URI for the copied file using FileProvider
            currentPhotoUri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".provider", destinationFile);
            Log.d(TAG, "Gallery image copied successfully. New URI: " + currentPhotoUri);
            Toast.makeText(getContext(), "Image selected from gallery.", Toast.LENGTH_SHORT).show();
            
            // Update preview with the original image (no processing)
            updatePreviewImageView(currentPhotoUri);
            checkSaveButtonState();

        } catch (IOException e) {
            Log.e(TAG, "Error copying gallery image: " + e.getMessage(), e);
            Toast.makeText(getContext(), "Error selecting image.", Toast.LENGTH_SHORT).show();
            currentPhotoUri = null;
        }
    }

    private void updatePreviewImageView(Uri imageUri) {
        if (!isAdded() || getContext() == null) return;

        if (imageUri != null) {
            previewView.setVisibility(View.GONE);
            processedPreviewImageView.setVisibility(View.VISIBLE);
            Glide.with(this)
                 .load(imageUri)
                 .into(processedPreviewImageView);
            
            // Change button text to "Retake Photo" when an image is captured
            buttonTakePhoto.setText("Retake Photo");
        } else {
            previewView.setVisibility(View.VISIBLE);
            processedPreviewImageView.setVisibility(View.GONE);
            processedPreviewImageView.setImageDrawable(null);
            
            // Reset button text
            buttonTakePhoto.setText(R.string.button_take_photo);
        }
    }

    private void navigateToWardrobeForCellSelection() {
        // Check if we have a target cell ID
        int targetCellId = getArguments().getInt("targetCellId", -1);
        
        if (targetCellId != -1) {
            // If we have a target cell ID, save directly to that cell
            Log.d(TAG, "Saving directly to target cell ID: " + targetCellId);
            viewModel.saveClothingToCell(targetCellId);
            
            // Navigate back to wardrobe without cell selection mode
            Bundle args = new Bundle();
            args.putInt("wardrobeId", navArgs.getWardrobeId());
            args.putBoolean("cellSelectionMode", false);
            
            Log.d(TAG, "Navigating back to WardrobeViewFragment with wardrobeId=" + navArgs.getWardrobeId());
            NavHostFragment.findNavController(this)
                    .navigate(R.id.action_addClothingFragment_to_wardrobeViewFragment, args);
        } else {
            // No target cell ID, navigate to wardrobe with cell selection mode
            Log.d(TAG, "Preparing navigation to WardrobeViewFragment with cell selection mode");
            
            // Create a bundle with all required arguments
            Bundle args = new Bundle();
            args.putInt("wardrobeId", navArgs.getWardrobeId());
            args.putBoolean("cellSelectionMode", true);  // Flag to indicate we're selecting a cell
            
            Log.d(TAG, "Navigating to WardrobeViewFragment with wardrobeId=" + navArgs.getWardrobeId() + 
                  ", cellSelectionMode=true");
            
            // Use the action defined in the nav graph
            NavHostFragment.findNavController(this)
                    .navigate(R.id.action_addClothingFragment_to_wardrobeViewFragment, args);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        cameraExecutor.shutdown(); // Shutdown the executor
        
        // Ensure camera resources are released
        try {
            ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
            cameraProvider.unbindAll();
            Log.d(TAG, "Camera unbound on destroy view.");
        } catch (ExecutionException | InterruptedException e) {
            Log.w(TAG, "Error unbinding camera: " + e.getMessage());
        } catch (IllegalStateException e) {
            Log.w(TAG, "CameraProvider future not done yet on destroy view.");
        }
    }

    private void setupActionBar() {
        // Set ActionBar title
        AppCompatActivity activity = (AppCompatActivity) requireActivity();
        if (activity.getSupportActionBar() != null) {
            activity.getSupportActionBar().setTitle("Add Clothing Item");
            // Let MainActivity handle the back button
        }
    }
} 