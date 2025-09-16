package com.mywardrobe.ui.add_wardrobe;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.bumptech.glide.Glide;
import com.mywardrobe.R;
import com.mywardrobe.databinding.FragmentAddWardrobeBinding;
import com.mywardrobe.util.EventObserver;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AddWardrobeFragment extends Fragment {

    private FragmentAddWardrobeBinding binding;
    private AddWardrobeViewModel viewModel;

    private ActivityResultLauncher<String> requestPermissionLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> getContentLauncher;
    private Uri tempImageUri;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        registerActivityResults();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAddWardrobeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AddWardrobeViewModel.class);

        setupSpinner();
        setupListeners();
        setupObservers();
    }
    
    private void setupSpinner() {
        // Create an ArrayAdapter using the string array and a default spinner layout
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                requireContext(),
                R.array.grid_templates,
                android.R.layout.simple_spinner_item
        );
        
        // Specify the layout to use when the list of choices appears
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        
        // Apply the adapter to the spinner
        binding.spinnerGridTemplate.setAdapter(adapter);
        
        // Set the default selection if needed
        binding.spinnerGridTemplate.setSelection(0); // First item (Select Template...)
    }

    private void registerActivityResults() {
        requestPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
            if (isGranted) {
                launchCamera();
            } else {
                Toast.makeText(requireContext(), "Camera permission is required to take photos", Toast.LENGTH_LONG).show();
            }
        });

        takePictureLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
            if (success && tempImageUri != null) {
                viewModel.saveImageUri(tempImageUri);
            } else {
                 Toast.makeText(requireContext(), "Failed to capture image", Toast.LENGTH_SHORT).show();
                 tempImageUri = null;
            }
        });

        getContentLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                viewModel.saveImageUri(uri);
            }
        });
    }

    private void setupListeners() {
        binding.buttonSelectPhoto.setOnClickListener(v -> {
            launchGallery();
        });

        binding.buttonTakePhoto.setOnClickListener(v -> {
            checkAndRequestCameraPermission();
        });

        binding.buttonSaveWardrobe.setOnClickListener(v -> {
            viewModel.saveWardrobe();
        });

        binding.editTextWardrobeName.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                viewModel.setWardrobeName(s.toString());
            }
        });
        
        // Add spinner selection listener
        binding.spinnerGridTemplate.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Get selected item
                String selectedTemplate = parent.getItemAtPosition(position).toString();
                // Update ViewModel
                viewModel.setSelectedTemplate(selectedTemplate);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });
    }

    private void setupObservers() {
        viewModel.saveButtonEnabled.observe(getViewLifecycleOwner(), enabled -> {
            binding.buttonSaveWardrobe.setEnabled(enabled != null && enabled);
        });

        viewModel.navigateBackEvent.observe(getViewLifecycleOwner(), new EventObserver<>(navigate -> {
            if (navigate) {
                Toast.makeText(requireContext(), "Wardrobe Saved!", Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).popBackStack();
                viewModel.doneNavigatingBack();
            }
        }));

        viewModel.errorEvent.observe(getViewLifecycleOwner(), new EventObserver<>(errorMessage -> {
            Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show();
        }));

        viewModel.backgroundImageUri.observe(getViewLifecycleOwner(), uriString -> {
            if (uriString != null) {
                Glide.with(this)
                     .load(Uri.parse(uriString))
                     .placeholder(R.drawable.ic_placeholder_image)
                     .error(R.drawable.ic_error_image)
                     .into(binding.imageViewBackgroundPreview);
            } else {
                Glide.with(this).clear(binding.imageViewBackgroundPreview);
                binding.imageViewBackgroundPreview.setImageResource(0);
            }
        });
    }

    private void checkAndRequestCameraPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        Context context = requireContext();
        File photoFile = null;
        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            String imageFileName = "JPEG_" + timeStamp + "_";
            File storageDir = context.getExternalFilesDir("Pictures/WardrobeBackgrounds");
            if (storageDir != null && !storageDir.exists()){
                storageDir.mkdirs();
            }
            photoFile = File.createTempFile(imageFileName, ".jpg", storageDir);
        } catch (Exception ex) {
            Toast.makeText(context, "Error creating image file", Toast.LENGTH_SHORT).show();
            return;
        }

        if (photoFile != null) {
            tempImageUri = FileProvider.getUriForFile(context,
                    context.getPackageName() + ".provider",
                    photoFile);
            takePictureLauncher.launch(tempImageUri);
        }
    }

    private void launchGallery() {
        getContentLauncher.launch("image/*");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
} 