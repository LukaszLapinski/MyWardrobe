package com.mywardrobe;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import android.os.Bundle;
import android.util.Log;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private NavController navController;
    private AppBarConfiguration appBarConfiguration;
    private static final String TAG = "MainActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Set up the Toolbar as ActionBar
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
        }

        // Set up the NavController
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        
        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();
            
            // Define the top-level destinations
            appBarConfiguration = new AppBarConfiguration.Builder(
                    R.id.startFragment)
                    .build();
            
            // Set up the ActionBar with the NavController and AppBarConfiguration
            if (getSupportActionBar() != null) {
                NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
            }
        }
    }
    
    @Override
    public boolean onSupportNavigateUp() {
        Log.d(TAG, "onSupportNavigateUp called");
        
        // Check if the current destination is the wardrobe view fragment
        if (navController.getCurrentDestination() != null && 
            navController.getCurrentDestination().getId() == R.id.wardrobeViewFragment) {
            // Navigate directly to the start fragment to avoid navigation loop
            navController.navigate(R.id.startFragment);
            return true;
        } else {
            // Default navigation up behavior for other fragments
            return NavigationUI.navigateUp(navController, appBarConfiguration) 
                    || super.onSupportNavigateUp();
        }
    }
} 