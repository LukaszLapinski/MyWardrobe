package com.mywardrobe.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.mywardrobe.data.db.entity.Wardrobe;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;

@Dao
public interface WardrobeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    Single<Long> insert(Wardrobe wardrobe);

    // Maybe is suitable here as a wardrobe might not exist for a given ID
    @Query("SELECT * FROM wardrobes WHERE id = :id LIMIT 1")
    Maybe<Wardrobe> getWardrobeById(int id);

    // Flowable to observe changes in the list of wardrobes
    @Query("SELECT * FROM wardrobes ORDER BY name ASC")
    Flowable<List<Wardrobe>> getAllWardrobes();

    // Add other methods like update or delete if needed later
    // @Query("DELETE FROM wardrobes WHERE id = :id")
    // Completable deleteById(int id);
} 