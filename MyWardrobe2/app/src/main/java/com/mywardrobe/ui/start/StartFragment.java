package com.mywardrobe.ui.start;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment; // Uncommented

import com.mywardrobe.R;
import com.mywardrobe.data.db.entity.Wardrobe;
import com.mywardrobe.databinding.FragmentStartBinding;

import java.util.ArrayList;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class StartFragment extends Fragment {

    private StartViewModel startViewModel;
    private FragmentStartBinding binding;
    private ArrayAdapter<String> spinnerAdapter;
    private List<Wardrobe> currentWardrobes = new ArrayList<>();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        startViewModel = new ViewModelProvider(this).get(StartViewModel.class);
        spinnerAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, new ArrayList<>());
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStartBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.spinnerWardrobes.setAdapter(spinnerAdapter);

        setupObservers();
        setupListeners();
    }

    private void setupObservers() {
        startViewModel.allWardrobes.observe(getViewLifecycleOwner(), wardrobes -> {
            currentWardrobes = wardrobes;
            List<String> wardrobeNames = new ArrayList<>();
            if (wardrobes != null && !wardrobes.isEmpty()) {
                for (Wardrobe wardrobe : wardrobes) {
                    wardrobeNames.add(wardrobe.name);
                }
                binding.spinnerWardrobes.setVisibility(View.VISIBLE);
                binding.labelSelectWardrobe.setVisibility(View.VISIBLE);
                binding.buttonViewWardrobe.setVisibility(View.VISIBLE);
                binding.textNoWardrobes.setVisibility(View.GONE);
            } else {
                binding.spinnerWardrobes.setVisibility(View.GONE);
                binding.labelSelectWardrobe.setVisibility(View.GONE);
                binding.buttonViewWardrobe.setVisibility(View.GONE);
                binding.textNoWardrobes.setVisibility(View.VISIBLE);
            }
            spinnerAdapter.clear();
            spinnerAdapter.addAll(wardrobeNames);
            spinnerAdapter.notifyDataSetChanged();
        });

        startViewModel.navigateToWardrobe.observe(getViewLifecycleOwner(), wardrobeId -> {
            if (wardrobeId != null) {
                // Navigate using NavController
                Bundle args = new Bundle();
                args.putInt("wardrobeId", wardrobeId);
                NavHostFragment.findNavController(this)
                        .navigate(R.id.action_startFragment_to_wardrobeViewFragment, args);
                startViewModel.doneNavigatingToWardrobe(); // Reset event
            }
        });

        startViewModel.navigateToAddWardrobe.observe(getViewLifecycleOwner(), navigate -> {
            if (navigate != null && navigate) {
                // Navigate using NavController
                 NavHostFragment.findNavController(this)
                       .navigate(R.id.action_startFragment_to_addWardrobeFragment);
                startViewModel.doneNavigatingToAddWardrobe(); // Reset event
            }
        });
    }

    private void setupListeners() {
        binding.spinnerWardrobes.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Do nothing on select - we'll use the button to navigate
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        binding.buttonAddWardrobe.setOnClickListener(v -> {
            startViewModel.onAddWardrobeClicked();
        });

        // Add a listener for "View Wardrobe" button
        binding.buttonViewWardrobe.setOnClickListener(v -> {
            int selectedPosition = binding.spinnerWardrobes.getSelectedItemPosition();
            if (selectedPosition != AdapterView.INVALID_POSITION && !currentWardrobes.isEmpty()) {
                startViewModel.onWardrobeSelected(currentWardrobes.get(selectedPosition));
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null; // Avoid memory leaks
    }
} 