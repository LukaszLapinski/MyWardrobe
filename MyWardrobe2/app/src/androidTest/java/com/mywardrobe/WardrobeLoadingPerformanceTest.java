package com.mywardrobe;

import android.content.Context;
import android.util.Log;
import androidx.room.Room;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.IdlingRegistry;
import androidx.test.espresso.idling.CountingIdlingResource;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.LargeTest;

import com.mywardrobe.data.db.AppDatabase;
import com.mywardrobe.data.db.CellDao;
import com.mywardrobe.data.db.ClothingItemDao;
import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.db.entity.ClothingItem;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import dagger.hilt.android.testing.HiltAndroidRule;
import dagger.hilt.android.testing.HiltAndroidTest;
import javax.inject.Inject;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.schedulers.Schedulers;

import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
@LargeTest
@HiltAndroidTest
public class WardrobeLoadingPerformanceTest {

    private static final String TAG = "PerfTest";
    private static final int NUM_ITEMS = 150; // Number of items to generate
    private static final int GRID_ROWS = 7;
    private static final int GRID_COLS = 7;
    private static final int WARDROBE_ID = 1;
    private static final long MAX_LOAD_TIME_MS = 2000; // Target: < 2 seconds

    @Rule(order = 0)
    public HiltAndroidRule hiltRule = new HiltAndroidRule(this);

    // Using ActivityScenarioRule automatically handles launching and closing the Activity
    @Rule(order = 1)
    public ActivityScenarioRule<MainActivity> activityRule = new ActivityScenarioRule<>(MainActivity.class);

    @Inject AppDatabase db;
    private CellDao cellDao;
    private ClothingItemDao clothingItemDao;
    private Context context;

    // Idling resource to wait for data loading/grid drawing
    private CountingIdlingResource idlingResource;

    @Before
    public void setUp() {
        hiltRule.inject(); // Inject dependencies from Hilt
        context = ApplicationProvider.getApplicationContext();
        cellDao = db.cellDao();
        clothingItemDao = db.clothingItemDao();

        // Clear database before test
        db.clearAllTables();

        // Prepare test data
        prepareTestData();

        // Get idling resource from the Activity/Fragment (needs setup there)
        // For now, we'll simulate waiting with a fixed delay or manual trigger
        // Ideally, WardrobeFragment would register/unregister an IdlingResource
        // during its data loading and drawing phases.
        // idlingResource = // ... get from fragment ...
        // IdlingRegistry.getInstance().register(idlingResource);
    }

    @After
    public void tearDown() {
        db.clearAllTables();
        // IdlingRegistry.getInstance().unregister(idlingResource);
    }

    @Test
    public void testWardrobeLoadingTime() {
        // Activity is launched by the rule.
        // We need a way to know when the grid + initial thumbnails are rendered.

        long startTime = System.currentTimeMillis();

        // *** THIS IS THE CRITICAL PART - HOW TO WAIT? ***
        // Option 1: Fixed delay (simplest, but unreliable)
        // SystemClock.sleep(3000); 

        // Option 2: Espresso Idling Resource (BEST, requires instrumenting the Fragment)
        // Espresso.onView(withId(R.id.wardrobe_container)).check(matches(isDisplayed()));
        // The check implicitly uses Idling Resources if registered.
        // We would need WardrobeFragment to increment the resource before loadGrid/drawGrid
        // and decrement it after drawGrid finishes (potentially after Glide loads first items).

        // Option 3: Manual Check Loop (Flaky)
         // boolean isReady = false;
         // long waitTimeout = System.currentTimeMillis() + 10000; // 10 sec timeout
         // while (System.currentTimeMillis() < waitTimeout && !isReady) {
         //     // Check UI state (e.g., find a specific view)
         //     try {
         //         Espresso.onView(withId(R.id.wardrobe_container)).check(matches(isDisplayed()));
         //         // Maybe check for a specific thumbnail?
         //         isReady = true;
         //     } catch (NoMatchingViewException | AssertionFailedError e) {
         //         SystemClock.sleep(100); // Wait before retrying
         //     }
         // }

        // For this test, let's just measure until the Activity becomes stable
        // and assume the initial load happens within that timeframe. This isn't
        // a precise measurement of *rendering* time but gives a baseline.
        activityRule.getScenario().onActivity(activity -> {
            // Activity is ready
        });
        
        // Add a reasonable fixed wait time to allow for initial rendering after activity is stable
        // This is NOT ideal but provides a basic check without fragment modification.
        try {
            Thread.sleep(MAX_LOAD_TIME_MS + 500); // Wait slightly longer than target
        } catch (InterruptedException e) { 
             Thread.currentThread().interrupt();
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        Log.i(TAG, "Measured load duration (approx): " + duration + " ms");

        // Assert the loading time (this assertion will likely fail without proper idling)
        assertTrue("Wardrobe loading took too long: " + duration + "ms (Target: " + MAX_LOAD_TIME_MS + "ms)",
                   duration <= MAX_LOAD_TIME_MS);
        
        Log.i(TAG, "Performance test passed (using approximate measurement).");
    }

    private void prepareTestData() {
        Log.d(TAG, "Preparing test data...");
        // 1. Create Grid Cells
        List<Cell> cells = new ArrayList<>();
        for (int r = 0; r < GRID_ROWS; r++) {
            for (int c = 0; c < GRID_COLS; c++) {
                Cell cell = new Cell();
                cell.wardrobeId = WARDROBE_ID;
                cell.row = r;
                cell.col = c;
                cell.rowSpan = 1;
                cell.colSpan = 1;
                cells.add(cell);
            }
        }
        // Insert cells and wait for completion
        cellDao.insertAll(cells).subscribeOn(Schedulers.io()).blockingAwait(); // Use blocking for test setup
        // Retrieve cells to get their generated IDs
        List<Cell> insertedCells = cellDao.getCellsByWardrobeId(WARDROBE_ID).subscribeOn(Schedulers.io()).blockingGet();
        List<Integer> cellIds = new ArrayList<>();
        for(Cell c : insertedCells) {
             cellIds.add(c.id);
        }
        Log.d(TAG, "Inserted " + insertedCells.size() + " cells.");

        if (cellIds.isEmpty()) {
            Log.e(TAG, "No cell IDs retrieved after insert! Cannot assign items.");
            return;
        }

        // 2. Create Clothing Items
        List<ClothingItem> items = new ArrayList<>();
        Random random = new Random();
        // Create dummy image file path (doesn't need to exist for DB test)
        File dummyDir = context.getCacheDir(); // Use cache dir
        String dummyImagePath = new File(dummyDir, "dummy_item.png").getAbsolutePath();

        for (int i = 0; i < NUM_ITEMS; i++) {
            ClothingItem item = new ClothingItem();
            item.name = "Item " + (i + 1);
            item.imageUri = dummyImagePath; 
            // Assign to a random cell
            item.assignedCellId = cellIds.get(random.nextInt(cellIds.size()));
            items.add(item);
        }
        // Insert items
        for (ClothingItem item : items) {
            clothingItemDao.insert(item).subscribeOn(Schedulers.io()).blockingAwait();
        }
        Log.d(TAG, "Inserted " + NUM_ITEMS + " clothing items.");
        Log.d(TAG, "Test data preparation complete.");
    }
    
    // Helper for clothingItemDao insertAll (if needed)
    private Completable insertAllClothingItems(List<ClothingItem> items) {
         List<Completable> inserts = new ArrayList<>();
         for (ClothingItem item : items) {
             inserts.add(clothingItemDao.insert(item).subscribeOn(Schedulers.io()));
         }
         return Completable.merge(inserts);
    }
} 