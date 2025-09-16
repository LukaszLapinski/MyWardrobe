package com.mywardrobe.di;

import com.mywardrobe.data.db.CellDao;
import com.mywardrobe.data.db.ClothingItemDao;
import com.mywardrobe.data.db.WardrobeDao;
import com.mywardrobe.data.repository.ClothingRepository;
import com.mywardrobe.data.repository.ClothingRepositoryImpl;
import com.mywardrobe.data.repository.WardrobeRepository;
import com.mywardrobe.data.repository.WardrobeRepositoryImpl;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public class RepositoryModule {

    @Provides
    @Singleton
    public WardrobeRepository provideWardrobeRepository(CellDao cellDao, WardrobeDao wardrobeDao) {
        // Hilt injects CellDao and WardrobeDao provided by DatabaseModule here
        return new WardrobeRepositoryImpl(cellDao, wardrobeDao);
    }

    @Provides
    @Singleton
    public ClothingRepository provideClothingRepository(ClothingItemDao clothingItemDao) {
        return new ClothingRepositoryImpl(clothingItemDao);
    }

    // Add providers for other repositories here later
} 