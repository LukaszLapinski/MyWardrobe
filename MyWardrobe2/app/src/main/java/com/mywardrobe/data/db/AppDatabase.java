package com.mywardrobe.data.db;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.db.entity.ClothingItem;
import com.mywardrobe.data.db.entity.Wardrobe;

// Version already seems to be incremented, keeping it at 3 for now.
// If issues arise, might need version bump + migration.
@Database(entities = {Cell.class, ClothingItem.class, Wardrobe.class}, version = 4, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    // Add DAOs here
    public abstract CellDao cellDao();
    public abstract ClothingItemDao clothingItemDao();
    public abstract WardrobeDao wardrobeDao();

}