package com.mywardrobe.ui.addclothing;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;

import com.mywardrobe.R;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AddClothingActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_clothing);

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .add(R.id.add_clothing_fragment_container, AddClothingFragment.class, null)
                .commit();
        }
        // Setup Toolbar if needed
        // getSupportActionBar().setTitle("Add New Clothing");
        // getSupportActionBar().setDisplayHomeAsUpEnabled(true);
    }

    /* // Handle Up button if Toolbar is used
    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed(); // Or finish();
        return true;
    }
    */
} 