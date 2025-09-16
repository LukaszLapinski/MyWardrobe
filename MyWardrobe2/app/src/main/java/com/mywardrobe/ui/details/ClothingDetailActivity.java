package com.mywardrobe.ui.details;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.mywardrobe.R;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ClothingDetailActivity extends AppCompatActivity {

    public static final String EXTRA_CLOTHING_ITEM_ID = "com.mywardrobe.ui.details.CLOTHING_ITEM_ID";
    private static final int INVALID_ITEM_ID = -1;

    private ClothingDetailViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_clothing_detail);

        viewModel = new ViewModelProvider(this).get(ClothingDetailViewModel.class);

        Intent intent = getIntent();
        int clothingItemId = intent.getIntExtra(EXTRA_CLOTHING_ITEM_ID, INVALID_ITEM_ID);

        if (clothingItemId == INVALID_ITEM_ID) {
            Toast.makeText(this, "Error: Invalid clothing item ID.", Toast.LENGTH_LONG).show();
            finish(); // Close the activity if ID is invalid
            return;
        }

        setupActionBar();

        if (savedInstanceState == null) {
            // Load the fragment with args
            Bundle args = new Bundle();
            args.putInt("clothingItemId", clothingItemId);
            ClothingDetailFragment fragment = new ClothingDetailFragment();
            fragment.setArguments(args);
            
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container_clothing_detail, fragment)
                    .commit();
        }
    }

    private void setupActionBar() {
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(R.string.title_activity_clothing_detail);
            actionBar.setDisplayHomeAsUpEnabled(true); // Show back button
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        // Handle action bar item clicks here. The action bar will
        // automatically handle clicks on the Home/Up button, so long
        // as you specify a parent activity in AndroidManifest.xml.
        if (item.getItemId() == android.R.id.home) {
            finish(); // Close the activity when back button is pressed
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
} 