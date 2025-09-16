package com.mywardrobe.di;

import android.content.Context;

import androidx.room.Room;

import com.mywardrobe.data.db.AppDatabase;
import com.mywardrobe.data.db.CellDao;
import com.mywardrobe.data.db.ClothingItemDao;
import com.mywardrobe.data.db.WardrobeDao;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public class DatabaseModule {

    @Provides
    @Singleton
    public AppDatabase provideAppDatabase(@ApplicationContext Context appContext) {
        return Room.databaseBuilder(
                appContext,
                AppDatabase.class,
                "MyWardrobe.db"
        )
        // Need destructive migration for now since we haven't defined a proper migration from v1 to v2
        .fallbackToDestructiveMigration() 
        .build();
    }

    // Provide DAOs here from AppDatabase instance
    @Provides
    public CellDao provideCellDao(AppDatabase appDatabase) {
        return appDatabase.cellDao();
    }

    @Provides
    @Singleton
    public ClothingItemDao provideClothingItemDao(AppDatabase appDatabase) {
        return appDatabase.clothingItemDao();
    }

    @Provides
    @Singleton
    public WardrobeDao provideWardrobeDao(AppDatabase appDatabase) {
        return appDatabase.wardrobeDao();
    }

} 